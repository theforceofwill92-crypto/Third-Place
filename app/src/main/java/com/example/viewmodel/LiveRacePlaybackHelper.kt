package com.example.viewmodel

import com.example.engine.LeagueGovernanceEngine
import com.example.model.IncidentSeverity
import com.example.model.LeagueState
import com.example.model.StewardRulingType
import com.example.model.TrackFlag

internal data class PlaybackStepOutcome(
    val nextPhase: LiveRacePhase.Running,
    val updatedLeague: LeagueState? = null,
    val shouldPause: Boolean = false,
    val bannerMessage: String? = null,
)

/**
 * Evaluates a single live-race playback lap transition, handling Auto-Steward
 * vs manual pause alerts for Steward Incidents, Red Flags, and Rain Crossovers.
 */
internal object LiveRacePlaybackHelper {

    fun delayForSpeed(speedMultiplier: Int): Long = when (speedMultiplier) {
        10 -> 45L
        4 -> 180L
        else -> 580L
    }

    fun evaluateStep(
        league: LeagueState,
        phase: LiveRacePhase.Running,
        nextIndex: Int,
        liveIncidentRulings: MutableMap<String, StewardRulingType>,
    ): PlaybackStepOutcome {
        val prevFlag = phase.currentSnapshot.trackFlag
        val nextSnap = phase.snapshots[nextIndex]
        val inc = nextSnap.pendingIncident
        val isNewIncident = inc != null && inc.id !in phase.resolvedIncidentIds
        val redKey = "red_${nextSnap.lap}"
        val isNewRedFlag = nextSnap.trackFlag == TrackFlag.RED &&
            prevFlag != TrackFlag.RED &&
            redKey !in phase.handledAlertKeys
        val rainText = nextSnap.radar.crossoverAlert?.takeIf { it.isNotBlank() }
        val rainKey = rainText?.let { "rain_$it" }
        val isNewRainAlert = rainKey != null && rainKey !in phase.handledAlertKeys

        val updatedAlertKeys = buildSet {
            addAll(phase.handledAlertKeys)
            if (isNewRedFlag) add(redKey)
            if (rainKey != null) add(rainKey)
        }

        if (phase.autoStewardEnabled) {
            var updatedLeague: LeagueState? = null
            var updatedResolved = phase.resolvedIncidentIds
            var banner: String? = null
            if (isNewIncident && inc != null) {
                val autoRuling = if (inc.severity == IncidentSeverity.MAJOR) {
                    StewardRulingType.REPRIMAND
                } else {
                    StewardRulingType.NO_FURTHER_ACTION
                }
                liveIncidentRulings[inc.id] = autoRuling
                updatedLeague = LeagueGovernanceEngine.applyLiveIncidentSentiment(league, inc, autoRuling)
                updatedResolved = updatedResolved + inc.id
                banner = "Auto-Steward: ${autoRuling.label} (${inc.title})"
            }
            return PlaybackStepOutcome(
                nextPhase = phase.copy(
                    currentIndex = nextIndex,
                    resolvedIncidentIds = updatedResolved,
                    handledAlertKeys = updatedAlertKeys,
                    pauseReason = null,
                ),
                updatedLeague = updatedLeague,
                shouldPause = false,
                bannerMessage = banner,
            )
        }

        if (isNewIncident && inc != null) {
            return PlaybackStepOutcome(
                nextPhase = phase.copy(
                    currentIndex = nextIndex,
                    isPaused = true,
                    activeLiveIncident = inc,
                    pauseReason = "STEWARD REVIEW",
                    handledAlertKeys = updatedAlertKeys,
                ),
                shouldPause = true,
                bannerMessage = "Stewards Review: ${inc.title} — Race paused",
            )
        }

        if (isNewRedFlag) {
            return PlaybackStepOutcome(
                nextPhase = phase.copy(
                    currentIndex = nextIndex,
                    isPaused = true,
                    pauseReason = "RED FLAG",
                    handledAlertKeys = updatedAlertKeys,
                ),
                shouldPause = true,
                bannerMessage = "Red Flag deployed on Lap ${nextSnap.lap} — Race paused",
            )
        }

        if (isNewRainAlert) {
            return PlaybackStepOutcome(
                nextPhase = phase.copy(
                    currentIndex = nextIndex,
                    isPaused = true,
                    pauseReason = "RAIN ALERT",
                    handledAlertKeys = updatedAlertKeys,
                ),
                shouldPause = true,
                bannerMessage = "Weather Alert: $rainText — Race paused",
            )
        }

        return PlaybackStepOutcome(
            nextPhase = phase.copy(
                currentIndex = nextIndex,
                handledAlertKeys = updatedAlertKeys,
                pauseReason = null,
            ),
            shouldPause = false,
        )
    }
}
