package com.example.engine

import com.example.model.BreakawayAction
import com.example.model.Discipline
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import kotlin.math.max
import kotlin.random.Random

/**
 * Dynamic Rival Breakaway Series Engine.
 * Escalates when OEM support drops below 35% or top teams lose consecutive Rulebook Votes.
 */
object BreakawayEngine {

    fun rivalNameFor(discipline: Discipline): String = when (discipline) {
        Discipline.FORMULA -> "Grand Prix World Championship"
        Discipline.STOCK_CAR -> "United Speed Alliance"
        Discipline.MOTO_GP -> "World Superbike Rebel Tour"
        Discipline.ENDURANCE -> "Intercontinental Proto League"
        Discipline.RALLY -> "Global Gravel Federation"
    }

    fun evaluatePostRoundEscalation(state: LeagueState): LeagueState {
        val current = state.commercial.breakaway
        val rivalName = rivalNameFor(state.discipline)
        val delta = when {
            state.manufacturerSupport < 25 -> 20
            state.manufacturerSupport < 35 -> 13
            current.consecutiveLostVotes >= 2 -> 9
            state.manufacturerSupport >= 70 && !current.isActive -> -5
            else -> 0
        }
        val nextThreat = (current.threatLevel + delta).coerceIn(0, 100)
        if (nextThreat == current.threatLevel && current.rivalSeriesName == rivalName) return state

        return if (nextThreat >= 100 && !current.isActive) {
            triggerSchism(state, rivalName, "Low manufacturer backing ignited a full paddock split!")
        } else {
            state.copy(
                commercial = state.commercial.copy(
                    breakaway = current.copy(
                        threatLevel = nextThreat,
                        rivalSeriesName = rivalName,
                    ),
                ),
            )
        }
    }

    fun registerRulebookVoteOutcome(state: LeagueState, topTeamsLost: Boolean): LeagueState {
        val current = state.commercial.breakaway
        val rivalName = rivalNameFor(state.discipline)
        val nextLost = if (topTeamsLost) current.consecutiveLostVotes + 1 else 0
        val threatDelta = if (nextLost >= 2) 16 else if (topTeamsLost) 8 else -3
        val nextThreat = (current.threatLevel + threatDelta).coerceIn(0, 100)
        return if (nextThreat >= 100 && !current.isActive) {
            triggerSchism(state, rivalName, "Top constructors defected after losing consecutive rulebook votes.")
        } else {
            state.copy(
                commercial = state.commercial.copy(
                    breakaway = current.copy(
                        threatLevel = nextThreat,
                        consecutiveLostVotes = nextLost,
                        rivalSeriesName = rivalName,
                    ),
                ),
            )
        }
    }

    fun triggerSchism(state: LeagueState, rivalName: String = rivalNameFor(state.discipline), reason: String): LeagueState {
        val topTeams = LeagueGovernanceEngine.getConstructorStandings(state).take(3)
        val rebelIds = topTeams.map { it.id }
        val poachedDrivers = state.drivers.filter { it.teamId in rebelIds }.take(4).map { it.id }
        val tvCut = (state.tvRevenueM * 0.28).coerceAtMost(120.0)
        val news = PaddockNewsItem(
            id = "news_schism_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "BREAKAWAY",
            title = "SCHISM: $rivalName Launched!",
            body = "$reason ${topTeams.joinToString(", ") { it.shortName }} formed a rebel championship, taking 30% TV share.",
            highlightColor = "RED",
        )
        return state.copy(
            tvRevenueM = max(75.0, state.tvRevenueM - tvCut),
            fanInterest = (state.fanInterest - 9).coerceIn(30, 100),
            manufacturerSupport = (state.manufacturerSupport - 12).coerceIn(20, 100),
            commercial = state.commercial.copy(
                breakaway = state.commercial.breakaway.copy(
                    threatLevel = 100,
                    isActive = true,
                    rivalSeriesName = rivalName,
                    rebelTeamIds = rebelIds,
                    poachedDriverIds = poachedDrivers,
                    rivalTvShare = 32,
                    truceCostM = 60.0,
                    lastEventNote = reason,
                ),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun performAction(state: LeagueState, action: BreakawayAction): Pair<LeagueState, String> = when (action) {
        BreakawayAction.SIGN_ACCORD -> signConcordeAccord(state)
        BreakawayAction.POACH_ASSETS -> poachRebelAssets(state)
        BreakawayAction.REGULATORY_HARDBALL -> regulatoryHardball(state)
    }

    private fun signConcordeAccord(state: LeagueState): Pair<LeagueState, String> {
        val b = state.commercial.breakaway
        val cost = b.truceCostM
        val newCash = max(0.0, state.commercial.cashReserveM - cost)
        val newThreat = if (b.isActive) 15 else (b.threatLevel - 55).coerceAtLeast(0)
        val news = PaddockNewsItem(
            id = "news_accord_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CONCORDE",
            title = "Governance Accord Signed",
            body = "Offered revenue share & technical veto power (${TelemetryFormat.moneyM(cost)} truce) to stabilize the paddock.",
            highlightColor = "GREEN",
        )
        return state.copy(
            manufacturerSupport = (state.manufacturerSupport + 18).coerceIn(30, 100),
            fanInterest = (state.fanInterest + 4).coerceIn(30, 100),
            tvRevenueM = if (b.isActive) state.tvRevenueM + 55.0 else state.tvRevenueM,
            commercial = state.commercial.copy(
                cashReserveM = newCash,
                breakaway = b.copy(
                    threatLevel = newThreat,
                    isActive = false,
                    rebelTeamIds = emptyList(),
                    poachedDriverIds = emptyList(),
                    rivalTvShare = 0,
                    consecutiveLostVotes = 0,
                    lastEventNote = "Concorde Accord ratified — rebel teams rejoined the grid.",
                ),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        ) to "Concorde Accord signed! Rebel threat neutralized."
    }

    private fun poachRebelAssets(state: LeagueState): Pair<LeagueState, String> {
        val b = state.commercial.breakaway
        val cost = 25.0
        val newCash = max(0.0, state.commercial.cashReserveM - cost)
        val newThreat = (b.threatLevel - 30).coerceAtLeast(0)
        val newShare = (b.rivalTvShare - 14).coerceAtLeast(0)
        val news = PaddockNewsItem(
            id = "news_poach_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "WAR ROOM",
            title = "Tracks & Loyal Privateers Locked",
            body = "Invested $25.0M in venue exclusivity & privateer subsidies, cutting rival leverage.",
            highlightColor = "CYAN",
        )
        return state.copy(
            fanInterest = (state.fanInterest + 6).coerceIn(30, 100),
            tvRevenueM = state.tvRevenueM + 16.0,
            commercial = state.commercial.copy(
                cashReserveM = newCash,
                breakaway = b.copy(
                    threatLevel = newThreat,
                    rivalTvShare = newShare,
                    isActive = b.isActive && newShare > 0,
                    lastEventNote = "Exclusivity deals locked key venues & privateers.",
                ),
            ),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        ) to "Poached venues & backed loyal teams (-30% threat)."
    }

    private fun regulatoryHardball(state: LeagueState): Pair<LeagueState, String> {
        val succeeds = Random.nextBoolean()
        val b = state.commercial.breakaway
        return if (succeeds) {
            val news = PaddockNewsItem(
                id = "news_hardball_win_${System.currentTimeMillis()}",
                roundNumber = state.activeRoundNumber,
                season = state.season,
                category = "WAR ROOM",
                title = "Hardball Crushes Rebellion!",
                body = "Super-license revocation threat forced dissenting manufacturers back into compliance.",
                highlightColor = "GREEN",
            )
            state.copy(
                commissionerReputation = (state.commissionerReputation + 8).coerceIn(10, 100),
                manufacturerSupport = (state.manufacturerSupport + 10).coerceIn(30, 100),
                commercial = state.commercial.copy(
                    breakaway = b.copy(
                        threatLevel = 0,
                        isActive = false,
                        rebelTeamIds = emptyList(),
                        poachedDriverIds = emptyList(),
                        rivalTvShare = 0,
                        consecutiveLostVotes = 0,
                        lastEventNote = "Rebellion crushed by sanctioning authority.",
                    ),
                ),
                newsFeed = (listOf(news) + state.newsFeed).take(30),
                lastSavedTimestamp = System.currentTimeMillis(),
            ) to "Hardball worked! Breakaway threat collapsed."
        } else {
            triggerSchism(state, rivalNameFor(state.discipline), "Regulatory hardball backfired — rebel OEMs walked out!") to "Backfire! Rebel championship launched!"
        }
    }
}
