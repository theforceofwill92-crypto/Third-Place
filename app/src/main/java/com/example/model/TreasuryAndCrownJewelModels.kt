package com.example.model

enum class MarketRegion(val label: String, val code: String) {
    EUROPE("Europe", "EUR"),
    NORTH_AMERICA("North America", "NAM"),
    ASIA_PACIFIC("Asia-Pacific", "APAC"),
    MIDDLE_EAST("Middle East", "MEA"),
    SOUTH_AMERICA("South America", "SAM"),
}

data class RegionalMarket(
    val region: MarketRegion,
    val fanBaseMillions: Double,
    val growthTrend: Int, // -10 to +15
    val tvDealValueM: Double,
)

enum class PrizeDistributionModel(
    val label: String,
    val shortLabel: String,
    val description: String,
    val oemDelta: Int,
    val approvalDelta: Int,
    val fanDelta: Int,
) {
    TOP_HEAVY_HERITAGE(
        label = "Top-Heavy Heritage",
        shortLabel = "HERITAGE",
        description = "Rewards legacy & top-3 constructors heavily. Pleases powerhouse OEMs; starves backmarkers.",
        oemDelta = 5,
        approvalDelta = -2,
        fanDelta = -1,
    ),
    BALANCED_MERIT(
        label = "Balanced Merit",
        shortLabel = "BALANCED",
        description = "Smooth sliding payout scale from 1st to last place based on championship finish.",
        oemDelta = 1,
        approvalDelta = 3,
        fanDelta = 2,
    ),
    EQUAL_FRANCHISE_SPLIT(
        label = "Equal Franchise Split",
        shortLabel = "EQUAL SPLIT",
        description = "Guaranteed baseline share for every grid team. Stabilizes small teams & attracts bids; angers top factories.",
        oemDelta = -4,
        approvalDelta = 4,
        fanDelta = 3,
    ),
}

data class FinancialLedgerEntry(
    val round: Int,
    val label: String,
    val amountM: Double,
    val category: String, // "INCOME" or "EXPENSE"
)

data class GrowthInitiative(
    val id: String,
    val title: String,
    val subtitle: String,
    val costM: Double,
    val targetRegion: MarketRegion,
    val fanBaseGainM: Double,
    val growthTrendDelta: Int,
    val tvDealGainM: Double,
    val fanInterestDelta: Int,
    val approvalDelta: Int,
    val tag: String,
)

data class TreasuryEconomyState(
    val prizeModel: PrizeDistributionModel = PrizeDistributionModel.BALANCED_MERIT,
    val regionalMarkets: List<RegionalMarket> = emptyList(),
    val financialLedger: List<FinancialLedgerEntry> = emptyList(),
    val launchedInitiativeIds: List<String> = emptyList(),
)

enum class FinaleFormat(
    val label: String,
    val shortLabel: String,
    val description: String,
    val fanDelta: Int,
    val oemDelta: Int,
    val approvalDelta: Int,
) {
    STANDARD_POINTS(
        label = "Standard Points",
        shortLabel = "STANDARD",
        description = "Pure season-long consistency decides the world champion across every round.",
        fanDelta = -1,
        oemDelta = 4,
        approvalDelta = 3,
    ),
    DOUBLE_POINTS_FINALE(
        label = "Double Points Finale",
        shortLabel = "2X FINALE",
        description = "Doubles championship points in the final round. Boosts finale TV ratings; risks purist backlash on a fluke DNF.",
        fanDelta = 3,
        oemDelta = -2,
        approvalDelta = -2,
    ),
    PLAYOFF_FINAL_FOUR(
        label = "Final Four Showdown",
        shortLabel = "FINAL FOUR",
        description = "Top 4 contenders enter the finale winner-take-all: highest finisher takes the crown. Extreme drama, heavy purist/OEM resistance.",
        fanDelta = 7,
        oemDelta = -5,
        approvalDelta = -4,
    ),
}

data class CrownJewelWinnerEntry(
    val season: Int,
    val roundNumber: Int,
    val trackName: String,
    val driverName: String,
    val teamShortName: String,
    val prestigeRating: Int,
)
