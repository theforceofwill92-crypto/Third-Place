package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.LiveCarTelemetry
import com.example.model.RaceLogEntry
import com.example.model.TrackFlag
import com.example.ui.components.CircuitMapCanvas
import com.example.ui.components.InlineTireSparkline
import com.example.ui.components.RaceControlLogRow
import com.example.ui.components.RaceDirectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.components.TimingDuelBadge
import com.example.ui.components.TimingGamblePill
import com.example.ui.components.TireCompoundPill
import com.example.ui.components.WeatherRadarWidget
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.LiveRacePhase

internal fun LazyListScope.liveRaceRunningSection(
    livePhase: LiveRacePhase.Running,
    showInterval: Boolean,
    onToggleGapMode: () -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Int) -> Unit,
    onSkipToFlag: () -> Unit,
    onDeployFlag: (TrackFlag) -> Unit,
    hapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    onToggleAutoSteward: () -> Unit,
    onSelectCar: (LiveCarTelemetry) -> Unit,
) {
    val snap = livePhase.currentSnapshot
    val progress = (snap.lap.toFloat() / snap.totalLaps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            TelemetryCard(borderColor = if (snap.trackFlag == TrackFlag.RED) ApexRed else Slate800) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "LIVE TIMING FEED",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryCyan,
                        )
                        Text(
                            text = "LAP ${snap.lap} / ${snap.totalLaps}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            color = PureWhite,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("race_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (livePhase.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (livePhase.isPaused) "Resume race" else "Pause race",
                                tint = PureWhite,
                            )
                        }
                        IconButton(
                            onClick = onSkipToFlag,
                            modifier = Modifier.testTag("race_skip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Skip to chequered flag",
                                tint = ApexRed,
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = when (snap.trackFlag) {
                        TrackFlag.RED -> ApexRed
                        TrackFlag.SC, TrackFlag.VSC, TrackFlag.YELLOW -> CautionAmber
                        else -> TelemetryCyan
                    },
                    trackColor = Slate800,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(1 to "1x", 4 to "4x", 10 to "10x").forEach { (speed, label) ->
                        FilterChip(
                            selected = livePhase.speedMultiplier == speed,
                            onClick = { onSetSpeed(speed) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                                selectedLabelColor = TelemetryCyan,
                            ),
                            modifier = Modifier.testTag("race_speed_${speed}x"),
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onSkipToFlag,
                        label = { Text("Instant Flag", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ApexRed.copy(alpha = 0.14f),
                            labelColor = ApexRed,
                        ),
                        modifier = Modifier.testTag("race_speed_instant"),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = livePhase.autoStewardEnabled,
                        onClick = onToggleAutoSteward,
                        label = {
                            Text(
                                text = if (livePhase.autoStewardEnabled) "Auto-Steward ON" else "Auto-Steward OFF",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SectorGreen.copy(alpha = 0.2f),
                            selectedLabelColor = SectorGreen,
                        ),
                        modifier = Modifier.testTag("auto_steward_toggle"),
                    )
                    val stewardPaused = livePhase.activeLiveIncident != null
                    val pauseLabel = when {
                        stewardPaused -> "PAUSED • STEWARDS"
                        livePhase.isPaused && livePhase.pauseReason == "RED FLAG" -> "PAUSED • RED FLAG"
                        livePhase.isPaused && livePhase.pauseReason == "RAIN ALERT" -> "PAUSED • RAIN ALERT"
                        livePhase.isPaused -> "PAUSED"
                        else -> "TELEMETRY LIVE"
                    }
                    Text(
                        text = pauseLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            stewardPaused || livePhase.pauseReason == "RED FLAG" -> ApexRed
                            livePhase.isPaused -> CautionAmber
                            else -> SectorGreen
                        },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Slate950)
                        .border(1.dp, Slate800, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                ) {
                    CircuitMapCanvas(
                        points = livePhase.track.layoutPoints,
                        cars = snap.standings,
                        trackFlag = snap.trackFlag,
                        strokeWidthDp = 9f,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                WeatherRadarWidget(radar = snap.radar)
                Spacer(modifier = Modifier.height(10.dp))
                RaceDirectorBar(
                    currentFlag = snap.trackFlag,
                    onDeployFlag = onDeployFlag,
                    hapticsEnabled = hapticsEnabled,
                    onToggleHaptics = onToggleHaptics,
                )
            }
        }
    }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SectionHeader(eyebrow = "Live Tower • IMSA/F1", title = "Classification")
            }
            FilterChip(
                selected = showInterval,
                onClick = onToggleGapMode,
                label = {
                    Text(
                        text = if (showInterval) "INT PRIMARY" else "GAP PRIMARY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Slate900,
                    labelColor = TelemetryCyan,
                    selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                    selectedLabelColor = TelemetryCyan,
                ),
                modifier = Modifier.testTag("timing_gap_mode_toggle"),
            )
        }
    }

    item {
        TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val needScroll = maxWidth < 332.dp
                Column(modifier = if (needScroll) Modifier.horizontalScroll(rememberScrollState()).width(340.dp) else Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("P", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(22.dp))
                        Text("DRIVER", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                        Text("TIRE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(58.dp))
                        Text(if (showInterval) "INT / GAP" else "GAP / INT", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(68.dp), maxLines = 1)
                        Text("LAST", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(60.dp), maxLines = 1)
                    }
                    HorizontalDivider(color = Slate800)
                    snap.standings.forEachIndexed { idx, car ->
                        LiveTimingRow(car = car, showIntervalPrimary = showInterval, onClick = { onSelectCar(car) })
                        if (idx < snap.standings.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Race Control", title = "Live Events")
        }
    }
    items(snap.latestEvents.take(8), key = { it.id }) { event ->
        RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun LiveTimingRow(
    car: LiveCarTelemetry,
    showIntervalPrimary: Boolean,
    onClick: () -> Unit,
) {
    val teamColor = parseTeamColor(car.teamColorHex)
    val isOut = car.status == "DNF" || car.status == "DSQ"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag("timing_row_${car.driverCode}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${car.position}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = when {
                isOut -> ApexRed
                car.position == 1 -> GoldMedal
                else -> PureWhite
            },
            modifier = Modifier.width(22.dp),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(teamColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = car.driverCode,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isOut) Slate400 else PureWhite,
                    )
                    if (car.rivalDuelActive && !isOut) TimingDuelBadge()
                    if (car.wrongTireGamble && !isOut) TimingGamblePill()
                    if (car.fastestLap && !isOut) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(FastestPurple.copy(alpha = 0.2f))
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        ) {
                            Text("FL", style = MaterialTheme.typography.labelSmall, color = FastestPurple)
                        }
                    }
                    if (car.status == "PIT") {
                        Text("PIT", style = MaterialTheme.typography.labelSmall, color = CautionAmber)
                    }
                    if (car.penaltySeconds > 0.0 && !isOut) {
                        Text(
                            text = "+${car.penaltySeconds.toInt()}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CautionAmber,
                        )
                    }
                }
                Text(
                    text = "${car.pits}P ${if (car.positionsGained != 0) TelemetryFormat.signedInt(car.positionsGained) else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        car.positionsGained > 0 -> SectorGreen
                        car.positionsGained < 0 -> ApexRed
                        else -> Slate400
                    },
                )
            }
        }
        Column(
            modifier = Modifier.width(58.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            TireCompoundPill(compound = car.compound, lifePct = if (isOut) null else car.tireLifePct)
            if (!isOut) InlineTireSparkline(points = car.recentLaps)
        }
        Column(modifier = Modifier.width(68.dp)) {
            val gapText = TelemetryFormat.gap(car.gapSeconds, car.position)
            val intText = if (car.position == 1) "LEAD" else String.format("+%.1f", car.intervalSeconds)
            Text(
                text = if (isOut) car.status else if (showIntervalPrimary) intText else gapText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (isOut) ApexRed else if (car.position == 1) TelemetryCyan else PureWhite,
                maxLines = 1,
            )
            if (!isOut) {
                Text(
                    text = if (showIntervalPrimary) gapText else intText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Slate400,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = if (isOut) "—" else TelemetryFormat.lapTime(car.lastLapSeconds),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontFeatureSettings = "tnum",
            ),
            color = if (car.fastestLap && !isOut) FastestPurple else Slate300,
            maxLines = 1,
            modifier = Modifier.width(60.dp),
        )
    }
}
