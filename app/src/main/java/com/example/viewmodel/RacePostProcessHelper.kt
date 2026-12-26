package com.example.viewmodel

import com.example.engine.FeederSimulator
import com.example.engine.FullRaceSimulationOutput
import com.example.engine.LeagueEngine
import com.example.engine.MediaAndSillySeasonEngine
import com.example.engine.PressConferenceEngine
import com.example.engine.RivalryEngine
import com.example.model.LeagueState
import com.example.model.RichCrisisScenario
import com.example.model.StewardRulingType

internal object RacePostProcessHelper {
    data class PostProcessResult(
        val state: LeagueState,
        val rolledCrisis: RichCrisisScenario?,
        val triggeredPressConference: Boolean,
    )

    fun finalize(
        preState: LeagueState,
        output: FullRaceSimulationOutput,
        liveIncidentRulings: Map<String, StewardRulingType>,
    ): PostProcessResult {
        val preRep = preState.commissionerReputation
        var committed = LeagueEngine.commitRaceResult(preState, output.result, output.generatedIncidents, output.injuredRiderRounds)
        if (liveIncidentRulings.isNotEmpty()) {
            liveIncidentRulings.forEach { (incId, ruling) -> committed = LeagueEngine.applyStewardRuling(committed, incId, ruling) }
            committed = committed.copy(commissionerReputation = preRep)
        }
        committed = RivalryEngine.applyPostRaceRivalries(
            committed,
            output.result.results,
            output.rivalryEvents,
            output.hadBoilingClash,
            output.rivalryFanBonusPct,
        )
        committed = com.example.engine.DriverEcosystem.applyPostRaceTeamOrders(
            committed,
            output.teamOrderMoraleDeltas,
            output.teamOrderControversy,
            output.teamOrderLogs,
            output.hadTeamOrderDefiance,
        )
        committed = com.example.engine.DriverEcosystem.ensureRosterEcosystem(committed)
        val racedTrack = preState.calendar.find { it.id == output.result.trackId }
        if (racedTrack != null) {
            val isCj = com.example.engine.CrownJewelEngine.isCrownJewelTrack(racedTrack)
            committed = com.example.engine.CrownJewelEngine.recordCrownJewelWinnerIfApplicable(committed, racedTrack, output.result)
            committed = com.example.engine.TreasuryEconomyEngine.recordPostRaceCashflow(committed, racedTrack, output.result.roundNumber, isCj)
        }
        committed = com.example.engine.DevelopmentEngine.processBetweenRoundUpgrades(committed)
        committed = FeederSimulator.simulateWeekendSupportRaces(committed)
        committed = MediaAndSillySeasonEngine.processBetweenRoundSillySeason(committed)
        val (withCrisis, rolled) = MediaAndSillySeasonEngine.triggerBetweenRoundCrisisIfRolled(committed)
        val pressConf = PressConferenceEngine.buildIfTriggered(
            withCrisis,
            output.result,
            output.generatedIncidents,
            output.hadBoilingClash,
            output.hadWeatherGambleUpset,
        )
        val snap = com.example.engine.AnalyticsEngine.captureRoundSnapshot(
            withCrisis,
            output.result.roundNumber,
            output.result.trackName,
        )
        val finalState = withCrisis.copy(
            commercial = withCrisis.commercial.copy(
                pendingPressConference = pressConf ?: withCrisis.commercial.pendingPressConference,
                roundSnapshots = withCrisis.commercial.roundSnapshots + snap,
            ),
        )
        return PostProcessResult(finalState, rolled, pressConf != null)
    }
}
