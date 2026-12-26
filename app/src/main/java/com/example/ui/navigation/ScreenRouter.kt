package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionHeader
import com.example.ui.screens.AnalyticsHubScreen
import com.example.ui.screens.CalendarMediaHubScreen
import com.example.ui.screens.CommissionerOfficeScreen
import com.example.ui.screens.ExpansionHub
import com.example.ui.screens.FeederAcademyHub
import com.example.ui.screens.GridDirectoryScreen
import com.example.ui.screens.PitwallHomeScreen
import com.example.ui.screens.RaceWeekendScreen
import com.example.ui.screens.SaveArchiveScreen
import com.example.ui.screens.TreasuryEconomyHubScreen
import com.example.ui.theme.Slate950
import com.example.viewmodel.LeagueUiState
import com.example.viewmodel.LeagueViewModel
import com.example.viewmodel.PitwallTab

@Composable
fun ScreenRouter(
    tab: PitwallTab,
    uiState: LeagueUiState,
    viewModel: LeagueViewModel,
) {
    when (tab) {
        PitwallTab.HOME -> PitwallHomeScreen(
            league = uiState.league,
            onGoToRace = { viewModel.selectTab(PitwallTab.RACE) },
            onQuickSimulateRace = {
                viewModel.selectTab(PitwallTab.RACE)
                viewModel.startLiveRace(instantFinish = true)
            },
            onGoToGrid = { viewModel.selectTab(PitwallTab.GRID) },
            onGoToOffice = { viewModel.selectTab(PitwallTab.OFFICE) },
            onResolveCrisis = viewModel::resolveCrisis,
            onOpenRichCrisis = viewModel::openActiveRichCrisis,
            onAdvanceNextSeason = viewModel::advanceToNextSeason,
        )

        PitwallTab.RACE -> when (val phase = uiState.liveRacePhase) {
            is com.example.viewmodel.LiveRacePhase.MotoGpRunning -> com.example.ui.screens.MotoGpWeekendScreen(
                weekend = phase.weekend,
                roundLabel = "ROUND ${uiState.league.completedRaces.size + 1}",
                actions = com.example.ui.screens.MotoGpActions(viewModel::advanceMotoGp, viewModel::toggleMotoGpWhiteFlag, viewModel::finishMotoGpInstant),
            )
            is com.example.viewmodel.LiveRacePhase.FormulaRunning -> com.example.ui.screens.FormulaWeekendScreen(
                weekend = phase.weekend,
                roundLabel = "ROUND ${uiState.league.completedRaces.size + 1}",
                actions = com.example.ui.screens.FormulaActions(viewModel::startFormulaFromQuali, viewModel::advanceFormula, viewModel::deployFormulaFlag, viewModel::finishFormulaInstant),
            )
            else -> RaceWeekendScreen(
                league = uiState.league,
                livePhase = phase,
                onRunQualifying = viewModel::runQualifying,
                onStartLiveRace = viewModel::startLiveRace,
                onTogglePause = viewModel::togglePauseLiveRace,
                onSetSpeed = viewModel::setLiveRaceSpeed,
                onSkipToFlag = viewModel::skipToChequeredFlag,
                onDeployFlag = viewModel::deployLiveFlag,
                onAcknowledgeFinished = viewModel::acknowledgeFinishedRace,
                onGoToStewards = { viewModel.selectTab(PitwallTab.OFFICE) },
                onResolveLiveIncident = viewModel::resolveLiveIncident,
                onAdvanceNextSeason = viewModel::advanceToNextSeason,
                onToggleAutoSteward = viewModel::toggleAutoSteward,
                onRunRallyStage = viewModel::runNextRallyStage,
                onApplyRallyServicePark = viewModel::applyRallyServicePark,
                onFinishRallyInstant = viewModel::finishRallyInstant,
                onAdvanceEndurance = viewModel::advanceEnduranceTick,
                onDeployEnduranceFlag = viewModel::deployEnduranceFlag,
                onRequestEnduranceService = viewModel::requestEnduranceService,
                onFinishEnduranceInstant = viewModel::finishEnduranceInstant,
                stockCarActions = com.example.ui.screens.StockCarActions(viewModel::advanceStockCar, viewModel::deployStockCarFlag, viewModel::waveStockCarStageCaution, viewModel::executeStockCarRestart, viewModel::finishStockCarInstant),
            )
        }

        PitwallTab.GRID -> GridDirectoryScreen(
            league = uiState.league,
            onUpdateTeamSpecs = viewModel::updateTeamSpecs,
            onAssignDriver = viewModel::assignDriver,
        )

        PitwallTab.ACADEMY -> Column(
            modifier = Modifier.fillMaxSize().background(Slate950),
        ) {
            SectionHeader(
                eyebrow = "Talent Pipeline",
                title = "Feeder Series & Academy",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
            )
            FeederAcademyHub(
                league = uiState.league,
                onUpdateSlThreshold = viewModel::updateSlThreshold,
                onToggleMandatoryFp1 = viewModel::toggleMandatoryFp1,
                onUpdateScholarshipAmount = viewModel::updateScholarshipAmount,
                onAwardScholarship = viewModel::awardScholarship,
                onPromoteProspect = viewModel::promoteProspect,
            )
        }

        PitwallTab.MEDIA -> {
            val driverMap = remember(uiState.league.drivers) { uiState.league.drivers.associateBy { it.id } }
            Column(
                modifier = Modifier.fillMaxSize().background(Slate950),
            ) {
                SectionHeader(
                    eyebrow = "Commercial & Venues",
                    title = "Calendar & Media Hub",
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                )
                CalendarMediaHubScreen(
                    league = uiState.league,
                    driverMap = driverMap,
                    onMoveTrack = viewModel::moveTrack,
                    onToggleTrackCancelled = viewModel::toggleTrackCancelled,
                    onSignTrackContract = viewModel::signTrackContract,
                    onReplaceTrackVenue = viewModel::replaceTrackVenue,
                    onSignBroadcastDeal = viewModel::signBroadcastDeal,
                    onSignTitleSponsor = viewModel::signTitleSponsor,
                    onPromoteRookie = viewModel::promoteRookie,
                    onAcceptContractOffer = viewModel::acceptContractOffer,
                    onFastTrackBuyout = viewModel::fastTrackAcademyBuyout,
                    onOpenTeamOrderControversy = viewModel::openTeamOrderControversy,
                )
            }
        }

        PitwallTab.EXPANSION -> ExpansionHub(
            league = uiState.league,
            onSetExpansionSlots = viewModel::setExpansionSlots,
            onAcceptApplicant = viewModel::acceptExpansionApplicant,
            onDraftDriver = viewModel::draftExpansionDriver,
            onDismissDraft = viewModel::dismissExpansionDraft,
            onCreateCustomTrack = viewModel::createCustomTrack,
        )

        PitwallTab.ANALYTICS -> AnalyticsHubScreen(league = uiState.league)

        PitwallTab.TREASURY -> TreasuryEconomyHubScreen(
            league = uiState.league,
            onSetPrizeModel = viewModel::setPrizeModel,
            onLaunchInitiative = viewModel::launchGrowthInitiative,
        )

        PitwallTab.OFFICE -> CommissionerOfficeScreen(
            league = uiState.league,
            onRuleIncident = viewModel::ruleOnIncident,
            onResolveRegulation = viewModel::resolveRegulation,
            onProposeRegulation = viewModel::proposeRegulation,
            onApplyTeamBop = viewModel::applyTeamBop,
            onAutoBalanceBop = viewModel::autoBalanceBop,
            onResetAllBop = viewModel::resetAllBop,
            onIssueCostCapSanction = viewModel::issueCostCapSanction,
            onRatifySprintConfig = viewModel::ratifySprintConfig,
            onSetConcession = viewModel::setTeamConcessionTier,
            onToggleAtr = viewModel::toggleAtrHandicap,
            onToggleEngineFreeze = viewModel::toggleEngineFreeze,
            onSetFinaleFormat = viewModel::setFinaleFormat,
            onOpenAcademy = { viewModel.selectTab(PitwallTab.ACADEMY) },
            onOpenMediaHub = { viewModel.selectTab(PitwallTab.MEDIA) },
            onOpenExpansion = { viewModel.selectTab(PitwallTab.EXPANSION) },
            onUpdateSettings = viewModel::updateLeagueSettings,
            onApplyRuleTemplate = viewModel::applyRuleTemplate,
            onUpdateArchetype = viewModel::updateArchetype,
        )

        PitwallTab.SAVE -> SaveArchiveScreen(
            league = uiState.league,
            saveSizeBytes = uiState.saveSizeBytes,
            saveSlots = uiState.saveSlots,
            onSwitchSlot = viewModel::switchSaveSlot,
            onSaveCurrentToSlot = viewModel::saveCurrentToSlot,
            onStartNewInSlot = viewModel::startNewSeriesInSlot,
            onDeleteSlot = viewModel::deleteSaveSlot,
            onExportJson = viewModel::exportSaveJson,
            onImportJson = viewModel::importSaveJson,
            onResetChampionship = viewModel::resetChampionship,
            onStartSeriesPreset = { preset -> viewModel.startSeriesPreset(preset) },
            onLoadCustomPreset = viewModel::loadCustomStarterSeries,
            onOpenSetupWizard = viewModel::openSetupModal,
            onShowMessage = viewModel::showBanner,
        )
    }
}
