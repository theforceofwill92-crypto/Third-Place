package com.example.model

enum class EnduranceLicenseGrade(val shortCode: String, val label: String) {
    PLATINUM("P", "Platinum"),
    GOLD("G", "Gold"),
    SILVER("S", "Silver"),
    BRONZE("B", "Bronze"),
}

enum class EnduranceCarClass(val shortLabel: String, val label: String) {
    HYPERCAR("HYP", "HYPERCAR"),
    GT_PRO_AM("GT", "GT_PRO_AM"),
}

enum class EnduranceTimeOfDay(val label: String) {
    DAY("DAY"),
    DUSK("DUSK"),
    NIGHT("NIGHT"),
    DAWN("DAWN"),
}

enum class EnduranceControlFlag(val label: String, val subLabel: String) {
    FCY("FCY", "Full Course"),
    SC("SC", "Wave-By"),
    RED("RED", "Halt"),
    GREEN("GREEN", "Resume"),
}

data class EnduranceDriverSlot(
    val driverId: String,
    val name: String,
    val code: String,
    val licenseGrade: EnduranceLicenseGrade,
    val speed: Int,
    val nightSkill: Int,
    val consistency: Int,
    val aggression: Int,
    val fatigue: Int = 0, // 0-100
    val minutesDriven: Int = 0,
    val maxDriveMinutes: Int,
)

data class EnduranceCarStatus(
    val teamId: String,
    val teamName: String,
    val teamColorHex: String,
    val carClass: EnduranceCarClass,
    val lineup: List<EnduranceDriverSlot>, // 3 co-drivers
    val activeSlotIndex: Int = 0, // 0, 1, or 2
    val stintMinutes: Int = 0,
    val virtualEnergyPercent: Int = 100, // 0-100
    val chassisWear: Int = 0, // 0-100 (higher = more worn)
    val tireLifePct: Int = 100,
    val lapsCompleted: Int = 0,
    val totalSeconds: Double = 0.0,
    val inGarageRepairMinutes: Int = 0,
    val lastLapSeconds: Double = 0.0,
    val recentLaps: List<LapTelemetryPoint> = emptyList(),
    val forceServiceNextStop: Boolean = false,
    val penaltyMinutes: Int = 0,
    val halfDistanceBonusPts: Int = 0,
    val retired: Boolean = false,
) {
    val activeDriver: EnduranceDriverSlot
        get() = lineup[activeSlotIndex.coerceIn(0, lineup.lastIndex)]
}

data class EnduranceWeekendState(
    val roundNumber: Int,
    val trackId: String,
    val trackName: String,
    val durationMinutes: Int, // 360, 480, 720, or 1440
    val elapsedMinutes: Int = 0,
    val timeOfDay: EnduranceTimeOfDay = EnduranceTimeOfDay.DAY,
    val trackTempC: Int = 34,
    val activeFlag: EnduranceControlFlag = EnduranceControlFlag.GREEN,
    val cars: List<EnduranceCarStatus>,
    val lastEvents: List<RaceLogEntry> = emptyList(),
    val halfDistanceAwarded: Boolean = false,
    val isComplete: Boolean = false,
)
