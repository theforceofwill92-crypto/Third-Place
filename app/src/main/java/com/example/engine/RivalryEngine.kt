package com.example.engine

import com.example.model.Driver
import com.example.model.DriverRaceResult
import com.example.model.IncidentTicket
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.Rivalry
import com.example.model.StewardRulingType
import kotlin.math.min

data class RivalryEscalationEvent(
    val driverAId: String,
    val driverBId: String,
    val intensityDelta: Int,
    val originEvent: String,
    val isClash: Boolean = false,
)

object RivalryEngine {

    fun isSamePair(r: Rivalry, aId: String, bId: String): Boolean =
        (r.driverAId == aId && r.driverBId == bId) || (r.driverAId == bId && r.driverBId == aId)

    fun findRivalry(rivalries: List<Rivalry>, aId: String, bId: String): Rivalry? =
        rivalries.firstOrNull { isSamePair(it, aId, bId) }

    fun boilingPointDriverIds(rivalries: List<Rivalry>): Set<String> =
        rivalries.filter { it.isBoilingPoint }.flatMap { listOf(it.driverAId, it.driverBId) }.toSet()

    fun applyEscalationEvents(
        existing: List<Rivalry>,
        events: List<RivalryEscalationEvent>,
        drivers: List<Driver>,
    ): List<Rivalry> {
        val driverMap = drivers.associateBy { it.id }
        val mutable = existing.toMutableList()
        for (ev in events) {
            if (ev.driverAId == ev.driverBId) continue
            val dA = driverMap[ev.driverAId] ?: continue
            val dB = driverMap[ev.driverBId] ?: continue
            val isTeammates = dA.teamId != null && dA.teamId == dB.teamId
            val idx = mutable.indexOfFirst { isSamePair(it, ev.driverAId, ev.driverBId) }
            if (idx >= 0) {
                val cur = mutable[idx]
                mutable[idx] = cur.copy(
                    intensity = min(100, cur.intensity + ev.intensityDelta),
                    originEvent = ev.originEvent,
                    isTeammateCivilWar = isTeammates,
                )
            } else {
                val sorted = listOf(ev.driverAId, ev.driverBId).sorted()
                mutable.add(
                    Rivalry(
                        id = "riv_${sorted[0]}_${sorted[1]}",
                        driverAId = sorted[0],
                        driverBId = sorted[1],
                        intensity = ev.intensityDelta.coerceIn(20, 100),
                        originEvent = ev.originEvent,
                        isTeammateCivilWar = isTeammates,
                    ),
                )
            }
        }
        return mutable.sortedByDescending { it.intensity }.take(12)
    }

    fun updateHeadToHeadAfterRace(
        rivalries: List<Rivalry>,
        results: List<DriverRaceResult>,
    ): List<Rivalry> {
        val posByDriver = results.associate { it.driverId to it.finalPosition }
        return rivalries.map { r ->
            val pA = posByDriver[r.driverAId]
            val pB = posByDriver[r.driverBId]
            when {
                pA != null && pB != null && pA < pB -> r.copy(headToHeadA = r.headToHeadA + 1)
                pA != null && pB != null && pB < pA -> r.copy(headToHeadB = r.headToHeadB + 1)
                else -> r
            }
        }
    }

    fun escalateFromStewardRuling(
        state: LeagueState,
        incident: IncidentTicket,
        ruling: StewardRulingType,
    ): LeagueState {
        if (ruling == StewardRulingType.NO_FURTHER_ACTION) return state
        val subject = state.drivers.find { it.id == incident.driverId } ?: return state
        val other = state.drivers
            .filter { it.id != subject.id && it.teamId != null }
            .maxByOrNull { d ->
                (if (d.teamId == subject.teamId) 15 else 0) + (100 - kotlin.math.abs(d.seasonPoints - subject.seasonPoints))
            } ?: return state
        val ev = RivalryEscalationEvent(
            driverAId = subject.id,
            driverBId = other.id,
            intensityDelta = if (ruling == StewardRulingType.DISQUALIFY) 32 else 22,
            originEvent = "${incident.trackName}: ${ruling.label} (${incident.title})",
            isClash = true,
        )
        val updated = applyEscalationEvents(state.commercial.rivalries, listOf(ev), state.drivers)
        val news = PaddockNewsItem(
            id = "news_riv_steward_${incident.id}_${System.currentTimeMillis() % 1000}",
            roundNumber = incident.roundNumber,
            season = state.season,
            category = "RIVALRY",
            title = "Feud Sparks: ${subject.code} vs ${other.code}",
            body = "Contested ${ruling.label} over '${incident.title}' escalated paddock tensions.",
            highlightColor = "RED",
        )
        return state.copy(
            commercial = state.commercial.copy(rivalries = updated),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
        )
    }

    fun applyPostRaceRivalries(
        state: LeagueState,
        results: List<DriverRaceResult>,
        events: List<RivalryEscalationEvent>,
        hadBoilingClash: Boolean,
        fanBonusPct: Int,
    ): LeagueState {
        var next = applyEscalationEvents(state.commercial.rivalries, events, state.drivers)
        next = updateHeadToHeadAfterRace(next, results)
        val newFan = (state.fanInterest + fanBonusPct).coerceIn(35, 100)
        val news = if (hadBoilingClash && events.isNotEmpty()) {
            val top = events.maxByOrNull { it.intensityDelta }
            val aCode = state.drivers.find { it.id == top?.driverAId }?.code ?: "DRV"
            val bCode = state.drivers.find { it.id == top?.driverBId }?.code ?: "DRV"
            listOf(
                PaddockNewsItem(
                    id = "news_riv_clash_${state.activeRoundNumber}_${System.currentTimeMillis() % 1000}",
                    roundNumber = state.activeRoundNumber,
                    season = state.season,
                    category = "RIVALRY",
                    title = "Boiling Point: $aCode vs $bCode",
                    body = "${top?.originEvent ?: "Wheel-to-wheel drama"} thrilled fans (+${fanBonusPct}% interest).",
                    highlightColor = "RED",
                ),
            )
        } else emptyList()
        return state.copy(
            fanInterest = newFan,
            commercial = state.commercial.copy(rivalries = next),
            newsFeed = (news + state.newsFeed).take(30),
        )
    }
}
