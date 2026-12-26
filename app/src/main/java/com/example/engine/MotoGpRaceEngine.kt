package com.example.engine

import com.example.model.*
import kotlin.random.Random

/**
 * MotoGP dedicated race-weekend engine:
 * - Qualifying slipstream tow hunting with blocking / steward grid-drop risk
 * - Long Lap Penalty Loop (+2.8 to +3.6s on track; +7.0s double conversion if unserved at flag)
 * - Flag-to-Flag spare-bike swaps (~11-14s) when wetness crosses 30% wet / 25% dry or White Flag declared
 */
object MotoGpRaceEngine {

    fun createWeekend(
        league: LeagueState,
        track: Track,
        roundNumber: Int,
        qualifying: List<QualifyingEntry>,
        seed: Long = System.currentTimeMillis() + roundNumber * 43L,
    ): MotoGpWeekendState {
        val rng = Random(seed)
        val teamMap = league.teams.associateBy { it.id }
        val activeDrivers = MotoGpEngine.buildActiveGridWithSubstitutes(league)
            .filter { it.teamId != null && teamMap.containsKey(it.teamId) }
        val sortedByPace = activeDrivers.sortedByDescending { it.pace }
        val driverMap = activeDrivers.associateBy { it.id }

        val ordered = if (qualifying.isNotEmpty()) {
            qualifying.mapNotNull { q -> driverMap[q.driverId] }
        } else sortedByPace

        val towIncidents = mutableListOf<String>()
        val towEvents = mutableListOf<RaceLogEntry>()
        val riders = ordered.mapIndexed { idx, d ->
            val team = teamMap[d.teamId]!!
            val huntsTow = idx >= (ordered.size / 2) && rng.nextDouble() < 0.45
            val fastPartner = if (huntsTow) sortedByPace.take(5).randomOrNull(rng) else null
            val blocked = huntsTow && fastPartner != null && rng.nextDouble() < 0.28
            if (blocked && fastPartner != null) {
                towIncidents.add(d.code)
                towEvents.add(
                    RaceLogEntry(
                        id = "mgp_tow_${d.id}_$roundNumber",
                        lap = 0,
                        flag = TrackFlag.YELLOW,
                        headline = "Quali Tow Block: ${d.code}",
                        detail = "Cruised on racing line hunting ${fastPartner.code}'s slipstream — Steward grid-drop queued.",
                        accentType = "WARN",
                    ),
                )
            }
            val startWet = track.primaryWeather == WeatherCondition.RAIN || track.primaryWeather == WeatherCondition.STORM
            MotoGpRiderStatus(
                driverId = d.id,
                teamId = team.id,
                driverCode = d.code,
                driverName = d.fullName,
                teamColorHex = team.primaryColorHex,
                activeBikeSetup = if (startWet) MotoGpBikeSetup.WET else MotoGpBikeSetup.DRY,
                qualifyingTowPartnerId = fastPartner?.id,
                qualifyingTowPartnerCode = fastPartner?.code,
                towRiskTriggered = blocked,
                totalSeconds = idx * 0.22 + (if (fastPartner != null && !blocked) -0.18 else 0.0),
            )
        }
        val initialWetness = when (track.primaryWeather) {
            WeatherCondition.STORM -> 80
            WeatherCondition.RAIN -> 55
            WeatherCondition.DAMP -> 28
            else -> 5
        }
        val intro = RaceLogEntry(
            id = "mgp_start_$roundNumber",
            lap = 1,
            flag = TrackFlag.GREEN,
            headline = "Lights Out: ${track.name} (${track.laps} Laps)",
            detail = "MotoGP grid ready • Long Lap Loop armed • Wetness $initialWetness%.",
            accentType = "CYAN",
        )
        return MotoGpWeekendState(
            roundNumber = roundNumber,
            trackId = track.id,
            trackName = track.name,
            totalLaps = track.laps.coerceAtLeast(12),
            trackWetnessPct = initialWetness,
            whiteFlagDeclared = initialWetness >= 22,
            riders = riders,
            qualifyingTowIncidents = towIncidents,
            lastEvents = (listOf(intro) + towEvents).take(14),
        )
    }

    fun toggleWhiteFlag(weekend: MotoGpWeekendState): MotoGpWeekendState {
        val next = !weekend.whiteFlagDeclared
        val log = RaceLogEntry(
            id = "mgp_wf_${weekend.currentLap}_$next",
            lap = weekend.currentLap.coerceAtLeast(1),
            flag = if (next) TrackFlag.YELLOW else TrackFlag.GREEN,
            headline = if (next) "White Flag Declared: Flag-to-Flag Open" else "White Flag Withdrawn",
            detail = if (next) "Riders may enter pit lane for spare-bike swaps (~11–14s)." else "Standard bike rules restored.",
            accentType = if (next) "WARN" else "CYAN",
        )
        return weekend.copy(
            whiteFlagDeclared = next,
            lastEvents = (listOf(log) + weekend.lastEvents).take(14),
        )
    }

    fun advanceLaps(
        weekend: MotoGpWeekendState,
        track: Track,
        league: LeagueState,
        stepLaps: Int = 3,
        seed: Long = System.currentTimeMillis() + weekend.currentLap * 23L,
    ): MotoGpWeekendState {
        if (weekend.isComplete) return weekend
        var wk = weekend
        val rng = Random(seed)
        val dMap = league.drivers.associateBy { it.id }
        val tMap = league.teams.associateBy { it.id }

        repeat(stepLaps) {
            if (wk.isComplete) return wk
            val nextLap = wk.currentLap + 1
            val events = mutableListOf<RaceLogEntry>()
            val wetnessDrift = when {
                track.primaryWeather == WeatherCondition.STORM -> rng.nextInt(-2, 6)
                track.primaryWeather == WeatherCondition.RAIN -> rng.nextInt(-5, 6)
                track.primaryWeather == WeatherCondition.DAMP -> rng.nextInt(-6, 8)
                else -> if (rng.nextDouble() < 0.22) rng.nextInt(4, 14) else rng.nextInt(-3, 2)
            }
            val newWetness = (wk.trackWetnessPct + wetnessDrift).coerceIn(0, 100)
            val whiteFlagNow = wk.whiteFlagDeclared || newWetness >= 26
            val wantWetBike = newWetness >= 30
            val wantDryBike = newWetness < 25

            val updatedRiders = wk.riders.map { r ->
                if (r.retired) return@map r
                val d = dMap[r.driverId]
                val t = tMap[r.teamId]
                var setup = r.activeBikeSetup
                var swaps = r.flagToFlagSwapCount
                var llpPending = r.longLapPenaltiesPending
                var llpServed = r.longLapServedCount
                var callout: String? = null
                var extraSec = 0.0

                val shouldSwapToWet = whiteFlagNow && wantWetBike && setup == MotoGpBikeSetup.DRY && rng.nextDouble() < 0.65
                val shouldSwapToDry = whiteFlagNow && wantDryBike && setup == MotoGpBikeSetup.WET && rng.nextDouble() < 0.65
                if (shouldSwapToWet || shouldSwapToDry) {
                    setup = if (shouldSwapToWet) MotoGpBikeSetup.WET else MotoGpBikeSetup.DRY
                    swaps += 1
                    extraSec += rng.nextDouble(11.0, 14.0)
                    callout = "BIKE SWAP -> ${setup.label}"
                    events.add(
                        RaceLogEntry(
                            id = "mgp_swap_${r.driverId}_$nextLap",
                            lap = nextLap,
                            flag = TrackFlag.GREEN,
                            headline = "Flag-to-Flag Swap: ${r.driverCode}",
                            detail = "Jumped onto spare ${setup.label} bike in ${String.format("%.1f", extraSec)}s.",
                            accentType = "CYAN",
                        ),
                    )
                }

                if (llpPending > 0 && nextLap < wk.totalLaps) {
                    llpPending -= 1
                    llpServed += 1
                    val llpLoss = rng.nextDouble(2.8, 3.6)
                    extraSec += llpLoss
                    callout = "SERVED LONG LAP (+${String.format("%.1f", llpLoss)}s)"
                    events.add(
                        RaceLogEntry(
                            id = "mgp_llp_s_${r.driverId}_$nextLap",
                            lap = nextLap,
                            flag = TrackFlag.YELLOW,
                            headline = "Serve Long Lap: ${r.driverCode}",
                            detail = "Looped outer tarmac (+${String.format("%.1f", llpLoss)}s lost on track).",
                            accentType = "WARN",
                        ),
                    )
                } else if (llpPending < 2 && (d?.aggression ?: 75) >= 78 && rng.nextDouble() < 0.032) {
                    llpPending += 1
                    callout = "LLP ISSUED"
                    events.add(
                        RaceLogEntry(
                            id = "mgp_llp_i_${r.driverId}_$nextLap",
                            lap = nextLap,
                            flag = TrackFlag.YELLOW,
                            headline = "Long Lap Penalty: ${r.driverCode}",
                            detail = "Track-limits/contact strike — must loop Long Lap zone ($llpPending pending).",
                            accentType = "WARN",
                        ),
                    )
                }

                val wrongBikePenalty = when {
                    newWetness >= 30 && setup == MotoGpBikeSetup.DRY -> (newWetness - 25) * 0.14
                    newWetness < 20 && setup == MotoGpBikeSetup.WET -> (22 - newWetness) * 0.12
                    else -> 0.0
                }
                val paceScore = ((d?.pace ?: 80) * 0.52 + (t?.powerUnit ?: 80) * 0.25 + (t?.chassis ?: 80) * 0.23)
                val wetBonus = if (newWetness >= 30) ((d?.wetSkill ?: 78) - 78) * 0.05 else 0.0
                val tireLife = (r.tireLifePct - if (setup == MotoGpBikeSetup.WET && newWetness < 22) 6 else 3).coerceAtLeast(15)
                val lapSec = track.baseLapSeconds.coerceIn(72.0, 130.0) + (90.0 - paceScore) * 0.08 + wrongBikePenalty - wetBonus + (100 - tireLife) * 0.015 + rng.nextDouble(-0.45, 0.55)
                val crashed = newWetness >= 35 && setup == MotoGpBikeSetup.DRY && rng.nextDouble() < 0.025
                r.copy(
                    activeBikeSetup = setup,
                    flagToFlagSwapCount = swaps,
                    longLapPenaltiesPending = llpPending,
                    longLapServedCount = llpServed,
                    lapsCompleted = nextLap,
                    totalSeconds = r.totalSeconds + lapSec + extraSec,
                    tireLifePct = if (shouldSwapToWet || shouldSwapToDry) 100 else tireLife,
                    recentLaps = (r.recentLaps + LapTelemetryPoint(nextLap, tireLife, lapSec)).takeLast(10),
                    retired = crashed,
                    dnfReason = if (crashed) "High-Side Wet Crash" else null,
                    lastCallout = callout,
                )
            }

            val done = nextLap >= wk.totalLaps
            val finalizedRiders = if (done) {
                updatedRiders.map { r ->
                    if (!r.retired && r.longLapPenaltiesPending > 0) {
                        val conv = r.longLapPenaltiesPending * 7.0
                        events.add(RaceLogEntry("mgp_llp_c_${r.driverId}", nextLap, TrackFlag.YELLOW, "Unserved LLP: ${r.driverCode}", "+${conv.toInt()}s double Long Lap equivalent applied at flag.", "WARN"))
                        r.copy(penaltySeconds = r.penaltySeconds + conv, longLapPenaltiesPending = 0)
                    } else r
                }
            } else updatedRiders

            wk = wk.copy(
                currentLap = nextLap,
                trackWetnessPct = newWetness,
                whiteFlagDeclared = whiteFlagNow,
                riders = finalizedRiders,
                isComplete = done,
                lastEvents = (events + wk.lastEvents).take(14),
            )
        }
        return wk
    }

    fun simulateInstant(league: LeagueState, track: Track, roundNumber: Int, qualifying: List<QualifyingEntry>): MotoGpWeekendState {
        var wk = createWeekend(league, track, roundNumber, qualifying)
        var guard = 0
        while (!wk.isComplete && guard < 80) {
            guard++
            wk = advanceLaps(wk, track, league, stepLaps = 5, seed = roundNumber * 67L + guard * 13L)
        }
        return wk
    }

    fun buildFinalOutput(
        weekend: MotoGpWeekendState,
        season: Int,
        roundNumber: Int,
        track: Track,
        qualifying: List<QualifyingEntry>,
        settings: LeagueSettings,
        isFinale: Boolean,
    ): FullRaceSimulationOutput {
        val sorted = weekend.riders.sortedWith(compareByDescending<MotoGpRiderStatus> { !it.retired }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds + it.penaltySeconds })
        val pts = settings.pointsPreset.distribution
        val mult = if (isFinale && settings.doublePointsFinale) 2 else 1
        val results = sorted.mapIndexed { idx, r ->
            DriverRaceResult(
                driverId = r.driverId, teamId = r.teamId,
                startPosition = idx + 1, finishPosition = idx + 1,
                rawTotalSeconds = r.totalSeconds, penaltySeconds = r.penaltySeconds,
                finalPosition = idx + 1, lapsCompleted = r.lapsCompleted,
                pits = r.flagToFlagSwapCount, bestLapSeconds = r.recentLaps.minOfOrNull { it.lapTimeSeconds } ?: 0.0,
                pointsAwarded = if (!r.retired) pts.getOrElse(idx) { 0 } * mult else 0,
                fastestLap = idx == 0, status = if (r.retired) "DNF" else "FIN",
                dnfReason = r.dnfReason, positionsGained = 0,
                finalCompound = if (r.activeBikeSetup == MotoGpBikeSetup.WET) TireCompound.WET else TireCompound.MEDIUM,
            )
        }
        return FullRaceSimulationOutput(
            snapshots = emptyList(),
            result = RaceResult(
                roundNumber = roundNumber, trackId = track.id, trackName = track.name, season = season,
                weather = if (weekend.trackWetnessPct >= 30) WeatherCondition.RAIN else WeatherCondition.CLEAR,
                safetyCarCount = 0, redFlagCount = 0,
                poleDriverId = results.firstOrNull()?.driverId ?: "", fastestLapDriverId = results.firstOrNull()?.driverId ?: "",
                qualifying = qualifying, results = results, events = weekend.lastEvents,
                isDoublePoints = isFinale && settings.doublePointsFinale,
            ),
            generatedIncidents = emptyList(),
        )
    }
}
