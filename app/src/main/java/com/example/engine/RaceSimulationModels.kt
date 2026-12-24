package com.example.engine

import com.example.model.Driver
import com.example.model.DriverRaceResult
import com.example.model.IncidentSeverity
import com.example.model.IncidentTicket
import com.example.model.LapTelemetryPoint
import com.example.model.LeagueSettings
import com.example.model.LiveCarTelemetry
import com.example.model.RaceLogEntry
import com.example.model.RaceSnapshot
import com.example.model.Team
import com.example.model.TireCompound
import com.example.model.Track
import com.example.model.TrackFlag
import com.example.model.WeatherCondition
import com.example.model.WeatherRadarState
import kotlin.math.max
import kotlin.random.Random

data class FullRaceSimulationOutput(
    val snapshots: List<RaceSnapshot>,
    val result: com.example.model.RaceResult,
    val generatedIncidents: List<IncidentTicket>,
    val injuredRiderRounds: Map<String, Int> = emptyMap(),
    val rivalryEvents: List<RivalryEscalationEvent> = emptyList(),
    val hadBoilingClash: Boolean = false,
    val rivalryFanBonusPct: Int = 0,
    val hadWeatherGambleUpset: Boolean = false,
    val teamOrderMoraleDeltas: Map<String, Int> = emptyMap(),
    val teamOrderControversy: com.example.model.TeamOrderControversy? = null,
    val teamOrderLogs: List<String> = emptyList(),
    val hadTeamOrderDefiance: Boolean = false,
)

internal data class SimCar(
    val driver: Driver,
    val team: Team,
    val startPos: Int,
    var totalSeconds: Double,
    var compound: TireCompound,
    var tireLife: Double,
    var lapsCompleted: Int = 0,
    var pits: Int = 0,
    var status: String = "RUN",
    var dnfReason: String? = null,
    var lastLap: Double = 0.0,
    var bestLap: Double = Double.MAX_VALUE,
    var penaltySeconds: Double = 0.0,
    var trackProgress: Float = 0f,
    var wasInPitThisLap: Boolean = false,
    var pitTargetStops: Int,
    var freshTireLapsLeft: Int = 0,
    val recentLaps: MutableList<LapTelemetryPoint> = mutableListOf(),
)

internal object RaceSimulationHelpers {

    val dnfReasons = listOf(
        "Power Unit Failure",
        "Hydraulic Leak",
        "Gearbox Sync Fault",
        "Barrier Contact",
        "ERS Overheating",
        "Suspension Damage",
        "Brake-by-Wire Loss",
    )

    val motoGpCrashReasons = listOf(
        "High-Side Crash",
        "Low-Side Tuck",
        "Front-End Washout",
        "Corner-Entry Crash",
        "Engine Blow-Up",
        "Wet Kerb High-Side",
    )

    val incidentTemplates = listOf(
        Triple("Unsafe Pit Release", "Released directly into path of oncoming rival inside the fast lane.", IncidentSeverity.MODERATE),
        Triple("Track Limits Abuse", "Exceeded white line limits at Turn 4 chicane on four separate laps.", IncidentSeverity.MINOR),
        Triple("Turn 1 Divebomb Contact", "Late braking lunge forced competitor over the exit kerb, damaging endplate.", IncidentSeverity.MAJOR),
        Triple("Impeding in Qualifying Sector", "Failed to yield on cooling lap while rival was on a purple flying attempt.", IncidentSeverity.MINOR),
        Triple("Delta Violation Under VSC", "Maintained positive pace delta across mini-sector 2 during neutralization.", IncidentSeverity.MODERATE),
        Triple("Weaving on Straight", "Made more than one defensive direction change entering the DRS braking zone.", IncidentSeverity.MODERATE),
        Triple("Flexi-Wing Parc Ferme Flag", "Post-race deflection test measured 1.8mm above Technical Directive tolerance.", IncidentSeverity.MAJOR),
    )

    fun chooseNextCompound(
        weather: WeatherCondition,
        lapsLeft: Int,
        current: TireCompound,
        rng: Random,
    ): TireCompound = when (weather) {
        WeatherCondition.STORM -> TireCompound.WET
        WeatherCondition.RAIN -> if (lapsLeft > 12) TireCompound.INTER else TireCompound.WET
        WeatherCondition.DAMP -> TireCompound.INTER
        WeatherCondition.CLEAR, WeatherCondition.CLOUDY -> when {
            lapsLeft <= 15 && current != TireCompound.SOFT -> TireCompound.SOFT
            current == TireCompound.SOFT -> if (lapsLeft > 24) TireCompound.HARD else TireCompound.MEDIUM
            current == TireCompound.MEDIUM -> if (rng.nextDouble() < 0.65) TireCompound.HARD else TireCompound.SOFT
            else -> if (lapsLeft <= 22) TireCompound.MEDIUM else TireCompound.SOFT
        }
    }

    fun buildSnapshot(
        lap: Int,
        totalLaps: Int,
        weather: WeatherCondition,
        trackFlag: TrackFlag,
        track: Track,
        sortedCars: List<SimCar>,
        bestLapOverall: SimCar?,
        events: List<RaceLogEntry>,
        pendingIncident: IncidentTicket? = null,
        radar: WeatherRadarState = WeatherRadarState(),
        duelingRivalIds: Set<String> = emptySet(),
    ): RaceSnapshot {
        val currentLeader = sortedCars.firstOrNull()
        val telemetryList = sortedCars.mapIndexed { idx, car ->
            val gap = if (idx == 0 || currentLeader == null || car.status != "RUN") 0.0 else max(0.0, car.totalSeconds - currentLeader.totalSeconds)
            val interval = if (idx == 0 || car.status != "RUN" || sortedCars[idx - 1].status != "RUN") 0.0 else max(0.0, car.totalSeconds - sortedCars[idx - 1].totalSeconds)
            LiveCarTelemetry(
                driverId = car.driver.id,
                teamId = car.team.id,
                driverCode = car.driver.code,
                driverLastName = car.driver.lastName,
                teamColorHex = car.team.primaryColorHex,
                position = idx + 1,
                lap = car.lapsCompleted,
                trackProgress = if (car.status == "RUN") {
                    ((1f - (gap / (track.baseLapSeconds * 1.45)).toFloat() * 0.55f) + (lap * 0.19f)) % 1f
                } else 0.02f,
                compound = car.compound,
                tireLifePct = car.tireLife.toInt().coerceIn(0, 100),
                gapSeconds = gap,
                intervalSeconds = interval,
                lastLapSeconds = car.lastLap,
                bestLapSeconds = if (car.bestLap < 1000.0) car.bestLap else 0.0,
                pits = car.pits,
                status = when {
                    car.status != "RUN" -> car.status
                    car.wasInPitThisLap -> "PIT"
                    else -> "RUN"
                },
                dnfReason = car.dnfReason,
                penaltySeconds = car.penaltySeconds,
                fastestLap = bestLapOverall?.driver?.id == car.driver.id,
                positionsGained = car.startPos - (idx + 1),
                recentLaps = car.recentLaps.toList(),
                wrongTireGamble = car.status == "RUN" && WeatherCellSimulator.isWrongCompoundForWetness(radar.trackWetness, car.compound),
                rivalDuelActive = car.status == "RUN" && car.driver.id in duelingRivalIds,
            )
        }
        return RaceSnapshot(
            lap = lap,
            totalLaps = totalLaps,
            weather = weather,
            trackFlag = trackFlag,
            standings = telemetryList,
            latestEvents = events.takeLast(14).reversed(),
            pendingIncident = pendingIncident,
            radar = radar,
        )
    }

    fun buildFinalResults(
        cars: List<SimCar>,
        fastestCar: SimCar?,
        settings: LeagueSettings,
        isDoublePoints: Boolean,
        featurePointsOverride: List<Int>? = null,
    ): List<DriverRaceResult> {
        val finishSorted = cars.sortedWith(
            compareByDescending<SimCar> { it.status == "RUN" }
                .thenByDescending { it.lapsCompleted }
                .thenBy { it.totalSeconds + it.penaltySeconds },
        )
        val multiplier = if (isDoublePoints) 2 else 1
        val pointsTable = featurePointsOverride ?: settings.pointsPreset.distribution
        return finishSorted.mapIndexed { idx, car ->
            val finalPos = idx + 1
            val isFastest = fastestCar?.driver?.id == car.driver.id
            val basePts = if (car.status == "RUN") pointsTable.getOrElse(idx) { 0 } else 0
            val flBonus = if (settings.fastestLapBonus && isFastest && finalPos <= 10 && car.status == "RUN") 1 else 0
            val sprintBonus = if (settings.sprintWeekends && car.startPos <= 3) (4 - car.startPos) else 0
            val awarded = (basePts + flBonus) * multiplier + sprintBonus
            DriverRaceResult(
                driverId = car.driver.id,
                teamId = car.team.id,
                startPosition = car.startPos,
                finishPosition = finalPos,
                rawTotalSeconds = car.totalSeconds,
                penaltySeconds = car.penaltySeconds,
                finalPosition = finalPos,
                lapsCompleted = car.lapsCompleted,
                pits = car.pits,
                bestLapSeconds = if (car.bestLap < 1000.0) car.bestLap else 0.0,
                pointsAwarded = awarded,
                fastestLap = isFastest,
                status = if (car.status == "RUN") "FIN" else car.status,
                dnfReason = car.dnfReason,
                positionsGained = car.startPos - finalPos,
                finalCompound = car.compound,
            )
        }
    }
}
