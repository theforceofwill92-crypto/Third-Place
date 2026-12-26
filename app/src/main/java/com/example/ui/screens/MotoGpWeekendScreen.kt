package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

data class MotoGpActions(
    val onAdvanceLaps: (Int) -> Unit = {},
    val onToggleWhiteFlag: () -> Unit = {},
    val onFinishInstant: () -> Unit = {},
)

@Composable
fun MotoGpWeekendScreen(
    weekend: MotoGpWeekendState,
    roundLabel: String,
    actions: MotoGpActions,
    modifier: Modifier = Modifier,
) {
    val sorted = weekend.riders.sortedWith(
        compareByDescending<MotoGpRiderStatus> { !it.retired }
            .thenByDescending { it.lapsCompleted }
            .thenBy { it.totalSeconds + it.penaltySeconds },
    )
    val leaderSec = sorted.firstOrNull { !it.retired }?.totalSeconds ?: 0.0
    val progress = (weekend.currentLap.toFloat() / weekend.totalLaps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                Image(painter = painterResource(id = R.drawable.img_circuit_banner), contentDescription = "MotoGP circuit banner", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Slate950.copy(alpha = 0.25f), Slate950))))
                Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(roundLabel, ApexRed, showDot = true)
                        StatusBadge("MOTO_GP", FastestPurple)
                        if (weekend.whiteFlagDeclared) StatusBadge("WHITE FLAG", PureWhite)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(weekend.trackName, style = MaterialTheme.typography.headlineMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                TelemetryCard(borderColor = if (weekend.whiteFlagDeclared) PureWhite.copy(alpha = 0.55f) else Slate800) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("LAP ${weekend.currentLap} / ${weekend.totalLaps}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold), color = PureWhite)
                            Text("Track Wetness ${weekend.trackWetnessPct}% • Swap threshold ≥30% wet / <25% dry", style = MaterialTheme.typography.labelSmall, color = if (weekend.trackWetnessPct >= 30) TelemetryCyan else Slate400)
                        }
                        StatusBadge(if (weekend.isComplete) "FLAG" else "LIVE", if (weekend.isComplete) SectorGreen else ApexRed)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), color = if (weekend.whiteFlagDeclared) CautionAmber else ApexRed, trackColor = Slate800)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!weekend.isComplete) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { actions.onAdvanceLaps(3) }, modifier = Modifier.weight(1f).height(48.dp).testTag("motogp_adv_3_btn"), colors = ButtonDefaults.buttonColors(containerColor = ApexRed)) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("+3 Laps", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { actions.onAdvanceLaps(8) }, modifier = Modifier.weight(1f).height(48.dp).testTag("motogp_adv_8_btn"), border = BorderStroke(1.dp, TelemetryCyan)) {
                                Text("+8 Laps", color = TelemetryCyan, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = actions.onFinishInstant, modifier = Modifier.height(48.dp).testTag("motogp_finish_btn"), border = BorderStroke(1.dp, Slate800)) {
                                Icon(Icons.Filled.FastForward, contentDescription = "Finish MotoGP", tint = Slate300, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = weekend.whiteFlagDeclared,
                                onClick = actions.onToggleWhiteFlag,
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(if (weekend.whiteFlagDeclared) "White Flag: ON (Bike Swaps Open)" else "Declare Flag-to-Flag White Flag", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                modifier = Modifier.testTag("motogp_white_flag_toggle"),
                            )
                        }
                    } else {
                        Button(onClick = actions.onFinishInstant, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("motogp_lock_results_btn"), colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950)) {
                            Text("Lock Official MotoGP Classification", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item { Box(modifier = Modifier.padding(horizontal = 16.dp)) { SectionHeader(eyebrow = "Long Lap Loop • Flag-to-Flag • Quali Tow", title = "MotoGP Timing Tower") } }

        item {
            TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val minW = 424.dp
                    Column(modifier = if (maxWidth < minW) Modifier.horizontalScroll(rememberScrollState()).width(minW) else Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            Text("P", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(32.dp))
                            Text("RIDER / LLP / TOW", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                            Text("BIKE", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(42.dp))
                            Text("SWP", style = MaterialTheme.typography.labelSmall, color = CautionAmber, modifier = Modifier.width(34.dp))
                            Text("GAP", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(58.dp))
                            Text("TIRE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(38.dp))
                        }
                        HorizontalDivider(color = Slate800)
                        sorted.forEachIndexed { idx, r ->
                            MotoGpTimingRow(pos = idx + 1, rider = r, leaderSec = leaderSec)
                            if (idx < sorted.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        item { Box(modifier = Modifier.padding(horizontal = 16.dp)) { SectionHeader(eyebrow = "Long Lap & Swap Feed", title = "Race Control Callouts") } }
        items(weekend.lastEvents.take(10), key = { it.id }) { event ->
            RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun MotoGpTimingRow(pos: Int, rider: MotoGpRiderStatus, leaderSec: Double) {
    val teamColor = parseTeamColor(rider.teamColorHex)
    val gapText = when {
        rider.retired -> "OUT"
        pos == 1 -> "LEAD"
        else -> String.format(Locale.US, "+%.2fs", (rider.totalSeconds - leaderSec).coerceAtLeast(0.0))
    }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("motogp_row_${rider.driverCode}"), verticalAlignment = Alignment.CenterVertically) {
        Text(if (rider.retired) "DNF" else "P$pos", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (rider.retired) ApexRed else if (pos == 1) GoldMedal else PureWhite, modifier = Modifier.width(32.dp))
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(3.dp).height(28.dp).clip(RoundedCornerShape(2.dp)).background(teamColor))
            Spacer(modifier = Modifier.width(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(rider.driverCode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (rider.retired) Slate400 else PureWhite)
                    if (rider.longLapPenaltiesPending > 0) StatusBadge("LLP x${rider.longLapPenaltiesPending}", CautionAmber)
                    if (rider.qualifyingTowPartnerCode != null) StatusBadge("TOW", if (rider.towRiskTriggered) ApexRed else FastestPurple)
                }
                Text(rider.lastCallout ?: rider.driverName, style = MaterialTheme.typography.labelSmall, color = if (rider.lastCallout != null) TelemetryCyan else Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Surface(color = if (rider.activeBikeSetup == MotoGpBikeSetup.WET) TelemetryCyan.copy(alpha = 0.2f) else Slate800, shape = RoundedCornerShape(4.dp), modifier = Modifier.width(42.dp)) {
            Text(rider.activeBikeSetup.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (rider.activeBikeSetup == MotoGpBikeSetup.WET) TelemetryCyan else PureWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        Text("${rider.flagToFlagSwapCount}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = if (rider.flagToFlagSwapCount > 0) SectorGreen else Slate400, modifier = Modifier.width(34.dp).padding(start = 6.dp))
        Text(gapText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = if (pos == 1) TelemetryCyan else if (rider.retired) ApexRed else Slate300, modifier = Modifier.width(58.dp), maxLines = 1)
        Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.CenterEnd) { InlineTireSparkline(points = rider.recentLaps) }
    }
}
