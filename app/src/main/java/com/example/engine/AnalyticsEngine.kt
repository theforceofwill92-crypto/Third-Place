package com.example.engine

import com.example.model.DriverRoundStanding
import com.example.model.LeaderboardSort
import com.example.model.LeagueState
import com.example.model.RoundSnapshot
import com.example.model.StartingEra
import com.example.model.Team
import com.example.model.TeamRoundStanding
import kotlin.math.roundToInt

data class TeamEfficiencyRow(
    val team: Team,
    val spendOrBudgetM: Double,
    val isUsingBudget: Boolean,
    val points: Int,
    val costPerPointM: Double,
    val quadrant: String,
)

data class CareerLeaderboardRow(
    val id: String,
    val name: String,
    val teamLabel: String,
    val isHallOfFame: Boolean,
    val careerWins: Int,
    val podiumPct: Double,
    val titles: Int,
    val racesEstimated: Int,
)

object AnalyticsEngine {

    fun captureRoundSnapshot(
        state: LeagueState,
        roundNumber: Int,
        trackName: String,
    ): RoundSnapshot {
        val sortedDrivers = LeagueGovernanceEngine.getDriverStandings(state)
            .filter { it.teamId != null || it.seasonPoints > 0 }
        val sortedTeams = LeagueGovernanceEngine.getConstructorStandings(state)
        val tvRating = (state.tvRevenueM / 5.0 + state.fanInterest * 0.45).roundToInt().coerceIn(20, 100)
        return RoundSnapshot(
            round = roundNumber,
            trackName = trackName,
            driverStandings = sortedDrivers.mapIndexed { i, d -> DriverRoundStanding(d.id, d.seasonPoints, i + 1) },
            teamStandings = sortedTeams.mapIndexed { i, t -> TeamRoundStanding(t.id, t.points, i + 1) },
            fanInterest = state.fanInterest,
            tvRating = tvRating,
        )
    }

    /**
     * Returns recorded round snapshots, or reconstructs historical progression
     * from completedRaces for saves created before snapshot tracking was added.
     */
    fun getOrDeriveSnapshots(state: LeagueState): List<RoundSnapshot> {
        if (state.commercial.roundSnapshots.isNotEmpty()) return state.commercial.roundSnapshots
        if (state.completedRaces.isEmpty()) return emptyList()
        val cumDriver = mutableMapOf<String, Int>()
        val cumTeam = mutableMapOf<String, Int>()
        return state.completedRaces.sortedBy { it.roundNumber }.mapIndexed { idx, race ->
            race.results.forEach { res ->
                cumDriver[res.driverId] = (cumDriver[res.driverId] ?: 0) + res.pointsAwarded
                cumTeam[res.teamId] = (cumTeam[res.teamId] ?: 0) + res.pointsAwarded
            }
            val dList = cumDriver.entries.sortedByDescending { it.value }
                .mapIndexed { p, e -> DriverRoundStanding(e.key, e.value, p + 1) }
            val tList = cumTeam.entries.sortedByDescending { it.value }
                .mapIndexed { p, e -> TeamRoundStanding(e.key, e.value, p + 1) }
            val estFan = (state.fanInterest - (state.completedRaces.size - idx - 1)).coerceIn(35, 100)
            val estTv = (state.tvRevenueM / 5.0 + estFan * 0.45).roundToInt().coerceIn(20, 100)
            RoundSnapshot(race.roundNumber, race.trackName, dList, tList, estFan, estTv)
        }
    }

    fun buildCostEfficiencyRows(state: LeagueState): Pair<List<TeamEfficiencyRow>, Pair<Double, Double>> {
        val uncappedEra = state.startingEra == StartingEra.TURBO_80S || state.settings.costCapM >= 500.0
        val raw = state.teams.map { t ->
            val spend = if (uncappedEra) t.budgetM else t.spendingM
            val cpp = if (t.points > 0) spend / t.points.toDouble() else spend
            Triple(t, spend, cpp)
        }
        val avgSpend = raw.map { it.second }.average().takeIf { !it.isNaN() } ?: 100.0
        val avgPoints = raw.map { it.first.points.toDouble() }.average().takeIf { !it.isNaN() } ?: 10.0

        val rows = raw.map { (team, spend, cpp) ->
            val highPts = team.points >= avgPoints
            val highSpend = spend >= avgSpend
            val quadrant = when {
                highPts && highSpend -> "Title Juggernauts"
                highPts && !highSpend -> "Giant Killers"
                !highPts && !highSpend -> "Midfield Cruisers"
                else -> "Underperforming Burners"
            }
            TeamEfficiencyRow(team, spend, uncappedEra, team.points, cpp, quadrant)
        }.sortedWith(compareBy<TeamEfficiencyRow> { it.points == 0 }.thenBy { it.costPerPointM })
        return rows to (avgSpend to avgPoints)
    }

    fun buildCareerLeaderboard(state: LeagueState, sort: LeaderboardSort): List<CareerLeaderboardRow> {
        val teamMap = state.teams.associateBy { it.id }
        val completedCount = state.completedRaces.size.coerceAtLeast(1)
        val activeRows = state.drivers.map { d ->
            val estRaces = DriverEcosystem.estimatedCareerStarts(d, completedCount).coerceAtLeast(completedCount)
            val estPodiums = DriverEcosystem.estimatedCareerPodiums(d).coerceAtMost(estRaces)
            val podPct = (estPodiums.toDouble() / estRaces.toDouble() * 100.0).coerceIn(0.0, 100.0)
            CareerLeaderboardRow(
                id = d.id,
                name = d.fullName,
                teamLabel = teamMap[d.teamId]?.shortName ?: "Free Agent",
                isHallOfFame = false,
                careerWins = d.careerWins,
                podiumPct = podPct,
                titles = d.careerChampionships,
                racesEstimated = estRaces,
            )
        }
        val activeNames = activeRows.map { it.name.lowercase() }.toSet()
        val hofRows = state.commercial.hallOfFame
            .filter { it.name.lowercase() !in activeNames }
            .map { h ->
                val estRaces = (h.careerWins * 4 + h.careerPodiums + 24).coerceAtLeast(12)
                val podPct = (h.careerPodiums.toDouble() / estRaces.toDouble() * 100.0).coerceIn(0.0, 100.0)
                CareerLeaderboardRow(
                    id = h.id,
                    name = h.name,
                    teamLabel = "${h.iconicTeam} (Ret. ${h.retiredYear})",
                    isHallOfFame = true,
                    careerWins = h.careerWins,
                    podiumPct = podPct,
                    titles = h.totalChampionships,
                    racesEstimated = estRaces,
                )
            }
        val hofNames = hofRows.map { it.name.lowercase() }.toSet()
        val legacyOnly = state.seasonHistory
            .groupBy { it.championDriverName }
            .filterKeys { it.lowercase() !in activeNames && it.lowercase() !in hofNames }
            .map { (name, entries) ->
                val wins = entries.sumOf { it.totalRaces / 2 }
                val estRaces = entries.sumOf { it.totalRaces.coerceAtLeast(1) }
                CareerLeaderboardRow(
                    id = "leg_${name.hashCode()}",
                    name = name,
                    teamLabel = "${entries.first().championDriverTeam} (Legacy)",
                    isHallOfFame = true,
                    careerWins = wins,
                    podiumPct = 62.0,
                    titles = entries.size,
                    racesEstimated = estRaces,
                )
            }
        val all = activeRows + hofRows + legacyOnly
        return when (sort) {
            LeaderboardSort.WINS -> all.sortedWith(compareByDescending<CareerLeaderboardRow> { it.careerWins }.thenByDescending { it.titles })
            LeaderboardSort.PODIUM_PCT -> all.sortedWith(compareByDescending<CareerLeaderboardRow> { it.podiumPct }.thenByDescending { it.careerWins })
            LeaderboardSort.TITLES -> all.sortedWith(compareByDescending<CareerLeaderboardRow> { it.titles }.thenByDescending { it.careerWins })
        }
    }
}
