package com.example.engine

import com.example.model.Driver
import com.example.model.HallOfFameInductee
import com.example.model.HallOfFameTier
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RaceResult
import com.example.model.Team
import com.example.model.WeatherCondition

data class SeasonAwards(
    val championDriver: Driver,
    val championTeam: Team,
    val rookieOfYear: Driver?,
    val raceOfYear: RaceResult?,
    val raceOfYearScore: Int,
)

data class RetiringLegendCandidate(
    val driver: Driver,
    val teamName: String,
    val suggestedTier: HallOfFameTier,
    val quote: String,
)

data class CommissionerReview(
    val grade: String,
    val headline: String,
    val score: Int,
    val summary: String,
)

data class SeasonRecapData(
    val season: Int,
    val awards: SeasonAwards,
    val retiringCandidates: List<RetiringLegendCandidate>,
    val review: CommissionerReview,
)

object SeasonRecapEngine {

    fun buildRecap(state: LeagueState): SeasonRecapData {
        val sortedDrivers = LeagueEngine.getDriverStandings(state)
        val sortedTeams = LeagueEngine.getConstructorStandings(state)
        val champDriver = CrownJewelEngine.determineSeasonChampion(state, sortedDrivers)
        val champTeam = sortedTeams.first()

        val rookie = sortedDrivers
            .filter { it.age <= 24 || it.careerWins <= 1 }
            .maxByOrNull { it.seasonPoints }

        val scoredRaces = state.completedRaces.map { r ->
            val overtakeSum = r.results.sumOf { kotlin.math.abs(it.positionsGained) }
            val drama = overtakeSum / 4 + r.safetyCarCount * 10 + r.redFlagCount * 14 +
                (if (r.weather != WeatherCondition.CLEAR) 12 else 0) + r.overtimeLaps * 8
            r to drama.coerceIn(45, 99)
        }
        val bestRace = scoredRaces.maxByOrNull { it.second }

        val retiringCandidates = state.drivers
            .filter { it.age >= 37 || (it.age >= 32 && it.morale <= 65) }
            .take(3)
            .map { d ->
                val teamName = state.teams.find { it.id == d.teamId }?.name ?: "Independent"
                val tier = when {
                    d.careerTitles >= 2 || d.careerWins >= 15 -> HallOfFameTier.FIRST_BALLOT_LEGEND
                    d.careerWins >= 5 || d.seasonPodiums >= 3 -> HallOfFameTier.MODERN_ICON
                    else -> HallOfFameTier.CULT_HERO
                }
                val quote = when (tier) {
                    HallOfFameTier.FIRST_BALLOT_LEGEND -> "“A generational benchmark who defined every braking zone of an era.”"
                    HallOfFameTier.MODERN_ICON -> "“Fearless racecraft and iconic victories etched permanently into paddock lore.”"
                    HallOfFameTier.CULT_HERO -> "“Fan favorite who fought relentlessly on every single lap until the flag.”"
                }
                RetiringLegendCandidate(d, teamName, tier, quote)
            }

        val tvBonus = ((state.tvRevenueM - 200.0) / 10.0).toInt().coerceIn(-5, 15)
        val rawScore = (state.commissionerReputation * 0.35 + state.fanInterest * 0.30 + state.manufacturerSupport * 0.25 + tvBonus).toInt().coerceIn(25, 100)
        val (grade, headline) = when {
            rawScore >= 88 -> "S" to "Golden Era Commissioner"
            rawScore >= 78 -> "A" to "Masterful Governance"
            rawScore >= 68 -> "B" to "Steady Championship Stewardship"
            rawScore >= 56 -> "C" to "Mixed Paddock Verdict"
            else -> "D" to "Boardroom Vote of No Confidence"
        }
        val summary = "Approval ${state.commissionerReputation}% • Fan ${state.fanInterest}% • OEM ${state.manufacturerSupport}% • TV $${String.format("%.1f", state.tvRevenueM)}M"

        return SeasonRecapData(
            season = state.season,
            awards = SeasonAwards(
                championDriver = champDriver,
                championTeam = champTeam,
                rookieOfYear = rookie,
                raceOfYear = bestRace?.first,
                raceOfYearScore = bestRace?.second ?: 75,
            ),
            retiringCandidates = retiringCandidates,
            review = CommissionerReview(grade, headline, rawScore, summary),
        )
    }

    fun finalizeSeasonWithCeremony(
        state: LeagueState,
        inductedDriverIds: Set<String>,
        retiringCandidates: List<RetiringLegendCandidate>,
    ): LeagueState {
        val newInductees = retiringCandidates
            .filter { it.driver.id in inductedDriverIds }
            .map { c ->
                val d = c.driver
                HallOfFameInductee(
                    id = "hof_${state.season}_${d.id}",
                    name = d.fullName,
                    nationality = d.nationality,
                    discipline = state.discipline,
                    retiredYear = state.season,
                    totalChampionships = d.careerChampionships,
                    careerWins = d.careerWins,
                    careerPodiums = DriverEcosystem.estimatedCareerPodiums(d),
                    iconicTeam = c.teamName,
                    hallOfFameTier = c.suggestedTier,
                    inductionQuote = c.quote,
                )
            }
        val fanBoost = newInductees.size * 3
        val repBoost = newInductees.size * 2
        val retiringIds = retiringCandidates.map { it.driver.id }.toSet()
        val withHall = state.copy(
            fanInterest = (state.fanInterest + fanBoost).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + repBoost).coerceIn(10, 100),
            commercial = state.commercial.copy(
                hallOfFame = newInductees + state.commercial.hallOfFame,
            ),
            drivers = state.drivers.map { d ->
                if (d.id in retiringIds) d.copy(teamId = null, contractYears = 0) else d
            },
            newsFeed = if (newInductees.isNotEmpty()) {
                val names = newInductees.joinToString(", ") { it.name }
                listOf(
                    PaddockNewsItem(
                        id = "news_hof_${state.season}",
                        roundNumber = state.completedRaces.size,
                        season = state.season,
                        category = "HALL OF FAME",
                        title = "S${state.season} Gala: $names Inducted",
                        body = "${newInductees.size} retiring legend(s) enshrined in the Series Hall of Fame (+$fanBoost% Fan Interest).",
                        highlightColor = "AMBER",
                    ),
                ) + state.newsFeed
            } else state.newsFeed,
        )
        return LeagueEngine.advanceToNextSeason(withHall)
    }
}
