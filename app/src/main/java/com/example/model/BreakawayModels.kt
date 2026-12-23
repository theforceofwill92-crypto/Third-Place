package com.example.model

data class BreakawayState(
    val threatLevel: Int = 0, // 0-100
    val isActive: Boolean = false,
    val rivalSeriesName: String = "Grand Prix World Championship",
    val rebelTeamIds: List<String> = emptyList(),
    val poachedDriverIds: List<String> = emptyList(),
    val rivalTvShare: Int = 0, // 0-100
    val truceCostM: Double = 45.0,
    val consecutiveLostVotes: Int = 0,
    val lastEventNote: String = "",
)

enum class BreakawayAction {
    SIGN_ACCORD,
    POACH_ASSETS,
    REGULATORY_HARDBALL,
}
