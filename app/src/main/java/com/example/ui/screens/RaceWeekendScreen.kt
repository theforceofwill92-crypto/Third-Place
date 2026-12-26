package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.FlagChimeType
import com.example.audio.TelemetryAudio
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.model.StewardRulingType
import com.example.model.TrackFlag
import com.example.ui.components.CircuitMapCanvas
import com.example.ui.components.DriverTelemetryDetailDialog
import com.example.ui.components.FlagBannerChip
import com.example.ui.components.HapticPattern
import com.example.ui.components.MetricTile
import com.example.ui.components.RaceControlFlagOverlays
import com.example.ui.components.RaceHaptics
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.WeatherChip
import com.example.ui.components.parseTeamColor
import com.example.ui.components.shakeOnTrigger
import kotlinx.coroutines.delay
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.LiveRacePhase

@Composable
fun RaceWeekendScreen(
    league: LeagueState,
    livePhase: LiveRacePhase,
    onRunQualifying: () -> Unit,
    onStartLiveRace: (Boolean) -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Int) -> Unit,
    onSkipToFlag: () -> Unit,
    onDeployFlag: (TrackFlag) -> Unit,
    onAcknowledgeFinished: () -> Unit,
    onGoToStewards: () -> Unit,
    onResolveLiveIncident: (String, StewardRulingType) -> Unit,
    onAdvanceNextSeason: () -> Unit,
    onToggleAutoSteward: () -> Unit = {},
    onRunRallyStage: (com.example.model.RallyControlAction?) -> Unit = {},
    onApplyRallyServicePark: (Map<String, com.example.model.RallyServiceRepairPlan>) -> Unit = {},
    onFinishRallyInstant: () -> Unit = {},
    onAdvanceEndurance: (Int) -> Unit = {},
    onDeployEnduranceFlag: (com.example.model.EnduranceControlFlag) -> Unit = {},
    onRequestEnduranceService: (String) -> Unit = {},
    onFinishEnduranceInstant: () -> Unit = {},
    stockCarActions: StockCarActions = StockCarActions(),
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val driverMap = remember(league.drivers) { league.drivers.associateBy { it.id } }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val nextTrack = league.nextTrack
    var showIntervalPrimary by remember { mutableStateOf(false) }
    var selectedDriverId by remember { mutableStateOf<String?>(null) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var verdictFlashText by remember { mutableStateOf<String?>(null) }
    var shakeKey by remember { mutableStateOf(0) }

    val activeFlag = (livePhase as? LiveRacePhase.Running)?.currentSnapshot?.trackFlag
    val activeIncidentId = (livePhase as? LiveRacePhase.Running)?.activeLiveIncident?.id
    val activeLap = (livePhase as? LiveRacePhase.Running)?.currentSnapshot?.lap
    val isFinishedRace = livePhase is LiveRacePhase.Finished
    LaunchedEffect(activeFlag, hapticsEnabled) {
        if (activeFlag != null) {
            RaceHaptics.flagChanged(view, activeFlag, hapticsEnabled)
            val chime = when (activeFlag) { TrackFlag.RED -> FlagChimeType.RED; TrackFlag.GREEN -> FlagChimeType.GREEN; else -> FlagChimeType.YELLOW }
            TelemetryAudio.playFlagChime(chime)
            if (activeFlag == TrackFlag.RED || activeFlag == TrackFlag.SC) shakeKey++
        }
    }
    LaunchedEffect(activeLap) {
        val snap = (livePhase as? LiveRacePhase.Running)?.currentSnapshot ?: return@LaunchedEffect
        if (snap.radar.crossoverAlert != null || snap.standings.any { it.status == "PIT" || (it.status == "RUN" && it.tireLifePct <= 22) }) TelemetryAudio.playPitBoxBeep()
    }
    LaunchedEffect(isFinishedRace) { if (isFinishedRace) TelemetryAudio.playPodiumFanfare() }
    LaunchedEffect(activeIncidentId, hapticsEnabled) {
        if (activeIncidentId != null) { RaceHaptics.incidentAlert(view, hapticsEnabled); shakeKey++ }
    }
    LaunchedEffect(verdictFlashText) {
        if (verdictFlashText != null) { delay(3600L); verdictFlashText = null }
    }

    if (livePhase is LiveRacePhase.Running && selectedDriverId != null) {
        livePhase.currentSnapshot.standings.find { it.driverId == selectedDriverId }?.let { car ->
            DriverTelemetryDetailDialog(car = car, onDismiss = { selectedDriverId = null })
        }
    }

    if (livePhase is LiveRacePhase.Running && livePhase.activeLiveIncident != null) {
        val inc = livePhase.activeLiveIncident
        LiveIncidentModal(
            incident = inc,
            driver = driverMap[inc.driverId],
            team = teamMap[inc.teamId],
            onSelectRuling = { ruling ->
                RaceHaptics.triggerHapticFeedback(view, HapticPattern.PENALTY, hapticsEnabled)
                TelemetryAudio.playStewardGavel()
                verdictFlashText = "${driverMap[inc.driverId]?.code ?: "DRV"}: ${ruling.label}"
                shakeKey++
                onResolveLiveIncident(inc.id, ruling)
            },
        )
    }

    Column(modifier = modifier.fillMaxSize().background(Slate950).shakeOnTrigger(shakeKey)) {
        RaceControlFlagOverlays(
            trackFlag = activeFlag,
            verdictFlashText = verdictFlashText,
        )
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(Slate950),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Circuit Dusk Banner
        item {
            val activeTrack = when (livePhase) { is LiveRacePhase.Running -> livePhase.track; is LiveRacePhase.RallyRunning -> livePhase.track; is LiveRacePhase.EnduranceRunning -> livePhase.track; is LiveRacePhase.StockCarRunning -> livePhase.track; is LiveRacePhase.Finished -> livePhase.track; else -> nextTrack }
            Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
                Image(painter = painterResource(id = R.drawable.img_circuit_banner), contentDescription = stringResource(R.string.circuit_banner_desc), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Slate950.copy(alpha = 0.25f), Slate950))))
                Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(
                            label = if (activeTrack != null) "ROUND ${league.completedRaces.size + if (livePhase is LiveRacePhase.Finished) 0 else 1}" else "SEASON COMPLETE",
                            accentColor = ApexRed,
                            showDot = true,
                        )
                        if (activeTrack != null && com.example.engine.CrownJewelEngine.isCrownJewelTrack(activeTrack)) StatusBadge(label = "CROWN JEWEL", accentColor = GoldMedal)
                        if (livePhase is LiveRacePhase.Running) {
                            FlagBannerChip(flag = livePhase.currentSnapshot.trackFlag)
                            WeatherChip(weather = livePhase.currentSnapshot.weather)
                        } else if (activeTrack != null) {
                            WeatherChip(weather = activeTrack.primaryWeather)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activeTrack?.name ?: "${league.season} Championship Concluded",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Branch by LiveRacePhase
        val sprintRes = league.commercial.lastSprintResult
        if (livePhase is LiveRacePhase.Running && sprintRes != null && sprintRes.roundNumber == livePhase.roundNumber) {
            item {
                val p1 = sprintRes.entries.firstOrNull()
                val p1Code = driverMap[p1?.driverId]?.code ?: "P1"
                TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp), borderColor = FastestPurple.copy(alpha = 0.55f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("SPRINT RESULT • ${sprintRes.gridFormat.label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = FastestPurple)
                            Text("Winner: $p1Code (+${p1?.pointsAwarded ?: 0} pts)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        }
                        StatusBadge(label = "COMPLETED", accentColor = FastestPurple)
                    }
                }
            }
        }
        when (livePhase) {
            is LiveRacePhase.Running -> liveRaceRunningSection(
                livePhase = livePhase,
                showInterval = showIntervalPrimary,
                onToggleGapMode = { showIntervalPrimary = !showIntervalPrimary },
                onTogglePause = onTogglePause,
                onSetSpeed = onSetSpeed,
                onSkipToFlag = onSkipToFlag,
                onDeployFlag = onDeployFlag,
                hapticsEnabled = hapticsEnabled,
                onToggleHaptics = { hapticsEnabled = !hapticsEnabled },
                onToggleAutoSteward = onToggleAutoSteward,
                onSelectCar = { selectedDriverId = it.driverId },
            )

            is LiveRacePhase.RallyRunning -> rallyWeekendSection(livePhase.weekend, { onRunRallyStage(null) }, { onRunRallyStage(it) }, onApplyRallyServicePark, onFinishRallyInstant)
            is LiveRacePhase.EnduranceRunning -> enduranceWeekendSection(livePhase.weekend, onAdvanceEndurance, onDeployEnduranceFlag, onRequestEnduranceService, onFinishEnduranceInstant)
            is LiveRacePhase.StockCarRunning -> stockCarWeekendSection(livePhase.weekend, stockCarActions)
            is LiveRacePhase.Finished -> finishedRaceSection(
                livePhase = livePhase,
                driverMap = driverMap,
                teamMap = teamMap,
                onAcknowledgeFinished = onAcknowledgeFinished,
                onGoToStewards = onGoToStewards,
            )

            else -> {
                if (league.seasonComplete || nextTrack == null) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.45f)) {
                                Text("Season Calendar Complete", style = MaterialTheme.typography.titleLarge, color = GoldMedal)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "All ${league.totalActiveRounds} Grands Prix are finished. Review standings or roll over to the ${league.season + 1} campaign.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate300,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onAdvanceNextSeason,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldMedal, contentColor = Slate950),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Start ${league.season + 1} Season", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            TelemetryCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MetricTile(label = "Laps", value = "${nextTrack.laps}", modifier = Modifier.weight(1f))
                                    MetricTile(label = "Base Pace", value = TelemetryFormat.lapTime(nextTrack.baseLapSeconds), accentColor = TelemetryCyan, modifier = Modifier.weight(1.3f))
                                    MetricTile(label = "Tire Wear", value = String.format("%.2fx", nextTrack.tireWearFactor), accentColor = CautionAmber, modifier = Modifier.weight(1f))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(164.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Slate950)
                                        .border(1.dp, Slate800, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                ) {
                                    CircuitMapCanvas(points = nextTrack.layoutPoints, strokeWidthDp = 8f)
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onRunQualifying,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("run_qualifying_button"),
                                        border = BorderStroke(1.dp, TelemetryCyan),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
                                    ) {
                                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (league.pendingQualifying.isEmpty()) "Qualifying" else "Re-Run Q",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                    Button(
                                        onClick = { onStartLiveRace(false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("start_live_race_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = ApexRed),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Lights Out",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onStartLiveRace(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("instant_finish_race_button"),
                                    border = BorderStroke(1.dp, Slate800),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                                ) {
                                    Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Instant Simulate Grand Prix", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }

                    item {
                        AnimatedVisibility(visible = league.pendingQualifying.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SectionHeader(eyebrow = "Parc Ferme Locked", title = "Starting Grid")
                                TelemetryCard {
                                    league.pendingQualifying.forEachIndexed { idx, q ->
                                        val d = driverMap[q.driverId]
                                        val t = teamMap[q.teamId]
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "P${q.gridPosition}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (idx == 0) FastestPurple else Slate300,
                                                modifier = Modifier.width(34.dp),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(18.dp)
                                                    .background(parseTeamColor(t?.primaryColorHex ?: "#00E5FF")),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${d?.code ?: "DRV"} ${d?.lastName ?: ""}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PureWhite,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = q.eliminatedSession,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Slate400,
                                                modifier = Modifier.width(30.dp),
                                            )
                                            Text(
                                                text = if (idx == 0) TelemetryFormat.lapTime(q.bestLapSeconds) else TelemetryFormat.gap(q.gapToPoleSeconds, q.gridPosition),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (idx == 0) FastestPurple else PureWhite,
                                            )
                                        }
                                        if (idx < league.pendingQualifying.lastIndex) HorizontalDivider(color = Slate800)
                                    }
                                }
                            }
                        }
                    }

                    val lastRace = league.completedRaces.lastOrNull()
                    if (lastRace != null && league.pendingQualifying.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                TelemetryCard {
                                    SectionHeader(eyebrow = "Last Result", title = "Rd ${lastRace.roundNumber} • ${lastRace.trackName}")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val winner = lastRace.results.firstOrNull()
                                    val wDriver = driverMap[winner?.driverId]
                                    val wTeam = teamMap[winner?.teamId]
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = SectorGreen, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Winner: ${wDriver?.fullName ?: "TBD"} (${wTeam?.shortName ?: ""}) • ${lastRace.weather.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Slate300,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
