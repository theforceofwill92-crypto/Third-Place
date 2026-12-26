package com.example.engine

import com.example.model.*
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

/**
 * Clock-driven multi-class, multi-driver Endurance racing engine.
 * Supports 6H/8H/12H/24H venues, Day/Dusk/Night/Dawn cycles, virtual energy stints,
 * 8 background GT_PRO_AM traffic cars, fatigue & drive-time rotation, and garage chassis repairs.
 */
object EnduranceSimulationEngine {

    fun deriveDurationMinutes(track: Track): Int {
        val n = track.name.lowercase(Locale.US)
        return when {
            n.contains("sarthe") || n.contains("le mans") || n.contains("daytona") || n.contains("spa") || n.contains("nurburg") || n.contains("24h") -> 1440
            n.contains("sebring") || n.contains("bathurst") || n.contains("12h") -> 720
            n.contains("bahrain") || n.contains("suzuka") || n.contains("8h") -> 480
            else -> 360
        }
    }

    fun formatClock(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun createWeekend(
        league: LeagueState,
        track: Track,
        roundNumber: Int,
    ): EnduranceWeekendState {
        val durationMin = deriveDurationMinutes(track)
        val maxDriveMin = (durationMin * 0.42).toInt().coerceAtLeast(150)
        val feederPool = league.commercial.feederProspects
        val driverMap = league.drivers.groupBy { it.teamId }

        val hypercars = league.teams.mapIndexed { tIdx, team ->
            val roster = driverMap[team.id].orEmpty().take(2)
            val mainSlots = roster.mapIndexed { idx, d ->
                EnduranceDriverSlot(
                    driverId = d.id,
                    name = d.fullName,
                    code = d.code,
                    licenseGrade = if (idx == 0 && d.pace >= 85) EnduranceLicenseGrade.PLATINUM else EnduranceLicenseGrade.GOLD,
                    speed = d.pace,
                    nightSkill = ((d.consistency + d.wetSkill) / 2).coerceIn(60, 98),
                    consistency = d.consistency,
                    aggression = d.aggression,
                    maxDriveMinutes = maxDriveMin,
                )
            }
            val thirdFeeder = feederPool.getOrNull(tIdx % feederPool.size.coerceAtLeast(1))
            val thirdSlot = if (thirdFeeder != null) {
                EnduranceDriverSlot(
                    driverId = "res_${team.id}_${thirdFeeder.id}",
                    name = thirdFeeder.name,
                    code = thirdFeeder.code,
                    licenseGrade = if (thirdFeeder.potential >= 86) EnduranceLicenseGrade.GOLD else EnduranceLicenseGrade.SILVER,
                    speed = thirdFeeder.speed,
                    nightSkill = ((thirdFeeder.consistency + thirdFeeder.speed) / 2).coerceIn(58, 95),
                    consistency = thirdFeeder.consistency,
                    aggression = 74,
                    maxDriveMinutes = maxDriveMin,
                )
            } else {
                EnduranceDriverSlot("res_${team.id}_3", "Alex Reserve", "RSV", EnduranceLicenseGrade.SILVER, 78, 76, 79, 72, maxDriveMinutes = maxDriveMin)
            }
            val filled = (mainSlots + thirdSlot).toMutableList()
            while (filled.size < 3) {
                val n = filled.size + 1
                filled.add(EnduranceDriverSlot("res_${team.id}_$n", "Co-Driver $n", "CD$n", EnduranceLicenseGrade.SILVER, 77, 75, 78, 70, maxDriveMinutes = maxDriveMin))
            }
            EnduranceCarStatus(
                teamId = team.id,
                teamName = team.shortName,
                teamColorHex = team.primaryColorHex,
                carClass = EnduranceCarClass.HYPERCAR,
                lineup = filled.take(3),
            )
        }

        val gtColors = listOf("#22C55E", "#F59E0B", "#38BDF8", "#A855F7", "#F97316", "#EC4899", "#94A3B8", "#14B8A6")
        val gtCars = (1..8).map { idx ->
            val lineup = listOf(
                EnduranceDriverSlot("gt_${idx}_p", "Pro GT #$idx", "GP$idx", EnduranceLicenseGrade.GOLD, 72 + (idx % 5), 72, 78, 68, maxDriveMinutes = maxDriveMin),
                EnduranceDriverSlot("gt_${idx}_s", "Silver GT #$idx", "GS$idx", EnduranceLicenseGrade.SILVER, 68 + (idx % 4), 66, 72, 64, maxDriveMinutes = maxDriveMin),
                EnduranceDriverSlot("gt_${idx}_b", "Bronze AM #$idx", "GB$idx", EnduranceLicenseGrade.BRONZE, 62 + (idx % 4), 58, 65, 58, maxDriveMinutes = maxDriveMin),
            )
            EnduranceCarStatus(
                teamId = "gt_team_$idx",
                teamName = "GT3 #$idx",
                teamColorHex = gtColors[(idx - 1) % gtColors.size],
                carClass = EnduranceCarClass.GT_PRO_AM,
                lineup = lineup,
            )
        }

        return EnduranceWeekendState(
            roundNumber = roundNumber,
            trackId = track.id,
            trackName = track.name,
            durationMinutes = durationMin,
            timeOfDay = EnduranceTimeOfDay.DAY,
            trackTempC = 35,
            cars = hypercars + gtCars,
            lastEvents = listOf(
                RaceLogEntry(
                    id = "end_start_$roundNumber",
                    lap = 1,
                    flag = TrackFlag.GREEN,
                    headline = "Green Flag: ${durationMin / 60}H ${track.name}",
                    detail = "${hypercars.size} Hypercars + 8 GT_PRO_AM entries take the rolling start.",
                    accentType = "CYAN",
                ),
            ),
        )
    }

    fun deployControlFlag(weekend: EnduranceWeekendState, flag: EnduranceControlFlag): EnduranceWeekendState {
        val logFlag = when (flag) {
            EnduranceControlFlag.RED -> TrackFlag.RED
            EnduranceControlFlag.SC -> TrackFlag.SC
            EnduranceControlFlag.FCY -> TrackFlag.VSC
            EnduranceControlFlag.GREEN -> TrackFlag.GREEN
        }
        val msg = when (flag) {
            EnduranceControlFlag.FCY -> "Full Course Yellow (80 km/h limiter active)"
            EnduranceControlFlag.SC -> "Safety Car deployed — pass-around/wave-by active"
            EnduranceControlFlag.RED -> "Red Flag — race clock held for barrier/weather safety"
            EnduranceControlFlag.GREEN -> "Green Flag — multi-class racing resumed"
        }
        return weekend.copy(
            activeFlag = flag,
            lastEvents = (listOf(RaceLogEntry("end_flg_${weekend.elapsedMinutes}_${flag.name}", (weekend.elapsedMinutes / 60) + 1, logFlag, "Race Control: ${flag.label}", msg, if (flag == EnduranceControlFlag.RED) "DANGER" else if (flag == EnduranceControlFlag.GREEN) "GREEN" else "WARN")) + weekend.lastEvents).take(14),
        )
    }

    fun requestEarlyServiceAndSwap(weekend: EnduranceWeekendState, teamId: String): EnduranceWeekendState =
        weekend.copy(
            cars = weekend.cars.map { if (it.teamId == teamId) it.copy(forceServiceNextStop = true) else it },
            lastEvents = (listOf(RaceLogEntry("end_req_${teamId}_${weekend.elapsedMinutes}", (weekend.elapsedMinutes / 60) + 1, TrackFlag.GREEN, "Pit Box Call: $teamId", "Scheduled early driver change & brake/gearbox service next stop.", "CYAN")) + weekend.lastEvents).take(14),
        )

    fun advanceTick(
        weekend: EnduranceWeekendState,
        track: Track,
        settings: LeagueSettings,
        stepMinutes: Int = 15,
        seed: Long = System.currentTimeMillis() + weekend.elapsedMinutes * 31L,
    ): EnduranceWeekendState {
        if (weekend.isComplete) return weekend
        val rng = Random(seed)
        val newElapsed = (weekend.elapsedMinutes + stepMinutes).coerceAtMost(weekend.durationMinutes)
        val frac = newElapsed.toDouble() / weekend.durationMinutes.toDouble()
        val tod = when {
            weekend.durationMinutes <= 360 -> if (frac < 0.55) EnduranceTimeOfDay.DAY else if (frac < 0.80) EnduranceTimeOfDay.DUSK else EnduranceTimeOfDay.NIGHT
            frac < 0.28 -> EnduranceTimeOfDay.DAY
            frac < 0.42 -> EnduranceTimeOfDay.DUSK
            frac < 0.78 -> EnduranceTimeOfDay.NIGHT
            else -> EnduranceTimeOfDay.DAWN
        }
        val trackTemp = when (tod) {
            EnduranceTimeOfDay.DAY -> 34 + rng.nextInt(-2, 4)
            EnduranceTimeOfDay.DUSK -> 24 + rng.nextInt(-2, 3)
            EnduranceTimeOfDay.NIGHT -> 15 + rng.nextInt(-2, 3)
            EnduranceTimeOfDay.DAWN -> 19 + rng.nextInt(-1, 3)
        }
        val events = mutableListOf<RaceLogEntry>()
        if (tod != weekend.timeOfDay) {
            events.add(RaceLogEntry("end_tod_${tod.name}_$newElapsed", (newElapsed / 60) + 1, TrackFlag.GREEN, "Track Transition: ${tod.label}", "Track surface now ${trackTemp}°C — headlights & stint fatigue updated.", "PURPLE"))
        }

        val isNight = tod == EnduranceTimeOfDay.NIGHT
        var fcyTriggered = false
        val gtCount = weekend.cars.count { it.carClass == EnduranceCarClass.GT_PRO_AM && !it.retired }
        val baseHypLap = track.baseLapSeconds.coerceIn(75.0, 210.0)

        val updatedCars = weekend.cars.map { car ->
            if (car.retired) return@map car
            var garageLeft = car.inGarageRepairMinutes
            if (garageLeft > 0) {
                garageLeft = (garageLeft - stepMinutes).coerceAtLeast(0)
                val recovered = car.lineup.map { it.copy(fatigue = (it.fatigue - stepMinutes / 2).coerceAtLeast(0)) }
                val repairedWear = if (garageLeft == 0) (car.chassisWear - 55).coerceAtLeast(0) else car.chassisWear
                return@map car.copy(inGarageRepairMinutes = garageLeft, lineup = recovered, chassisWear = repairedWear)
            }

            val active = car.activeDriver
            val effectivePace = if (isNight) {
                active.speed * 0.45 + active.nightSkill * 0.40 + active.consistency * 0.15
            } else {
                active.speed * 0.65 + active.consistency * 0.35
            }
            val classBaseLap = if (car.carClass == EnduranceCarClass.HYPERCAR) baseHypLap else baseHypLap * 1.15
            val fatigueSlow = if (active.fatigue >= 80) (active.fatigue - 75) * 0.18 else 0.0
            val trafficDensity = if (car.carClass == EnduranceCarClass.HYPERCAR) (gtCount / 10.0) * rng.nextDouble(0.5, 1.4) else 0.0
            val aggGain = if (car.carClass == EnduranceCarClass.HYPERCAR && active.aggression >= 82) -trafficDensity * 0.55 else trafficDensity * 0.65
            val coldOutLap = if (isNight && car.stintMinutes < 15) 1.4 else 0.0
            var lapSec = classBaseLap + (90.0 - effectivePace) * 0.12 + fatigueSlow + aggGain + coldOutLap + rng.nextDouble(-0.9, 1.1)
            if (weekend.activeFlag == EnduranceControlFlag.FCY) lapSec *= 1.38
            if (weekend.activeFlag == EnduranceControlFlag.SC) lapSec *= 1.55
            if (weekend.activeFlag == EnduranceControlFlag.RED) return@map car

            var wear = (car.chassisWear + rng.nextInt(1, 3)).coerceAtMost(100)
            if (car.carClass == EnduranceCarClass.HYPERCAR && active.aggression >= 84 && rng.nextDouble() < 0.045) {
                wear = (wear + rng.nextInt(10, 22)).coerceAtMost(100)
                fcyTriggered = true
                events.add(RaceLogEntry("end_traf_${car.teamId}_$newElapsed", (newElapsed / 60) + 1, TrackFlag.VSC, "Multi-Class Contact: ${car.teamName}", "${active.code} clipped GT traffic — FCY deployed (+chassis wear).", "WARN"))
            }

            val energyDrain = (stepMinutes * 1.62 * (if (weekend.activeFlag == EnduranceControlFlag.GREEN) 1.0 else 0.55)).toInt()
            var newEnergy = (car.virtualEnergyPercent - energyDrain).coerceAtLeast(0)
            val tireDrain = (stepMinutes * 0.85 * (if (isNight) 0.78 else 1.08) * track.tireWearFactor).toInt()
            var newTire = (car.tireLifePct - tireDrain).coerceAtLeast(8)
            var stintMin = car.stintMinutes + stepMinutes
            var activeIdx = car.activeSlotIndex
            var penaltyMin = car.penaltyMinutes
            val updatedLineup = car.lineup.mapIndexed { idx, slot ->
                if (idx == activeIdx) {
                    val fGain = (stepMinutes * (if (isNight) 0.85 else 0.62)).toInt()
                    val newMin = slot.minutesDriven + stepMinutes
                    if (newMin > slot.maxDriveMinutes) penaltyMin += 2
                    slot.copy(fatigue = (slot.fatigue + fGain).coerceAtMost(100), minutesDriven = newMin)
                } else {
                    slot.copy(fatigue = (slot.fatigue - stepMinutes / 2).coerceAtLeast(0))
                }
            }.toMutableList()

            val needsStop = stintMin >= 58 || newEnergy <= 14 || car.forceServiceNextStop || updatedLineup[activeIdx].fatigue >= 85 || updatedLineup[activeIdx].minutesDriven >= updatedLineup[activeIdx].maxDriveMinutes - 12
            if (needsStop) {
                newEnergy = 100
                newTire = 100
                stintMin = 0
                val candidateIndices = if (car.forceServiceNextStop && updatedLineup.size > 1) {
                    updatedLineup.indices.filter { it != activeIdx }
                } else {
                    updatedLineup.indices.toList()
                }
                val freshestIdx = candidateIndices.minByOrNull { idx ->
                    val s = updatedLineup[idx]
                    val overPen = if (s.minutesDriven >= s.maxDriveMinutes - 10) 100 else 0
                    s.fatigue + overPen
                } ?: activeIdx
                if (freshestIdx != activeIdx) {
                    events.add(RaceLogEntry("end_swap_${car.teamId}_$newElapsed", (newElapsed / 60) + 1, TrackFlag.GREEN, "Driver Swap: ${car.teamName}", "${updatedLineup[activeIdx].code} → ${updatedLineup[freshestIdx].code} (${updatedLineup[freshestIdx].licenseGrade.shortCode})", "CYAN"))
                    activeIdx = freshestIdx
                }
                if (car.forceServiceNextStop) {
                    garageLeft = 15
                    wear = (wear - 45).coerceAtLeast(0)
                }
            }

            val lapsAdded = ((stepMinutes * 60.0) / lapSec).toInt().coerceAtLeast(1)
            val newRecent = (car.recentLaps + LapTelemetryPoint(car.lapsCompleted + lapsAdded, newTire, lapSec)).takeLast(10)
            car.copy(
                lineup = updatedLineup,
                activeSlotIndex = activeIdx,
                stintMinutes = stintMin,
                virtualEnergyPercent = newEnergy,
                chassisWear = wear,
                tireLifePct = newTire,
                lapsCompleted = car.lapsCompleted + lapsAdded,
                totalSeconds = car.totalSeconds + stepMinutes * 60.0 + (if (needsStop) 38.0 else 0.0),
                inGarageRepairMinutes = garageLeft,
                lastLapSeconds = lapSec,
                recentLaps = newRecent,
                forceServiceNextStop = false,
                penaltyMinutes = penaltyMin,
            )
        }

        val awardHalfNow = !weekend.halfDistanceAwarded && weekend.durationMinutes >= 720 && newElapsed >= weekend.durationMinutes / 2
        val halfSorted = if (awardHalfNow) updatedCars.filter { it.carClass == EnduranceCarClass.HYPERCAR }.sortedByDescending { it.lapsCompleted } else emptyList()
        val finalCars = if (awardHalfNow) {
            events.add(RaceLogEntry("end_half_$newElapsed", (newElapsed / 60) + 1, TrackFlag.GREEN, "Half-Distance Points Awarded!", "Leader ${halfSorted.firstOrNull()?.teamName ?: ""} locks half-way bonus.", "PURPLE"))
            updatedCars.map { c ->
                val idx = halfSorted.indexOfFirst { it.teamId == c.teamId }
                val bonus = if (idx in 0..4) (5 - idx) else 0
                c.copy(halfDistanceBonusPts = c.halfDistanceBonusPts + bonus)
            }
        } else updatedCars

        return weekend.copy(
            elapsedMinutes = newElapsed,
            timeOfDay = tod,
            trackTempC = trackTemp,
            activeFlag = if (fcyTriggered) EnduranceControlFlag.FCY else if (weekend.activeFlag == EnduranceControlFlag.FCY) EnduranceControlFlag.GREEN else weekend.activeFlag,
            cars = finalCars,
            halfDistanceAwarded = weekend.halfDistanceAwarded || awardHalfNow,
            isComplete = newElapsed >= weekend.durationMinutes,
            lastEvents = (events + weekend.lastEvents).take(14),
        )
    }

    fun simulateInstantEndurance(league: LeagueState, track: Track, roundNumber: Int): EnduranceWeekendState {
        var wk = createWeekend(league, track, roundNumber)
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = advanceTick(wk, track, league.settings, stepMinutes = 30, seed = roundNumber * 97L + guard * 19L)
        }
        return wk
    }

    fun buildFinalOutput(
        weekend: EnduranceWeekendState,
        season: Int,
        roundNumber: Int,
        track: Track,
        drivers: List<Driver>,
        qualifying: List<QualifyingEntry>,
        settings: LeagueSettings,
        isFinale: Boolean,
    ): FullRaceSimulationOutput {
        val hypSorted = weekend.cars.filter { it.carClass == EnduranceCarClass.HYPERCAR }
            .sortedWith(compareByDescending<EnduranceCarStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds + it.penaltyMinutes * 60.0 })
        val pointsTable = settings.pointsPreset.distribution
        val mult = if (isFinale && settings.doublePointsFinale) 2 else 1
        val results = mutableListOf<DriverRaceResult>()
        val drvByTeam = drivers.groupBy { it.teamId }
        hypSorted.forEachIndexed { posIdx, car ->
            val teamPts = if (!car.retired) (pointsTable.getOrElse(posIdx) { 0 } * mult + car.halfDistanceBonusPts) else 0
            val teamDrivers = drvByTeam[car.teamId].orEmpty().take(2)
            teamDrivers.forEach { d ->
                results.add(
                    DriverRaceResult(
                        driverId = d.id, teamId = car.teamId,
                        startPosition = posIdx + 1, finishPosition = posIdx + 1,
                        rawTotalSeconds = car.totalSeconds, penaltySeconds = car.penaltyMinutes * 60.0,
                        finalPosition = posIdx + 1, lapsCompleted = car.lapsCompleted,
                        pits = (weekend.durationMinutes / 60).coerceAtLeast(1), bestLapSeconds = car.lastLapSeconds,
                        pointsAwarded = teamPts, fastestLap = posIdx == 0,
                        status = if (car.retired) "DNF" else "FIN",
                        dnfReason = null, positionsGained = 0, finalCompound = TireCompound.MEDIUM,
                    ),
                )
            }
        }
        val raceResult = RaceResult(
            roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
            weather = track.primaryWeather, safetyCarCount = weekend.lastEvents.count { it.flag == TrackFlag.SC || it.flag == TrackFlag.VSC },
            redFlagCount = weekend.lastEvents.count { it.flag == TrackFlag.RED },
            poleDriverId = results.firstOrNull()?.driverId ?: "", fastestLapDriverId = results.firstOrNull()?.driverId ?: "",
            qualifying = qualifying, results = results, events = weekend.lastEvents,
            isDoublePoints = isFinale && settings.doublePointsFinale,
        )
        return FullRaceSimulationOutput(snapshots = emptyList(), result = raceResult, generatedIncidents = emptyList())
    }
}
