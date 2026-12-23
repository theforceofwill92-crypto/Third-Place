package com.example.engine

import com.example.model.LeagueSettings
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RegulationEffectType
import com.example.model.RegulationProposal
import com.example.model.RegulationStatus
import com.example.model.Team
import com.example.model.Track
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CostCapSanction(
    val label: String,
    val fineM: Double,
    val pointDeduction: Int,
    val windTunnelBanDeltaPct: Int,
    val authorityShift: Int,
    val fanShift: Int,
    val oemShift: Int,
    val summary: String,
) {
    FINE_5M(
        label = "Fine $5M",
        fineM = 5.0,
        pointDeduction = 0,
        windTunnelBanDeltaPct = 0,
        authorityShift = 2,
        fanShift = 0,
        oemShift = -1,
        summary = "$5.0M breach fine & compliance warning",
    ),
    TESTING_BAN(
        label = "Aero Test Ban",
        fineM = 2.0,
        pointDeduction = 0,
        windTunnelBanDeltaPct = 15,
        authorityShift = 3,
        fanShift = 1,
        oemShift = -2,
        summary = "15% wind-tunnel ban & $2.0M audit fee",
    ),
    POINT_DEDUCTION(
        label = "-15 Pts",
        fineM = 0.0,
        pointDeduction = 15,
        windTunnelBanDeltaPct = 0,
        authorityShift = 4,
        fanShift = 3,
        oemShift = -4,
        summary = "15 Constructor points stripped",
    ),
}

enum class NextSeasonRuleTemplate(
    val codePrefix: String,
    val title: String,
    val description: String,
    val effectType: RegulationEffectType,
    val effectSummary: String,
) {
    DOUBLE_POINTS(
        codePrefix = "SR",
        title = "Double Points Finale",
        description = "Awards 2x championship points at the final round to keep the title fight alive.",
        effectType = RegulationEffectType.DOUBLE_POINTS_FINALE,
        effectSummary = "2x points at season finale",
    ),
    SPRINT_RACES(
        codePrefix = "SP",
        title = "Expanded Sprint Weekends",
        description = "Adds shorter Saturday shootout races with bonus points and higher fan reach.",
        effectType = RegulationEffectType.SPRINT_WEEKENDS,
        effectSummary = "Sprint format enabled (+Fan Interest)",
    ),
    SPEC_PARTS(
        codePrefix = "TD",
        title = "Spec Parts Standardization",
        description = "Mandates common gearboxes, floors, and electronics to compress field spread.",
        effectType = RegulationEffectType.SPEC_PARTS,
        effectSummary = "Tighter car parity across the grid",
    ),
    RAIN_TIRE_OVERHAUL(
        codePrefix = "TR",
        title = "Rain Tire Overhaul",
        description = "Next-gen full-wet and intermediate compounds boost grip in damp & storm races.",
        effectType = RegulationEffectType.RAIN_TIRE_OVERHAUL,
        effectSummary = "Reduced wet-weather lap time loss",
    ),
    AERO_FREEZE(
        codePrefix = "TD",
        title = "Aero Development Freeze",
        description = "Locks wind-tunnel aero baselines for next season to protect smaller budgets.",
        effectType = RegulationEffectType.AERO_FREEZE,
        effectSummary = "Aero upgrades frozen off-season",
    ),
    STRICT_COST_CAP(
        codePrefix = "FR",
        title = "Lower Cost Cap by $15M",
        description = "Tightens spending ceiling across constructors to prevent factory arms races.",
        effectType = RegulationEffectType.COST_CAP_DOWN,
        effectSummary = "Cost cap -$15M next cycle",
    ),
    RIDE_HEIGHT_WINGLET_BAN(
        codePrefix = "MS",
        title = "Ride-Height & Winglet Ban",
        description = "Eliminates ride-height devices and oversized front winglets to curb dirty air and boost close overtaking.",
        effectType = RegulationEffectType.RIDE_HEIGHT_WINGLET_BAN,
        effectSummary = "Better overtaking & parity (+Fans, -Aero edge)",
    ),
}

data class CostCapAuditRow(
    val team: Team,
    val limitM: Double,
    val spendDeltaM: Double,
    val status: String, // "BREACH", "AT_RISK", "CLEAR"
)

data class TeamVoteBreakdown(
    val teamId: String,
    val teamName: String,
    val shortName: String,
    val colorHex: String,
    val votedFor: Boolean,
    val reason: String,
)

/**
 * Technical & Governance engine handling Balance of Performance (BoP),
 * Cost Cap compliance audits/sanctions, and performance-weighted Rulebook Voting.
 */
object RegulationEngine {

    fun effectiveCarScore(
        team: Team,
        track: Track,
        settings: LeagueSettings? = null,
    ): Double {
        val restrictedPu = (team.powerUnit - team.bopPowerRestrictionPct * 1.15).coerceAtLeast(58.0)
        val rawScore = restrictedPu * track.powerWeight +
            team.aero * track.aeroWeight +
            team.chassis * track.chassisWeight
        val ballastPenalty = team.bopBallastKg * 0.09
        val withBallast = rawScore - ballastPenalty
        return if (settings?.specPartsActive == true) {
            withBallast + (86.0 - withBallast) * 0.25
        } else {
            withBallast
        }
    }

    fun applyTeamBop(
        state: LeagueState,
        teamId: String,
        ballastKg: Int,
        powerRestrictionPct: Int,
    ): LeagueState {
        val target = state.teams.find { it.id == teamId } ?: return state
        val clampedBallast = ballastKg.coerceIn(0, 50)
        val clampedPower = powerRestrictionPct.coerceIn(0, 12)
        val prevLoad = target.bopBallastKg / 10.0 + target.bopPowerRestrictionPct * 0.8
        val newLoad = clampedBallast / 10.0 + clampedPower * 0.8
        val loadDelta = newLoad - prevLoad

        val rankedIds = LeagueGovernanceEngine.getConstructorStandings(state).map { it.id }
        val rankIdx = rankedIds.indexOf(teamId).coerceAtLeast(0)
        val isDominant = rankIdx <= 2

        val fanShift = when {
            isDominant && loadDelta > 0.2 -> max(1, (loadDelta * 1.1).roundToInt()).coerceAtMost(5)
            isDominant && loadDelta < -0.2 -> -max(1, (-loadDelta * 0.8).roundToInt()).coerceAtMost(4)
            !isDominant && loadDelta > 0.4 -> -2
            else -> 0
        }
        val oemShift = when {
            isDominant && loadDelta > 0.2 -> -max(1, (loadDelta * 1.0).roundToInt()).coerceAtMost(5)
            isDominant && loadDelta < -0.2 -> max(1, (-loadDelta * 0.7).roundToInt()).coerceAtMost(4)
            else -> 0
        }
        val underdogMoraleShift = if (isDominant && loadDelta > 0.3) 2 else if (isDominant && loadDelta < -0.3) -1 else 0

        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    bopBallastKg = clampedBallast,
                    bopPowerRestrictionPct = clampedPower,
                    sponsorSatisfaction = (t.sponsorSatisfaction + if (loadDelta > 0) -2 else 1).coerceIn(30, 100),
                )
            } else t
        }
        val underdogTeamIds = rankedIds.drop(4).toSet()
        val updatedDrivers = if (underdogMoraleShift != 0) {
            state.drivers.map { d ->
                if (d.teamId in underdogTeamIds) d.copy(morale = (d.morale + underdogMoraleShift).coerceIn(35, 100)) else d
            }
        } else state.drivers

        val news = PaddockNewsItem(
            id = "news_bop_${teamId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SCRUTINEERING",
            title = "BoP Updated: ${target.shortName}",
            body = "Assigned ${clampedBallast}kg ballast & -${clampedPower}% power limit (Fan ${TelemetryFormat.signedInt(fanShift)}%, OEM ${TelemetryFormat.signedInt(oemShift)}%).",
            highlightColor = if (loadDelta > 0) "AMBER" else "CYAN",
        )

        return state.copy(
            teams = updatedTeams,
            drivers = updatedDrivers,
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemShift).coerceIn(35, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun autoBalanceBop(state: LeagueState): LeagueState {
        val avgOverall = state.teams.map { it.carOverall }.average().takeIf { !it.isNaN() } ?: 85.0
        val updatedTeams = state.teams.map { t ->
            val surplus = t.carOverall - avgOverall
            val ballast = if (surplus > 1.5) (surplus * 4.5).roundToInt().coerceIn(5, 45) else 0
            val pwrCut = if (surplus > 3.0) (surplus * 1.1).roundToInt().coerceIn(1, 10) else 0
            t.copy(bopBallastKg = ballast, bopPowerRestrictionPct = pwrCut)
        }
        val news = PaddockNewsItem(
            id = "news_bop_auto_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SCRUTINEERING",
            title = "Grid-Wide BoP Parity Directive",
            body = "Ballast and power trims calibrated across dominant constructors to tighten racing.",
            highlightColor = "CYAN",
        )
        return state.copy(
            teams = updatedTeams,
            fanInterest = (state.fanInterest + 4).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport - 3).coerceIn(35, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun resetAllBop(state: LeagueState): LeagueState {
        val updatedTeams = state.teams.map { it.copy(bopBallastKg = 0, bopPowerRestrictionPct = 0) }
        val news = PaddockNewsItem(
            id = "news_bop_clear_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "SCRUTINEERING",
            title = "All BoP Restrictions Lifted",
            body = "Full homologated power units and minimum race weights restored across the grid.",
            highlightColor = "GREEN",
        )
        return state.copy(
            teams = updatedTeams,
            manufacturerSupport = (state.manufacturerSupport + 3).coerceIn(35, 100),
            fanInterest = (state.fanInterest - 2).coerceIn(35, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun auditTeams(state: LeagueState): List<CostCapAuditRow> {
        val limit = state.settings.costCapM
        return state.teams.map { team ->
            val delta = team.spendingM - limit
            val status = when {
                delta > 0.05 -> "BREACH"
                team.spendingM >= limit * 0.95 -> "AT_RISK"
                else -> "CLEAR"
            }
            CostCapAuditRow(team = team, limitM = limit, spendDeltaM = delta, status = status)
        }.sortedByDescending { it.spendDeltaM }
    }

    fun issueCostCapSanction(
        state: LeagueState,
        teamId: String,
        sanction: CostCapSanction,
    ): LeagueState {
        val target = state.teams.find { it.id == teamId } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    budgetM = max(10.0, t.budgetM - sanction.fineM),
                    points = max(0, t.points - sanction.pointDeduction),
                    windTunnelBanPct = min(40, t.windTunnelBanPct + sanction.windTunnelBanDeltaPct),
                    complianceWarnings = t.complianceWarnings + 1,
                    sponsorSatisfaction = (t.sponsorSatisfaction - 5).coerceIn(30, 100),
                )
            } else t
        }
        val news = PaddockNewsItem(
            id = "news_cap_${teamId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "COST CAP",
            title = "${sanction.label} Issued to ${target.shortName}",
            body = "${target.name} penalized for financial breach: ${sanction.summary}.",
            highlightColor = "RED",
        )
        return state.copy(
            teams = updatedTeams,
            commissionerReputation = (state.commissionerReputation + sanction.authorityShift).coerceIn(10, 100),
            fanInterest = (state.fanInterest + sanction.fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + sanction.oemShift).coerceIn(35, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun computeTeamVotes(state: LeagueState, effectType: RegulationEffectType): List<TeamVoteBreakdown> {
        val sorted = LeagueGovernanceEngine.getConstructorStandings(state)
        val capLimit = state.settings.costCapM
        return sorted.mapIndexed { rankIdx, team ->
            val isTop = rankIdx <= 2
            val isMidfield = rankIdx in 3..6
            val (votedFor, reason) = when (effectType) {
                RegulationEffectType.DOUBLE_POINTS_FINALE ->
                    if (!isTop) true to "Chasing title swing" else false to "Protects points lead"
                RegulationEffectType.SPRINT_WEEKENDS ->
                    if (team.reliability >= 84 || team.prestige >= 80) true to "Wants TV exposure" else false to "Reliability risk"
                RegulationEffectType.SPEC_PARTS ->
                    if (!isTop && team.budgetM < capLimit * 1.15) true to "Cuts R&D deficit" else false to "Protects IP edge"
                RegulationEffectType.RAIN_TIRE_OVERHAUL ->
                    if (team.chassis >= 84 || !isTop) true to "Favors chassis grip" else false to "Prefers dry aero"
                RegulationEffectType.AERO_FREEZE ->
                    if (isTop && team.aero >= 88) true to "Locks aero lead" else if (!isTop) false to "Needs dev catch-up" else true to "Controls spend"
                RegulationEffectType.COST_CAP_DOWN ->
                    if (team.spendingM <= capLimit * 0.96) true to "Operates leanly" else false to "Over-cap pressure"
                RegulationEffectType.COST_CAP_UP ->
                    if (team.spendingM >= capLimit * 0.95) true to "Needs R&D headroom" else false to "Fears spending war"
                RegulationEffectType.MANDATORY_TWO_STOP ->
                    if (team.pitCrew >= 84 || isMidfield) true to "Strategy undercut" else false to "Track position risk"
                RegulationEffectType.HIGH_GRIP_TIRES ->
                    if (team.chassis < 85) true to "Stabilizes balance" else false to "Favors deg racers"
                RegulationEffectType.STRICT_PENALTIES ->
                    if (team.complianceWarnings == 0) true to "Supports strict policing" else false to "Fears harsh fines"
                RegulationEffectType.RIDE_HEIGHT_WINGLET_BAN ->
                    if (team.isSatellite || team.aero < 90 || !isTop) true to "Cuts aero wake" else false to "Protects aero IP"
            }
            TeamVoteBreakdown(team.id, team.name, team.shortName, team.primaryColorHex, votedFor, reason)
        }
    }

    fun proposeRegulation(state: LeagueState, template: NextSeasonRuleTemplate): LeagueState {
        if (state.regulations.any { it.status == RegulationStatus.OPEN && it.effectType == template.effectType }) {
            return state
        }
        val votes = computeTeamVotes(state, template.effectType)
        val votesFor = votes.count { it.votedFor }
        val votesAgainst = votes.size - votesFor
        val proposal = RegulationProposal(
            id = "reg_${state.season + 1}_${template.effectType.name.lowercase()}_${System.currentTimeMillis() % 10000}",
            code = "${template.codePrefix}-${(state.season + 1) % 100}-${state.regulations.size + 11}",
            title = template.title,
            description = template.description,
            effectType = template.effectType,
            effectSummary = template.effectSummary,
            votesFor = votesFor,
            votesAgainst = votesAgainst,
        )
        val news = PaddockNewsItem(
            id = "news_prop_${proposal.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "RULEBOOK",
            title = "Proposed for ${state.season + 1}: ${template.title}",
            body = "Initial team ballot: $votesFor FOR vs $votesAgainst AGAINST. Awaiting Commissioner decision.",
            highlightColor = "CYAN",
        )
        return state.copy(
            regulations = listOf(proposal) + state.regulations,
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun resolveRegulation(state: LeagueState, regulationId: String, enact: Boolean): LeagueState {
        val proposal = state.regulations.find { it.id == regulationId } ?: return state
        if (proposal.status != RegulationStatus.OPEN) return state
        var settings = state.settings
        val newStatus = if (enact) RegulationStatus.PASSED else RegulationStatus.VETOED
        var fanShift = 0
        var oemShift = 0
        if (enact) {
            settings = when (proposal.effectType) {
                RegulationEffectType.COST_CAP_DOWN -> settings.copy(costCapM = max(90.0, settings.costCapM - 15.0))
                RegulationEffectType.COST_CAP_UP -> settings.copy(costCapM = min(220.0, settings.costCapM + 15.0))
                RegulationEffectType.MANDATORY_TWO_STOP -> settings.copy(mandatoryTwoStop = true)
                RegulationEffectType.DOUBLE_POINTS_FINALE -> { fanShift = 4; settings.copy(doublePointsFinale = true) }
                RegulationEffectType.AERO_FREEZE -> { oemShift = -2; settings.copy(aeroFreezeActive = true) }
                RegulationEffectType.HIGH_GRIP_TIRES -> settings.copy(tireWearMultiplier = max(0.65, settings.tireWearMultiplier - 0.15))
                RegulationEffectType.STRICT_PENALTIES -> settings.copy(strictPenalties = true)
                RegulationEffectType.SPRINT_WEEKENDS -> { fanShift = 5; settings.copy(sprintWeekends = true) }
                RegulationEffectType.SPEC_PARTS -> { fanShift = 3; oemShift = -4; settings.copy(specPartsActive = true) }
                RegulationEffectType.RAIN_TIRE_OVERHAUL -> { fanShift = 2; oemShift = 2; settings.copy(rainTireOverhaulActive = true) }
                RegulationEffectType.RIDE_HEIGHT_WINGLET_BAN -> { fanShift = 5; oemShift = -2; settings.copy(rideHeightBanActive = true) }
            }
        }
        val updatedRegs = state.regulations.map {
            if (it.id == regulationId) {
                it.copy(
                    status = newStatus,
                    commissionerNote = if (enact) "Signed into Sporting Regulations" else "Vetoed by Commissioner Office",
                )
            } else it
        }
        val newsItem = PaddockNewsItem(
            id = "news_reg_${proposal.id}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "REGULATION",
            title = "${proposal.code}: ${if (enact) "Enacted" else "Vetoed"}",
            body = "${proposal.title} — ${proposal.effectSummary}.",
            highlightColor = if (enact) "CYAN" else "RED",
        )
        val updatedState = state.copy(
            settings = settings,
            regulations = updatedRegs,
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemShift).coerceIn(35, 100),
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            commissionerReputation = (state.commissionerReputation + if (enact) 2 else -1).coerceIn(10, 100),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        val topTeamVotes = computeTeamVotes(state, proposal.effectType).take(3)
        val topTeamsLost = topTeamVotes.count { it.votedFor != enact } >= 2
        return BreakawayEngine.registerRulebookVoteOutcome(updatedState, topTeamsLost)
    }
}
