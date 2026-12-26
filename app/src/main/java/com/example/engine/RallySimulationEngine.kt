package com.example.engine

import com.example.model.*
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

/**
 * Authentic point-to-point timed special-stage Rally simulator.
 * Replaces slipstream drafting, pack bunching, collisions, and pit undercuts
 * with road-sweeping gravel penalties, component attrition, punctures,
 * Super Rally overnight restarts, timed 30-min service parks, and Power Stage bonus points.
 */
object RallySimulationEngine {

    private val stageNamesPool = listOf(
        "Ouninpohja", "Col de Turini", "Fafe", "El Condor", "Sisteron",
        "Myhinpaa", "Harju", "Panzani", "Sweet Lamb", "Vargåsen",
        "Sainte-Baume", "Kakaristo", "Mina Clavero", "Amarante", "Lousada",
    )

    private val powerStagePoints = listOf(5, 4, 3, 2, 1)

    fun formatTime(seconds: Double): String {
        val safe = max(0.0, seconds)
        val hrs = (safe / 3600).toInt()
        val mins = ((safe % 3600) / 60).toInt()
        val secs = safe % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%04.1f", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%04.1f", mins, secs)
        }
    }

    fun formatGap(gapSeconds: Double): String =
        if (gapSeconds <= 0.05) "LEAD" else "+${formatTime(gapSeconds)}"

    fun generateStages(track: Track): List<RallyStage> {
        val count = track.laps.coerceIn(6, 15)
        val leg1End = (count * 0.36).toInt().coerceAtLeast(2)
        val leg2End = (count * 0.72).toInt().coerceAtLeast(leg1End + 2).coerceAtMost(count - 1)
        val isSnowTrack = track.name.contains("Monte", true) || track.name.contains("Swed", true) || track.name.contains("Snow", true)
        val isTarmacTrack = track.layoutType == TrackLayoutType.PERMANENT_ROAD || track.layoutType == TrackLayoutType.STREET || track.name.contains("Tarmac", true)
        val midLeg1 = (leg1End / 2).coerceAtLeast(1)
        val midLeg2 = leg1End + ((leg2End - leg1End) / 2).coerceAtLeast(1)

        return (1..count).map { num ->
            val leg = when {
                num <= leg1End -> 1
                num <= leg2End -> 2
                else -> 3
            }
            val isPower = num == count
            val baseName = stageNamesPool[(num + track.name.hashCode().let { if (it < 0) -it else it }) % stageNamesPool.size]
            val passSuffix = if (num > leg1End && num % 2 == 0) " II" else " I"
            val surface = when {
                isSnowTrack && num % 3 != 0 -> RallySurface.SNOW_ICE
                isSnowTrack -> RallySurface.MIXED
                isTarmacTrack && num % 4 == 0 -> RallySurface.MIXED
                isTarmacTrack -> RallySurface.TARMAC
                num % 5 == 0 -> RallySurface.MIXED
                else -> RallySurface.GRAVEL
            }
            val distKm = when {
                isPower -> 14.2
                num == 1 -> 9.8
                else -> (11.5 + ((num * 7) % 21) + (track.lengthKm * 0.25)).coerceIn(8.0, 34.0)
            }
            val hasService = !isPower && (num == midLeg1 || num == leg1End || num == midLeg2 || num == leg2End)
            RallyStage(
                stageNumber = num,
                name = if (isPower) "SS$num $baseName (Power Stage)" else "SS$num $baseName$passSuffix",
                distanceKm = String.format(Locale.US, "%.1f", distKm).toDouble(),
                surface = surface,
                leg = leg,
                isPowerStage = isPower,
                hasServiceParkAfter = hasService,
            )
        }
    }

    fun createWeekend(
        track: Track,
        roundNumber: Int,
        teams: List<Team>,
        drivers: List<Driver>,
        weather: WeatherCondition = track.primaryWeather,
    ): RallyWeekendState {
        val teamMap = teams.associateBy { it.id }
        val activeDrivers = drivers.filter { it.teamId != null && teamMap.containsKey(it.teamId) }
            .sortedByDescending { it.seasonPoints }
        val crews = activeDrivers.mapIndexed { idx, d ->
            RallyCrewStatus(
                driverId = d.id,
                teamId = d.teamId!!,
                driverCode = d.code,
                driverName = d.fullName,
                teamColorHex = teamMap[d.teamId]?.primaryColorHex ?: "#00E5FF",
                roadOrderPosition = idx + 1,
                spareTiresRemaining = 2,
            )
        }
        return RallyWeekendState(
            roundNumber = roundNumber,
            trackId = track.id,
            trackName = track.name,
            weather = weather,
            stages = generateStages(track),
            currentStageIndex = 0,
            crews = crews,
            lastEvents = listOf(
                RaceLogEntry(
                    id = "ral_start_$roundNumber",
                    lap = 1,
                    flag = TrackFlag.GREEN,
                    headline = "Leg 1 Road Order Locked",
                    detail = "Championship leader ${crews.firstOrNull()?.driverCode ?: "P1"} opens loose gravel first across ${track.name}.",
                    accentType = "CYAN",
                ),
            ),
        )
    }

    fun repairMinutesRequired(crew: RallyCrewStatus, repairSusp: Boolean, repairTrans: Boolean): Int {
        val suspMin = if (repairSusp) ceil((100 - crew.componentHealth.suspension) * 0.35).toInt().coerceAtLeast(0) else 0
        val transMin = if (repairTrans) ceil((100 - crew.componentHealth.transmission) * 0.42).toInt().coerceAtLeast(0) else 0
        return suspMin + transMin
    }

    fun applyServicePark(
        weekend: RallyWeekendState,
        plans: Map<String, RallyServiceRepairPlan>,
    ): RallyWeekendState {
        val events = mutableListOf<RaceLogEntry>()
        var maxUsed = 0
        val updatedCrews = weekend.crews.map { crew ->
            if (crew.retiredPermanently) return@map crew
            val plan = plans[crew.driverId] ?: RallyServiceRepairPlan(crew.driverId)
            val mins = repairMinutesRequired(crew, plan.repairSuspension, plan.repairTransmission)
            if (mins > maxUsed) maxUsed = mins
            val lateMins = (mins - 30).coerceAtLeast(0)
            val latePenalty = lateMins * 10.0
            val newSusp = if (plan.repairSuspension) 100 else crew.componentHealth.suspension
            val newTrans = if (plan.repairTransmission) 100 else crew.componentHealth.transmission
            if (latePenalty > 0) {
                events.add(RaceLogEntry("ral_late_${crew.driverId}_${weekend.currentStageIndex}", weekend.currentStageIndex + 1, TrackFlag.YELLOW, "Service Park Overrun: ${crew.driverCode}", "Left service $lateMins min late (+${latePenalty.toInt()}s penalty).", "WARN"))
            }
            crew.copy(
                cumulativeSeconds = crew.cumulativeSeconds + latePenalty,
                componentHealth = RallyComponentHealth(newSusp, newTrans, 100),
                spareTiresRemaining = plan.spareTiresNextLoop.coerceIn(1, 2),
                stageNote = if (lateMins > 0) "Late +${latePenalty.toInt()}s" else "Serviced OK",
            )
        }
        val nextIdx = (weekend.currentStageIndex + 1).coerceAtMost(weekend.stages.lastIndex)
        val prevLeg = weekend.activeStage?.leg ?: 1
        val nextLeg = weekend.stages.getOrNull(nextIdx)?.leg ?: prevLeg
        val legTransitioned = nextLeg > prevLeg
        val finalCrews = if (legTransitioned) applyOvernightLegReset(updatedCrews, nextLeg, events, nextIdx + 1) else updatedCrews
        events.add(RaceLogEntry("ral_sp_exit_${weekend.currentStageIndex}", nextIdx + 1, TrackFlag.GREEN, if (legTransitioned) "Leg $nextLeg Restart Ready" else "Service Park Closed", "Crews cleared for next loop with refreshed tires & spares.", "GREEN"))
        return weekend.copy(
            crews = finalCrews,
            currentStageIndex = nextIdx,
            serviceParkOpen = false,
            activeSlowZone = false,
            serviceParkMinutesUsedLast = maxUsed,
            lastEvents = (events + weekend.lastEvents).take(14),
        )
    }

    private fun applyOvernightLegReset(crews: List<RallyCrewStatus>, nextLeg: Int, events: MutableList<RaceLogEntry>, stageNum: Int): List<RallyCrewStatus> {
        val sortedOverall = crews.sortedWith(compareBy<RallyCrewStatus> { it.retiredPermanently }.thenBy { it.cumulativeSeconds })
        val top10Reversed = sortedOverall.filter { !it.retiredPermanently && !it.retiredForLeg }.take(10).reversed()
        val remainder = sortedOverall.filterNot { it in top10Reversed }
        val orderIds = (top10Reversed + remainder).mapIndexed { idx, c -> c.driverId to (idx + 1) }.toMap()
        events.add(RaceLogEntry("ral_order_l$nextLeg", stageNum, TrackFlag.GREEN, "Leg $nextLeg Reversed Top-10 Order", "Leading crews inverted for fairer gravel road sweeping.", "CYAN"))
        return crews.map { crew ->
            val restarts = crew.retiredForLeg && !crew.retiredPermanently
            if (restarts) {
                events.add(RaceLogEntry("ral_sr_${crew.driverId}_$nextLeg", stageNum, TrackFlag.YELLOW, "Super Rally Restart: ${crew.driverCode}", "Rejoined Leg $nextLeg (+10:00 per missed stage applied).", "WARN"))
            }
            crew.copy(
                roadOrderPosition = orderIds[crew.driverId] ?: crew.roadOrderPosition,
                retiredForLeg = false,
                componentHealth = if (restarts) crew.componentHealth.copy(suspension = crew.componentHealth.suspension.coerceAtLeast(65), transmission = crew.componentHealth.transmission.coerceAtLeast(65), tires = 100) else crew.componentHealth,
                stageNote = if (restarts) "Super Rally Restart" else crew.stageNote,
            )
        }
    }

    fun simulateNextStage(
        weekend: RallyWeekendState,
        track: Track,
        teams: List<Team>,
        drivers: List<Driver>,
        settings: LeagueSettings,
        controlAction: RallyControlAction? = null,
        seed: Long = System.currentTimeMillis() + weekend.currentStageIndex * 41L,
    ): RallyWeekendState {
        val stage = weekend.activeStage ?: return weekend.copy(isComplete = true)
        val rng = Random(seed)
        val teamMap = teams.associateBy { it.id }
        val driverMap = drivers.associateBy { it.id }
        val events = mutableListOf<RaceLogEntry>()
        val isWet = weekend.weather == WeatherCondition.RAIN || weekend.weather == WeatherCondition.STORM || weekend.weather == WeatherCondition.DAMP
        val slowZoneActive = controlAction == RallyControlAction.VIRTUAL_SLOW_ZONE || weekend.activeSlowZone

        val updatedStages = weekend.stages.mapIndexed { idx, s ->
            if (idx == weekend.currentStageIndex) {
                s.copy(status = if (controlAction == RallyControlAction.CANCEL_STAGE) RallyStageStatus.CANCELLED else RallyStageStatus.COMPLETED)
            } else s
        }

        if (controlAction == RallyControlAction.CANCEL_STAGE) {
            events.add(RaceLogEntry("ral_cancel_${stage.stageNumber}", stage.stageNumber, TrackFlag.RED, "Stage Cancelled: ${stage.name}", "Safety/weather stoppage — nominal equal times awarded.", "DANGER"))
            val nominalSec = stage.distanceKm * 37.5
            val updatedCrews = weekend.crews.map { c ->
                if (c.retiredPermanently || c.retiredForLeg) c else c.copy(cumulativeSeconds = c.cumulativeSeconds + nominalSec, lastStageSeconds = nominalSec, stageNote = "NOMINAL (CANCEL)")
            }
            return finalizeStageStep(weekend, updatedStages, updatedCrews, events, slowZone = false, powerPts = emptyMap())
        }

        val stageTimes = mutableListOf<Pair<String, Double>>()
        val updatedCrews = weekend.crews.map { crew ->
            if (crew.retiredPermanently) return@map crew.copy(lastStageSeconds = 0.0)
            if (crew.retiredForLeg) {
                return@map crew.copy(cumulativeSeconds = crew.cumulativeSeconds + 600.0, lastStageSeconds = 600.0, superRallyPenaltySeconds = crew.superRallyPenaltySeconds + 600.0, stageNote = "MISSED +10m")
            }
            val drv = driverMap[crew.driverId]
            val tm = teamMap[crew.teamId]
            val paceRating = drv?.pace ?: 80
            val consist = drv?.consistency ?: 80
            val wetSkill = drv?.wetSkill ?: 80
            val carRating = ((tm?.powerUnit ?: 80) * 0.45 + (tm?.chassis ?: 80) * 0.55)
            val baseSecPerKm = 36.2 + (95.0 - paceRating) * 0.08 + (95.0 - carRating) * 0.06
            val surfaceMod = when (stage.surface) {
                RallySurface.SNOW_ICE -> 3.8 - ((wetSkill - 75) * 0.09)
                RallySurface.TARMAC -> -2.6 + (if (isWet) 2.2 - (wetSkill - 75) * 0.06 else 0.0)
                RallySurface.MIXED -> 1.6 + (if (isWet) 1.4 else 0.0)
                RallySurface.GRAVEL -> if (isWet) 0.8 else 0.0
            }
            val roadSweepPenaltyPerKm = if (stage.surface == RallySurface.GRAVEL && !isWet) {
                (11 - crew.roadOrderPosition).coerceAtLeast(0) * 0.14
            } else 0.0
            val weightPenaltyPerKm = if (crew.spareTiresRemaining >= 2) 0.08 else 0.0
            val healthLossPerKm = ((100 - crew.componentHealth.suspension) + (100 - crew.componentHealth.transmission) + (100 - crew.componentHealth.tires)) * 0.015
            val variance = rng.nextDouble(-0.55, 0.72) * (1.25 - consist / 150.0)
            var stageSec = stage.distanceKm * (baseSecPerKm + surfaceMod + roadSweepPenaltyPerKm + weightPenaltyPerKm + healthLossPerKm + variance)
            if (controlAction == RallyControlAction.NOMINAL_STAGE_TIME) stageSec = stage.distanceKm * 36.8
            if (slowZoneActive) stageSec += stage.distanceKm * 1.15

            val relFactor = (1.35 - (tm?.reliability ?: 82) / 115.0).coerceIn(0.45, 1.35) * settings.mechanicalFailureRate
            val wearScale = if (stage.surface == RallySurface.GRAVEL) 1.25 else 0.9
            val suspWear = (rng.nextInt(3, 12) * wearScale * relFactor).toInt()
            val transWear = (rng.nextInt(2, 10) * wearScale * relFactor).toInt()
            val tireWear = (rng.nextInt(6, 15) * track.tireWearFactor * (if (slowZoneActive) 0.65 else 1.0)).toInt()
            var spares = crew.spareTiresRemaining
            var legRet = false
            var permRet = false
            var note: String? = if (controlAction == RallyControlAction.NOMINAL_STAGE_TIME) "NOMINAL" else null

            val punctureChance = (if (stage.surface == RallySurface.GRAVEL) 0.085 else 0.045) * (if (slowZoneActive) 0.45 else 1.0)
            if (controlAction != RallyControlAction.NOMINAL_STAGE_TIME && rng.nextDouble() < punctureChance) {
                if (spares > 0) {
                    spares -= 1
                    val stopLoss = rng.nextDouble(90.0, 140.0)
                    stageSec += stopLoss
                    note = "PUNCTURE (+${stopLoss.toInt()}s)"
                    events.add(RaceLogEntry("ral_punc_${stage.stageNumber}_${crew.driverId}", stage.stageNumber, TrackFlag.YELLOW, "Puncture: ${crew.driverCode}", "Stopped on stage to fit spare tire (+${stopLoss.toInt()}s, $spares left).", "WARN"))
                } else {
                    legRet = true
                    note = "NO SPARE — LEG RET"
                    events.add(RaceLogEntry("ral_ret_${stage.stageNumber}_${crew.driverId}", stage.stageNumber, TrackFlag.RED, "Leg Retirement: ${crew.driverCode}", "Puncture with zero spare tires remaining.", "DANGER"))
                }
            }
            val newSusp = (crew.componentHealth.suspension - suspWear).coerceAtLeast(0)
            val newTrans = (crew.componentHealth.transmission - transWear).coerceAtLeast(0)
            val newTire = (crew.componentHealth.tires - tireWear).coerceAtLeast(5)
            if (newSusp == 0 || newTrans == 0) {
                permRet = true
                note = if (newSusp == 0) "SUSPENSION DNF" else "TRANSMISSION DNF"
                events.add(RaceLogEntry("ral_dnf_${stage.stageNumber}_${crew.driverId}", stage.stageNumber, TrackFlag.RED, "Terminal DNF: ${crew.driverCode}", note, "DANGER"))
            }
            if (!legRet && !permRet) stageTimes.add(crew.driverId to stageSec)
            val stageAddSec = when {
                permRet -> 0.0
                legRet -> 600.0
                else -> stageSec
            }
            crew.copy(
                cumulativeSeconds = crew.cumulativeSeconds + stageAddSec,
                lastStageSeconds = if (permRet) 0.0 else stageAddSec,
                superRallyPenaltySeconds = crew.superRallyPenaltySeconds + (if (legRet) 600.0 else 0.0),
                componentHealth = RallyComponentHealth(newSusp, newTrans, newTire),
                spareTiresRemaining = spares,
                retiredForLeg = legRet,
                retiredPermanently = permRet,
                stageNote = note,
            )
        }

        val psMap = if (stage.isPowerStage) {
            val ranked = stageTimes.sortedBy { it.second }.take(5)
            ranked.forEachIndexed { idx, (dId, _) ->
                val dCode = driverMap[dId]?.code ?: dId
                events.add(RaceLogEntry("ral_ps_$dId", stage.stageNumber, TrackFlag.GREEN, "Power Stage P${idx + 1}: $dCode", "+${powerStagePoints[idx]} bonus championship pts!", "PURPLE"))
            }
            ranked.mapIndexed { idx, (dId, _) -> dId to powerStagePoints[idx] }.toMap()
        } else emptyMap()

        val finalCrews = updatedCrews.map { c ->
            val bonus = psMap[c.driverId] ?: 0
            if (bonus > 0) c.copy(powerStageBonusPts = c.powerStageBonusPts + bonus) else c
        }
        val stageWinner = stageTimes.minByOrNull { it.second }
        if (stageWinner != null) {
            val code = driverMap[stageWinner.first]?.code ?: "CREW"
            events.add(0, RaceLogEntry("ral_win_${stage.stageNumber}", stage.stageNumber, TrackFlag.GREEN, "${stage.name} Fastest: $code", "${formatTime(stageWinner.second)} • ${stage.distanceKm} km (${stage.surface.label})", "CYAN"))
        }
        return finalizeStageStep(weekend, updatedStages, finalCrews, events, slowZone = slowZoneActive, powerPts = psMap)
    }

    private fun finalizeStageStep(
        weekend: RallyWeekendState,
        updatedStages: List<RallyStage>,
        updatedCrews: List<RallyCrewStatus>,
        events: List<RaceLogEntry>,
        slowZone: Boolean,
        powerPts: Map<String, Int>,
    ): RallyWeekendState {
        val current = weekend.activeStage
        val isLast = weekend.currentStageIndex >= updatedStages.lastIndex
        val openService = !isLast && (current?.hasServiceParkAfter == true)
        val nextIdx = if (openService || isLast) weekend.currentStageIndex else weekend.currentStageIndex + 1
        return weekend.copy(
            stages = updatedStages,
            crews = updatedCrews,
            currentStageIndex = nextIdx,
            serviceParkOpen = openService,
            activeSlowZone = if (openService) false else slowZone,
            powerStagePointsByDriver = if (powerPts.isNotEmpty()) powerPts else weekend.powerStagePointsByDriver,
            isComplete = isLast,
            lastEvents = (events + weekend.lastEvents).take(14),
        )
    }

    fun simulateInstantRally(
        track: Track,
        roundNumber: Int,
        teams: List<Team>,
        drivers: List<Driver>,
        settings: LeagueSettings,
        seed: Long = System.currentTimeMillis() + roundNumber * 61L,
    ): RallyWeekendState {
        var wk = createWeekend(track, roundNumber, teams, drivers)
        var guard = 0
        while (!wk.isComplete && guard < 40) {
            guard++
            wk = if (wk.serviceParkOpen) applyServicePark(wk, emptyMap())
            else simulateNextStage(wk, track, teams, drivers, settings, seed = seed + guard * 17L)
        }
        return wk
    }

    fun buildFinalOutput(
        weekend: RallyWeekendState,
        season: Int,
        roundNumber: Int,
        track: Track,
        qualifying: List<QualifyingEntry>,
        settings: LeagueSettings,
        isFinale: Boolean,
    ): FullRaceSimulationOutput {
        val sorted = weekend.crews.sortedWith(compareBy<RallyCrewStatus> { it.retiredPermanently }.thenBy { it.cumulativeSeconds })
        val pointsTable = settings.pointsPreset.distribution
        val mult = if (isFinale && settings.doublePointsFinale) 2 else 1
        val fastestId = sorted.minByOrNull { if (it.lastStageSeconds > 0) it.lastStageSeconds else Double.MAX_VALUE }?.driverId ?: sorted.firstOrNull()?.driverId ?: ""
        val results = sorted.mapIndexed { idx, c ->
            val basePts = if (!c.retiredPermanently) pointsTable.getOrElse(idx) { 0 } else 0
            val totalPts = basePts * mult + c.powerStageBonusPts
            DriverRaceResult(
                driverId = c.driverId, teamId = c.teamId,
                startPosition = c.roadOrderPosition, finishPosition = idx + 1,
                rawTotalSeconds = c.cumulativeSeconds, penaltySeconds = c.superRallyPenaltySeconds,
                finalPosition = idx + 1, lapsCompleted = weekend.completedStagesCount,
                pits = 0, bestLapSeconds = c.lastStageSeconds, pointsAwarded = totalPts,
                fastestLap = c.driverId == fastestId,
                status = if (c.retiredPermanently) "DNF" else "FIN",
                dnfReason = if (c.retiredPermanently) c.stageNote else null,
                positionsGained = c.roadOrderPosition - (idx + 1), finalCompound = TireCompound.MEDIUM,
            )
        }
        val raceResult = RaceResult(
            roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
            weather = weekend.weather, safetyCarCount = 0, redFlagCount = weekend.stages.count { it.status == RallyStageStatus.CANCELLED },
            poleDriverId = sorted.firstOrNull()?.driverId ?: "", fastestLapDriverId = fastestId,
            qualifying = qualifying, results = results, events = weekend.lastEvents,
            isDoublePoints = isFinale && settings.doublePointsFinale,
        )
        return FullRaceSimulationOutput(snapshots = emptyList(), result = raceResult, generatedIncidents = emptyList())
    }
}
