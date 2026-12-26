package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.RallySimulationEngine
import com.example.model.*
import com.example.ui.components.RaceControlLogRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.*

internal fun LazyListScope.rallyWeekendSection(
    weekend: RallyWeekendState,
    onRunNextStage: () -> Unit,
    onControlAction: (RallyControlAction) -> Unit,
    onApplyServicePark: (Map<String, RallyServiceRepairPlan>) -> Unit,
    onFinishRallyInstant: () -> Unit,
) {
    val activeStage = weekend.activeStage
    val sortedCrews = weekend.crews.sortedWith(
        compareBy<RallyCrewStatus> { it.retiredPermanently }
            .thenBy { it.retiredForLeg }
            .thenBy { it.cumulativeSeconds },
    )
    val leaderTime = sortedCrews.firstOrNull { !it.retiredPermanently && !it.retiredForLeg }?.cumulativeSeconds ?: 0.0
    val progress = (weekend.completedStagesCount.toFloat() / weekend.stages.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            TelemetryCard(borderColor = if (weekend.serviceParkOpen) CautionAmber else TelemetryCyan.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeStage != null) "LEG ${activeStage.leg} • ${activeStage.surface.label.uppercase()} • ${activeStage.distanceKm} KM" else "RALLY COMPLETE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeStage?.isPowerStage == true) GoldMedal else TelemetryCyan,
                        )
                        Text(
                            text = activeStage?.name ?: "Final Classification",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusBadge(
                        label = "${weekend.completedStagesCount}/${weekend.stages.size} SS",
                        accentColor = if (weekend.isComplete) SectorGreen else CautionAmber,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (activeStage?.isPowerStage == true) GoldMedal else TelemetryCyan,
                    trackColor = Slate800,
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (!weekend.serviceParkOpen && !weekend.isComplete) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRunNextStage,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("rally_run_stage_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeStage?.isPowerStage == true) GoldMedal else ApexRed,
                                contentColor = if (activeStage?.isPowerStage == true) Slate950 else PureWhite,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (activeStage?.isPowerStage == true) "Run Power Stage" else "Start Stage", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onFinishRallyInstant,
                            modifier = Modifier.height(48.dp).testTag("rally_finish_instant_btn"),
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                        ) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Finish", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("RALLY CONTROL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate400)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RallyControlAction.entries.forEach { action ->
                            val accent = when (action) {
                                RallyControlAction.VIRTUAL_SLOW_ZONE -> CautionAmber
                                RallyControlAction.NOMINAL_STAGE_TIME -> TelemetryCyan
                                RallyControlAction.CANCEL_STAGE -> ApexRed
                            }
                            FilterChip(
                                selected = action == RallyControlAction.VIRTUAL_SLOW_ZONE && weekend.activeSlowZone,
                                onClick = { onControlAction(action) },
                                label = { Text(action.shortLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = accent.copy(alpha = 0.12f),
                                    labelColor = accent,
                                    selectedContainerColor = accent.copy(alpha = 0.25f),
                                    selectedLabelColor = accent,
                                ),
                                modifier = Modifier.testTag("rally_ctrl_${action.name.lowercase()}"),
                            )
                        }
                    }
                } else if (weekend.isComplete) {
                    Button(
                        onClick = onFinishRallyInstant,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rally_lock_results_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Lock Official Rally Classification", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (weekend.serviceParkOpen) {
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                RallyServiceParkPanel(crews = sortedCrews, onApplyServicePark = onApplyServicePark)
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Point-to-Point Timed Standings", title = "Rally Timing Tower")
        }
    }

    item {
        TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = if (maxWidth < 385.dp) Modifier.horizontalScroll(rememberScrollState()).width(390.dp) else Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("P / #", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(42.dp))
                        Text("CREW / HEALTH", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                        Text("STAGE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(56.dp))
                        Text("OVERALL / GAP", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(82.dp))
                        Text("SPR", style = MaterialTheme.typography.labelSmall, color = CautionAmber, modifier = Modifier.width(28.dp))
                    }
                    HorizontalDivider(color = Slate800)
                    sortedCrews.forEachIndexed { idx, crew ->
                        RallyTimingRow(pos = idx + 1, crew = crew, leaderTime = leaderTime)
                        if (idx < sortedCrews.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Stage Control Log", title = "Special Stage Feed")
        }
    }
    items(weekend.lastEvents.take(8), key = { it.id }) { event ->
        RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun RallyTimingRow(pos: Int, crew: RallyCrewStatus, leaderTime: Double) {
    val teamColor = parseTeamColor(crew.teamColorHex)
    val isOut = crew.retiredPermanently || crew.retiredForLeg
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).testTag("rally_row_${crew.driverCode}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(42.dp)) {
            Text(
                text = if (crew.retiredPermanently) "DNF" else if (crew.retiredForLeg) "LEG" else "P$pos",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isOut) ApexRed else if (pos == 1) GoldMedal else PureWhite,
            )
            Text("#${crew.roadOrderPosition}", style = MaterialTheme.typography.labelSmall, color = Slate400)
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(3.dp).height(28.dp).clip(RoundedCornerShape(2.dp)).background(teamColor))
            Spacer(modifier = Modifier.width(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(crew.driverCode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (isOut) Slate400 else PureWhite, maxLines = 1)
                    if (crew.powerStageBonusPts > 0) StatusBadge("PS+${crew.powerStageBonusPts}", GoldMedal)
                    if (crew.superRallyPenaltySeconds > 0) StatusBadge("SR", CautionAmber)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    HealthMiniBar("S", crew.componentHealth.suspension)
                    HealthMiniBar("T", crew.componentHealth.transmission)
                    HealthMiniBar("R", crew.componentHealth.tires)
                }
                crew.stageNote?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = CautionAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text(
            text = if (isOut || crew.lastStageSeconds <= 0.0) "—" else RallySimulationEngine.formatTime(crew.lastStageSeconds),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
            color = Slate300,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
        )
        Column(modifier = Modifier.width(82.dp)) {
            Text(
                text = if (isOut) "OUT" else RallySimulationEngine.formatTime(crew.cumulativeSeconds),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                color = if (isOut) ApexRed else PureWhite,
                maxLines = 1,
            )
            if (!isOut) {
                Text(
                    text = RallySimulationEngine.formatGap(crew.cumulativeSeconds - leaderTime),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                    color = if (pos == 1) TelemetryCyan else Slate400,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = "${crew.spareTiresRemaining}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = when (crew.spareTiresRemaining) {
                0 -> ApexRed
                1 -> CautionAmber
                else -> SectorGreen
            },
            modifier = Modifier.width(28.dp),
        )
    }
}

@Composable
private fun HealthMiniBar(code: String, pct: Int) {
    val color = when {
        pct >= 75 -> SectorGreen
        pct >= 45 -> CautionAmber
        else -> ApexRed
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(code, style = MaterialTheme.typography.labelSmall, color = Slate400)
        Box(modifier = Modifier.width(20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Slate800)) {
            Box(modifier = Modifier.fillMaxWidth((pct / 100f).coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

@Composable
private fun RallyServiceParkPanel(
    crews: List<RallyCrewStatus>,
    onApplyServicePark: (Map<String, RallyServiceRepairPlan>) -> Unit,
) {
    val plans = remember(crews) {
        mutableStateMapOf<String, RallyServiceRepairPlan>().apply {
            crews.forEach { put(it.driverId, RallyServiceRepairPlan(it.driverId, it.componentHealth.suspension < 95, it.componentHealth.transmission < 95, it.spareTiresRemaining.coerceIn(1, 2))) }
        }
    }
    val activeCrews = crews.filter { !it.retiredPermanently }
    TelemetryCard(borderColor = CautionAmber) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Build, contentDescription = "Service park", tint = CautionAmber, modifier = Modifier.size(18.dp))
            Column {
                Text("30-MINUTE TIMED SERVICE PARK", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CautionAmber)
                Text("Exceeding 30 min adds +10s/min penalty • 2 spares carry slight weight", style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            activeCrews.forEach { crew ->
                val plan = plans[crew.driverId] ?: RallyServiceRepairPlan(crew.driverId)
                val mins = RallySimulationEngine.repairMinutesRequired(crew, plan.repairSuspension, plan.repairTransmission)
                val over = (mins - 30).coerceAtLeast(0)
                Surface(color = Slate950, border = BorderStroke(1.dp, if (over > 0) ApexRed else Slate800), shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${crew.driverCode} • S:${crew.componentHealth.suspension}% T:${crew.componentHealth.transmission}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text(if (over > 0) "$mins/30m (+${over * 10}s)" else "$mins/30m", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (over > 0) ApexRed else SectorGreen)
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = plan.repairSuspension, onClick = { plans[crew.driverId] = plan.copy(repairSuspension = !plan.repairSuspension) }, label = { Text("Repair Susp", style = MaterialTheme.typography.labelSmall) })
                            FilterChip(selected = plan.repairTransmission, onClick = { plans[crew.driverId] = plan.copy(repairTransmission = !plan.repairTransmission) }, label = { Text("Repair Trans", style = MaterialTheme.typography.labelSmall) })
                            FilterChip(selected = plan.spareTiresNextLoop == 1, onClick = { plans[crew.driverId] = plan.copy(spareTiresNextLoop = 1) }, label = { Text("1 Spare", style = MaterialTheme.typography.labelSmall) })
                            FilterChip(selected = plan.spareTiresNextLoop == 2, onClick = { plans[crew.driverId] = plan.copy(spareTiresNextLoop = 2) }, label = { Text("2 Spares", style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onApplyServicePark(plans.toMap()) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rally_exit_service_park_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text("Complete Service & Start Next Loop", fontWeight = FontWeight.Bold)
        }
    }
}
