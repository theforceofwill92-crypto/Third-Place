package com.example.engine

import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.model.RaceLogEntry
import com.example.model.RaceSnapshot
import com.example.model.TrackFlag
import kotlin.math.max

/**
 * Live Race Director intervention engine for deploying VSC, Safety Car, Red Flag,
 * or returning the circuit to Green Flag racing mid-simulation.
 */
object RaceDirectorEngine {

    fun deployFlag(
        snapshots: List<RaceSnapshot>,
        fromIndex: Int,
        flag: TrackFlag,
    ): List<RaceSnapshot> {
        if (fromIndex !in snapshots.indices) return snapshots
        val duration = when (flag) {
            TrackFlag.RED -> 2
            TrackFlag.SC -> 4
            TrackFlag.VSC -> 3
            TrackFlag.YELLOW -> 2
            TrackFlag.GREEN -> 0
        }
        val (headline, detail, accent) = when (flag) {
            TrackFlag.RED -> Triple(
                "RACE DIRECTOR: RED FLAG",
                "Session suspended — pack returns to pit lane for free tire change.",
                "DANGER",
            )
            TrackFlag.SC -> Triple(
                "RACE DIRECTOR: SAFETY CAR DEPLOYED",
                "Field bunched behind Bernd's safety car for restart drama.",
                "WARN",
            )
            TrackFlag.VSC -> Triple(
                "RACE DIRECTOR: VIRTUAL SAFETY CAR",
                "Delta speed limit active across all sectors.",
                "WARN",
            )
            TrackFlag.YELLOW -> Triple(
                "RACE DIRECTOR: LOCAL YELLOW",
                "Overtaking prohibited through incident zone.",
                "WARN",
            )
            TrackFlag.GREEN -> Triple(
                "RACE DIRECTOR: GREEN FLAG",
                "Track clear — racing resumes immediately!",
                "GOOD",
            )
        }

        val endNeutral = (fromIndex + duration).coerceAtMost(snapshots.size)
        return snapshots.mapIndexed { idx, snap ->
            when {
                idx < fromIndex -> snap
                flag == TrackFlag.GREEN -> {
                    val events = if (idx == fromIndex) {
                        listOf(logEntry(snap.lap, flag, headline, detail, accent)) + snap.latestEvents
                    } else snap.latestEvents
                    snap.copy(trackFlag = TrackFlag.GREEN, latestEvents = events)
                }
                idx < endNeutral -> {
                    val adjustedStandings = neutralizeStandings(snap, flag, idx == fromIndex)
                    val events = if (idx == fromIndex) {
                        listOf(logEntry(snap.lap, flag, headline, detail, accent)) + snap.latestEvents
                    } else snap.latestEvents
                    snap.copy(
                        trackFlag = flag,
                        standings = adjustedStandings,
                        latestEvents = events,
                    )
                }
                idx == endNeutral -> {
                    val restartLog = logEntry(
                        snap.lap,
                        TrackFlag.GREEN,
                        "GREEN FLAG • RESTART",
                        "Race Director clears ${flag.label} — battle resumes!",
                        "GOOD",
                    )
                    val bunched = if (flag == TrackFlag.SC || flag == TrackFlag.RED) {
                        compactGaps(snap, 0.72)
                    } else snap.standings
                    snap.copy(
                        trackFlag = TrackFlag.GREEN,
                        standings = bunched,
                        latestEvents = listOf(restartLog) + snap.latestEvents,
                    )
                }
                flag == TrackFlag.SC || flag == TrackFlag.RED -> {
                    // Carry tighter restart gaps smoothly across the remaining laps
                    val fade = ((idx - endNeutral) * 0.14).coerceAtMost(1.0)
                    val adjusted = snap.standings.mapIndexed { posIdx, car ->
                        if (car.status == "DNF" || car.status == "DSQ" || posIdx == 0) car
                        else {
                            val bunchedTarget = posIdx * 0.9
                            val blendedGap = bunchedTarget + (car.gapSeconds - bunchedTarget) * fade
                            val prev = if (posIdx == 1) 0.0 else (posIdx - 1) * 0.9 + (snap.standings[posIdx - 1].gapSeconds - (posIdx - 1) * 0.9) * fade
                            val tireGain = if (flag == TrackFlag.RED) 32 else 4
                            car.copy(
                                gapSeconds = max(0.0, blendedGap),
                                intervalSeconds = max(0.1, blendedGap - prev),
                                tireLifePct = (car.tireLifePct + tireGain).coerceIn(5, 100),
                            )
                        }
                    }
                    snap.copy(standings = adjusted)
                }
                else -> snap
            }
        }
    }

    private fun neutralizeStandings(
        snap: RaceSnapshot,
        flag: TrackFlag,
        isInitialLap: Boolean,
    ) = when (flag) {
        TrackFlag.RED -> compactGaps(snap, 0.40, tireLifeGainPct = if (isInitialLap) 32 else 0)
        TrackFlag.SC -> compactGaps(snap, 0.65, tireLifeGainPct = 3)
        TrackFlag.VSC -> snap.standings.map { car ->
            if (car.status == "DNF" || car.status == "DSQ") car
            else car.copy(tireLifePct = (car.tireLifePct + 2).coerceIn(5, 100))
        }
        else -> snap.standings
    }

    private fun compactGaps(
        snap: RaceSnapshot,
        stepSeconds: Double,
        tireLifeGainPct: Int = 0,
    ) = snap.standings.mapIndexed { idx, car ->
        if (car.status == "DNF" || car.status == "DSQ") car
        else {
            val gap = if (idx == 0) 0.0 else idx * stepSeconds
            val interval = if (idx == 0) 0.0 else stepSeconds
            car.copy(
                gapSeconds = gap,
                intervalSeconds = interval,
                tireLifePct = (car.tireLifePct + tireLifeGainPct).coerceIn(5, 100),
            )
        }
    }

    fun applyFlagSentiment(state: LeagueState, flag: TrackFlag, lap: Int): LeagueState {
        val nextWx = state.nextTrack?.primaryWeather
        val isDry = nextWx == com.example.model.WeatherCondition.CLEAR || nextWx == com.example.model.WeatherCondition.CLOUDY
        val (fanDelta, repDelta, oemDelta) = when (flag) {
            TrackFlag.RED -> if (isDry) Triple(-2, -4, -3) else Triple(3, 0, -1)
            TrackFlag.SC -> if (isDry && lap >= 4) Triple(3, -1, -1) else Triple(2, 0, -1)
            TrackFlag.VSC -> Triple(0, 1, 1)
            TrackFlag.YELLOW -> Triple(0, 0, 0)
            TrackFlag.GREEN -> Triple(1, 0, 0)
        }
        if (fanDelta == 0 && repDelta == 0 && oemDelta == 0) return state
        val news = if (flag == TrackFlag.RED || flag == TrackFlag.SC) {
            PaddockNewsItem(
                id = "news_rd_${flag.name}_${System.currentTimeMillis()}",
                roundNumber = state.activeRoundNumber,
                season = state.season,
                category = "RACE CONTROL",
                title = "Live ${flag.label} Deployed (Lap $lap)",
                body = if (flag == TrackFlag.RED && isDry) {
                    "Teams criticized the dry-weather Red Flag suspension, sparking paddock debate."
                } else {
                    "Director intervened during live race playback, reshaping strategy and restart drama."
                },
                highlightColor = if (flag == TrackFlag.RED) "RED" else "AMBER",
            )
        } else null
        return state.copy(
            fanInterest = (state.fanInterest + fanDelta).coerceIn(35, 100),
            commissionerReputation = (state.commissionerReputation + repDelta).coerceIn(10, 100),
            manufacturerSupport = (state.manufacturerSupport + oemDelta).coerceIn(35, 100),
            newsFeed = if (news != null) (listOf(news) + state.newsFeed).take(30) else state.newsFeed,
            lastSavedTimestamp = System.currentTimeMillis(),
        )
    }

    private fun logEntry(
        lap: Int,
        flag: TrackFlag,
        headline: String,
        detail: String,
        accent: String,
    ) = RaceLogEntry(
        id = "rd_flag_${flag.name}_${lap}_${System.nanoTime()}",
        lap = lap,
        flag = flag,
        headline = headline,
        detail = detail,
        accentType = accent,
    )
}
