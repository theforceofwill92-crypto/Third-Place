package com.example.model

data class DriverRoundStanding(
    val driverId: String,
    val points: Int,
    val position: Int,
)

data class TeamRoundStanding(
    val teamId: String,
    val points: Int,
    val position: Int,
)

data class RoundSnapshot(
    val round: Int,
    val trackName: String,
    val driverStandings: List<DriverRoundStanding>,
    val teamStandings: List<TeamRoundStanding>,
    val fanInterest: Int,
    val tvRating: Int,
)

enum class AnalyticsTab(val label: String) {
    TITLE_FIGHT("Title Fight"),
    COST_MATRIX("Efficiency"),
    LEADERBOARDS("Leaderboards"),
}

enum class LeaderboardSort(val label: String) {
    WINS("Wins"),
    PODIUM_PCT("Podium %"),
    TITLES("Titles"),
}
