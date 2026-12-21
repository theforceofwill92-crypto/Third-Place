package com.example.engine

import com.example.data.CrisisLibrary
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.WeatherCondition

/**
 * Commissioner debug and sandbox utility actions invoked from the discreet header wrench drawer.
 */
object CommissionerDebugEngine {

    fun injectTreasury(state: LeagueState, amountM: Double = 50.0): LeagueState {
        val news = PaddockNewsItem(
            id = "news_dbg_treasury_${System.currentTimeMillis()}",
            roundNumber = state.activeRoundNumber,
            season = state.season,
            category = "TREASURY",
            title = "Emergency Capital Injection (+${TelemetryFormat.moneyM(amountM)})",
            body = "League treasury topped up via Commissioner sandbox drawer.",
            highlightColor = "GREEN",
        )
        return state.copy(
            commercial = state.commercial.copy(cashReserveM = state.commercial.cashReserveM + amountM),
            newsFeed = (listOf(news) + state.newsFeed).take(30),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun forceWetNextRace(state: LeagueState): LeagueState {
        val next = state.nextTrack ?: return state
        val updatedCalendar = state.calendar.map {
            if (it.id == next.id) it.copy(primaryWeather = WeatherCondition.STORM, weatherVolatility = 0.85) else it
        }
        return state.copy(
            calendar = updatedCalendar,
            pendingQualifying = emptyList(),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun skipToSeasonFinale(state: LeagueState): LeagueState {
        val lastActiveIdx = state.calendar.indexOfLast { !it.isCancelled }
        if (lastActiveIdx < 0 || state.currentRoundIndex >= lastActiveIdx) return state
        return state.copy(
            currentRoundIndex = lastActiveIdx,
            seasonComplete = false,
            pendingQualifying = emptyList(),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    fun triggerCrisisById(state: LeagueState, crisisId: String): LeagueState {
        if (CrisisLibrary.findById(crisisId) == null) return state
        return state.copy(
            commercial = state.commercial.copy(activeRichCrisisId = crisisId),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }
}
