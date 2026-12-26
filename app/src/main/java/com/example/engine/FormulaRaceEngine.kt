package com.example.engine

import com.example.model.*
import kotlin.math.max
import kotlin.random.Random

/**
 * Formula dedicated race-weekend engine:
 * - Q1 / Q2 / Q3 Knockout Qualifying with elimination cutoffs
 * - DRS Detection (within 1.0s, dry, >2 laps after start/SC) & DRS Trains (3+ chained cars)
 * - Mandatory Two-Compound Dry Rule (+30.0s post-race penalty if violated)
 * - Track-Limits Strikes (0-4; 4th strike triggers automatic +5.0s penalty)
 */
object FormulaRaceEngine {

    private val trainCodes = listOf("DRS-A", "DRS-B", "DRS-C")

    fun runKnockoutQualifying(
        track: Track,
        teams: List<Team>,
        drivers: List<Driver>,
        seed: Long = System.currentTimeMillis(),
    ): FormulaQualifyingResult {
        val rng = Random(seed)
        val teamMap = teams.associateBy { it.id }
        val active = drivers.filter { it.teamId != null && teamMap.containsKey(it.teamId) }
        val isWet = track.primaryWeather == WeatherCondition.RAIN || track.primaryWeather == WeatherCondition.STORM || track.primaryWeather == WeatherCondition.DAMP

        fun lapFor(d: Driver, evoBonus: Double): Double {
            val tm = teamMap[d.teamId]!!
            val carScore = RegulationEngine.effectiveCarScore(tm, track)
            val traits = DriverEcosystem.resolveTraits(d)
            val boost = (if (DriverTrait.QUALIFYING_SPECIALIST in traits) 3.0 else 0.0) + (if (isWet && DriverTrait.RAIN_MASTER in traits) 4.0 else 0.0)
            val drvScore = (d.pace + boost) * 0.65 + d.consistency * 0.20 + (if (isWet) d.wetSkill else d.racecraft) * 0.15
            return max(55.0, track.baseLapSeconds + (94.0 - carScore) * 0.13 + (94.0 - drvScore) * 0.09 - evoBonus + rng.nextDouble(-0.28, 0.34))
        }

        val q1Raw = active.map { it to lapFor(it, 0.0) }.sortedBy { it.second }
        val q2Cutoff = minOf(15, maxOf(10, q1Raw.size - 5))
        val q1Rows = q1Raw.mapIndexed { idx, (d, t) ->
            FormulaQualiSegmentRow(d.id, d.code, teamMap[d.teamId]!!.primaryColorHex, t, if (idx >= q2Cutoff) FormulaQualifyingSegment.Q1 else null, FormulaQualifyingSegment.Q1)
        }
        val q2Advancers = q1Raw.take(q2Cutoff).map { it.first }
        val q2Raw = q2Advancers.map { it to lapFor(it, 0.22) }.sortedBy { it.second }
        val q3Cutoff = minOf(10, q2Raw.size)
        val q2Rows = q2Raw.mapIndexed { idx, (d, t) ->
            FormulaQualiSegmentRow(d.id, d.code, teamMap[d.teamId]!!.primaryColorHex, t, if (idx >= q3Cutoff) FormulaQualifyingSegment.Q2 else null, FormulaQualifyingSegment.Q2)
        }
        val q3Advancers = q2Raw.take(q3Cutoff).map { it.first }
        val q3Raw = q3Advancers.map { it to lapFor(it, 0.42) }.sortedBy { it.second }
        val q3Rows = q3Raw.map { (d, t) ->
            FormulaQualiSegmentRow(d.id, d.code, teamMap[d.teamId]!!.primaryColorHex, t, null, FormulaQualifyingSegment.Q3)
        }

        val combined = q3Rows + q2Rows.filter { it.eliminatedIn == FormulaQualifyingSegment.Q2 } + q1Rows.filter { it.eliminatedIn == FormulaQualifyingSegment.Q1 }
        val poleTime = combined.firstOrNull()?.lapSeconds ?: track.baseLapSeconds
        val finalGrid = combined.mapIndexed { idx, row ->
            val drv = active.first { it.id == row.driverId }
            QualifyingEntry(
                driverId = row.driverId,
                teamId = drv.teamId!!,
                bestLapSeconds = row.lapSeconds,
                gapToPoleSeconds = max(0.0, row.lapSeconds - poleTime),
                gridPosition = idx + 1,
                eliminatedSession = row.eliminatedIn?.label ?: "Q3",
            )
        }
        return FormulaQualifyingResult(q1Rows, q2Rows, q3Rows, finalGrid)
    }

    fun createWeekend(league: LeagueState, track: Track, roundNumber: Int, startInQuali: Boolean = true): FormulaWeekendState {
        val quali = runKnockoutQualifying(track, league.teams, league.drivers, seed = System.currentTimeMillis() + roundNumber * 17L)
        val teamMap = league.teams.associateBy { it.id }
        val driverMap = league.drivers.associateBy { it.id }
        val isDry = track.primaryWeather == WeatherCondition.CLEAR || track.primaryWeather == WeatherCondition.CLOUDY
        val cars = quali.finalGrid.mapIndexed { idx, q ->
            val d = driverMap[q.driverId]!!
            val tm = teamMap[q.teamId]!!
            val startCmp = if (!isDry) TireCompound.INTER else if (idx < 10) TireCompound.SOFT else TireCompound.MEDIUM
            val elim = when (q.eliminatedSession) {
                "Q1" -> FormulaQualifyingSegment.Q1
                "Q2" -> FormulaQualifyingSegment.Q2
                else -> null
            }
            FormulaCarStatus(
                driverId = d.id, teamId = tm.id, driverCode = d.code, driverName = d.fullName,
                teamColorHex = tm.primaryColorHex, qualifyingEliminatedIn = elim,
                activeCompound = startCmp,
                dryCompoundsUsed = if (isDry) listOf(startCmp) else emptyList(),
                mandatoryTwoCompoundSatisfied = !isDry,
                totalSeconds = idx * 0.25,
            )
        }
        return FormulaWeekendState(
            roundNumber = roundNumber, trackId = track.id, trackName = track.name,
            totalLaps = track.laps.coerceAtLeast(18),
            rainIntensity = track.primaryWeather, wasDryThroughout = isDry,
            cars = cars, knockoutQualifying = quali, isQualifyingPhase = startInQuali,
            lastEvents = listOf(
                RaceLogEntry("frm_q_$roundNumber", 0, TrackFlag.GREEN, "Knockout Qualifying Locked", "Pole: ${cars.firstOrNull()?.driverCode ?: "P1"} • Top 10 advanced through Q1/Q2 to Q3.", "PURPLE"),
            ),
        )
    }

    fun startRaceFromQualifying(weekend: FormulaWeekendState): FormulaWeekendState =
        weekend.copy(
            isQualifyingPhase = false,
            lastEvents = (listOf(RaceLogEntry("frm_go_${weekend.roundNumber}", 1, TrackFlag.GREEN, "Lights Out & Away We Go!", "DRS enabled after Lap 2 (dry only). Mandatory 2 dry compounds active.", "CYAN")) + weekend.lastEvents).take(14),
        )

    private fun updateDrsAndTrains(cars: List<FormulaCarStatus>, drsAllowed: Boolean): List<FormulaCarStatus> {
        if (!drsAllowed) return cars.map { it.copy(drsEnabledThisLap = false, drsTrainId = null) }
        val sorted = cars.sortedWith(compareByDescending<FormulaCarStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds })
        val drsMap = mutableMapOf<String, Boolean>()
        val trainMap = mutableMapOf<String, String?>()
        val chains = mutableListOf<MutableList<FormulaCarStatus>>()

        sorted.filter { !it.retired }.forEachIndexed { idx, car ->
            if (idx == 0) {
                drsMap[car.driverId] = false
                chains.add(mutableListOf(car))
            } else {
                val ahead = sorted[idx - 1]
                val gap = max(0.0, car.totalSeconds - ahead.totalSeconds)
                val withinOneSec = gap <= 1.0 && car.lapsCompleted == ahead.lapsCompleted
                drsMap[car.driverId] = withinOneSec
                if (withinOneSec) chains.last().add(car) else chains.add(mutableListOf(car))
            }
        }
        var trainIdx = 0
        chains.forEach { chain ->
            if (chain.size >= 3 && trainIdx < trainCodes.size) {
                val code = trainCodes[trainIdx++]
                chain.forEach { trainMap[it.driverId] = code }
            }
        }
        return cars.map { it.copy(drsEnabledThisLap = drsMap[it.driverId] ?: false, drsTrainId = trainMap[it.driverId]) }
    }

    fun advanceLaps(
        weekend: FormulaWeekendState,
        track: Track,
        league: LeagueState,
        stepLaps: Int = 3,
        seed: Long = System.currentTimeMillis() + weekend.currentLap * 31L,
    ): FormulaWeekendState {
        if (weekend.isComplete || weekend.isQualifyingPhase) return weekend
        var wk = weekend
        val rng = Random(seed)
        val dMap = league.drivers.associateBy { it.id }
        val tMap = league.teams.associateBy { it.id }

        repeat(stepLaps) {
            if (wk.isComplete) return wk
            val nextLap = wk.currentLap + 1
            val events = mutableListOf<RaceLogEntry>()
            val isDry = wk.rainIntensity == WeatherCondition.CLEAR || wk.rainIntensity == WeatherCondition.CLOUDY
            val lapsSince = if (wk.activeFlag == TrackFlag.SC) 0 else wk.lapsSinceRestart + 1
            val drsAllowed = isDry && wk.activeFlag == TrackFlag.GREEN && nextLap > 2 && lapsSince > 2

            val preCars = updateDrsAndTrains(wk.cars, drsAllowed)
            val updated = preCars.map { c ->
                if (c.retired) return@map c
                val d = dMap[c.driverId]
                val t = tMap[c.teamId]
                val pace = ((d?.pace ?: 80) * 0.50 + (t?.powerUnit ?: 80) * 0.25 + (t?.chassis ?: 80) * 0.25)
                val drsBoost = if (c.drsEnabledThisLap && c.drsTrainId == null) -0.45 else if (c.drsEnabledThisLap) -0.08 else 0.0
                val cmpGain = when (c.activeCompound) {
                    TireCompound.SOFT -> -0.38
                    TireCompound.MEDIUM -> 0.0
                    TireCompound.HARD -> 0.30
                    else -> 0.0
                }
                val wearRate = when (c.activeCompound) {
                    TireCompound.SOFT -> 5.2
                    TireCompound.MEDIUM -> 3.6
                    TireCompound.HARD -> 2.3
                    else -> 3.0
                } * track.tireWearFactor
                var newLife = (c.tireLifePct - wearRate.toInt()).coerceAtLeast(10)
                var newCmp = c.activeCompound
                var dryUsed = c.dryCompoundsUsed
                var pits = c.pits
                var pitSec = 0.0

                val lapsLeft = wk.totalLaps - nextLap
                val needTwoCompoundStop = isDry && !c.mandatoryTwoCompoundSatisfied && lapsLeft <= 12
                if (newLife <= 26 || needTwoCompoundStop) {
                    val altCmp = when (newCmp) {
                        TireCompound.SOFT -> if (lapsLeft > 16) TireCompound.HARD else TireCompound.MEDIUM
                        TireCompound.MEDIUM -> if (lapsLeft <= 15) TireCompound.SOFT else TireCompound.HARD
                        else -> if (lapsLeft <= 18) TireCompound.SOFT else TireCompound.MEDIUM
                    }
                    newCmp = if (isDry) altCmp else TireCompound.INTER
                    if (isDry && newCmp !in dryUsed) dryUsed = dryUsed + newCmp
                    newLife = 100
                    pits += 1
                    pitSec = 21.5
                }

                var strikes = c.trackLimitsStrikes
                var pen = c.penaltySeconds
                if (strikes < 4 && (d?.aggression ?: 75) >= 76 && rng.nextDouble() < 0.025) {
                    strikes += 1
                    if (strikes == 4) {
                        pen += 5.0
                        events.add(RaceLogEntry("frm_tl_${c.driverId}_$nextLap", nextLap, TrackFlag.YELLOW, "Track Limits +5s: ${c.driverCode}", "4/4 strikes — automatic 5-second penalty issued.", "WARN"))
                    }
                }
                val lapSec = track.baseLapSeconds + (92.0 - pace) * 0.075 + drsBoost + cmpGain + (100 - newLife) * 0.018 + rng.nextDouble(-0.28, 0.36)
                c.copy(
                    activeCompound = newCmp,
                    dryCompoundsUsed = dryUsed,
                    mandatoryTwoCompoundSatisfied = !wk.wasDryThroughout || dryUsed.distinct().size >= 2,
                    trackLimitsStrikes = strikes,
                    penaltySeconds = pen,
                    pits = pits,
                    tireLifePct = newLife,
                    lapsCompleted = nextLap,
                    totalSeconds = c.totalSeconds + lapSec + pitSec,
                    recentLaps = (c.recentLaps + LapTelemetryPoint(nextLap, newLife, lapSec)).takeLast(10),
                )
            }

            val done = nextLap >= wk.totalLaps
            val finalCars = if (done) {
                updated.map { c ->
                    if (!c.retired && wk.wasDryThroughout && !c.mandatoryTwoCompoundSatisfied) {
                        events.add(RaceLogEntry("frm_2cmp_${c.driverId}", nextLap, TrackFlag.YELLOW, "2-Compound Penalty: ${c.driverCode}", "+30.0s post-race penalty for missing second dry compound.", "DANGER"))
                        c.copy(penaltySeconds = c.penaltySeconds + 30.0)
                    } else c
                }
            } else updated
            wk = wk.copy(
                currentLap = nextLap,
                lapsSinceRestart = lapsSince,
                cars = updateDrsAndTrains(finalCars, isDry && wk.activeFlag == TrackFlag.GREEN && nextLap >= 2 && lapsSince >= 2),
                isComplete = done,
                lastEvents = (events + wk.lastEvents).take(14),
            )
        }
        return wk
    }

    fun deployControlFlag(weekend: FormulaWeekendState, flag: TrackFlag): FormulaWeekendState =
        weekend.copy(
            activeFlag = flag,
            lapsSinceRestart = if (flag == TrackFlag.SC || flag == TrackFlag.RED) 0 else weekend.lapsSinceRestart,
            lastEvents = (listOf(RaceLogEntry("frm_flg_${weekend.currentLap}_${flag.name}", weekend.currentLap.coerceAtLeast(1), flag, "Race Control: ${flag.label}", if (flag == TrackFlag.SC) "DRS disabled for 2 laps after restart." else "Flag updated.", "CYAN")) + weekend.lastEvents).take(14),
        )

    fun simulateInstant(league: LeagueState, track: Track, roundNumber: Int): FormulaWeekendState {
        var wk = createWeekend(league, track, roundNumber, startInQuali = false)
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = advanceLaps(wk, track, league, stepLaps = 6, seed = roundNumber * 83L + guard * 17L)
        }
        return wk
    }

    fun buildFinalOutput(
        weekend: FormulaWeekendState,
        season: Int,
        roundNumber: Int,
        track: Track,
        settings: LeagueSettings,
        isFinale: Boolean,
    ): FullRaceSimulationOutput {
        val sorted = weekend.cars.sortedWith(compareByDescending<FormulaCarStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds + it.penaltySeconds })
        val pts = settings.pointsPreset.distribution
        val mult = if (isFinale && settings.doublePointsFinale) 2 else 1
        val results = sorted.mapIndexed { idx, c ->
            DriverRaceResult(
                driverId = c.driverId, teamId = c.teamId,
                startPosition = idx + 1, finishPosition = idx + 1,
                rawTotalSeconds = c.totalSeconds, penaltySeconds = c.penaltySeconds,
                finalPosition = idx + 1, lapsCompleted = c.lapsCompleted,
                pits = c.pits, bestLapSeconds = c.recentLaps.minOfOrNull { it.lapTimeSeconds } ?: 0.0,
                pointsAwarded = if (!c.retired) pts.getOrElse(idx) { 0 } * mult else 0,
                fastestLap = idx == 0, status = if (c.retired) "DNF" else "FIN",
                dnfReason = c.dnfReason, positionsGained = 0, finalCompound = c.activeCompound,
            )
        }
        return FullRaceSimulationOutput(
            snapshots = emptyList(),
            result = RaceResult(
                roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
                weather = weekend.rainIntensity, safetyCarCount = weekend.lastEvents.count { it.flag == TrackFlag.SC },
                redFlagCount = weekend.lastEvents.count { it.flag == TrackFlag.RED },
                poleDriverId = weekend.knockoutQualifying.finalGrid.firstOrNull()?.driverId ?: "",
                fastestLapDriverId = results.firstOrNull()?.driverId ?: "",
                qualifying = weekend.knockoutQualifying.finalGrid, results = results,
                events = weekend.lastEvents, isDoublePoints = isFinale && settings.doublePointsFinale,
            ),
            generatedIncidents = emptyList(),
        )
    }
}
