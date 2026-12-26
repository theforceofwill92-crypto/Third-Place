package com.example.model

enum class MotoGpBikeSetup(val label: String) {
    DRY("DRY"),
    WET("WET"),
}

data class MotoGpRiderStatus(
    val driverId: String,
    val teamId: String,
    val driverCode: String,
    val driverName: String,
    val teamColorHex: String,
    val longLapPenaltiesPending: Int = 0, // 0-2
    val longLapServedCount: Int = 0,
    val activeBikeSetup: MotoGpBikeSetup = MotoGpBikeSetup.DRY,
    val flagToFlagSwapCount: Int = 0,
    val qualifyingTowPartnerId: String? = null,
    val qualifyingTowPartnerCode: String? = null,
    val towRiskTriggered: Boolean = false,
    val lapsCompleted: Int = 0,
    val totalSeconds: Double = 0.0,
    val penaltySeconds: Double = 0.0,
    val tireLifePct: Int = 100,
    val recentLaps: List<LapTelemetryPoint> = emptyList(),
    val retired: Boolean = false,
    val dnfReason: String? = null,
    val lastCallout: String? = null,
)

data class MotoGpWeekendState(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val totalLaps: Int,
    val currentLap: Int = 0,
    val trackWetnessPct: Int = 0, // 0-100
    val whiteFlagDeclared: Boolean = false,
    val activeFlag: TrackFlag = TrackFlag.GREEN,
    val riders: List<MotoGpRiderStatus>,
    val qualifyingTowIncidents: List<String> = emptyList(),
    val lastEvents: List<RaceLogEntry> = emptyList(),
    val isComplete: Boolean = false,
)
