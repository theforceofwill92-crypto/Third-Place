package com.example.engine

import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RegulationEffectType
import com.example.model.RegulationProposal
import com.example.model.RegulationStatus
import com.example.model.SeasonArchiveEntry
import com.example.model.Team
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object SeasonProgressionEngine {

    fun advanceToNextSeason(state: LeagueState): LeagueState {
        val rng = Random(state.season * 1009L + 7L)
        val sortedDrivers = LeagueEngine.getDriverStandings(state)
        val sortedTeams = LeagueEngine.getConstructorStandings(state)
        val champDriver = CrownJewelEngine.determineSeasonChampion(state, sortedDrivers)
        val runnerUp = sortedDrivers.firstOrNull { it.id != champDriver.id }
        val champTeam = sortedTeams.first()
        val mostWins = state.drivers.maxByOrNull { it.seasonWins } ?: champDriver

        val archiveEntry = SeasonArchiveEntry(
            season = state.season,
            discipline = state.discipline,
            seriesName = state.settings.leagueName,
            championDriverName = champDriver.fullName,
            championDriverTeam = state.teams.find { it.id == champDriver.teamId }?.shortName ?: "FA",
            championDriverPoints = champDriver.seasonPoints,
            championTeamName = champTeam.name,
            championTeamPoints = champTeam.points,
            totalRaces = state.completedRaces.size,
            mostWinsDriver = "${mostWins.lastName} (${mostWins.seasonWins})",
            closestMarginPoints = max(0, champDriver.seasonPoints - (runnerUp?.seasonPoints ?: 0)),
        )

        val totalPoolM = (sortedTeams.size * 102.0).coerceAtLeast(600.0)
        val prizeShares = TreasuryEconomyEngine.computePrizePoolShares(totalPoolM, sortedTeams.size, state.commercial.treasury.prizeModel)
        val updatedTeams = sortedTeams.mapIndexed { idx, team ->
            val prizePoolM = prizeShares.getOrElse(idx) { 80.0 }
            val overCap = team.spendingM > state.settings.costCapM
            val capPenalty = if (overCap) -2 else 0
            val banPenalty = if (team.windTunnelBanPct >= 25) -3 else if (team.windTunnelBanPct > 0) -1 else 0
            val aeroDelta = if (state.settings.aeroFreezeActive) 0 else rng.nextInt(-2, 4) + capPenalty + banPenalty
            val puDelta = rng.nextInt(-2, 3)
            val chassisDelta = rng.nextInt(-2, 3) + capPenalty
            team.copy(
                powerUnit = (team.powerUnit + puDelta).coerceIn(72, 98),
                aero = (team.aero + aeroDelta).coerceIn(70, 98),
                chassis = (team.chassis + chassisDelta).coerceIn(70, 98),
                reliability = (team.reliability + rng.nextInt(-2, 4)).coerceIn(72, 97),
                pitCrew = (team.pitCrew + rng.nextInt(-2, 3)).coerceIn(70, 98),
                budgetM = max(100.0, prizePoolM + rng.nextDouble(12.0, 28.0)),
                spendingM = min(state.settings.costCapM, prizePoolM + rng.nextDouble(0.0, 24.0)),
                points = 0,
                wins = 0,
                podiums = 0,
                poles = 0,
                fastestLaps = 0,
                championships = team.championships + if (idx == 0) 1 else 0,
                complianceWarnings = if (overCap) team.complianceWarnings + 1 else team.complianceWarnings,
                windTunnelBanPct = team.windTunnelBanPct / 2,
            )
        }

        val updatedDrivers = state.drivers.map { d ->
            val growth = when {
                d.age <= 24 -> rng.nextInt(1, 4)
                d.age <= 28 -> rng.nextInt(0, 2)
                d.age >= 32 -> rng.nextInt(-3, 0)
                else -> rng.nextInt(-1, 2)
            }
            val isChamp = d.id == champDriver.id
            d.copy(
                age = d.age + 1,
                pace = (d.pace + growth).coerceIn(70, 99),
                racecraft = (d.racecraft + rng.nextInt(-1, 2) + if (d.age <= 25) 1 else 0).coerceIn(70, 99),
                consistency = (d.consistency + if (d.age < 31) rng.nextInt(0, 2) else rng.nextInt(-1, 1)).coerceIn(70, 98),
                tireMgmt = (d.tireMgmt + if (d.age < 32) rng.nextInt(0, 2) else 0).coerceIn(70, 98),
                contractYears = max(0, d.contractYears - 1),
                careerTitles = d.careerTitles + if (isChamp) 1 else 0,
                seasonPoints = 0,
                seasonWins = 0,
                seasonPodiums = 0,
                seasonPoles = 0,
                seasonDnfs = 0,
                seasonFastestLaps = 0,
                penaltyPoints = 0,
                pendingGridDrop = 0,
            )
        }

        val nextSeason = state.season + 1
        val newProposals = listOf(
            RegulationProposal(
                id = "reg_${nextSeason}_cap_up",
                code = "TD-${nextSeason % 100}-02",
                title = "Raise Cost Cap by $15M",
                description = "Permits additional chassis & wind tunnel testing across next season.",
                effectType = RegulationEffectType.COST_CAP_UP,
                effectSummary = "Cost cap +$15M for all teams",
                votesFor = rng.nextInt(3, 8),
                votesAgainst = rng.nextInt(2, 7),
            ),
            RegulationProposal(
                id = "reg_${nextSeason}_grip",
                code = "SR-${nextSeason % 100}-08",
                title = "Durable Compound Spec",
                description = "Introduces harder sidewalls to reduce tire wear by 15% globally.",
                effectType = RegulationEffectType.HIGH_GRIP_TIRES,
                effectSummary = "Tire wear -15% multiplier",
                votesFor = rng.nextInt(4, 7),
                votesAgainst = rng.nextInt(3, 6),
            ),
            RegulationProposal(
                id = "reg_${nextSeason}_strict",
                code = "CR-${nextSeason % 100}-12",
                title = "Zero-Tolerance Stewarding",
                description = "Increases track-limits sensor monitoring and steward ticket review rate.",
                effectType = RegulationEffectType.STRICT_PENALTIES,
                effectSummary = "Higher incident scrutiny rate",
                votesFor = rng.nextInt(3, 6),
                votesAgainst = rng.nextInt(4, 7),
            ),
        )

        val newsItem = PaddockNewsItem(
            id = "news_season_$nextSeason",
            roundNumber = 0,
            season = nextSeason,
            category = "CHAMPIONSHIP",
            title = "$nextSeason Season Lights Up",
            body = "Reigning Champion ${champDriver.fullName} defends the #1 plate for ${archiveEntry.championDriverTeam}. Constructors reset under ${TelemetryFormat.moneyM(state.settings.costCapM)} cap.",
            highlightColor = "CYAN",
        )

        val newMilestones = buildList {
            add("S${state.season}: ${champDriver.fullName} crowned WDC (${champDriver.seasonPoints} pts) with ${champTeam.shortName}.")
            if (archiveEntry.closestMarginPoints <= 12) {
                add("S${state.season} Thriller: Title decided by just ${archiveEntry.closestMarginPoints} points!")
            }
            if (state.fanInterest >= 90) {
                add("S${state.season} Boom: Peak global Fan Interest hit ${state.fanInterest}%.")
            }
            if (state.commissionerReputation >= 90) {
                add("S${state.season} Mandate: Commissioner Approval soared to ${state.commissionerReputation}%.")
            }
            if (state.commercial.cashReserveM >= 100.0) {
                add("S${state.season} Treasury: League reserves surpassed ${TelemetryFormat.moneyM(state.commercial.cashReserveM)}.")
            }
        }

        val rolledOver = state.copy(
            season = nextSeason,
            currentRoundIndex = 0,
            seasonComplete = false,
            teams = updatedTeams,
            drivers = updatedDrivers,
            calendar = state.calendar.map { it.copy(isCancelled = false) },
            completedRaces = emptyList(),
            pendingQualifying = emptyList(),
            activeIncidents = emptyList(),
            regulations = newProposals + state.regulations.filter { it.status == RegulationStatus.PASSED }.take(2),
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            seasonHistory = listOf(archiveEntry) + state.seasonHistory,
            commercial = state.commercial.copy(
                historicMilestones = (newMilestones + state.commercial.historicMilestones).take(24),
                roundSnapshots = emptyList(),
            ),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        val withLedger = TreasuryEconomyEngine.recordSeasonEndLedger(rolledOver, totalPoolM, feederGrantM = 12.0)
        return PreSeasonTestingEngine.resetForNewSeason(FeederSimulator.processOffSeasonFeederRollover(withLedger))
    }
}
