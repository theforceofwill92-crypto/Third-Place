package com.example.engine

import com.example.model.*
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

/**
 * Authentic Stock Car simulation engine: 3-stage format with scheduled cautions & bonus points,
 * superspeedway drafting trains (with Big One risk), Choose-Cone restarts, Free Pass ("Lucky Dog"),
 * pit-road speed enforcement, and Green-White-Checker overtime attempts.
 */
object StockCarSimulationEngine {

    private val trainCodes = listOf("TRN-A", "TRN-B", "TRN-C", "TRN-D")
    private val defaultStagePoints = listOf(10, 9, 8, 7, 6, 5, 4, 3, 2, 1)

    fun createWeekend(
        league: LeagueState,
        track: Track,
        roundNumber: Int,
        qualifying: List<QualifyingEntry>,
    ): StockCarWeekendState {
        val totalLaps = track.laps.coerceAtLeast(16)
        val stage1End = (totalLaps * 0.25).toInt().coerceAtLeast(4)
        val stage2End = (totalLaps * 0.50).toInt().coerceAtLeast(stage1End + 4).coerceAtMost(totalLaps - 4)
        val isSuperspeedway = track.layoutType == TrackLayoutType.OVAL && track.laps >= 180
        val pitLimit = if (track.layoutType == TrackLayoutType.OVAL && track.lengthKm >= 2.0) 55.0 else 45.0
        val teamMap = league.teams.associateBy { it.id }
        val driverMap = league.drivers.associateBy { it.id }

        val orderedDrivers = if (qualifying.isNotEmpty()) {
            qualifying.mapNotNull { q -> driverMap[q.driverId]?.takeIf { it.teamId != null && teamMap.containsKey(it.teamId) } }
        } else {
            league.drivers.filter { it.teamId != null && teamMap.containsKey(it.teamId) }.sortedByDescending { it.pace }
        }
        val entries = orderedDrivers.mapIndexed { idx, d ->
            val team = teamMap[d.teamId]!!
            StockCarEntryStatus(
                driverId = d.id,
                teamId = team.id,
                driverCode = d.code,
                driverName = d.fullName,
                teamColorHex = team.primaryColorHex,
                draftTrainId = if (isSuperspeedway) trainCodes[(idx / 5).coerceAtMost(trainCodes.lastIndex)] else null,
                restartLane = if (idx % 2 == 0) StockCarRestartLane.INSIDE else StockCarRestartLane.OUTSIDE,
                pitRoadSpeedMph = pitLimit - 0.8,
                totalSeconds = idx * 0.14,
            )
        }
        val linked = if (isSuperspeedway) assignDraftTrains(entries) else entries
        return StockCarWeekendState(
            roundNumber = roundNumber,
            trackId = track.id,
            trackName = track.name,
            isSuperspeedway = isSuperspeedway,
            pitSpeedLimitMph = pitLimit,
            stageConfig = StockCarStageConfig(
                stage1EndLap = stage1End,
                stage2EndLap = stage2End,
                totalLaps = totalLaps,
                stagePointsAwarded = defaultStagePoints,
            ),
            entries = linked,
            lastEvents = listOf(
                RaceLogEntry(
                    id = "stk_start_$roundNumber",
                    lap = 1,
                    flag = TrackFlag.GREEN,
                    headline = "Green Flag: ${track.name} ($totalLaps Laps)",
                    detail = "Stage 1 ends Lap $stage1End • Stage 2 ends Lap $stage2End • Pit Limit ${pitLimit.toInt()} mph" +
                        if (isSuperspeedway) " • Superspeedway Drafting Active" else "",
                    accentType = "CYAN",
                ),
            ),
        )
    }

    private fun assignDraftTrains(entries: List<StockCarEntryStatus>): List<StockCarEntryStatus> {
        val sorted = entries.sortedWith(compareByDescending<StockCarEntryStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds })
        val leaderLaps = sorted.firstOrNull { !it.retired }?.lapsCompleted ?: 0
        val leaderSec = sorted.firstOrNull { !it.retired }?.totalSeconds ?: 0.0
        val trainByDriver = mutableMapOf<String, String?>()
        val partnerByDriver = mutableMapOf<String, String?>()

        val groups = mutableListOf<MutableList<StockCarEntryStatus>>()
        sorted.filter { !it.retired && it.lapsCompleted >= leaderLaps - 1 }.forEach { car ->
            val currentGroup = groups.lastOrNull()
            val gapToPrev = if (currentGroup != null) max(0.0, car.totalSeconds - currentGroup.last().totalSeconds) else 0.0
            if (currentGroup != null && currentGroup.size < 6 && gapToPrev < 2.2) {
                currentGroup.add(car)
            } else {
                groups.add(mutableListOf(car))
            }
        }
        var trainIdx = 0
        groups.forEach { grp ->
            if (grp.size >= 2 && trainIdx < trainCodes.size) {
                val code = trainCodes[trainIdx++]
                grp.forEachIndexed { idx, car ->
                    trainByDriver[car.driverId] = code
                    partnerByDriver[car.driverId] = grp.getOrNull(if (idx == 0) 1 else idx - 1)?.driverId
                }
            } else {
                grp.forEach { car ->
                    trainByDriver[car.driverId] = if ((car.totalSeconds - leaderSec) < 0.8 && grp.size == 1) null else null
                    partnerByDriver[car.driverId] = null
                }
            }
        }
        return entries.map { e ->
            if (e.retired) e.copy(draftTrainId = null, pushPartnerId = null)
            else e.copy(draftTrainId = trainByDriver[e.driverId], pushPartnerId = partnerByDriver[e.driverId])
        }
    }

    private fun assignChooseConeLanes(
        entries: List<StockCarEntryStatus>,
        drivers: Map<String, Driver>,
        leaderLaps: Int,
        rng: Random,
    ): List<StockCarEntryStatus> {
        var insideCount = 0
        var outsideCount = 0
        val sorted = entries.sortedWith(compareByDescending<StockCarEntryStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds })
        val laneMap = mutableMapOf<String, StockCarRestartLane>()
        sorted.forEach { e ->
            if (e.retired || e.lapsCompleted < leaderLaps) {
                laneMap[e.driverId] = if (insideCount <= outsideCount) { insideCount++; StockCarRestartLane.INSIDE } else { outsideCount++; StockCarRestartLane.OUTSIDE }
            } else {
                val d = drivers[e.driverId]
                val agg = d?.aggression ?: 75
                val wantInside = when {
                    insideCount == outsideCount -> (d?.pace ?: 80) >= 82 || rng.nextDouble() < 0.55
                    insideCount < outsideCount -> true
                    agg >= 84 && (outsideCount - insideCount) <= 1 -> false // gamble shorter/preferred high line
                    else -> true
                }
                if (wantInside) { insideCount++; laneMap[e.driverId] = StockCarRestartLane.INSIDE }
                else { outsideCount++; laneMap[e.driverId] = StockCarRestartLane.OUTSIDE }
            }
        }
        return entries.map { it.copy(restartLane = laneMap[it.driverId] ?: it.restartLane) }
    }

    private fun markLuckyDog(entries: List<StockCarEntryStatus>, leaderLaps: Int): Pair<List<StockCarEntryStatus>, String?> {
        val candidate = entries
            .filter { !it.retired && it.lapsCompleted == leaderLaps - 1 }
            .minByOrNull { it.totalSeconds }
        val updated = entries.map { it.copy(luckyDogEligible = it.driverId == candidate?.driverId) }
        return updated to candidate?.driverCode
    }

    private fun runPitStopWithSpeedCheck(
        entry: StockCarEntryStatus,
        limitMph: Double,
        isLateStage: Boolean,
        underCaution: Boolean,
        lap: Int,
        events: MutableList<RaceLogEntry>,
        rng: Random,
    ): StockCarEntryStatus {
        val rushDelta = if (isLateStage) rng.nextDouble(-2.5, 4.6) else rng.nextDouble(-3.5, 2.8)
        val measured = String.format(Locale.US, "%.1f", (limitMph - 0.6 + rushDelta).coerceAtLeast(35.0)).toDouble()
        val speeding = measured > limitMph
        var penCount = entry.pitSpeedingCount
        var penTail = entry.penaltyTailLine
        var addSec = if (underCaution) 12.0 else 15.8
        if (speeding) {
            penCount += 1
            if (underCaution) {
                penTail = true
                events.add(RaceLogEntry("stk_spd_${entry.driverId}_$lap", lap, TrackFlag.YELLOW, "Pit Speeding: ${entry.driverCode}", "$measured mph in ${limitMph.toInt()} mph zone — tail end of longest line.", "WARN"))
            } else {
                addSec += 16.5
                events.add(RaceLogEntry("stk_spd_${entry.driverId}_$lap", lap, TrackFlag.YELLOW, "Green Pass-Through: ${entry.driverCode}", "$measured mph pit speeding penalty (+16.5s).", "WARN"))
            }
        }
        return entry.copy(
            pits = entry.pits + 1,
            tireLifePct = 100,
            pitRoadSpeedMph = measured,
            pitSpeedingCount = penCount,
            penaltyTailLine = penTail,
            totalSeconds = entry.totalSeconds + addSec,
            engineTempC = (entry.engineTempC - 6).coerceAtLeast(94),
        )
    }

    fun executeChooseConeRestart(
        weekend: StockCarWeekendState,
        drivers: List<Driver>,
        seed: Long = System.currentTimeMillis() + weekend.currentLap * 19L,
    ): StockCarWeekendState {
        val rng = Random(seed)
        val dMap = drivers.associateBy { it.id }
        val events = mutableListOf<RaceLogEntry>()
        val leaderLaps = weekend.entries.filter { !it.retired }.maxOfOrNull { it.lapsCompleted } ?: 0
        val leaderSec = weekend.entries.filter { !it.retired && it.lapsCompleted == leaderLaps }.minOfOrNull { it.totalSeconds } ?: 0.0
        var freePassCode: String? = null
        val bunched = weekend.entries.sortedWith(
            compareByDescending<StockCarEntryStatus> { !it.retired }
                .thenBy { it.penaltyTailLine }
                .thenByDescending { it.lapsCompleted }
                .thenBy { it.totalSeconds },
        )
        val restarted = bunched.mapIndexed { idx, e ->
            if (e.retired) return@mapIndexed e
            val getsFreePass = e.luckyDogEligible
            if (getsFreePass) {
                freePassCode = e.driverCode
                events.add(RaceLogEntry("stk_fp_${e.driverId}_${weekend.currentLap}", weekend.currentLap, TrackFlag.GREEN, "Free Pass Awarded: ${e.driverCode}", "Lucky Dog gets its lap back before the Choose-Cone restart.", "CYAN"))
            }
            val laneJump = if (!e.penaltyTailLine && e.restartLane == StockCarRestartLane.INSIDE) -0.25 else 0.15
            e.copy(
                lapsCompleted = if (getsFreePass) leaderLaps else e.lapsCompleted,
                luckyDogEligible = false,
                penaltyTailLine = false,
                totalSeconds = leaderSec + (idx * 0.18) + (if (rng.nextDouble() < 0.4) laneJump else 0.0),
                overtimeAttemptsUsed = weekend.overtimeAttemptsUsed,
            )
        }
        val withLanes = assignChooseConeLanes(restarted, dMap, leaderLaps, rng)
        events.add(RaceLogEntry("stk_rst_${weekend.currentLap}", weekend.currentLap, TrackFlag.GREEN, "Green Flag Restart — Lap ${weekend.currentLap}", "Choose-Cone lanes locked. Double-file restart underway!", "GREEN"))
        return weekend.copy(
            activeFlag = TrackFlag.GREEN,
            cautionPendingChooseCone = false,
            lastFreePassDriverCode = freePassCode ?: weekend.lastFreePassDriverCode,
            entries = if (weekend.isSuperspeedway) assignDraftTrains(withLanes) else withLanes,
            lastEvents = (events + weekend.lastEvents).take(14),
        )
    }

    fun waveStageCautionAndFreePassCheck(weekend: StockCarWeekendState, drivers: List<Driver>): StockCarWeekendState {
        val leaderLaps = weekend.entries.filter { !it.retired }.maxOfOrNull { it.lapsCompleted } ?: 0
        val (marked, fpCode) = markLuckyDog(weekend.entries, leaderLaps)
        val dMap = drivers.associateBy { it.id }
        val withLanes = assignChooseConeLanes(marked, dMap, leaderLaps, Random(weekend.currentLap * 37L))
        val msg = if (fpCode != null) "Free Pass candidate: $fpCode (1 lap down). Choose Cone open." else "No eligible Free Pass car 1 lap down. Choose Cone open."
        val log = RaceLogEntry("stk_chk_${weekend.currentLap}", weekend.currentLap, TrackFlag.SC, "Stage Caution / Free Pass Check", msg, "WARN")
        return weekend.copy(
            activeFlag = TrackFlag.SC,
            cautionPendingChooseCone = true,
            lastFreePassDriverCode = fpCode,
            entries = withLanes,
            lastEvents = (listOf(log) + weekend.lastEvents).take(14),
        )
    }

    fun deployControlFlag(weekend: StockCarWeekendState, flag: TrackFlag, drivers: List<Driver>): StockCarWeekendState {
        if (flag == TrackFlag.GREEN && weekend.cautionPendingChooseCone) {
            return executeChooseConeRestart(weekend, drivers)
        }
        val isCaution = flag == TrackFlag.SC || flag == TrackFlag.YELLOW || flag == TrackFlag.RED
        return if (isCaution) {
            val checked = waveStageCautionAndFreePassCheck(weekend, drivers)
            checked.copy(activeFlag = flag)
        } else {
            weekend.copy(
                activeFlag = flag,
                cautionPendingChooseCone = false,
                lastEvents = (listOf(RaceLogEntry("stk_flg_${weekend.currentLap}_${flag.name}", weekend.currentLap, flag, "Race Control: ${flag.label}", "Track flag updated on Lap ${weekend.currentLap}.", "CYAN")) + weekend.lastEvents).take(14),
            )
        }
    }

    fun advanceLaps(
        weekend: StockCarWeekendState,
        track: Track,
        league: LeagueState,
        stepLaps: Int = 5,
        seed: Long = System.currentTimeMillis() + weekend.currentLap * 29L,
    ): StockCarWeekendState {
        if (weekend.isComplete) return weekend
        var wk = weekend
        val rng = Random(seed)
        val dMap = league.drivers.associateBy { it.id }
        val tMap = league.teams.associateBy { it.id }

        repeat(stepLaps) {
            if (wk.isComplete || wk.cautionPendingChooseCone) return wk
            val nextLap = wk.currentLap + 1
            val events = mutableListOf<RaceLogEntry>()
            val baseLap = track.baseLapSeconds.coerceIn(16.0, 95.0)
            var cautionTriggered = false
            var stageEndedNow = false
            val isLateStage = (wk.stageConfig.currentStage == 1 && wk.stageConfig.stage1EndLap - nextLap <= 3) ||
                (wk.stageConfig.currentStage == 2 && wk.stageConfig.stage2EndLap - nextLap <= 3) ||
                (wk.stageConfig.totalLaps - nextLap <= 4)

            val updatedEntries = wk.entries.map { entry ->
                if (entry.retired) return@map entry
                val d = dMap[entry.driverId]
                val t = tMap[entry.teamId]
                val pace = ((d?.pace ?: 80) * 0.55 + (t?.powerUnit ?: 80) * 0.25 + (t?.chassis ?: 80) * 0.20)
                val inTrain = wk.isSuperspeedway && entry.draftTrainId != null
                val draftGain = if (inTrain) -0.82 else 0.0
                val tireLoss = (100 - entry.tireLifePct) * 0.015
                var lapSec = baseLap + (90.0 - pace) * 0.045 + draftGain + tireLoss + rng.nextDouble(-0.22, 0.28)
                if (wk.activeFlag == TrackFlag.VSC) lapSec *= 1.25
                val newTemp = (entry.engineTempC + if (inTrain && (d?.aggression ?: 75) >= 78) rng.nextInt(1, 3) else rng.nextInt(-1, 2)).coerceIn(94, 128)
                val tireWear = (if (wk.isSuperspeedway) 1.4 else 2.2) * track.tireWearFactor
                val newTire = (entry.tireLifePct - tireWear.toInt()).coerceAtLeast(10)
                var worked = entry.copy(
                    lapsCompleted = nextLap,
                    totalSeconds = entry.totalSeconds + lapSec,
                    tireLifePct = newTire,
                    engineTempC = newTemp,
                    recentLaps = (entry.recentLaps + LapTelemetryPoint(nextLap, newTire, lapSec)).takeLast(10),
                )
                if (newTire <= 24 && wk.activeFlag == TrackFlag.GREEN) {
                    worked = runPitStopWithSpeedCheck(worked, wk.pitSpeedLimitMph, isLateStage, false, nextLap, events, rng)
                }
                if (wk.isSuperspeedway && inTrain && (d?.aggression ?: 75) >= 82 && newTemp >= 118 && rng.nextDouble() < 0.018) {
                    cautionTriggered = true
                    events.add(RaceLogEntry("stk_bigone_$nextLap", nextLap, TrackFlag.SC, "THE BIG ONE! Multi-Car Pack Wreck", "${entry.driverCode} triggered a drafting-train crash in ${entry.draftTrainId}.", "DANGER"))
                    worked = worked.copy(retired = true, dnfReason = "Drafting Wreck")
                }
                worked
            }

            val linked = if (wk.isSuperspeedway) assignDraftTrains(updatedEntries) else updatedEntries
            var cfg = wk.stageConfig
            var nextEntries = linked
            var nextFlag = wk.activeFlag
            var pendingCone = false
            var lastFp = wk.lastFreePassDriverCode
            var otUsed = wk.overtimeAttemptsUsed

            val hittingStage1 = cfg.currentStage == 1 && nextLap == cfg.stage1EndLap
            val hittingStage2 = cfg.currentStage == 2 && nextLap == cfg.stage2EndLap
            if (hittingStage1 || hittingStage2) {
                val finishedStage = if (hittingStage1) 1 else 2
                stageEndedNow = true
                val top10 = nextEntries.sortedWith(compareByDescending<StockCarEntryStatus> { !it.retired }.thenBy { it.totalSeconds }).take(10)
                val ptsMap = top10.mapIndexed { idx, e -> e.driverId to cfg.stagePointsAwarded.getOrElse(idx) { 0 } }.toMap()
                val winner = top10.firstOrNull()
                if (winner != null) {
                    cfg = cfg.copy(
                        currentStage = finishedStage + 1,
                        completedStageWinners = cfg.completedStageWinners + StockCarStageWinner(finishedStage, winner.driverId, winner.driverCode),
                    )
                    events.add(RaceLogEntry("stk_stg_${finishedStage}_$nextLap", nextLap, TrackFlag.SC, "Stage $finishedStage Winner: ${winner.driverCode}", "Top 10 awarded [10..1] stage bonus points! Pit road open.", "PURPLE"))
                }
                nextEntries = nextEntries.map { e ->
                    val withPts = e.copy(stagePointsEarned = e.stagePointsEarned + (ptsMap[e.driverId] ?: 0))
                    if (!withPts.retired) runPitStopWithSpeedCheck(withPts, wk.pitSpeedLimitMph, true, true, nextLap, events, rng) else withPts
                }
                val (marked, fpCode) = markLuckyDog(nextEntries, nextLap)
                lastFp = fpCode
                nextEntries = assignChooseConeLanes(marked, dMap, nextLap, rng)
                nextFlag = TrackFlag.SC
                pendingCone = true
            } else if (cautionTriggered) {
                if (nextLap >= cfg.totalLaps - 1 && league.settings.greenWhiteChecker && otUsed < 3) {
                    otUsed += 1
                    cfg = cfg.copy(totalLaps = nextLap + 2)
                    events.add(RaceLogEntry("stk_ot_$otUsed", nextLap, TrackFlag.SC, "OVERTIME ATTEMPT #$otUsed", "Green-White-Checker extends race to Lap ${cfg.totalLaps}!", "WARN"))
                }
                val (marked, fpCode) = markLuckyDog(nextEntries, nextLap)
                lastFp = fpCode
                nextEntries = assignChooseConeLanes(marked, dMap, nextLap, rng)
                nextFlag = TrackFlag.SC
                pendingCone = true
            }

            val done = !stageEndedNow && !pendingCone && nextLap >= cfg.totalLaps
            wk = wk.copy(
                currentLap = nextLap,
                activeFlag = nextFlag,
                stageConfig = cfg,
                entries = nextEntries,
                overtimeAttemptsUsed = otUsed,
                lastFreePassDriverCode = lastFp,
                cautionPendingChooseCone = pendingCone,
                isComplete = done,
                lastEvents = (events + wk.lastEvents).take(14),
            )
        }
        return wk
    }

    fun simulateInstantStockCar(league: LeagueState, track: Track, roundNumber: Int, qualifying: List<QualifyingEntry>): StockCarWeekendState {
        var wk = createWeekend(league, track, roundNumber, qualifying)
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = if (wk.cautionPendingChooseCone) executeChooseConeRestart(wk, league.drivers, seed = roundNumber * 53L + guard * 7L)
            else advanceLaps(wk, track, league, stepLaps = 15, seed = roundNumber * 71L + guard * 11L)
        }
        return wk
    }

    fun buildFinalOutput(
        weekend: StockCarWeekendState,
        season: Int,
        roundNumber: Int,
        track: Track,
        qualifying: List<QualifyingEntry>,
        settings: LeagueSettings,
        isFinale: Boolean,
    ): FullRaceSimulationOutput {
        val sorted = weekend.entries.sortedWith(compareByDescending<StockCarEntryStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds })
        val ptsTable = settings.pointsPreset.distribution
        val mult = if (isFinale && settings.doublePointsFinale) 2 else 1
        val results = sorted.mapIndexed { idx, e ->
            val basePts = if (!e.retired) ptsTable.getOrElse(idx) { 0 } else 0
            DriverRaceResult(
                driverId = e.driverId, teamId = e.teamId,
                startPosition = idx + 1, finishPosition = idx + 1,
                rawTotalSeconds = e.totalSeconds, penaltySeconds = 0.0,
                finalPosition = idx + 1, lapsCompleted = e.lapsCompleted,
                pits = e.pits, bestLapSeconds = e.recentLaps.minOfOrNull { it.lapTimeSeconds } ?: 0.0,
                pointsAwarded = basePts * mult + e.stagePointsEarned,
                fastestLap = idx == 0,
                status = if (e.retired) "DNF" else "FIN",
                dnfReason = e.dnfReason, positionsGained = 0, finalCompound = TireCompound.MEDIUM,
            )
        }
        val raceResult = RaceResult(
            roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
            weather = track.primaryWeather, safetyCarCount = weekend.lastEvents.count { it.flag == TrackFlag.SC },
            redFlagCount = weekend.lastEvents.count { it.flag == TrackFlag.RED },
            poleDriverId = results.firstOrNull()?.driverId ?: "", fastestLapDriverId = results.firstOrNull()?.driverId ?: "",
            qualifying = qualifying, results = results, events = weekend.lastEvents,
            isDoublePoints = isFinale && settings.doublePointsFinale,
        )
        return FullRaceSimulationOutput(snapshots = emptyList(), result = raceResult, generatedIncidents = emptyList())
    }
}
