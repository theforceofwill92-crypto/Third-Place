package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CommissionerOfficeScreen
import com.example.ui.screens.GridDirectoryScreen
import com.example.ui.screens.PitwallHomeScreen
import com.example.ui.screens.RaceWeekendScreen
import com.example.ui.screens.SaveArchiveScreen
import com.example.ui.screens.SetupModal
import com.example.ui.theme.ApexPitwallTheme
import com.example.ui.theme.ApexRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate925
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.LeagueUiState
import com.example.viewmodel.LeagueViewModel
import com.example.viewmodel.LiveRacePhase
import com.example.viewmodel.PitwallTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            ApexPitwallTheme {
                ApexPitwallApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: PitwallTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestination(PitwallTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(PitwallTab.RACE, Icons.Filled.Flag, Icons.Outlined.Flag),
    NavDestination(PitwallTab.GRID, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavDestination(PitwallTab.OFFICE, Icons.Filled.Gavel, Icons.Outlined.Gavel),
    NavDestination(PitwallTab.SAVE, Icons.Filled.Save, Icons.Outlined.Save),
)

@Composable
fun ApexPitwallApp(
    viewModel: LeagueViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short,
            )
            viewModel.dismissBanner()
        }
    }

    if (uiState.selectedTab != PitwallTab.HOME) {
        BackHandler {
            viewModel.selectTab(PitwallTab.HOME)
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate950),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = ApexRed, strokeWidth = 3.dp)
                Text(
                    text = "BOOTING TELEMETRY...",
                    style = MaterialTheme.typography.labelLarge,
                    color = TelemetryCyan,
                )
            }
        }
        return
    }

    if (uiState.showSetupModal) {
        SetupModal(
            canDismiss = uiState.hasActiveSave,
            initialDiscipline = uiState.league.discipline,
            initialEra = uiState.league.startingEra,
            initialArchetype = uiState.league.archetype,
            onDismiss = { viewModel.dismissSetupModal() },
            onLaunchSeries = { name, disc, era, arch ->
                viewModel.startNewSeries(name, disc, era, arch)
            },
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Slate950,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useRail) 16.dp else 4.dp),
                ) { data ->
                    Snackbar(
                        containerColor = Slate900,
                        contentColor = PureWhite,
                        actionColor = TelemetryCyan,
                        snackbarData = data,
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate925),
                    ) {
                        HorizontalDivider(color = Slate800, thickness = 1.dp)
                        NavigationBar(
                            containerColor = Slate925,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                val badgeCount = when (dest.tab) {
                                    PitwallTab.OFFICE -> uiState.league.pendingIncidentCount
                                    else -> 0
                                }
                                val isLiveRace = dest.tab == PitwallTab.RACE && uiState.liveRacePhase is LiveRacePhase.Running
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                when {
                                                    badgeCount > 0 -> Badge(
                                                        containerColor = ApexRed,
                                                        contentColor = PureWhite,
                                                    ) {
                                                        Text(badgeCount.toString())
                                                    }
                                                    isLiveRace -> Badge(containerColor = TelemetryCyan)
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.tab.label,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = dest.tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (dest.tab == PitwallTab.RACE) ApexRed else TelemetryCyan,
                                        selectedTextColor = if (dest.tab == PitwallTab.RACE) ApexRed else TelemetryCyan,
                                        indicatorColor = (if (dest.tab == PitwallTab.RACE) ApexRed else TelemetryCyan).copy(alpha = 0.14f),
                                        unselectedIconColor = Slate400,
                                        unselectedTextColor = Slate400,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Slate925,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            val badgeCount = if (dest.tab == PitwallTab.OFFICE) uiState.league.pendingIncidentCount else 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(containerColor = ApexRed, contentColor = PureWhite) {
                                                    Text(badgeCount.toString())
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label,
                                        )
                                    }
                                },
                                label = { Text(dest.tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TelemetryCyan,
                                    selectedTextColor = TelemetryCyan,
                                    indicatorColor = TelemetryCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = Slate400,
                                    unselectedTextColor = Slate400,
                                ),
                            )
                        }
                    }
                    VerticalDivider(color = Slate800, thickness = 1.dp)
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Crossfade(
                        targetState = uiState.selectedTab,
                        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                        label = "tab_crossfade",
                    ) { tab ->
                        ScreenRouter(
                            tab = tab,
                            uiState = uiState,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenRouter(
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
            onResolveCrisis = { enforceReform -> viewModel.resolveCrisis(enforceReform) },
            onAdvanceNextSeason = { viewModel.advanceToNextSeason() },
        )

        PitwallTab.RACE -> RaceWeekendScreen(
            league = uiState.league,
            livePhase = uiState.liveRacePhase,
            onRunQualifying = { viewModel.runQualifying() },
            onStartLiveRace = { instant -> viewModel.startLiveRace(instant) },
            onTogglePause = { viewModel.togglePauseLiveRace() },
            onSetSpeed = { speed -> viewModel.setLiveRaceSpeed(speed) },
            onSkipToFlag = { viewModel.skipToChequeredFlag() },
            onAcknowledgeFinished = { viewModel.acknowledgeFinishedRace() },
            onGoToStewards = { viewModel.selectTab(PitwallTab.OFFICE) },
            onResolveLiveIncident = { id, ruling -> viewModel.resolveLiveIncident(id, ruling) },
            onAdvanceNextSeason = { viewModel.advanceToNextSeason() },
        )

        PitwallTab.GRID -> GridDirectoryScreen(
            league = uiState.league,
            onUpdateTeamSpecs = { team -> viewModel.updateTeamSpecs(team) },
            onAssignDriver = { driverId, teamId -> viewModel.assignDriver(driverId, teamId) },
        )

        PitwallTab.OFFICE -> CommissionerOfficeScreen(
            league = uiState.league,
            onRuleIncident = { id, ruling -> viewModel.ruleOnIncident(id, ruling) },
            onResolveRegulation = { id, enact -> viewModel.resolveRegulation(id, enact) },
            onProposeRegulation = { tpl -> viewModel.proposeRegulation(tpl) },
            onApplyTeamBop = { id, kg, pct -> viewModel.applyTeamBop(id, kg, pct) },
            onAutoBalanceBop = { viewModel.autoBalanceBop() },
            onResetAllBop = { viewModel.resetAllBop() },
            onIssueCostCapSanction = { id, sanction -> viewModel.issueCostCapSanction(id, sanction) },
            onMoveTrack = { id, up -> viewModel.moveTrack(id, up) },
            onToggleTrackCancelled = { id -> viewModel.toggleTrackCancelled(id) },
            onSignTrackContract = { id, years, feeM -> viewModel.signTrackContract(id, years, feeM) },
            onUpdateSettings = { settings -> viewModel.updateLeagueSettings(settings) },
            onApplyRuleTemplate = { disc -> viewModel.applyRuleTemplate(disc) },
            onUpdateArchetype = { arch -> viewModel.updateArchetype(arch) },
        )

        PitwallTab.SAVE -> SaveArchiveScreen(
            league = uiState.league,
            saveSizeBytes = uiState.saveSizeBytes,
            onExportJson = { viewModel.exportSaveJson() },
            onImportJson = { json -> viewModel.importSaveJson(json) },
            onResetChampionship = { viewModel.resetChampionship() },
            onStartSeriesPreset = { preset -> viewModel.startSeriesPreset(preset) },
            onOpenSetupWizard = { viewModel.openSetupModal() },
            onShowMessage = { msg -> viewModel.showBanner(msg) },
        )
    }
}
