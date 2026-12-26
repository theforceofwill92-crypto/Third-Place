package com.example.viewmodel

import com.example.engine.EnduranceSimulationEngine
import com.example.engine.FormulaRaceEngine
import com.example.engine.FullRaceSimulationOutput
import com.example.engine.MotoGpRaceEngine
import com.example.engine.RallySimulationEngine
import com.example.engine.StockCarSimulationEngine
import com.example.model.*

internal object SpecialFormatHelper {
    fun tryStartDisciplineRace(
        current: LeagueState,
        track: Track,
        roundNumber: Int,
        quali: List<QualifyingEntry>,
        remainingActive: Int,
        instantFinish: Boolean,
    ): Pair<LiveRacePhase?, FullRaceSimulationOutput?> {
        val isFinale = remainingActive == 1
        return when (current.discipline) {
            Discipline.RALLY -> if (instantFinish) {
                val wk = RallySimulationEngine.simulateInstantRally(track, roundNumber, current.teams, current.drivers, current.settings)
                null to RallySimulationEngine.buildFinalOutput(wk, current.season, roundNumber, track, quali, current.settings, isFinale)
            } else LiveRacePhase.RallyRunning(track, RallySimulationEngine.createWeekend(track, roundNumber, current.teams, current.drivers)) to null
            Discipline.ENDURANCE -> if (instantFinish) {
                val wk = EnduranceSimulationEngine.simulateInstantEndurance(current, track, roundNumber)
                null to EnduranceSimulationEngine.buildFinalOutput(wk, current.season, roundNumber, track, current.drivers, quali, current.settings, isFinale)
            } else LiveRacePhase.EnduranceRunning(track, EnduranceSimulationEngine.createWeekend(current, track, roundNumber)) to null
            Discipline.STOCK_CAR -> if (instantFinish) {
                val wk = StockCarSimulationEngine.simulateInstantStockCar(current, track, roundNumber, quali)
                null to StockCarSimulationEngine.buildFinalOutput(wk, current.season, roundNumber, track, quali, current.settings, isFinale)
            } else LiveRacePhase.StockCarRunning(track, StockCarSimulationEngine.createWeekend(current, track, roundNumber, quali)) to null
            Discipline.MOTO_GP -> if (instantFinish) {
                val wk = MotoGpRaceEngine.simulateInstant(current, track, roundNumber, quali)
                null to MotoGpRaceEngine.buildFinalOutput(wk, current.season, roundNumber, track, quali, current.settings, isFinale)
            } else LiveRacePhase.MotoGpRunning(track, MotoGpRaceEngine.createWeekend(current, track, roundNumber, quali)) to null
            Discipline.FORMULA -> if (instantFinish) {
                val wk = FormulaRaceEngine.simulateInstant(current, track, roundNumber)
                null to FormulaRaceEngine.buildFinalOutput(wk, current.season, roundNumber, track, current.settings, isFinale)
            } else LiveRacePhase.FormulaRunning(track, FormulaRaceEngine.createWeekend(current, track, roundNumber, startInQuali = false)) to null
        }
    }

    fun finishRallyInstant(phase: LiveRacePhase.RallyRunning, league: LeagueState): FullRaceSimulationOutput {
        var wk = phase.weekend
        var guard = 0
        while (!wk.isComplete && guard < 40) {
            guard++
            wk = if (wk.serviceParkOpen) RallySimulationEngine.applyServicePark(wk, emptyMap()) else RallySimulationEngine.simulateNextStage(wk, phase.track, league.teams, league.drivers, league.settings)
        }
        val rem = league.calendar.drop(league.currentRoundIndex).count { !it.isCancelled }
        return RallySimulationEngine.buildFinalOutput(wk, league.season, league.activeRoundNumber, phase.track, league.pendingQualifying, league.settings, rem == 1)
    }

    fun finishEnduranceInstant(phase: LiveRacePhase.EnduranceRunning, league: LeagueState): FullRaceSimulationOutput {
        var wk = phase.weekend
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = EnduranceSimulationEngine.advanceTick(wk, phase.track, league.settings, stepMinutes = 30, seed = wk.roundNumber * 97L + guard * 19L)
        }
        val rem = league.calendar.drop(league.currentRoundIndex).count { !it.isCancelled }
        return EnduranceSimulationEngine.buildFinalOutput(wk, league.season, league.activeRoundNumber, phase.track, league.drivers, league.pendingQualifying, league.settings, rem == 1)
    }

    fun finishStockCarInstant(phase: LiveRacePhase.StockCarRunning, league: LeagueState): FullRaceSimulationOutput {
        var wk = phase.weekend
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = if (wk.cautionPendingChooseCone) StockCarSimulationEngine.executeChooseConeRestart(wk, league.drivers, seed = wk.roundNumber * 53L + guard * 7L) else StockCarSimulationEngine.advanceLaps(wk, phase.track, league, stepLaps = 15, seed = wk.roundNumber * 71L + guard * 11L)
        }
        val rem = league.calendar.drop(league.currentRoundIndex).count { !it.isCancelled }
        return StockCarSimulationEngine.buildFinalOutput(wk, league.season, league.activeRoundNumber, phase.track, league.pendingQualifying, league.settings, rem == 1)
    }

    fun finishMotoGpInstant(phase: LiveRacePhase.MotoGpRunning, league: LeagueState): FullRaceSimulationOutput {
        var wk = phase.weekend
        var guard = 0
        while (!wk.isComplete && guard < 80) {
            guard++
            wk = MotoGpRaceEngine.advanceLaps(wk, phase.track, league, stepLaps = 5, seed = wk.roundNumber * 67L + guard * 13L)
        }
        val rem = league.calendar.drop(league.currentRoundIndex).count { !it.isCancelled }
        return MotoGpRaceEngine.buildFinalOutput(wk, league.season, league.activeRoundNumber, phase.track, league.pendingQualifying, league.settings, rem == 1)
    }

    fun finishFormulaInstant(phase: LiveRacePhase.FormulaRunning, league: LeagueState): FullRaceSimulationOutput {
        var wk = if (phase.weekend.isQualifyingPhase) FormulaRaceEngine.startRaceFromQualifying(phase.weekend) else phase.weekend
        var guard = 0
        while (!wk.isComplete && guard < 120) {
            guard++
            wk = FormulaRaceEngine.advanceLaps(wk, phase.track, league, stepLaps = 6, seed = wk.roundNumber * 83L + guard * 17L)
        }
        val rem = league.calendar.drop(league.currentRoundIndex).count { !it.isCancelled }
        return FormulaRaceEngine.buildFinalOutput(wk, league.season, league.activeRoundNumber, phase.track, league.settings, rem == 1)
    }
}
