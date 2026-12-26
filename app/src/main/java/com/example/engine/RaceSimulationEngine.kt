package com.example.engine

import com.example.model.Driver
import com.example.model.IncidentTicket
import com.example.model.LapTelemetryPoint
import com.example.model.LeagueSettings
import com.example.model.QualifyingEntry
import com.example.model.RaceLogEntry
import com.example.model.RaceResult
import com.example.model.RaceSnapshot
import com.example.model.Rivalry
import com.example.model.Team
import com.example.model.TireCompound
import com.example.model.Track
import com.example.model.TrackFlag
import com.example.model.WeatherCondition
import kotlin.math.max
import kotlin.random.Random

object RaceSimulationEngine {

    fun simulateQualifying(
        track: Track,
        teams: List<Team>,
        drivers: List<Driver>,
        seed: Long = System.currentTimeMillis(),
    ): List<QualifyingEntry> = QualifyingEngine.simulateQualifying(track, teams, drivers, seed)

    fun simulateFullRace(
        season: Int,
        roundNumber: Int,
        track: Track,
        teams: List<Team>,
        drivers: List<Driver>,
        qualifying: List<QualifyingEntry>,
        settings: LeagueSettings,
        isFinale: Boolean,
        seed: Long = System.currentTimeMillis() + roundNumber * 97L,
        featurePointsOverride: List<Int>? = null,
        rivalries: List<Rivalry> = emptyList(),
        codedTeamOrdersBanned: Boolean = false,
        allowTeamOrderControversy: Boolean = true,
    ): FullRaceSimulationOutput {
        val rng = Random(seed)
        val teamMap = teams.associateBy { it.id }
        val driverMap = drivers.associateBy { it.id }

        val orderedQuali = qualifying.ifEmpty { simulateQualifying(track, teams, drivers, seed) }
        val weatherCell = WeatherCellSimulator.createForTrack(track, rng)
        var weather = track.primaryWeather
        var trackFlag = TrackFlag.GREEN
        var safetyCarLapsLeft = 0
        var safetyCarCount = 0
        var redFlagCount = 0
        val events = mutableListOf<RaceLogEntry>()
        val incidents = mutableListOf<IncidentTicket>()
        val injuredRiderRounds = mutableMapOf<String, Int>()
        val isMotoGp = settings.discipline == com.example.model.Discipline.MOTO_GP
        val battleStreaks = mutableMapOf<String, Int>()
        val triggeredRivalPairs = mutableSetOf<String>()
        val rivalryEvents = mutableListOf<RivalryEscalationEvent>()
        var hadBoilingClash = false
        var hadWeatherGambleUpset = false
        val teamOrderTriggered = mutableSetOf<String>()
        val teamOrderMorale = mutableMapOf<String, Int>()
        val teamOrderLogs = mutableListOf<String>()
        var teamOrderControversy: com.example.model.TeamOrderControversy? = null
        var hadTeamOrderDefiance = false

        val isWetStart = weather == WeatherCondition.RAIN || weather == WeatherCondition.STORM || weather == WeatherCondition.DAMP
        val isCrownJewel = CrownJewelEngine.isCrownJewelTrack(track)
        val baseStops = if (settings.mandatoryTwoStop && !isWetStart) 2 else if (track.tireWearFactor * settings.tireWearMultiplier > 1.15) 2 else 1

        val cars = orderedQuali.mapNotNull { q ->
            val driver = driverMap[q.driverId] ?: return@mapNotNull null
            val team = teamMap[q.teamId] ?: return@mapNotNull null
            val startCompound = when {
                weather == WeatherCondition.STORM -> TireCompound.WET
                weather == WeatherCondition.RAIN || weather == WeatherCondition.DAMP -> TireCompound.INTER
                q.gridPosition <= 10 -> TireCompound.SOFT
                q.gridPosition <= 16 -> TireCompound.MEDIUM
                else -> TireCompound.HARD
            }
            val extraStop = if (rng.nextDouble() < 0.25 && baseStops < 2) 1 else 0
            SimCar(
                driver = driver,
                team = team,
                startPos = q.gridPosition,
                totalSeconds = (q.gridPosition - 1) * 0.36,
                compound = startCompound,
                tireLife = 100.0,
                pitTargetStops = max(baseStops, baseStops + extraStop),
                trackProgress = max(0f, 1f - (q.gridPosition * 0.014f)),
            )
        }.toMutableList()

        events.add(
            RaceLogEntry(
                id = "ev_r${roundNumber}_lights",
                lap = 1,
                flag = TrackFlag.GREEN,
                headline = "Lights Out at ${track.name}",
                detail = "${cars.size} cars launch in ${weather.label} conditions. Pole: ${driverMap[orderedQuali.firstOrNull()?.driverId]?.lastName ?: "TBD"}.",
                accentType = "GREEN",
            ),
        )

        val avgCarRating = teams.map {
            RegulationEngine.effectiveCarScore(it, track, settings)
        }.average().takeIf { !it.isNaN() } ?: 85.0
        var totalLaps = track.laps
        var overtimeLaps = 0
        var gwcTriggered = false
        val snapshots = mutableListOf<RaceSnapshot>()

        var lap = 1
        while (lap <= totalLaps) {
            val (radarState, crossoverAlert) = weatherCell.stepLap()
            val prevWeather = weather
            weather = weatherCell.currentCondition()
            if (crossoverAlert != null) {
                hadWeatherGambleUpset = true
                events.add(RaceLogEntry("ev_r${roundNumber}_cross_$lap", lap, trackFlag, crossoverAlert, "Track wetness now ${radarState.trackWetness}% (${radarState.rainIntensity.label}).", "CYAN"))
            } else if (weather != prevWeather) {
                events.add(RaceLogEntry("ev_r${roundNumber}_wx_$lap", lap, trackFlag, "Weather Shift: ${weather.label}", "Wetness ${radarState.trackWetness}% (${radarState.rainIntensity.label}).", "CYAN"))
            }

            if (safetyCarLapsLeft > 0) {
                safetyCarLapsLeft--
                if (safetyCarLapsLeft == 0) {
                    trackFlag = TrackFlag.GREEN
                    events.add(
                        RaceLogEntry(
                            id = "ev_r${roundNumber}_restart_$lap",
                            lap = lap,
                            flag = TrackFlag.GREEN,
                            headline = "Green Flag Restart",
                            detail = "Safety Car in this lap. Racing resumes at full speed.",
                            accentType = "GREEN",
                        ),
                    )
                }
            } else if (lap in 2 until (track.laps - 2) && rng.nextDouble() < 0.015 * track.safetyCarFactor * settings.safetyCarFrequency) {
                val roll = rng.nextDouble()
                if (roll < 0.14 && redFlagCount == 0 && weather == WeatherCondition.STORM) {
                    trackFlag = TrackFlag.RED
                    redFlagCount++
                    safetyCarLapsLeft = 1
                    events.add(RaceLogEntry("ev_r${roundNumber}_red_$lap", lap, TrackFlag.RED, "Red Flag Deployed", "Standing water & debris halt running.", "DANGER"))
                } else if (roll < 0.62) {
                    trackFlag = TrackFlag.SC
                    safetyCarCount++
                    safetyCarLapsLeft = rng.nextInt(2, 4)
                    events.add(RaceLogEntry("ev_r${roundNumber}_sc_$lap", lap, TrackFlag.SC, "Safety Car Deployed", "Recovery required near apex kerbs. Pit window open.", "WARN"))
                } else {
                    trackFlag = TrackFlag.VSC
                    safetyCarLapsLeft = 1
                    events.add(RaceLogEntry("ev_r${roundNumber}_vsc_$lap", lap, TrackFlag.VSC, "Virtual Safety Car", "Sector delta enforced while clearing debris.", "WARN"))
                }
            }

            val leaderTime = cars.filter { it.status == "RUN" }.minOfOrNull { it.totalSeconds } ?: 0.0
            val lapNewEvents = mutableListOf<RaceLogEntry>()
            var lapLiveIncident: IncidentTicket? = null
            val sortedPrevTimes = cars.filter { it.status == "RUN" }.map { it.totalSeconds }.sorted()

            for (car in cars) {
                if (car.status != "RUN") continue
                car.wasInPitThisLap = false

                val gapAhead = sortedPrevTimes.lastOrNull { it < car.totalSeconds }?.let { car.totalSeconds - it } ?: 99.0
                val discMod = DisciplineRaceMechanics.evaluateLapModifier(
                    discipline = settings.discipline,
                    car = car,
                    track = track,
                    trackFlag = trackFlag,
                    gapToCarAhead = gapAhead,
                    lap = lap,
                    totalLaps = totalLaps,
                    rng = rng,
                )
                discMod.commentaryNote?.let { note ->
                    if (lapNewEvents.size < 2) {
                        lapNewEvents.add(RaceLogEntry("ev_r${roundNumber}_disc_${lap}_${car.driver.code}", lap, trackFlag, note, "${settings.discipline.shortLabel} race dynamic on lap $lap.", "CYAN"))
                    }
                }
                val reliabilityRisk = (100 - car.team.reliability) / 100.0
                val hotheadCrashMult = if (DriverEcosystem.hasTrait(car.driver, com.example.model.DriverTrait.HOTHEAD)) 1.25 else 1.0
                val crashRisk = (car.driver.aggression / 100.0) * (if (weather.gripMultiplier < 0.9) 1.7 else 1.0) * hotheadCrashMult
                val crownAttrMult = if (isCrownJewel) 1.18 else 1.0
                val dnfProb = (0.0011 + reliabilityRisk * 0.0065 + crashRisk * 0.0022) * settings.mechanicalFailureRate * discMod.dnfMultiplier * crownAttrMult
                if (lap > 1 && rng.nextDouble() < dnfProb && cars.count { it.status == "RUN" } > (if (isMotoGp) 6 else 10)) {
                    car.status = "DNF"
                    val reason = if (isMotoGp) RaceSimulationHelpers.motoGpCrashReasons.random(rng) else RaceSimulationHelpers.dnfReasons.random(rng)
                    car.dnfReason = reason
                    val isCrashInjury = isMotoGp && reason.contains("Side", ignoreCase = true) || (isMotoGp && reason.contains("Crash", ignoreCase = true))
                    if (isCrashInjury && rng.nextDouble() < (if (weather.gripMultiplier < 0.9) 0.55 else 0.34)) {
                        injuredRiderRounds[car.driver.id] = rng.nextInt(1, 4)
                    }
                    lapNewEvents.add(
                        RaceLogEntry(
                            id = "ev_r${roundNumber}_dnf_${lap}_${car.driver.code}",
                            lap = lap,
                            flag = TrackFlag.YELLOW,
                            headline = "${car.driver.code} Out — ${car.dnfReason}",
                            detail = "${car.team.shortName} #${car.driver.number} retires on lap $lap${if (injuredRiderRounds.containsKey(car.driver.id)) " (Medical review: ${injuredRiderRounds[car.driver.id]} Rd out)" else ""}.",
                            accentType = "DANGER",
                        ),
                    )
                    if (car.dnfReason == "Barrier Contact" && incidents.size < 3 && rng.nextDouble() < 0.65) {
                        val template = RaceSimulationHelpers.incidentTemplates[2]
                        val ticket = IncidentTicket(
                            id = "inc_${season}_r${roundNumber}_${lap}_${car.driver.code}",
                            roundNumber = roundNumber, season = season, trackName = track.name,
                            driverId = car.driver.id, teamId = car.team.id, title = template.first,
                            summary = "${car.driver.fullName} (${car.team.shortName}): ${template.second}",
                            telemetryNote = "Impact 14.2G • Braking point -18m vs baseline",
                            severity = template.third, createdAtLap = lap,
                        )
                        incidents.add(ticket)
                        if (lapLiveIncident == null) lapLiveIncident = ticket
                    }
                    continue
                }

                val wrongTire = WeatherCellSimulator.isWrongCompoundForWetness(radarState.trackWetness, car.compound)
                val stayOutGamble = wrongTire && rng.nextDouble() < 0.38
                val mandatoryStopPending = lap > (track.laps * 0.72).toInt() && car.pits < car.pitTargetStops
                val lowGripPit = car.tireLife < (if (trackFlag == TrackFlag.SC || trackFlag == TrackFlag.VSC) 48.0 else 28.0)

                var pitLoss = 0.0
                if (lap > 2 && lap < track.laps - 1 && ((wrongTire && !stayOutGamble) || lowGripPit || mandatoryStopPending)) {
                    car.pits++
                    car.wasInPitThisLap = true
                    val crewBonus = (car.team.pitCrew - 80) * 0.06
                    val scDiscount = if (trackFlag == TrackFlag.SC || trackFlag == TrackFlag.VSC) 0.52 else 1.0
                    pitLoss = max(7.0, (track.pitLaneTimeLossSeconds - crewBonus) * scDiscount + rng.nextDouble(-0.4, 0.8))
                    if (rng.nextDouble() < 0.03) {
                        pitLoss += rng.nextDouble(2.2, 5.1)
                        lapNewEvents.add(
                            RaceLogEntry(
                                id = "ev_r${roundNumber}_slowpit_${lap}_${car.driver.code}",
                                lap = lap, flag = trackFlag, headline = "Slow Stop for ${car.driver.code}",
                                detail = "${car.team.shortName} loses time during lap $lap pit cycle.", accentType = "WARN",
                            ),
                        )
                    }
                    car.compound = RaceSimulationHelpers.chooseNextCompound(weather, track.laps - lap, car.compound, rng)
                    car.tireLife = 100.0
                    car.freshTireLapsLeft = 2
                }

                val gamblePenalty = if (stayOutGamble) WeatherCellSimulator.wrongCompoundPenaltySeconds(radarState.trackWetness, car.compound) else 0.0
                val finalLapTime = max(12.0, computeLapTime(car, track, weather, trackFlag, settings, avgCarRating, lap, rng) + discMod.deltaSeconds + gamblePenalty)
                if (trackFlag == TrackFlag.SC && car.totalSeconds - leaderTime > 12.0) {
                    car.totalSeconds = leaderTime + 2.0 + rng.nextDouble(0.2, 6.0)
                }

                car.totalSeconds += finalLapTime + pitLoss
                car.lastLap = finalLapTime
                if (finalLapTime < car.bestLap && trackFlag == TrackFlag.GREEN && !car.wasInPitThisLap) {
                    car.bestLap = finalLapTime
                }
                car.lapsCompleted = lap
                val tireTraitMult = if (DriverEcosystem.hasTrait(car.driver, com.example.model.DriverTrait.TIRE_WHISPERER)) 0.82 else 1.0
                val wearRate = baseWearRate(car.compound) * track.tireWearFactor * settings.tireWearMultiplier * (1.08 - (car.driver.tireMgmt - 70) * 0.004) * tireTraitMult
                car.tireLife = max(8.0, car.tireLife - wearRate * (if (trackFlag == TrackFlag.SC) 0.45 else 1.0))
                car.recentLaps.add(LapTelemetryPoint(lapNumber = lap, tireLifePct = car.tireLife.toInt().coerceIn(0, 100), lapTimeSeconds = finalLapTime))
                if (car.recentLaps.size > 10) car.recentLaps.removeAt(0)
                car.trackProgress = (((car.totalSeconds / track.baseLapSeconds) % 1.0).toFloat() + lap * 0.17f) % 1.0f
            }

            if (incidents.size < 3 && lap > 4 && rng.nextDouble() < (if (settings.strictPenalties) 0.045 else 0.025)) {
                val runningCars = cars.filter { it.status == "RUN" }
                if (runningCars.isNotEmpty()) {
                    val subject = runningCars.random(rng)
                    val template = RaceSimulationHelpers.incidentTemplates.random(rng)
                    val ticket = IncidentTicket(
                        id = "inc_${season}_r${roundNumber}_${lap}_${subject.driver.code}",
                        roundNumber = roundNumber, season = season, trackName = track.name,
                        driverId = subject.driver.id, teamId = subject.team.id, title = template.first,
                        summary = "${subject.driver.fullName} (${subject.team.shortName}): ${template.second}",
                        telemetryNote = "Lap $lap • Delta +0.34s • Speed trap 318 km/h",
                        severity = template.third, createdAtLap = lap,
                    )
                    incidents.add(ticket)
                    if (lapLiveIncident == null) lapLiveIncident = ticket
                    lapNewEvents.add(
                        RaceLogEntry(
                            id = "ev_r${roundNumber}_inv_${lap}_${subject.driver.code}",
                            lap = lap, flag = trackFlag, headline = "Stewards Note: ${subject.driver.code}",
                            detail = "${template.first} awaiting live Steward ruling.", accentType = "WARN",
                        ),
                    )
                }
            }

            val sortedCars = cars.sortedWith(
                compareByDescending<SimCar> { it.status == "RUN" }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds },
            )
            val bestLapOverall = cars.filter { it.bestLap < 1000.0 }.minByOrNull { it.bestLap }
            if (lap > 1 && sortedCars.isNotEmpty() && lap % 6 == 0) {
                val p1 = sortedCars.first()
                lapNewEvents.add(
                    RaceLogEntry(
                        id = "ev_r${roundNumber}_lead_$lap", lap = lap, flag = trackFlag,
                        headline = "Lap $lap Leader: ${p1.driver.code} (${p1.team.shortName})",
                        detail = "${p1.compound.displayName} (${p1.tireLife.toInt()}%) • ${p1.pits} pit stop(s).", accentType = "INFO",
                    ),
                )
            }
            val rivOutcome = RivalryRaceStep.evaluateLapBattles(lap, roundNumber, trackFlag, sortedCars, rivalries, battleStreaks, triggeredRivalPairs, rng, isCrownJewel)
            if (rivOutcome.hadBoilingClash) hadBoilingClash = true
            rivalryEvents.addAll(rivOutcome.newEscalations)
            lapNewEvents.addAll(rivOutcome.lapEvents)
            val toOutcome = TeamOrderRaceStep.evaluateLateRaceTeamOrders(
                lap, totalLaps, roundNumber, track.name, trackFlag, sortedCars, codedTeamOrdersBanned,
                teamOrderTriggered, allowTeamOrderControversy && teamOrderControversy == null, rng,
            )
            if (toOutcome.hadDefianceFanBoost) hadTeamOrderDefiance = true
            toOutcome.moraleDeltas.forEach { (id, d) -> teamOrderMorale[id] = (teamOrderMorale[id] ?: 0) + d }
            if (toOutcome.newControversy != null) teamOrderControversy = toOutcome.newControversy
            teamOrderLogs.addAll(toOutcome.logSummaries); lapNewEvents.addAll(toOutcome.lapEvents)
            events.addAll(lapNewEvents.take(2))
            snapshots.add(RaceSimulationHelpers.buildSnapshot(lap, totalLaps, weather, trackFlag, track, sortedCars, bestLapOverall, events, lapLiveIncident, radarState, rivOutcome.duelingDriverIds))

            if (settings.greenWhiteChecker && !gwcTriggered && lap >= totalLaps - 1 && (trackFlag == TrackFlag.SC || trackFlag == TrackFlag.RED)) {
                gwcTriggered = true
                overtimeLaps = 2
                totalLaps += 2
                trackFlag = TrackFlag.GREEN
                safetyCarLapsLeft = 0
                events.add(RaceLogEntry("ev_r${roundNumber}_gwc_$lap", lap, TrackFlag.GREEN, "OVERTIME: Green-White-Checker!", "Late caution extends ${track.name} by 2 shootout laps.", "PURPLE"))
            }
            lap++
        }

        val fastestCar = cars.filter { it.status == "RUN" && it.bestLap < 1000.0 }.minByOrNull { it.bestLap }
        val isDoublePoints = isFinale && settings.doublePointsFinale
        val finalResults = RaceSimulationHelpers.buildFinalResults(cars, fastestCar, settings, isDoublePoints, featurePointsOverride)
        val winner = finalResults.firstOrNull()
        val winnerDriver = driverMap[winner?.driverId]
        val winnerTeam = teamMap[winner?.teamId]
        events.add(
            RaceLogEntry(
                id = "ev_r${roundNumber}_chequered", lap = totalLaps, flag = TrackFlag.GREEN,
                headline = "Chequered Flag — ${winnerDriver?.fullName ?: "Winner"} Wins!",
                detail = "${winnerTeam?.name ?: "Constructor"} scores ${winner?.pointsAwarded ?: 25} pts${if (isDoublePoints) " (2x Finale)" else ""}.",
                accentType = "PURPLE",
            ),
        )
        val result = RaceResult(
            roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
            weather = weather, safetyCarCount = safetyCarCount, redFlagCount = redFlagCount,
            poleDriverId = orderedQuali.firstOrNull()?.driverId ?: "",
            fastestLapDriverId = fastestCar?.driver?.id ?: "",
            qualifying = orderedQuali, results = finalResults, events = events.reversed(),
            isDoublePoints = isDoublePoints, overtimeLaps = overtimeLaps,
        )
        val updatedSnapshots = if (snapshots.isNotEmpty()) {
            snapshots.dropLast(1) + snapshots.last().copy(latestEvents = events.takeLast(14).reversed())
        } else snapshots

        val fanBonus = (if (hadBoilingClash) rng.nextInt(2, 6) else if (rivalryEvents.isNotEmpty()) 1 else 0) + if (hadTeamOrderDefiance) 2 else 0
        return FullRaceSimulationOutput(updatedSnapshots, result, incidents, injuredRiderRounds, rivalryEvents, hadBoilingClash, fanBonus, hadWeatherGambleUpset || weatherCell.hasSeenCrossoverSwing(), teamOrderMorale, teamOrderControversy, teamOrderLogs, hadTeamOrderDefiance)
    }

    private fun nextWeather(w: WeatherCondition, rng: Random): WeatherCondition = when (w) {
        WeatherCondition.CLEAR -> WeatherCondition.CLOUDY
        WeatherCondition.CLOUDY -> if (rng.nextBoolean()) WeatherCondition.DAMP else WeatherCondition.CLEAR
        WeatherCondition.DAMP -> if (rng.nextDouble() < 0.6) WeatherCondition.RAIN else WeatherCondition.CLOUDY
        WeatherCondition.RAIN -> if (rng.nextDouble() < 0.35) WeatherCondition.STORM else WeatherCondition.DAMP
        WeatherCondition.STORM -> WeatherCondition.RAIN
    }

    private fun isWrongTire(w: WeatherCondition, c: TireCompound): Boolean = when (w) {
        WeatherCondition.STORM -> c != TireCompound.WET
        WeatherCondition.RAIN -> c != TireCompound.INTER && c != TireCompound.WET
        WeatherCondition.DAMP -> c != TireCompound.INTER
        WeatherCondition.CLEAR, WeatherCondition.CLOUDY -> c == TireCompound.INTER || c == TireCompound.WET
    }

    private fun baseWearRate(c: TireCompound): Double = when (c) {
        TireCompound.SOFT -> 4.3
        TireCompound.MEDIUM -> 2.7
        TireCompound.HARD -> 1.85
        TireCompound.INTER -> 3.1
        TireCompound.WET -> 2.5
    }

    private fun computeLapTime(
        car: SimCar,
        track: Track,
        weather: WeatherCondition,
        trackFlag: TrackFlag,
        settings: LeagueSettings,
        avgCarRating: Double,
        lap: Int,
        rng: Random,
    ): Double {
        val rawCar = RegulationEngine.effectiveCarScore(car.team, track, settings)
        val aeroBanAdj = if (settings.rideHeightBanActive) rawCar + (88.0 - rawCar) * 0.22 else rawCar
        val carRating = if (settings.bopEnabled) aeroBanAdj + (avgCarRating - aeroBanAdj) * 0.45 else aeroBanAdj
        val traits = DriverEcosystem.resolveTraits(car.driver)
        val isWet = weather.gripMultiplier < 0.94
        val isClutch = lap >= (track.laps * 0.90).toInt()
        val paceBoost = (if (isWet && com.example.model.DriverTrait.RAIN_MASTER in traits) 4.0 else 0.0) +
            (if (isClutch && com.example.model.DriverTrait.CLUTCH_FINISHER in traits) 4.0 else 0.0)
        val effCons = (car.driver.consistency - if (com.example.model.DriverTrait.QUALIFYING_SPECIALIST in traits) 1 else 0).coerceAtLeast(60)
        val driverRating = (car.driver.pace + paceBoost) * 0.42 + car.driver.racecraft * 0.25 + effCons * 0.18 +
            (if (isWet) car.driver.wetSkill else car.driver.tireMgmt) * 0.15
        val compoundOffset = when (car.compound) {
            TireCompound.SOFT -> -0.65; TireCompound.MEDIUM -> -0.15; TireCompound.HARD -> 0.35; TireCompound.INTER -> 0.45; TireCompound.WET -> 1.15
        }
        val mismatch = when {
            weather == WeatherCondition.STORM && car.compound != TireCompound.WET -> 6.8
            weather == WeatherCondition.RAIN && car.compound in listOf(TireCompound.SOFT, TireCompound.MEDIUM, TireCompound.HARD) -> 8.5
            weather == WeatherCondition.DAMP && car.compound in listOf(TireCompound.SOFT, TireCompound.MEDIUM, TireCompound.HARD) -> 2.8
            weather in listOf(WeatherCondition.CLEAR, WeatherCondition.CLOUDY) && car.compound == TireCompound.WET -> 7.2
            weather in listOf(WeatherCondition.CLEAR, WeatherCondition.CLOUDY) && car.compound == TireCompound.INTER -> 3.6
            else -> 0.0
        }
        val cliff = if (car.tireLife < 32.0) ((32.0 - car.tireLife) * 0.11) else 0.0
        val fuel = -(lap.toDouble() / track.laps.toDouble()) * 2.2
        val wxDragFactor = if (settings.rainTireOverhaulActive) 34.0 else 52.0
        val wxDrag = (1.0 - weather.gripMultiplier) * wxDragFactor
        val noise = rng.nextDouble(-0.38, 0.42) * (1.28 - car.driver.consistency / 120.0)
        val raw = track.baseLapSeconds + ((94.0 - carRating) * 0.125) + ((94.0 - driverRating) * 0.085) + compoundOffset + mismatch + cliff + fuel + wxDrag + noise
        return when (trackFlag) {
            TrackFlag.SC -> max(raw * 1.28, track.baseLapSeconds * 1.32)
            TrackFlag.VSC -> raw * 1.18
            TrackFlag.RED -> track.baseLapSeconds * 1.38
            else -> max(12.0, raw)
        }
    }
}
