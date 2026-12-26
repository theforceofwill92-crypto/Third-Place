package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.RaceControlLogRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.*

internal fun LazyListScope.stockCarWeekendSection(
    weekend: StockCarWeekendState,
    actions: StockCarActions,
) {
    val sorted = weekend.entries.sortedWith(
        compareByDescending<StockCarEntryStatus> { !it.retired }
            .thenByDescending { it.lapsCompleted }
            .thenBy { it.totalSeconds },
    )
    val leaderLaps = sorted.firstOrNull { !it.retired }?.lapsCompleted ?: 0
    val leaderSeconds = sorted.firstOrNull { !it.retired }?.totalSeconds ?: 0.0
    val isCaution = weekend.activeFlag == TrackFlag.SC || weekend.activeFlag == TrackFlag.YELLOW || weekend.activeFlag == TrackFlag.RED || weekend.cautionPendingChooseCone

    item {
        StockCarStageHeaderCard(weekend = weekend, actions = actions)
    }

    if (isCaution && !weekend.isComplete) {
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                StockCarChooseConeStrip(weekend = weekend, onExecuteRestart = actions.onChooseConeRestart)
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(
                eyebrow = if (weekend.isSuperspeedway) "Draft Trains & Pit Limit ${weekend.pitSpeedLimitMph.toInt()} mph" else "Pit Limit ${weekend.pitSpeedLimitMph.toInt()} mph • Choose-Cone Format",
                title = "Stock Car Timing Tower",
            )
        }
    }

    item {
        TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val minTableWidth = 424.dp
                Column(
                    modifier = if (maxWidth < minTableWidth) {
                        Modifier.horizontalScroll(rememberScrollState()).width(minTableWidth)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("P/PTS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(38.dp))
                        Text("DRIVER / FLAGS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                        Text("TRAIN", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(46.dp))
                        Text("LANE", style = MaterialTheme.typography.labelSmall, color = FastestPurple, modifier = Modifier.width(32.dp))
                        Text("LAP/GAP", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(60.dp))
                        Text("TMP", style = MaterialTheme.typography.labelSmall, color = CautionAmber, modifier = Modifier.width(34.dp))
                        Text("TIRE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(38.dp))
                    }
                    HorizontalDivider(color = Slate800)
                    sorted.forEachIndexed { idx, entry ->
                        StockCarTimingRow(
                            pos = idx + 1,
                            entry = entry,
                            leaderLaps = leaderLaps,
                            leaderSeconds = leaderSeconds,
                            showDraftTag = weekend.isSuperspeedway,
                        )
                        if (idx < sorted.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Race Control & Pit Road", title = "Stock Car Live Feed")
        }
    }
    items(weekend.lastEvents.take(10), key = { it.id }) { event ->
        RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun StockCarStageHeaderCard(
    weekend: StockCarWeekendState,
    actions: StockCarActions,
) {
    val cfg = weekend.stageConfig
    val stageLabel = when {
        weekend.isComplete -> "CHEQUERED FLAG"
        cfg.currentStage == 1 -> "STAGE 1"
        cfg.currentStage == 2 -> "STAGE 2"
        else -> "FINAL STAGE"
    }
    val targetLap = when (cfg.currentStage) {
        1 -> cfg.stage1EndLap
        2 -> cfg.stage2EndLap
        else -> cfg.totalLaps
    }
    val lapsToTarget = (targetLap - weekend.currentLap).coerceAtLeast(0)
    val progress = (weekend.currentLap.toFloat() / cfg.totalLaps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val freePassCandidate = weekend.entries.find { it.luckyDogEligible }?.driverCode ?: weekend.lastFreePassDriverCode ?: "NONE"

    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        TelemetryCard(borderColor = if (weekend.cautionPendingChooseCone) CautionAmber else TelemetryCyan.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$stageLabel • LAP ${weekend.currentLap} / ${cfg.totalLaps}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                        color = PureWhite,
                    )
                    Text(
                        text = if (weekend.isComplete) "Official stage & race classification ready" else if (cfg.currentStage <= 2) "$lapsToTarget laps to green-checkered Stage ${cfg.currentStage} flag" else "$lapsToTarget laps to Checkered Flag",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (weekend.overtimeAttemptsUsed > 0) StatusBadge("OT #${weekend.overtimeAttemptsUsed}", ApexRed)
                    StatusBadge(
                        label = weekend.activeFlag.label,
                        accentColor = when (weekend.activeFlag) {
                            TrackFlag.RED -> ApexRed
                            TrackFlag.SC, TrackFlag.YELLOW, TrackFlag.VSC -> CautionAmber
                            TrackFlag.GREEN -> SectorGreen
                        },
                        showDot = !weekend.isComplete,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = if (weekend.cautionPendingChooseCone) CautionAmber else SectorGreen,
                trackColor = Slate800,
            )
            if (cfg.completedStageWinners.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    cfg.completedStageWinners.forEach { w ->
                        StatusBadge("S${w.stage} WIN: ${w.driverCode}", GoldMedal)
                    }
                    if (weekend.isSuperspeedway) StatusBadge("DRAFT PACK ACTIVE", TelemetryCyan)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (!weekend.isComplete) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { actions.onAdvanceLaps(5) },
                        enabled = !weekend.cautionPendingChooseCone,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("stock_advance_5_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+5 Laps", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { actions.onAdvanceLaps(20) },
                        enabled = !weekend.cautionPendingChooseCone,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("stock_advance_20_btn"),
                        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("+20 Laps", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = actions.onFinishInstant,
                        modifier = Modifier.height(48.dp).testTag("stock_finish_instant_btn"),
                        border = BorderStroke(1.dp, Slate800),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = "Finish race", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Finish", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("RACE CONTROL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate400)
                    Text("Free Pass Check: $freePassCandidate", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SectorGreen)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = actions.onWaveStageCaution,
                        label = { Text("Wave Stage Caution", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                        modifier = Modifier.testTag("stock_wave_stage_caution_btn"),
                    )
                    listOf(TrackFlag.VSC to "VSC", TrackFlag.SC to "Full SC", TrackFlag.RED to "Red Flag", TrackFlag.GREEN to "Green").forEach { (flag, lbl) ->
                        val accent = when (flag) {
                            TrackFlag.RED -> ApexRed
                            TrackFlag.SC, TrackFlag.VSC -> CautionAmber
                            else -> SectorGreen
                        }
                        FilterChip(
                            selected = weekend.activeFlag == flag,
                            onClick = { actions.onDeployFlag(flag) },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = accent.copy(alpha = 0.12f),
                                labelColor = accent,
                                selectedContainerColor = accent.copy(alpha = 0.28f),
                                selectedLabelColor = PureWhite,
                            ),
                            modifier = Modifier.testTag("stock_flag_${flag.name.lowercase()}"),
                        )
                    }
                }
            } else {
                Button(
                    onClick = actions.onFinishInstant,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_lock_results_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Lock Official Stock Car Classification", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
