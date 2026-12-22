package com.example.model

enum class SprintGridFormat(val label: String, val description: String) {
    SEPARATE_QUALIFYING("Separate Quali", "Dedicated Sprint Shootout sets the Sprint grid."),
    REVERSE_TOP_8("Reverse Top 8", "Top 8 qualifiers inverted for intense Sprint overtaking."),
    REVERSE_TOP_10("Reverse Top 10", "Top 10 qualifiers inverted to maximize midfield drama."),
}

data class LapTelemetryPoint(
    val lapNumber: Int,
    val tireLifePct: Int,
    val lapTimeSeconds: Double,
)

data class SprintFinishEntry(
    val driverId: String,
    val teamId: String,
    val startPosition: Int,
    val finishPosition: Int,
    val pointsAwarded: Int,
    val gapSeconds: Double,
)

data class SprintRaceResult(
    val roundNumber: Int,
    val trackName: String,
    val gridFormat: SprintGridFormat,
    val entries: List<SprintFinishEntry>,
)

data class SprintConfig(
    val sprintCount: Int = 3, // 0, 3, 6, or -1 (All Rounds)
    val sprintGridFormat: SprintGridFormat = SprintGridFormat.SEPARATE_QUALIFYING,
    val sprintPointsSystem: List<Int> = listOf(8, 7, 6, 5, 4, 3, 2, 1, 0, 0),
    val featurePointsSystem: List<Int> = listOf(25, 18, 15, 12, 10, 8, 6, 4, 2, 1),
    val ratifiedForSeason: Boolean = false,
)

data class SprintTeamVote(
    val teamId: String,
    val teamName: String,
    val colorHex: String,
    val supports: Boolean,
    val reason: String,
)

data class ExpansionApplicant(
    val id: String,
    val name: String,
    val shortName: String,
    val archetypeTag: String,
    val engineSupplier: String,
    val baseCountry: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val entryFeeBidM: Double,
    val projectedRating: Int,
    val powerUnit: Int,
    val aero: Int,
    val chassis: Int,
    val reliability: Int,
    val pitCrew: Int,
    val revenueSharePenalty: Int,
    val accepted: Boolean = false,
)
