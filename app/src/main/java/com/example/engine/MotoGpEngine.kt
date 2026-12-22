package com.example.engine

import com.example.model.ConcessionTier
import com.example.model.Discipline
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import kotlin.math.max

/**
 * MotoGP-specific governance and medical recovery rules:
 * - High-side/low-side injury tracking (1-3 rounds recovery)
 * - Automatic reserve / Moto2 academy rider substitution while a primary rider heals
 * - Mid-season Manufacturer Concessions (NONE / RANK_C / RANK_D)
 */
object MotoGpEngine {

    /**
     * Returns an active race lineup where injured riders are temporarily stood in for
     * by a Moto2 prospect or factory test rider (keeping the primary rider's ID mapped cleanly).
     */
    fun buildActiveGridWithSubstitutes(state: LeagueState): List<Driver> {
        if (state.discipline != Discipline.MOTO_GP) return state.drivers
        val moto2Pool = state.commercial.feederProspects.filter { it.academyTeamId != null }
        return state.drivers.mapIndexed { idx, rider ->
            if (rider.injuryRoundsRemaining > 0 && rider.teamId != null) {
                val prospect = moto2Pool.firstOrNull { it.academyTeamId == rider.teamId }
                    ?: moto2Pool.getOrNull(idx % max(1, moto2Pool.size))
                val subFirst = prospect?.firstName ?: "Test"
                val subLast = if (prospect != null) "${prospect.lastName} (SUB)" else "Rider #${rider.number}"
                val subCode = prospect?.code ?: "TST"
                rider.copy(
                    firstName = subFirst,
                    lastName = subLast,
                    code = subCode,
                    pace = (prospect?.speed ?: 78).coerceIn(72, 86),
                    consistency = (prospect?.consistency ?: 76).coerceIn(70, 84),
                    aggression = 74,
                )
            } else rider
        }
    }

    /**
     * Decrements existing recovery counters and applies new 1-3 round injuries from crashes.
     */
    fun applyPostRaceInjuries(
        state: LeagueState,
        newInjuries: Map<String, Int>,
    ): Pair<List<Driver>, List<PaddockNewsItem>> {
        if (state.discipline != Discipline.MOTO_GP && newInjuries.isEmpty()) {
            return state.drivers to emptyList()
        }
        val notes = mutableListOf<PaddockNewsItem>()
        val updated = state.drivers.map { d ->
            val healed = max(0, d.injuryRoundsRemaining - 1)
            val newRounds = newInjuries[d.id]
            when {
                newRounds != null && newRounds > 0 -> {
                    notes.add(
                        PaddockNewsItem(
                            id = "news_inj_${d.id}_${state.activeRoundNumber}",
                            roundNumber = state.activeRoundNumber,
                            season = state.season,
                            category = "MEDICAL",
                            title = "${d.fullName} Ruled Out ($newRounds Rd${if (newRounds > 1) "s" else ""})",
                            body = "High-side crash forces ${d.code} onto the medical sidelines. Moto2/test reserve rider steps in automatically.",
                            highlightColor = "RED",
                        ),
                    )
                    d.copy(injuryRoundsRemaining = newRounds)
                }
                d.injuryRoundsRemaining > 0 && healed == 0 -> {
                    notes.add(
                        PaddockNewsItem(
                            id = "news_fit_${d.id}_${state.activeRoundNumber}",
                            roundNumber = state.activeRoundNumber,
                            season = state.season,
                            category = "MEDICAL",
                            title = "${d.fullName} Cleared Fit to Race",
                            body = "Medical center passes ${d.code} fit to return from injury next round.",
                            highlightColor = "GREEN",
                        ),
                    )
                    d.copy(injuryRoundsRemaining = 0)
                }
                else -> d.copy(injuryRoundsRemaining = healed)
            }
        }
        return updated to notes
    }

    fun setTeamConcessionTier(
        state: LeagueState,
        teamId: String,
        newTier: ConcessionTier,
    ): LeagueState {
        val target = state.teams.find { it.id == teamId } ?: return state
        if (target.concessionTier == newTier) return state
        val delta = newTier.powerBonus - target.concessionTier.powerBonus
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    concessionTier = newTier,
                    powerUnit = (t.powerUnit + delta).coerceIn(72, 99),
                    reliability = (t.reliability + if (delta > 0) 1 else -1).coerceIn(72, 98),
                )
            } else t
        }
        val fanShift = if (delta > 0) 2 else -1
        val oemShift = if (delta > 0) 3 else -2
        val news = PaddockNewsItem(
            id = "news_conc_${teamId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CONCESSIONS",
            title = "${target.shortName} → ${newTier.label}",
            body = "Commission updated mid-season testing & engine freedom (${newTier.testBonus}).",
            highlightColor = if (delta > 0) "CYAN" else "AMBER",
        )
        return state.copy(
            teams = updatedTeams,
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemShift).coerceIn(35, 100),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
