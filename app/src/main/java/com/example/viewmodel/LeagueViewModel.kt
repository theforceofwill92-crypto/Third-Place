package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomStarterSeries
import com.example.data.SeriesFactory
import com.example.data.StarterDatabase
import com.example.engine.*
import com.example.model.*
import com.example.repository.LeagueRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LeagueViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LeagueRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(LeagueUiState())
    val uiState: StateFlow<LeagueUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var activeSimOutput: FullRaceSimulationOutput? = null
    private val liveIncidentRulings = mutableMapOf<String, StewardRulingType>()

    init {
        viewModelScope.launch {
            val existing = repository.loadExisting()
            val slots = repository.listSlots()
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        isLoading = false, hasActiveSave = true, showSetupModal = false, league = existing,
                        liveRacePhase = if (existing.pendingQualifying.isNotEmpty()) LiveRacePhase.QualifyingReady else LiveRacePhase.Idle,
                        saveSizeBytes = repository.getSaveFileSizeBytes(), saveSlots = slots,
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false, hasActiveSave = false, showSetupModal = true, saveSizeBytes = 0L, saveSlots = slots) }
            }
        }
    }

    fun selectTab(tab: PitwallTab) { _uiState.update { it.copy(selectedTab = tab) } }
    fun dismissBanner() { _uiState.update { it.copy(statusBannerMessage = null) } }
    fun showBanner(message: String) { _uiState.update { it.copy(statusBannerMessage = message) } }
    fun openSetupModal() { _uiState.update { it.copy(showSetupModal = true) } }
    fun dismissSetupModal() { if (_uiState.value.hasActiveSave) _uiState.update { it.copy(showSetupModal = false) } }

    fun startNewSeries(seriesName: String, discipline: Discipline, era: StartingEra, archetype: CommissionerArchetype) {
        playbackJob?.cancel(); activeSimOutput = null; liveIncidentRulings.clear()
        val targetSlot = _uiState.value.pendingNewSlotId ?: repository.getActiveSlotId()
        repository.setActiveSlotId(targetSlot)
        val fresh = SeriesFactory.createCustomSeries(seriesName, discipline, era, archetype)
        _uiState.update { it.copy(pendingNewSlotId = null, selectedTab = PitwallTab.HOME) }
        persistAndEmit(fresh, livePhase = LiveRacePhase.Idle, hasActiveSave = true, showSetupModal = false, message = "Launched ${fresh.settings.leagueName} in ${targetSlot.replace("_", " ").uppercase()}.")
    }

    fun advanceRound() {
        val current = _uiState.value.league
        if (current.seasonComplete || current.nextTrack == null) {
            advanceToNextSeason()
        } else {
            startLiveRace(instantFinish = true)
        }
    }

    fun runQualifying() {
        val current = _uiState.value.league; val track = current.nextTrack ?: return
        if (current.discipline == Discipline.FORMULA) {
            val wk = FormulaRaceEngine.createWeekend(current, track, current.activeRoundNumber, startInQuali = true)
            val updated = current.copy(pendingQualifying = wk.knockoutQualifying.finalGrid, lastSavedTimestamp = System.currentTimeMillis())
            persistAndEmit(updated, livePhase = LiveRacePhase.FormulaRunning(track, wk), message = "Q1/Q2/Q3 complete — Pole: ${wk.cars.firstOrNull()?.driverCode ?: "TBD"}.")
            return
        }
        val quali = RaceSimulationEngine.simulateQualifying(track, current.teams, current.drivers)
        val updated = current.copy(pendingQualifying = quali, lastSavedTimestamp = System.currentTimeMillis())
        persistAndEmit(updated, livePhase = LiveRacePhase.QualifyingReady, message = "Qualifying locked for ${track.name}. Pole: ${updated.drivers.find { it.id == quali.firstOrNull()?.driverId }?.code ?: "TBD"}.")
    }

    fun startLiveRace(instantFinish: Boolean = false) {
        val current = _uiState.value.league; val track = current.nextTrack ?: return
        val roundNumber = current.activeRoundNumber
        val quali = current.pendingQualifying.ifEmpty { RaceSimulationEngine.simulateQualifying(track, current.teams, current.drivers) }
        val remainingActive = current.calendar.drop(current.currentRoundIndex).count { !it.isCancelled }
        val (phase, instantOut) = SpecialFormatHelper.tryStartDisciplineRace(current, track, roundNumber, quali, remainingActive, instantFinish)
        if (instantOut != null) { finalizeSimulation(track, instantOut); return }
        if (phase != null) { _uiState.update { it.copy(selectedTab = PitwallTab.RACE, liveRacePhase = phase) }; return }
    }
    fun runNextRallyStage(action: RallyControlAction? = null) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.RallyRunning ?: return; val l = _uiState.value.league; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = RallySimulationEngine.simulateNextStage(p.weekend, p.track, l.teams, l.drivers, l.settings, action)), statusBannerMessage = action?.let { a -> "Rally Control: ${a.label}" } ?: it.statusBannerMessage) } }
    fun applyRallyServicePark(plans: Map<String, RallyServiceRepairPlan>) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.RallyRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = RallySimulationEngine.applyServicePark(p.weekend, plans)), statusBannerMessage = "Service Park complete — cleared for next loop!") } }
    fun finishRallyInstant() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.RallyRunning ?: return; finalizeSimulation(p.track, SpecialFormatHelper.finishRallyInstant(p, _uiState.value.league)) }
    fun advanceEnduranceTick(minutes: Int) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.EnduranceRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = EnduranceSimulationEngine.advanceTick(p.weekend, p.track, it.league.settings, stepMinutes = minutes))) } }
    fun deployEnduranceFlag(flag: EnduranceControlFlag) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.EnduranceRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = EnduranceSimulationEngine.deployControlFlag(p.weekend, flag)), statusBannerMessage = "Endurance Control: ${flag.label}") } }
    fun requestEnduranceService(teamId: String) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.EnduranceRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = EnduranceSimulationEngine.requestEarlyServiceAndSwap(p.weekend, teamId)), statusBannerMessage = "Pit Box: early driver swap & service queued.") } }
    fun finishEnduranceInstant() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.EnduranceRunning ?: return; finalizeSimulation(p.track, SpecialFormatHelper.finishEnduranceInstant(p, _uiState.value.league)) }
    fun advanceStockCar(laps: Int) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.StockCarRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = StockCarSimulationEngine.advanceLaps(p.weekend, p.track, it.league, stepLaps = laps))) } }
    fun deployStockCarFlag(flag: TrackFlag) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.StockCarRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = StockCarSimulationEngine.deployControlFlag(p.weekend, flag, it.league.drivers)), statusBannerMessage = "Stock Car Control: ${flag.label}") } }
    fun waveStockCarStageCaution() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.StockCarRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = StockCarSimulationEngine.waveStageCautionAndFreePassCheck(p.weekend, it.league.drivers)), statusBannerMessage = "Stage Caution / Free Pass Check executed.") } }
    fun executeStockCarRestart() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.StockCarRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = StockCarSimulationEngine.executeChooseConeRestart(p.weekend, it.league.drivers)), statusBannerMessage = "Green Flag — Choose-Cone restart underway!") } }
    fun finishStockCarInstant() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.StockCarRunning ?: return; finalizeSimulation(p.track, SpecialFormatHelper.finishStockCarInstant(p, _uiState.value.league)) }
    fun advanceMotoGp(laps: Int) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.MotoGpRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = MotoGpRaceEngine.advanceLaps(p.weekend, p.track, it.league, stepLaps = laps))) } }
    fun toggleMotoGpWhiteFlag() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.MotoGpRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = MotoGpRaceEngine.toggleWhiteFlag(p.weekend))) } }
    fun finishMotoGpInstant() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.MotoGpRunning ?: return; finalizeSimulation(p.track, SpecialFormatHelper.finishMotoGpInstant(p, _uiState.value.league)) }
    fun startFormulaFromQuali() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.FormulaRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = FormulaRaceEngine.startRaceFromQualifying(p.weekend))) } }
    fun advanceFormula(laps: Int) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.FormulaRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = FormulaRaceEngine.advanceLaps(p.weekend, p.track, it.league, stepLaps = laps))) } }
    fun deployFormulaFlag(flag: TrackFlag) { val p = _uiState.value.liveRacePhase as? LiveRacePhase.FormulaRunning ?: return; _uiState.update { it.copy(liveRacePhase = p.copy(weekend = FormulaRaceEngine.deployControlFlag(p.weekend, flag))) } }
    fun finishFormulaInstant() { val p = _uiState.value.liveRacePhase as? LiveRacePhase.FormulaRunning ?: return; finalizeSimulation(p.track, SpecialFormatHelper.finishFormulaInstant(p, _uiState.value.league)) }

    fun togglePauseLiveRace() {
        val phase = _uiState.value.liveRacePhase
        if (phase !is LiveRacePhase.Running || phase.activeLiveIncident != null) return
        val toggled = phase.copy(isPaused = !phase.isPaused, pauseReason = if (phase.isPaused) null else "MANUAL")
        _uiState.update { it.copy(liveRacePhase = toggled) }
        if (!toggled.isPaused) launchPlaybackLoop() else playbackJob?.cancel()
    }

    fun resolveLiveIncident(incidentId: String, ruling: StewardRulingType) {
        val phase = _uiState.value.liveRacePhase
        if (phase !is LiveRacePhase.Running) return
        val incident = phase.activeLiveIncident ?: return
        if (incident.id != incidentId) return
        liveIncidentRulings[incidentId] = ruling
        val updatedLeague = LeagueGovernanceEngine.applyLiveIncidentSentiment(_uiState.value.league, incident, ruling)
        val driverCode = updatedLeague.drivers.find { it.id == incident.driverId }?.code ?: "DRV"
        val updatedSnapshots = if (ruling == StewardRulingType.TIME_PENALTY_5S) {
            LeagueGovernanceEngine.applyTimePenaltyToSnapshots(
                phase.snapshots, phase.currentIndex, incident.driverId, 5.0, "STEWARDS: +5s Penalty ($driverCode)",
            )
        } else phase.snapshots
        val resumed = phase.copy(
            snapshots = updatedSnapshots,
            isPaused = false,
            pauseReason = null,
            activeLiveIncident = null,
            resolvedIncidentIds = phase.resolvedIncidentIds + incidentId,
        )
        persistAndEmit(updatedLeague, livePhase = resumed, message = "Stewards: ${ruling.label} ($driverCode) — Racing resumed.")
        launchPlaybackLoop()
    }

    fun setLiveRaceSpeed(multiplier: Int) {
        val phase = _uiState.value.liveRacePhase as? LiveRacePhase.Running ?: return
        _uiState.update { it.copy(liveRacePhase = phase.copy(speedMultiplier = multiplier.coerceIn(1, 10))) }
    }

    fun toggleAutoSteward() {
        val phase = _uiState.value.liveRacePhase as? LiveRacePhase.Running ?: return
        val enabled = !phase.autoStewardEnabled
        _uiState.update { it.copy(liveRacePhase = phase.copy(autoStewardEnabled = enabled), statusBannerMessage = if (enabled) "Auto-Steward ON — routine incidents & alerts auto-resolve." else "Auto-Steward OFF — pausing on Red Flag, Stewards & Rain.") }
    }

    fun deployLiveFlag(flag: TrackFlag) {
        val phase = _uiState.value.liveRacePhase as? LiveRacePhase.Running ?: return
        val updatedSnaps = RaceDirectorEngine.deployFlag(phase.snapshots, phase.currentIndex, flag)
        val updatedLeague = RaceDirectorEngine.applyFlagSentiment(_uiState.value.league, flag, phase.currentSnapshot.lap)
        activeSimOutput = activeSimOutput?.copy(snapshots = updatedSnaps)
        persistAndEmit(updatedLeague, livePhase = phase.copy(snapshots = updatedSnaps), message = "Race Director: ${flag.label} deployed.")
    }

    fun skipToChequeredFlag() {
        val phase = _uiState.value.liveRacePhase
        val output = activeSimOutput
        if (phase is LiveRacePhase.Running && output != null) {
            playbackJob?.cancel()
            finalizeSimulation(phase.track, output)
        }
    }

    fun acknowledgeFinishedRace() {
        _uiState.update {
            it.copy(liveRacePhase = if (it.league.pendingQualifying.isNotEmpty()) LiveRacePhase.QualifyingReady else LiveRacePhase.Idle)
        }
    }

    private fun launchPlaybackLoop() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                val phase = _uiState.value.liveRacePhase
                if (phase !is LiveRacePhase.Running || phase.isPaused) break
                delay(LiveRacePlaybackHelper.delayForSpeed(phase.speedMultiplier))
                val latestPhase = _uiState.value.liveRacePhase
                if (latestPhase !is LiveRacePhase.Running || latestPhase.isPaused) break
                val nextIndex = latestPhase.currentIndex + 1
                if (nextIndex >= latestPhase.snapshots.size) {
                    activeSimOutput?.let { finalizeSimulation(latestPhase.track, it) }
                    break
                }
                val step = LiveRacePlaybackHelper.evaluateStep(_uiState.value.league, latestPhase, nextIndex, liveIncidentRulings)
                _uiState.update {
                    it.copy(
                        league = step.updatedLeague ?: it.league,
                        liveRacePhase = step.nextPhase,
                        statusBannerMessage = step.bannerMessage ?: it.statusBannerMessage,
                    )
                }
                if (step.shouldPause) break
            }
        }
    }

    private fun finalizeSimulation(track: Track, output: FullRaceSimulationOutput) {
        val post = RacePostProcessHelper.finalize(_uiState.value.league, output, liveIncidentRulings)
        liveIncidentRulings.clear(); activeSimOutput = null
        val finishedPhase = LiveRacePhase.Finished(track, output.result, output.snapshots.lastOrNull(), output.generatedIncidents.size)
        val msg = if (post.rolledCrisis != null) "Checkered flag! Breaking Crisis: ${post.rolledCrisis.title}" else "Checkered flag! Official classification saved for ${track.name}."
        persistAndEmit(post.state, livePhase = finishedPhase, message = msg)
        val hasControversy = post.state.commercial.driverEcosystem.pendingTeamOrderControversy != null && !post.state.seasonComplete
        _uiState.update { it.copy(showSeasonRecapModal = post.state.seasonComplete, showTeamOrderControversyModal = hasControversy, showPressConferenceModal = !post.state.seasonComplete && !hasControversy && post.triggeredPressConference, showRichCrisisModal = !post.state.seasonComplete && !hasControversy && !post.triggeredPressConference && post.rolledCrisis != null) }
    }
    fun answerPressConference(option: PressConferenceOption, isLast: Boolean) { val n = PressConferenceEngine.applyAnswer(_uiState.value.league, option, isLast); if (isLast) _uiState.update { it.copy(showPressConferenceModal = false) }; persistAndEmit(n, message = "${option.stance.label} statement delivered.") }
    fun dismissPressConference() { _uiState.update { it.copy(showPressConferenceModal = false) } }

    fun ruleOnIncident(incidentId: String, ruling: StewardRulingType) =
        persistAndEmit(LeagueEngine.applyStewardRuling(_uiState.value.league, incidentId, ruling), message = "Steward ruling applied: ${ruling.label}.")

    fun resolveRegulation(regulationId: String, enact: Boolean) =
        persistAndEmit(LeagueEngine.resolveRegulation(_uiState.value.league, regulationId, enact), message = if (enact) "Regulation enacted into sporting code." else "Regulation vetoed by Commissioner.")

    fun proposeRegulation(template: NextSeasonRuleTemplate) {
        val prev = _uiState.value.league
        val next = RegulationEngine.proposeRegulation(prev, template)
        persistAndEmit(next, message = if (next.regulations.size > prev.regulations.size) "Proposed for ${prev.season + 1}: ${template.title}." else "${template.title} is already open for vote.")
    }

    fun applyTeamBop(teamId: String, ballastKg: Int, powerRestrictionPct: Int) {
        val next = RegulationEngine.applyTeamBop(_uiState.value.league, teamId, ballastKg, powerRestrictionPct)
        persistAndEmit(next, message = "BoP updated for ${next.teams.find { it.id == teamId }?.shortName ?: "team"}.")
    }

    fun autoBalanceBop() =
        persistAndEmit(RegulationEngine.autoBalanceBop(_uiState.value.league), message = "Grid-wide BoP parity directive applied.")

    fun resetAllBop() =
        persistAndEmit(RegulationEngine.resetAllBop(_uiState.value.league), message = "All BoP ballast and power cuts cleared.")

    fun issueCostCapSanction(teamId: String, sanction: CostCapSanction) {
        val next = RegulationEngine.issueCostCapSanction(_uiState.value.league, teamId, sanction)
        persistAndEmit(next, message = "${sanction.label} issued to ${next.teams.find { it.id == teamId }?.shortName ?: "team"}.")
    }

    fun resolveRichCrisis(crisisId: String, choiceId: String) {
        val next = MediaAndSillySeasonEngine.resolveRichCrisis(_uiState.value.league, crisisId, choiceId)
        _uiState.update { it.copy(showRichCrisisModal = false) }
        persistAndEmit(next, message = "Crisis response enacted across the paddock.")
    }

    fun deferRichCrisis() { _uiState.update { it.copy(showRichCrisisModal = false) } }
    fun openActiveRichCrisis() { if (_uiState.value.league.commercial.activeRichCrisisId != null) _uiState.update { it.copy(showRichCrisisModal = true) } }
    fun setDebugDrawerOpen(open: Boolean) { _uiState.update { it.copy(showDebugDrawer = open) } }
    fun setPaddockMenuOpen(open: Boolean) { _uiState.update { it.copy(showPaddockMenu = open) } }
    fun setFieldManualOpen(open: Boolean) { _uiState.update { it.copy(showFieldManualModal = open) } }
    fun setSaveManagerOpen(open: Boolean) { _uiState.update { it.copy(showSaveManagerModal = open) } }
    fun setBreakawayWarRoomOpen(open: Boolean) { _uiState.update { it.copy(showBreakawayWarRoom = open) } }
    fun performBreakawayAction(action: BreakawayAction) { val (n, m) = BreakawayEngine.performAction(_uiState.value.league, action); persistAndEmit(n, message = m) }
    fun openPreSeasonTesting() { persistAndEmit(PreSeasonTestingEngine.ensureSeeded(_uiState.value.league)); _uiState.update { it.copy(showPreSeasonTestingModal = true) } }
    fun dismissPreSeasonTesting() { _uiState.update { it.copy(showPreSeasonTestingModal = false) } }
    fun resolvePreSeasonInnovation(id: String, status: InnovationStatus) { persistAndEmit(PreSeasonTestingEngine.resolveInnovation(_uiState.value.league, id, status), message = "Tech Directive: ${status.label}.") }
    fun completePreSeasonTesting() { _uiState.update { it.copy(showPreSeasonTestingModal = false) }; persistAndEmit(PreSeasonTestingEngine.completeTesting(_uiState.value.league), message = "Pre-Season Testing complete — grid locked for Round 1!") }
    fun switchSaveSlot(slotId: String) {
        playbackJob?.cancel(); activeSimOutput = null; liveIncidentRulings.clear()
        viewModelScope.launch {
            val loaded = repository.loadExisting(slotId) ?: return@launch
            repository.setActiveSlotId(slotId)
            val slots = repository.listSlots()
            _uiState.update { it.copy(league = loaded, saveSlots = slots, saveSizeBytes = repository.getSaveFileSizeBytes(slotId), selectedTab = PitwallTab.HOME, liveRacePhase = if (loaded.pendingQualifying.isNotEmpty()) LiveRacePhase.QualifyingReady else LiveRacePhase.Idle, statusBannerMessage = "Switched to ${slotId.replace("_", " ").uppercase()}: ${loaded.settings.leagueName}.") }
        }
    }
    fun saveCurrentToSlot(slotId: String) = viewModelScope.launch { repository.save(_uiState.value.league, slotId); val slots = repository.listSlots(); _uiState.update { it.copy(saveSlots = slots, statusBannerMessage = "Saved copy to ${slotId.replace("_", " ").uppercase()}.") } }
    fun startNewSeriesInSlot(slotId: String) { _uiState.update { it.copy(pendingNewSlotId = slotId, showSetupModal = true) } }
    fun deleteSaveSlot(slotId: String) = viewModelScope.launch { repository.deleteSlot(slotId); val slots = repository.listSlots(); _uiState.update { it.copy(saveSlots = slots, statusBannerMessage = "Deleted ${slotId.replace("_", " ").uppercase()}.") } }
    fun injectTreasury() = persistAndEmit(CommissionerDebugEngine.injectTreasury(_uiState.value.league, 50.0), message = "Treasury boosted by +$50.0M.")
    fun forceWetNextRace() = persistAndEmit(CommissionerDebugEngine.forceWetNextRace(_uiState.value.league), message = "Storm forced for the next Grand Prix.")
    fun skipToSeasonFinale() = persistAndEmit(CommissionerDebugEngine.skipToSeasonFinale(_uiState.value.league), livePhase = LiveRacePhase.Idle, message = "Jumped directly to the Season Finale.")
    fun triggerDebugCrisis(crisisId: String) {
        persistAndEmit(CommissionerDebugEngine.triggerCrisisById(_uiState.value.league, crisisId), message = "Triggered paddock crisis scenario.")
        _uiState.update { it.copy(showRichCrisisModal = true, showDebugDrawer = false) }
    }
    fun replaceTrackVenue(oldTrackId: String, candidate: Track) = persistAndEmit(MediaAndSillySeasonEngine.replaceTrackVenue(_uiState.value.league, oldTrackId, candidate), message = "${candidate.name} added to calendar.")
    fun signBroadcastDeal(dealId: String) = persistAndEmit(MediaAndSillySeasonEngine.signBroadcastDeal(_uiState.value.league, dealId), message = "Broadcast rights contract signed.")
    fun signTitleSponsor(sponsorId: String) = persistAndEmit(MediaAndSillySeasonEngine.signTitleSponsor(_uiState.value.league, sponsorId), message = "Series title sponsorship signed.")
    fun promoteRookie(rookie: RookieProspect, teamId: String) = persistAndEmit(MediaAndSillySeasonEngine.promoteRookieToTeam(_uiState.value.league, rookie, teamId), message = "Promoted rookie ${rookie.fullName} to the grid!")
    fun updateSlThreshold(threshold: Int) = persistAndEmit(FeederSimulator.updateSuperLicenseThreshold(_uiState.value.league, threshold), message = "Super-License threshold set to $threshold pts.")
    fun toggleMandatoryFp1(enabled: Boolean) = persistAndEmit(FeederSimulator.toggleMandatoryRookieFp1(_uiState.value.league, enabled), message = if (enabled) "Mandatory Rookie FP1 enabled." else "Mandatory Rookie FP1 repealed.")
    fun updateScholarshipAmount(amountM: Double) = persistAndEmit(FeederSimulator.updateScholarshipGrantAmount(_uiState.value.league, amountM))
    fun awardScholarship(grantM: Double) { val (next, msg) = FeederSimulator.awardSeriesScholarship(_uiState.value.league, grantM); persistAndEmit(next, message = msg) }
    fun promoteProspect(prospectId: String, teamId: String) { val (next, msg) = FeederSimulator.promoteProspectToMainGrid(_uiState.value.league, prospectId, teamId); persistAndEmit(next, message = msg) }
    fun setExpansionSlots(slots: Int) = persistAndEmit(ExpansionAndSprintEngine.setExpansionSlotsOpen(_uiState.value.league, slots), message = "Expansion grid slots updated ($slots open).")
    fun acceptExpansionApplicant(id: String) { val (n, m) = ExpansionAndSprintEngine.acceptExpansionBid(_uiState.value.league, id); persistAndEmit(n, message = m) }
    fun draftExpansionDriver(teamId: String, drvId: String) { val (n, m) = ExpansionAndSprintEngine.draftDriverForExpansion(_uiState.value.league, teamId, drvId); persistAndEmit(n, message = m) }
    fun dismissExpansionDraft() = persistAndEmit(ExpansionAndSprintEngine.dismissDraftWindow(_uiState.value.league))
    fun createCustomTrack(n: String, c: String, l: TrackLayoutType, lp: Int, o: Int, w: Int, f: Double, add: Boolean) { val (nx, m) = ExpansionAndSprintEngine.createCustomTrack(_uiState.value.league, n, c, l, lp, o, w, f, add); persistAndEmit(nx, message = m) }
    fun ratifySprintConfig(cfg: SprintConfig) = persistAndEmit(ExpansionAndSprintEngine.ratifySprintConfig(_uiState.value.league, cfg), message = "Sprint & custom points package ratified.")
    fun setTeamConcessionTier(teamId: String, tier: ConcessionTier) = persistAndEmit(MotoGpEngine.setTeamConcessionTier(_uiState.value.league, teamId, tier), message = "Concession tier updated to ${tier.label}.")
    fun toggleAtrHandicap(enabled: Boolean) = persistAndEmit(DevelopmentEngine.toggleAtrHandicap(_uiState.value.league, enabled), message = if (enabled) "Sliding-scale ATR enabled." else "ATR restrictions lifted.")
    fun toggleEngineFreeze(frozen: Boolean) = persistAndEmit(DevelopmentEngine.toggleEngineFreeze(_uiState.value.league, frozen), message = if (frozen) "Engine freeze enacted." else "Engine freeze lifted.")
    fun acceptContractOffer(offerId: String) { val (n, m) = DriverEcosystem.acceptContractOffer(_uiState.value.league, offerId); persistAndEmit(n, message = m) }
    fun fastTrackAcademyBuyout(prospectId: String, vetId: String) { val (n, m) = DriverEcosystem.fastTrackAcademyBuyout(_uiState.value.league, prospectId, vetId); persistAndEmit(n, message = m) }
    fun openTeamOrderControversy() { if (_uiState.value.league.commercial.driverEcosystem.pendingTeamOrderControversy != null) _uiState.update { it.copy(showTeamOrderControversyModal = true) } }
    fun dismissTeamOrderControversy() { _uiState.update { it.copy(showTeamOrderControversyModal = false) } }
    fun resolveTeamOrderControversy(ban: Boolean) { val (n, m) = DriverEcosystem.resolveTeamOrderControversy(_uiState.value.league, ban); _uiState.update { it.copy(showTeamOrderControversyModal = false) }; persistAndEmit(n, message = m) }
    fun setPrizeModel(model: PrizeDistributionModel) { val (n, m) = TreasuryEconomyEngine.setPrizeModel(_uiState.value.league, model); persistAndEmit(n, message = m) }
    fun launchGrowthInitiative(initId: String) { val (n, m) = TreasuryEconomyEngine.launchInitiative(_uiState.value.league, initId); persistAndEmit(n, message = m) }
    fun setFinaleFormat(format: FinaleFormat) { val (n, m) = CrownJewelEngine.applyFinaleFormatVote(_uiState.value.league, format); persistAndEmit(n, message = m) }

    fun resolveCrisis(enforceReform: Boolean) =
        persistAndEmit(LeagueEngine.resolveCrisis(_uiState.value.league, enforceReform), message = if (enforceReform) "Mandate enforced. Steward authority boosted." else "Commercial compromise reached. Fan draw boosted.")

    fun signTrackContract(trackId: String, years: Int, feeM: Double) {
        val updated = LeagueEngine.signTrackContract(_uiState.value.league, trackId, years, feeM)
        persistAndEmit(updated, message = "Signed $years-year hosting contract with ${updated.calendar.find { it.id == trackId }?.name ?: "Circuit"}.")
    }

    fun assignDriver(driverId: String, targetTeamId: String?) {
        val updated = LeagueEngine.assignDriverToTeam(_uiState.value.league, driverId, targetTeamId)
        val drv = updated.drivers.find { it.id == driverId }?.fullName ?: "Driver"
        val tm = updated.teams.find { it.id == targetTeamId }?.shortName
        persistAndEmit(updated, message = if (tm != null) "$drv assigned to $tm." else "$drv released to Free Agency.")
    }

    fun updateTeamSpecs(updatedTeam: Team) {
        val current = _uiState.value.league
        persistAndEmit(current.copy(teams = current.teams.map { if (it.id == updatedTeam.id) updatedTeam else it }, lastSavedTimestamp = System.currentTimeMillis()), message = "${updatedTeam.shortName} technical specs updated.")
    }

    fun updateLeagueSettings(newSettings: LeagueSettings) =
        persistAndEmit(_uiState.value.league.copy(settings = newSettings, lastSavedTimestamp = System.currentTimeMillis()), message = "Sporting regulations saved.")

    fun toggleTrackCancelled(trackId: String) {
        val current = _uiState.value.league
        val idx = current.calendar.indexOfFirst { it.id == trackId }
        if (idx < current.currentRoundIndex) return
        val target = current.calendar[idx]
        if (!target.isCancelled && current.calendar.count { !it.isCancelled } <= 2) {
            _uiState.update { it.copy(statusBannerMessage = "Championship must keep at least 2 active Grands Prix.") }
            return
        }
        persistAndEmit(
            current.copy(calendar = current.calendar.map { if (it.id == trackId) it.copy(isCancelled = !it.isCancelled) else it }, lastSavedTimestamp = System.currentTimeMillis()),
            message = if (target.isCancelled) "${target.name} reinstated to calendar." else "${target.name} cancelled.",
        )
    }

    fun moveTrack(trackId: String, moveUp: Boolean) {
        val current = _uiState.value.league
        val list = current.calendar.toMutableList()
        val idx = list.indexOfFirst { it.id == trackId }
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < current.currentRoundIndex || swapIdx < current.currentRoundIndex || swapIdx >= list.size) return
        val temp = list[idx]; list[idx] = list[swapIdx]; list[swapIdx] = temp
        persistAndEmit(current.copy(calendar = list, lastSavedTimestamp = System.currentTimeMillis()), message = "Calendar order updated.")
    }

    fun advanceToNextSeason() {
        if (!_uiState.value.league.seasonComplete) return
        _uiState.update { it.copy(showSeasonRecapModal = true) }
    }

    fun dismissSeasonRecapModal() { _uiState.update { it.copy(showSeasonRecapModal = false) } }

    fun completeSeasonCeremony(inductedIds: Set<String>, candidates: List<RetiringLegendCandidate>) {
        playbackJob?.cancel()
        val next = SeasonRecapEngine.finalizeSeasonWithCeremony(_uiState.value.league, inductedIds, candidates)
        _uiState.update { it.copy(showSeasonRecapModal = false, showPreSeasonTestingModal = true) }
        persistAndEmit(next, livePhase = LiveRacePhase.Idle, message = "Season archived! Welcome to ${next.season} Winter Testing.")
    }

    fun exportSaveJson(): String = repository.exportToJson(_uiState.value.league)

    fun importSaveJson(rawJson: String): Boolean = repository.parseImportedJson(rawJson).fold(
        onSuccess = { loaded ->
            playbackJob?.cancel()
            persistAndEmit(loaded, livePhase = LiveRacePhase.Idle, hasActiveSave = true, showSetupModal = false, message = "Imported ${loaded.settings.leagueName} (${loaded.season}, Rd ${loaded.activeRoundNumber}).")
            true
        },
        onFailure = { err -> _uiState.update { it.copy(statusBannerMessage = err.message ?: "Failed to import save JSON.") }; false },
    )

    fun resetChampionship() { playbackJob?.cancel(); activeSimOutput = null; liveIncidentRulings.clear(); _uiState.update { it.copy(showSetupModal = true) } }

    fun startSeriesPreset(preset: SeriesPreset, archetype: CommissionerArchetype = _uiState.value.league.archetype) {
        playbackJob?.cancel(); activeSimOutput = null; liveIncidentRulings.clear()
        persistAndEmit(StarterDatabase.createInitialLeague(preset, archetype), livePhase = LiveRacePhase.Idle, hasActiveSave = true, showSetupModal = false, message = "Loaded ${preset.title} (${archetype.label}).")
    }

    fun loadCustomStarterSeries(discipline: Discipline) {
        playbackJob?.cancel(); activeSimOutput = null; liveIncidentRulings.clear()
        val league = CustomStarterSeries.createLeague(discipline, _uiState.value.league.archetype)
        persistAndEmit(league, livePhase = LiveRacePhase.Idle, hasActiveSave = true, showSetupModal = false, message = "Loaded custom ${league.settings.leagueName}.")
    }

    fun updateArchetype(archetype: CommissionerArchetype) {
        val current = _uiState.value.league
        val updated = current.copy(
            archetype = archetype, settings = current.settings.copy(archetype = archetype),
            fanInterest = (current.fanInterest + archetype.fanBonus / 2).coerceIn(35, 100),
            manufacturerSupport = (current.manufacturerSupport + archetype.oemBonus / 2).coerceIn(35, 100),
            commissionerReputation = (current.commissionerReputation + archetype.stewardAuthorityBonus / 2).coerceIn(35, 100),
            lastSavedTimestamp = System.currentTimeMillis(),
        )
        persistAndEmit(updated, message = "Commissioner mandate set to ${archetype.label}.")
    }

    fun applyRuleTemplate(discipline: Discipline) {
        val current = _uiState.value.league
        val t = StarterDatabase.getRuleTemplate(discipline)
        val merged = current.settings.copy(
            discipline = discipline, costCapM = t.costCapM, pointsPreset = t.pointsPreset,
            fastestLapBonus = t.fastestLapBonus, sprintWeekends = t.sprintWeekends, bopEnabled = t.bopEnabled,
            greenWhiteChecker = t.greenWhiteChecker, safetyCarFrequency = t.safetyCarFrequency,
            mechanicalFailureRate = t.mechanicalFailureRate, tireWearMultiplier = t.tireWearMultiplier,
            mandatoryTwoStop = t.mandatoryTwoStop, strictPenalties = t.strictPenalties,
        )
        persistAndEmit(current.copy(discipline = discipline, settings = merged, lastSavedTimestamp = System.currentTimeMillis()), message = "Applied ${discipline.label} rule template.")
    }

    private fun persistAndEmit(
        newState: LeagueState, livePhase: LiveRacePhase = _uiState.value.liveRacePhase,
        hasActiveSave: Boolean = _uiState.value.hasActiveSave, showSetupModal: Boolean = _uiState.value.showSetupModal, message: String? = null,
    ) {
        _uiState.update { it.copy(league = newState, liveRacePhase = livePhase, hasActiveSave = hasActiveSave, showSetupModal = showSetupModal, statusBannerMessage = message ?: it.statusBannerMessage) }
        viewModelScope.launch { repository.save(newState); val slots = repository.listSlots(); _uiState.update { it.copy(saveSizeBytes = repository.getSaveFileSizeBytes(), saveSlots = slots) } }
    }
}
