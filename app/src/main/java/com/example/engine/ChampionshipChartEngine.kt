package com.example.engine

import com.example.model.LeagueState

data class TrendSeries(
    val id: String,
    val label: String,
    val shortCode: String,
    val colorHex: String,
    val pointsByRound: List<Int>,
) {
    val latestPoints: Int get() = pointsByRound.lastOrNull() ?: 0
}

/**
 * Computes round-by-round cumulative Championship points trajectories directly from
 * completed race results so charts work seamlessly for both new and existing saves.
 */
object ChampionshipChartEngine {

    fun computeDriverTrendlines(state: LeagueState, topN: Int = 5): List<TrendSeries> {
        val races = state.completedRaces.sortedBy { it.roundNumber }
        if (races.isEmpty()) return emptyList()
        val teamMap = state.teams.associateBy { it.id }
        val topDrivers = LeagueEngine.getDriverStandings(state)
            .filter { it.teamId != null || it.seasonPoints > 0 }
            .take(topN)

        return topDrivers.mapIndexed { idx, drv ->
            val team = teamMap[drv.teamId]
            val cumulative = ArrayList<Int>(races.size + 1)
            var total = 0
            cumulative.add(0)
            races.forEach { race ->
                val scored = race.results.find { it.driverId == drv.id }?.pointsAwarded ?: 0
                total += scored
                cumulative.add(total)
            }
            val color = if (idx > 0 && team?.id == teamMap[topDrivers[idx - 1].teamId]?.id) {
                team?.accentColorHex ?: "#00E5FF"
            } else {
                team?.primaryColorHex ?: "#00E5FF"
            }
            TrendSeries(
                id = drv.id,
                label = drv.fullName,
                shortCode = drv.code,
                colorHex = color,
                pointsByRound = cumulative,
            )
        }
    }

    fun computeConstructorTrendlines(state: LeagueState, topN: Int = 5): List<TrendSeries> {
        val races = state.completedRaces.sortedBy { it.roundNumber }
        if (races.isEmpty()) return emptyList()
        val topTeams = LeagueEngine.getConstructorStandings(state).take(topN)

        return topTeams.map { team ->
            val cumulative = ArrayList<Int>(races.size + 1)
            var total = 0
            cumulative.add(0)
            races.forEach { race ->
                val scored = race.results
                    .filter { it.teamId == team.id }
                    .sumOf { it.pointsAwarded }
                total += scored
                cumulative.add(total)
            }
            TrendSeries(
                id = team.id,
                label = team.name,
                shortCode = team.shortName,
                colorHex = team.primaryColorHex,
                pointsByRound = cumulative,
            )
        }
    }
}
