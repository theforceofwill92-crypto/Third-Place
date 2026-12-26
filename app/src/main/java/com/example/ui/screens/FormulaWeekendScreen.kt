package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.engine.TelemetryFormat
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

data class FormulaActions(
    val onStartRaceFromQuali: () -> Unit = {},
    val onAdvanceLaps: (Int) -> Unit = {},
    val onDeployFlag: (TrackFlag) -> Unit = {},
    val onFinishInstant: () -> Unit = {},
)

@Composable
fun FormulaWeekendScreen(
    weekend: FormulaWeekendState,
    roundLabel: String,
    actions: FormulaActions,
    modifier: Modifier = Modifier,
) {
    var activeSegment by remember { mutableStateOf(FormulaQualifyingSegment.Q3) }
    val sorted = weekend.cars.sortedWith(
        compareByDescending<FormulaCarStatus> { !it.retired }
            .thenByDescending { it.lapsCompleted }
            .thenBy { it.totalSeconds + it.penaltySeconds },
    )
    val leaderSec = sorted.firstOrNull { !it.retired }?.totalSeconds ?: 0.0
    val lapsLeft = (weekend.totalLaps - weekend.currentLap).coerceAtLeast(0)
    val progress = (weekend.currentLap.toFloat() / weekend.totalLaps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                Image(painter = painterResource(id = R.drawable.img_circuit_banner), contentDescription = "Formula circuit banner", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Slate950.copy(alpha = 0.25f), Slate950))))
                Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(roundLabel, ApexRed, showDot = true)
                        StatusBadge("FORMULA", FastestPurple)
                        WeatherChip(weather = weekend.rainIntensity)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(weekend.trackName, style = MaterialTheme.typography.headlineMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (weekend.isQualifyingPhase) {
            item {
                FormulaKnockoutCard(
                    quali = weekend.knockoutQualifying,
                    selected = activeSegment,
                    onSelect = { activeSegment = it },
                    onStartRace = actions.onStartRaceFromQuali,
                )
            }
        } else {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TelemetryCard(borderColor = if (weekend.activeFlag == TrackFlag.SC) CautionAmber else TelemetryCyan.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("LAP ${weekend.currentLap} / ${weekend.totalLaps}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold), color = PureWhite)
                                Text(if (weekend.wasDryThroughout) "Mandatory 2 Dry Compounds Active • DRS after Lap 2" else "Wet Declared — 2-Compound rule waived", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                            }
                            StatusBadge(weekend.activeFlag.label, if (weekend.activeFlag == TrackFlag.GREEN) SectorGreen else CautionAmber)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), color = SectorGreen, trackColor = Slate800)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (!weekend.isComplete) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { actions.onAdvanceLaps(3) }, modifier = Modifier.weight(1f).height(48.dp).testTag("formula_adv_3_btn"), colors = ButtonDefaults.buttonColors(containerColor = ApexRed)) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("+3 Laps", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { actions.onAdvanceLaps(10) }, modifier = Modifier.weight(1f).height(48.dp).testTag("formula_adv_10_btn"), border = BorderStroke(1.dp, TelemetryCyan)) {
                                    Text("+10 Laps", color = TelemetryCyan, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = actions.onFinishInstant, modifier = Modifier.height(48.dp).testTag("formula_finish_btn"), border = BorderStroke(1.dp, Slate800)) {
                                    Icon(Icons.Filled.FastForward, contentDescription = "Finish race", tint = Slate300, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(TrackFlag.VSC to "VSC", TrackFlag.SC to "SC", TrackFlag.RED to "Red", TrackFlag.GREEN to "Green").forEach { (f, lbl) ->
                                    FilterChip(selected = weekend.activeFlag == f, onClick = { actions.onDeployFlag(f) }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) })
                                }
                            }
                        } else {
                            Button(onClick = actions.onFinishInstant, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("formula_lock_results_btn"), colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950)) {
                                Text("Lock Official Formula Classification", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item { Box(modifier = Modifier.padding(horizontal = 16.dp)) { SectionHeader(eyebrow = "DRS Trains • Compound Rule • Track Limits", title = "Formula Timing Tower") } }
            item {
                TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val minW = 440.dp
                        Column(modifier = if (maxWidth < minW) Modifier.horizontalScroll(rememberScrollState()).width(minW) else Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                Text("P", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(30.dp))
                                Text("DRIVER / DRS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                                Text("CMP", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(66.dp))
                                Text("TL", style = MaterialTheme.typography.labelSmall, color = CautionAmber, modifier = Modifier.width(42.dp))
                                Text("GAP", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(56.dp))
                                Text("TIRE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(38.dp))
                            }
                            HorizontalDivider(color = Slate800)
                            sorted.forEachIndexed { idx, c ->
                                FormulaTimingRow(pos = idx + 1, car = c, leaderSec = leaderSec, warnTwoCompound = weekend.wasDryThroughout && lapsLeft <= 10 && !c.mandatoryTwoCompoundSatisfied)
                                if (idx < sorted.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }

        item { Box(modifier = Modifier.padding(horizontal = 16.dp)) { SectionHeader(eyebrow = "Race Control & Stewards", title = "Formula Feed") } }
        items(weekend.lastEvents.take(10), key = { it.id }) { event ->
            RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun FormulaKnockoutCard(
    quali: FormulaQualifyingResult,
    selected: FormulaQualifyingSegment,
    onSelect: (FormulaQualifyingSegment) -> Unit,
    onStartRace: () -> Unit,
) {
    val rows = when (selected) {
        FormulaQualifyingSegment.Q1 -> quali.q1Rows
        FormulaQualifyingSegment.Q2 -> quali.q2Rows
        FormulaQualifyingSegment.Q3 -> quali.q3Rows
    }
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        TelemetryCard(borderColor = FastestPurple.copy(alpha = 0.55f)) {
            Text("Q1 / Q2 / Q3 KNOCKOUT TRACKER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FastestPurple)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormulaQualifyingSegment.entries.forEach { seg ->
                    FilterChip(selected = selected == seg, onClick = { onSelect(seg) }, label = { Text(seg.label, fontWeight = FontWeight.Bold) }, modifier = Modifier.testTag("formula_seg_${seg.label.lowercase()}"))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            rows.forEachIndexed { idx, row ->
                val isElim = row.eliminatedIn == selected
                val isCutoffBorder = (selected == FormulaQualifyingSegment.Q1 || selected == FormulaQualifyingSegment.Q2) && idx > 0 && rows[idx - 1].eliminatedIn == null && isElim
                if (isCutoffBorder) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = ApexRed)
                        Text("  KNOCKOUT CUTOFF  ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ApexRed)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = ApexRed)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("P${idx + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isElim) ApexRed else SectorGreen, modifier = Modifier.width(30.dp))
                    Box(modifier = Modifier.width(3.dp).height(18.dp).background(parseTeamColor(row.teamColorHex)))
                    Spacer(Modifier.width(6.dp))
                    Text(row.driverCode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (isElim) Slate400 else PureWhite, modifier = Modifier.weight(1f))
                    Text(TelemetryFormat.lapTime(row.lapSeconds), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = if (idx == 0) FastestPurple else Slate300)
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(if (isElim) "OUT" else if (selected == FormulaQualifyingSegment.Q3 && idx == 0) "POLE" else "ADV", if (isElim) ApexRed else SectorGreen)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onStartRace, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("formula_start_race_btn"), colors = ButtonDefaults.buttonColors(containerColor = ApexRed)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Lights Out — Start Grand Prix", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FormulaTimingRow(pos: Int, car: FormulaCarStatus, leaderSec: Double, warnTwoCompound: Boolean) {
    val gapText = if (car.retired) "OUT" else if (pos == 1) "LEAD" else String.format(Locale.US, "+%.2fs", (car.totalSeconds - leaderSec).coerceAtLeast(0.0))
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("formula_row_${car.driverCode}"), verticalAlignment = Alignment.CenterVertically) {
        Text(if (car.retired) "DNF" else "P$pos", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (car.retired) ApexRed else if (pos == 1) GoldMedal else PureWhite, modifier = Modifier.width(30.dp))
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(3.dp).height(26.dp).background(parseTeamColor(car.teamColorHex)))
            Spacer(Modifier.width(6.dp))
            Column {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(car.driverCode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (car.retired) Slate400 else PureWhite)
                    if (car.drsEnabledThisLap) StatusBadge("DRS", SectorGreen)
                    if (car.drsTrainId != null) StatusBadge(car.drsTrainId, TelemetryCyan)
                }
                Text(car.driverName, style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(modifier = Modifier.width(66.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            car.dryCompoundsUsed.distinct().forEach { cmp ->
                val lbl = when (cmp) { TireCompound.SOFT -> "S"; TireCompound.MEDIUM -> "M"; TireCompound.HARD -> "H"; else -> "W" }
                val col = when (cmp) { TireCompound.SOFT -> ApexRed; TireCompound.MEDIUM -> CautionAmber; else -> PureWhite }
                Surface(color = col.copy(alpha = 0.2f), shape = RoundedCornerShape(3.dp)) {
                    Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = col, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            if (warnTwoCompound) Icon(Icons.Filled.Warning, contentDescription = "Needs 2nd dry compound", tint = ApexRed, modifier = Modifier.size(14.dp))
        }
        Row(modifier = Modifier.width(42.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            (0..3).forEach { i ->
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (i < car.trackLimitsStrikes) (if (car.trackLimitsStrikes >= 4) ApexRed else CautionAmber) else Slate800))
            }
        }
        Text(gapText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = if (pos == 1) TelemetryCyan else if (car.retired) ApexRed else Slate300, modifier = Modifier.width(56.dp), maxLines = 1)
        Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.CenterEnd) { InlineTireSparkline(points = car.recentLaps) }
    }
}
