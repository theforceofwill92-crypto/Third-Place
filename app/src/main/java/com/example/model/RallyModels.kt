package com.example.model

enum class RallySurface(val label: String, val badge: String) {
    GRAVEL("Gravel", "GRV"),
    TARMAC("Tarmac", "TRM"),
    SNOW_ICE("Snow & Ice", "SNOW"),
    MIXED("Mixed Surface", "MIX"),
}

enum class RallyStageStatus(val label: String) {
    SCHEDULED("SCHEDULED"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED"),
}

enum class RallyControlAction(val label: String, val shortLabel: String) {
    VIRTUAL_SLOW_ZONE("Insert Virtual Slow Zone", "Slow Zone"),
    NOMINAL_STAGE_TIME("Issue Nominal Stage Time", "Nominal Time"),
    CANCEL_STAGE("Cancel Stage (Safety/Weather)", "Cancel Stage"),
}

data class RallyStage(
    val stageNumber: Int,
    val name: String,
    val distanceKm: Double,
    val surface: RallySurface,
    val leg: Int, // 1, 2, or 3
    val isPowerStage: Boolean,
    val hasServiceParkAfter: Boolean,
    val status: RallyStageStatus = RallyStageStatus.SCHEDULED,
)

data class RallyComponentHealth(
    val suspension: Int = 100,
    val transmission: Int = 100,
    val tires: Int = 100,
)

data class RallyCrewStatus(
    val driverId: String,
    val teamId: String,
    val driverCode: String,
    val driverName: String,
    val teamColorHex: String,
    val cumulativeSeconds: Double = 0.0,
    val lastStageSeconds: Double = 0.0,
    val roadOrderPosition: Int = 1,
    val componentHealth: RallyComponentHealth = RallyComponentHealth(),
    val spareTiresRemaining: Int = 2,
    val superRallyPenaltySeconds: Double = 0.0,
    val retiredForLeg: Boolean = false,
    val retiredPermanently: Boolean = false,
    val powerStageBonusPts: Int = 0,
    val stageNote: String? = null,
)

data class RallyServiceRepairPlan(
    val driverId: String,
    val repairSuspension: Boolean = true,
    val repairTransmission: Boolean = true,
    val spareTiresNextLoop: Int = 2, // 1 or 2
)

data class RallyWeekendState(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val weather: WeatherCondition,
    val stages: List<RallyStage>,
    val currentStageIndex: Int = 0,
    val crews: List<RallyCrewStatus>,
    val serviceParkOpen: Boolean = false,
    val lastEvents: List<RaceLogEntry> = emptyList(),
    val activeSlowZone: Boolean = false,
    val powerStagePointsByDriver: Map<String, Int> = emptyMap(),
    val isComplete: Boolean = false,
    val serviceParkMinutesUsedLast: Int = 0,
) {
    val activeStage: RallyStage?
        get() = stages.getOrNull(currentStageIndex)
    val completedStagesCount: Int
        get() = stages.count { it.status == RallyStageStatus.COMPLETED || it.status == RallyStageStatus.CANCELLED }
}
