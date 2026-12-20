package com.example.engine

import com.example.model.Driver
import com.example.model.IncidentSeverity
import com.example.model.IncidentTicket
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RaceLogEntry
import com.example.model.RaceSnapshot
import com.example.model.StewardRulingType
import com.example.model.Team
import kotlin.math.max

/**
 * Standings tiebreaker engine and commissioner governance actions (crisis resolution,
 * track hosting contract negotiations, and live incident steward rulings).
 */
object LeagueGovernanceEngine {

    /**
     * Sorts drivers by points, then wins, then podiums, then overall rating.
     */
    fun getDriverStandings(state: LeagueState): List<Driver> =
        state.drivers.sortedWith(
            compareByDescending<Driver> { it.seasonPoints }
                .thenByDescending { it.seasonWins }
                .thenByDescending { it.seasonPodiums }
                .thenByDescending { it.overall },
        )

    /**
     * Sorts constructors by points, then wins, then podiums, then car overall rating.
     */
    fun getConstructorStandings(state: LeagueState): List<Team> =
        state.teams.sortedWith(
            compareByDescending<Team> { it.points }
                .thenByDescending { it.wins }
                .thenByDescending { it.podiums }
                .thenByDescending { it.carOverall },
        )

    /**
     * Immediately applies team sponsor, fan interest, and steward authority shifts when a live
     * race incident is ruled on during playback. Formal points/grid penalties commit at race end.
     */
    fun applyLiveIncidentSentiment(
        state: LeagueState,
        incident: IncidentTicket,
        ruling: StewardRulingType,
    ): LeagueState {
        val (fanDelta, repDelta, teamSponsorDelta) = when (ruling) {
            StewardRulingType.NO_FURTHER_ACTION -> if (incident.severity == IncidentSeverity.MAJOR) {
                Triple(-1, -1, 3)
            } else {
                Triple(2, 1, 3)
            }
            StewardRulingType.REPRIMAND -> Triple(1, 1, -1)
            StewardRulingType.TIME_PENALTY_5S -> Triple(1, 2, -4)
            StewardRulingType.TIME_PENALTY_10S -> Triple(1, 2, -5)
            StewardRulingType.GRID_DROP_5 -> Triple(1, 2, -3)
            StewardRulingType.FINE_2M -> Triple(0, 1, -3)
            StewardRulingType.DISQUALIFY -> Triple(2, 3, -6)
        }
        val updatedTeams = state.teams.map { t ->
            if (t.id == incident.teamId) {
                t.copy(sponsorSatisfaction = (t.sponsorSatisfaction + teamSponsorDelta).coerceIn(30, 100))
            } else t
        }
        return state.copy(
            teams = updatedTeams,
            fanInterest = (state.fanInterest + fanDelta).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + repDelta).coerceIn(10, 100),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    /**
     * Applies a live time penalty to remaining race snapshots from [fromIndex] onward and
     * re-sorts running cars with recalculated gaps and intervals.
     */
    fun applyTimePenaltyToSnapshots(
        snapshots: List<RaceSnapshot>,
        fromIndex: Int,
        driverId: String,
        penaltySeconds: Double,
        rulingHeadline: String,
    ): List<RaceSnapshot> {
        if (fromIndex !in snapshots.indices) return snapshots
        return snapshots.mapIndexed { idx, snap ->
            if (idx < fromIndex) {
                snap
            } else {
                val adjusted = snap.standings.map { car ->
                    if (car.driverId == driverId) {
                        car.copy(
                            gapSeconds = car.gapSeconds + penaltySeconds,
                            penaltySeconds = car.penaltySeconds + penaltySeconds,
                        )
                    } else car
                }
                val running = adjusted.filter { it.status != "DNF" && it.status != "DSQ" }
                    .sortedBy { it.gapSeconds }
                val leaderGap = running.firstOrNull()?.gapSeconds ?: 0.0
                val reorderedRunning = running.mapIndexed { posIdx, car ->
                    val newGap = max(0.0, car.gapSeconds - leaderGap)
                    val prevGap = if (posIdx == 0) 0.0 else max(0.0, running[posIdx - 1].gapSeconds - leaderGap)
                    car.copy(
                        position = posIdx + 1,
                        gapSeconds = newGap,
                        intervalSeconds = if (posIdx == 0) 0.0 else max(0.0, newGap - prevGap),
                    )
                }
                val retired = adjusted.filter { it.status == "DNF" || it.status == "DSQ" }
                    .mapIndexed { rIdx, car -> car.copy(position = reorderedRunning.size + rIdx + 1) }
                val logNote = if (idx == fromIndex) {
                    listOf(
                        RaceLogEntry(
                            id = "steward_live_${driverId}_${snap.lap}_${System.currentTimeMillis()}",
                            lap = snap.lap,
                            flag = snap.trackFlag,
                            headline = rulingHeadline,
                            detail = "Penalty applied live to timing classification.",
                            accentType = "DANGER",
                        ),
                    ) + snap.latestEvents
                } else {
                    snap.latestEvents
                }
                snap.copy(standings = reorderedRunning + retired, latestEvents = logNote)
            }
        }
    }

    /**
     * Resolves the active paddock crisis either by enforcing reform (favors Steward Authority & OEM/long-term trust)
     * or siding with show/commercial status quo (favors Fan Interest & short-term TV revenue).
     */
    fun resolveCrisis(
        state: LeagueState,
        enforceReform: Boolean,
    ): LeagueState {
        val crisis = state.activeCrisis ?: return state
        val fanDelta = if (enforceReform) -max(1, crisis.fanImpact / 2) else max(2, crisis.fanImpact + 2)
        val oemDelta = if (enforceReform) max(4, -crisis.oemImpact + 3) else -max(2, -crisis.oemImpact)
        val repDelta = if (enforceReform) 5 else -2
        val tvDelta = if (enforceReform) 4.0 else 8.5

        val newsItem = PaddockNewsItem(
            id = "news_crisis_${crisis.id}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CRISIS RESOLVED",
            title = if (enforceReform) "Mandate Issued: ${crisis.title}" else "Commercial Compromise: ${crisis.title}",
            body = if (enforceReform) {
                "Commissioners enforced technical discipline (Authority +$repDelta, OEM ${TelemetryFormat.signedInt(oemDelta)}%)."
            } else {
                "Paddock kept spectacle intact for broadcasters (Fan ${TelemetryFormat.signedInt(fanDelta)}%, TV +${TelemetryFormat.moneyM(tvDelta)})."
            },
            highlightColor = if (enforceReform) "CYAN" else "AMBER",
        )

        return state.copy(
            activeCrisis = null,
            fanInterest = (state.fanInterest + fanDelta).coerceIn(35, 100),
            manufacturerSupport = (state.manufacturerSupport + oemDelta).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + repDelta).coerceIn(10, 100),
            tvRevenueM = (state.tvRevenueM + tvDelta).coerceIn(90.0, 680.0),
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    /**
     * Signs or extends a circuit hosting contract, updating fee, contract term, TV rights revenue, and fan/OEM sentiment.
     */
    fun signTrackContract(
        state: LeagueState,
        trackId: String,
        years: Int,
        feeM: Double,
    ): LeagueState {
        val track = state.calendar.find { it.id == trackId } ?: return state
        val clampedYears = years.coerceIn(1, 5)
        val clampedFee = feeM.coerceIn(8.0, 95.0)
        val feeDelta = clampedFee - track.hostingFeeM
        val revenueShift = (feeDelta * 0.65) + (clampedYears * 1.5)
        val fanShift = if (clampedFee <= track.hostingFeeM) 2 else -1

        val updatedCalendar = state.calendar.map {
            if (it.id == trackId) {
                it.copy(
                    hostingFeeM = clampedFee,
                    contractYears = clampedYears,
                    isCancelled = false,
                )
            } else it
        }

        val newsItem = PaddockNewsItem(
            id = "news_contract_${trackId}_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "CONTRACT",
            title = "${track.name}: $clampedYears-Year Deal Signed",
            body = "Hosting rights locked at ${TelemetryFormat.moneyM(clampedFee)}/yr (${if (revenueShift >= 0) "+" else ""}${TelemetryFormat.moneyM(revenueShift)} TV rights impact).",
            highlightColor = "GREEN",
        )

        return state.copy(
            calendar = updatedCalendar,
            tvRevenueM = (state.tvRevenueM + revenueShift).coerceIn(90.0, 680.0),
            fanInterest = (state.fanInterest + fanShift).coerceIn(35, 100),
            newsFeed = (listOf(newsItem) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
