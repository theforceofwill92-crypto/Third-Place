package com.example.model

enum class DriverTrait(
    val shortLabel: String,
    val displayName: String,
    val effectSummary: String,
    val accentKey: String,
) {
    RAIN_MASTER("RAIN", "Rain Master", "+4 wet pace", "CYAN"),
    TIRE_WHISPERER("TIRE", "Tire Whisperer", "-18% tire wear", "GREEN"),
    QUALIFYING_SPECIALIST("QUALI", "Qualifying Specialist", "+3 quali, -1 consistency", "PURPLE"),
    HOTHEAD("HOT", "Hothead", "+25% clash/rivalry, high fan draw", "RED"),
    TEAM_PLAYER("TEAM", "Team Player", "Obeys team orders, no morale hit", "GREEN"),
    PAY_DRIVER("PAY", "Pay Driver", "+$8M/yr sponsor budget bonus", "AMBER"),
    CLUTCH_FINISHER("CLUTCH", "Clutch Finisher", "+4 pace final 10% / overtime", "GOLD"),
}

data class TeamOrderControversy(
    val id: String,
    val roundNumber: Int,
    val trackName: String,
    val teamId: String,
    val teamName: String,
    val numberOneDriverId: String,
    val numberOneName: String,
    val defiantDriverId: String,
    val defiantName: String,
    val radioQuote: String,
    val headline: String,
    val summary: String,
)

data class ContractOffer(
    val id: String,
    val driverId: String,
    val driverName: String,
    val fromTeamId: String?,
    val toTeamId: String,
    val toTeamName: String,
    val annualSalaryM: Double,
    val contractYears: Int,
    val buyoutFeeM: Double,
    val isPoachingOffer: Boolean,
    val note: String,
)

data class DriverEcosystemState(
    val codedTeamOrdersBanned: Boolean = false,
    val pendingTeamOrderControversy: TeamOrderControversy? = null,
    val contractOffers: List<ContractOffer> = emptyList(),
    val recentTeamOrderLogs: List<String> = emptyList(),
    val lastPayDriverBonusSeason: Int = 0,
)
