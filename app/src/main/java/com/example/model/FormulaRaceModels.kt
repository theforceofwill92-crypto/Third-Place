package com.example.model

enum class FormulaQualifyingSegment(val label: String) {
    Q1("Q1"),
    Q2("Q2"),
    Q3("Q3"),
}

data class FormulaQualiSegmentRow(
    val driverId: String,
    val driverCode: String,
    val teamColorHex: String,
    val lapSeconds: Double,
    val eliminatedIn: FormulaQualifyingSegment?,
    val segment: FormulaQualifyingSegment,
)

data class FormulaQualifyingResult(
    val q1Rows: List<FormulaQualiSegmentRow>,
    val q2Rows: List<FormulaQualiSegmentRow>,
    val q3Rows: List<FormulaQualiSegmentRow>,
    val finalGrid: List<QualifyingEntry>,
)

data class FormulaCarStatus(
    val driverId: String,
    val teamId: String,
    val driverCode: String,
    val driverName: String,
    val teamColorHex: String,
    val qualifyingEliminatedIn: FormulaQualifyingSegment? = null, // Q1, Q2, or null for Q3
    val drsEnabledThisLap: Boolean = false,
    val drsTrainId: String? = null, // DRS-A, DRS-B
    val activeCompound: TireCompound = TireCompound.MEDIUM,
    val dryCompoundsUsed: List<TireCompound> = listOf(TireCompound.MEDIUM),
    val mandatoryTwoCompoundSatisfied: Boolean = false,
    val trackLimitsStrikes: Int = 0, // 0-4
    val lapsCompleted: Int = 0,
    val totalSeconds: Double = 0.0,
    val penaltySeconds: Double = 0.0,
    val tireLifePct: Int = 100,
    val pits: Int = 0,
    val recentLaps: List<LapTelemetryPoint> = emptyList(),
    val retired: Boolean = false,
    val dnfReason: String? = null,
)

data class FormulaWeekendState(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val totalLaps: Int,
    val currentLap: Int = 0,
    val rainIntensity: WeatherCondition = WeatherCondition.CLEAR,
    val wasDryThroughout: Boolean = true,
    val activeFlag: TrackFlag = TrackFlag.GREEN,
    val lapsSinceRestart: Int = 0,
    val cars: List<FormulaCarStatus>,
    val knockoutQualifying: FormulaQualifyingResult,
    val isQualifyingPhase: Boolean = true,
    val lastEvents: List<RaceLogEntry> = emptyList(),
    val isComplete: Boolean = false,
)
