package com.example.model

enum class StockCarRestartLane(val label: String, val shortCode: String) {
    INSIDE("Inside", "IN"),
    OUTSIDE("Outside", "OUT"),
}

data class StockCarStageWinner(
    val stage: Int,
    val driverId: String,
    val driverCode: String,
)

data class StockCarStageConfig(
    val stage1EndLap: Int,
    val stage2EndLap: Int,
    val totalLaps: Int,
    val currentStage: Int = 1,
    val stagePointsAwarded: List<Int> = listOf(10, 9, 8, 7, 6, 5, 4, 3, 2, 1),
    val completedStageWinners: List<StockCarStageWinner> = emptyList(),
)

data class StockCarEntryStatus(
    val driverId: String,
    val teamId: String,
    val driverCode: String,
    val driverName: String,
    val teamColorHex: String,
    val draftTrainId: String? = null,
    val pushPartnerId: String? = null,
    val restartLane: StockCarRestartLane = StockCarRestartLane.INSIDE,
    val pitRoadSpeedMph: Double = 45.0,
    val pitSpeedingCount: Int = 0,
    val overtimeAttemptsUsed: Int = 0,
    val luckyDogEligible: Boolean = false,
    val lapsCompleted: Int = 0,
    val totalSeconds: Double = 0.0,
    val tireLifePct: Int = 100,
    val engineTempC: Int = 102,
    val stagePointsEarned: Int = 0,
    val recentLaps: List<LapTelemetryPoint> = emptyList(),
    val penaltyTailLine: Boolean = false,
    val retired: Boolean = false,
    val dnfReason: String? = null,
    val pits: Int = 0,
)

data class StockCarWeekendState(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val isSuperspeedway: Boolean,
    val pitSpeedLimitMph: Double,
    val currentLap: Int = 0,
    val activeFlag: TrackFlag = TrackFlag.GREEN,
    val stageConfig: StockCarStageConfig,
    val entries: List<StockCarEntryStatus>,
    val overtimeAttemptsUsed: Int = 0,
    val lastFreePassDriverCode: String? = null,
    val lastEvents: List<RaceLogEntry> = emptyList(),
    val isComplete: Boolean = false,
    val cautionPendingChooseCone: Boolean = false,
)
