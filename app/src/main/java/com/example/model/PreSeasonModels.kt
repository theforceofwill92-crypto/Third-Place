package com.example.model

enum class InnovationSubsystem(val label: String) {
    AERO("Aero"),
    POWER_UNIT("Power Unit"),
    RELIABILITY("Reliability"),
}

enum class InnovationStatus(val label: String) {
    PENDING_RULING("Pending"),
    LEGALIZED("Legalized"),
    PHASE_OUT_5("5-Race Sunset"),
    BANNED("Banned"),
}

data class TechInnovation(
    val id: String,
    val teamId: String,
    val title: String,
    val subsystem: InnovationSubsystem,
    val ratingBoost: Int, // +4 to +9
    val controversyLevel: Int, // 1-100
    val status: InnovationStatus = InnovationStatus.PENDING_RULING,
    val description: String = "",
)

enum class TestingDayType(val shortLabel: String, val title: String, val subtitle: String) {
    DAY_1_SHAKEDOWN("Day 1", "Systems Shakedown", "Installation laps, aero rakes & baseline cooling checks"),
    DAY_2_LONGRUN("Day 2", "Long-Run Sims", "Heavy fuel race stints, tire degradation & reliability stress"),
    DAY_3_GLORY("Day 3", "Glory Run Quali Sims", "Low fuel soft-compound fliers revealing true paddock order"),
}

data class TestingLeaderboardRow(
    val teamId: String,
    val driverCode: String,
    val teamName: String,
    val primaryColorHex: String,
    val fastestLapSec: Double,
    val totalLaps: Int,
    val redFlags: Int,
    val sandbaggingSuspicion: Boolean,
)
