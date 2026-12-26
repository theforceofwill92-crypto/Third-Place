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
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.EnduranceSimulationEngine
import com.example.model.*
import com.example.ui.components.RaceControlLogRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.*
import java.util.Locale

internal fun LazyListScope.enduranceWeekendSection(
    weekend: EnduranceWeekendState,
    onAdvanceTick: (Int) -> Unit,
    onDeployFlag: (EnduranceControlFlag) -> Unit,
    onRequestEarlyService: (String) -> Unit,
    onFinishInstant: () -> Unit,
) {
    item {
        EnduranceHeaderCard(
            weekend = weekend,
            onAdvanceTick = onAdvanceTick,
            onDeployFlag = onDeployFlag,
            onFinishInstant = onFinishInstant,
        )
    }

    item {
        EnduranceTimingBoardItem(
            weekend = weekend,
            onRequestEarlyService = onRequestEarlyService,
        )
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Endurance Race Control", title = "Multi-Class Event Feed")
        }
    }
    items(weekend.lastEvents.take(10), key = { it.id }) { event ->
        RaceControlLogRow(entry = event, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun EnduranceHeaderCard(
    weekend: EnduranceWeekendState,
    onAdvanceTick: (Int) -> Unit,
    onDeployFlag: (EnduranceControlFlag) -> Unit,
    onFinishInstant: () -> Unit,
) {
    val progress = (weekend.elapsedMinutes.toFloat() / weekend.durationMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val (skyColor, skyIcon) = when (weekend.timeOfDay) {
        EnduranceTimeOfDay.DAY -> CautionAmber to Icons.Filled.WbSunny
        EnduranceTimeOfDay.DUSK -> ApexRed to Icons.Filled.WbTwilight
        EnduranceTimeOfDay.NIGHT -> FastestPurple to Icons.Filled.NightsStay
        EnduranceTimeOfDay.DAWN -> TelemetryCyan to Icons.Filled.WbTwilight
    }
    val flagAccent = when (weekend.activeFlag) {
        EnduranceControlFlag.FCY, EnduranceControlFlag.SC -> CautionAmber
        EnduranceControlFlag.RED -> ApexRed
        EnduranceControlFlag.GREEN -> SectorGreen
    }

    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        TelemetryCard(borderColor = flagAccent.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${weekend.durationMinutes / 60}H MULTI-CLASS ENDURANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan,
                    )
                    Text(
                        text = "${EnduranceSimulationEngine.formatClock(weekend.elapsedMinutes)} / ${EnduranceSimulationEngine.formatClock(weekend.durationMinutes)}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                        ),
                        color = PureWhite,
                        maxLines = 1,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = skyColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, skyColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(skyIcon, contentDescription = weekend.timeOfDay.label, tint = skyColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${weekend.timeOfDay.label} • ${weekend.trackTempC}°C",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = skyColor,
                            )
                        }
                    }
                    StatusBadge(
                        label = if (weekend.isComplete) "CHEQUERED" else weekend.activeFlag.label,
                        accentColor = flagAccent,
                        showDot = !weekend.isComplete,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = if (weekend.isComplete) SectorGreen else skyColor,
                trackColor = Slate800,
            )
            if (weekend.durationMinutes >= 720) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (weekend.halfDistanceAwarded) "Half-distance bonus points awarded" else "Half-distance bonus points at ${EnduranceSimulationEngine.formatClock(weekend.durationMinutes / 2)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (weekend.halfDistanceAwarded) FastestPurple else Slate400,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (!weekend.isComplete) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAdvanceTick(15) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("endurance_tick_15m_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+15m Tick", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onAdvanceTick(60) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("endurance_tick_1h_btn"),
                        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("+1H Fast", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onFinishInstant,
                        modifier = Modifier.height(48.dp).testTag("endurance_finish_instant_btn"),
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
                Text("ENDURANCE RACE CONTROL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate400)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EnduranceControlFlag.entries.forEach { flag ->
                        val accent = when (flag) {
                            EnduranceControlFlag.FCY, EnduranceControlFlag.SC -> CautionAmber
                            EnduranceControlFlag.RED -> ApexRed
                            EnduranceControlFlag.GREEN -> SectorGreen
                        }
                        val label = when (flag) {
                            EnduranceControlFlag.FCY -> "FCY"
                            EnduranceControlFlag.SC -> "Safety Car"
                            EnduranceControlFlag.RED -> "Red Flag"
                            EnduranceControlFlag.GREEN -> "Resume"
                        }
                        FilterChip(
                            selected = weekend.activeFlag == flag,
                            onClick = { onDeployFlag(flag) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = accent.copy(alpha = 0.12f),
                                labelColor = accent,
                                selectedContainerColor = accent.copy(alpha = 0.28f),
                                selectedLabelColor = PureWhite,
                            ),
                            modifier = Modifier.testTag("endurance_flag_${flag.name.lowercase(Locale.US)}"),
                        )
                    }
                }
            } else {
                Button(
                    onClick = onFinishInstant,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("endurance_lock_results_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Lock Official Endurance Classification", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EnduranceTimingBoardItem(
    weekend: EnduranceWeekendState,
    onRequestEarlyService: (String) -> Unit,
) {
    var classFilter by remember { mutableStateOf<EnduranceCarClass?>(null) }
    var selectedTeamId by remember { mutableStateOf<String?>(null) }

    val sortedCars = remember(weekend.cars, classFilter) {
        weekend.cars
            .filter { classFilter == null || it.carClass == classFilter }
            .sortedWith(
                compareByDescending<EnduranceCarStatus> { !it.retired }
                    .thenByDescending { it.lapsCompleted }
                    .thenBy { it.totalSeconds + it.penaltyMinutes * 60.0 },
            )
    }
    val leaderLaps = sortedCars.firstOrNull { !it.retired }?.lapsCompleted ?: 0
    val leaderSeconds = sortedCars.firstOrNull { !it.retired }?.totalSeconds ?: 0.0

    selectedTeamId?.let { id ->
        weekend.cars.find { it.teamId == id }?.let { selectedCar ->
            EndurancePitBoxDialog(
                car = selectedCar,
                onRequestEarlyService = {
                    onRequestEarlyService(selectedCar.teamId)
                    selectedTeamId = null
                },
                onDismiss = { selectedTeamId = null },
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(eyebrow = "Tap row for Pit Box Stint Card", title = "Multi-Class Timing Tower")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = classFilter == null,
                onClick = { classFilter = null },
                label = { Text("All Classes (${weekend.cars.size})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                modifier = Modifier.testTag("endurance_filter_all"),
            )
            FilterChip(
                selected = classFilter == EnduranceCarClass.HYPERCAR,
                onClick = { classFilter = EnduranceCarClass.HYPERCAR },
                label = { Text("HYPERCAR (${weekend.cars.count { it.carClass == EnduranceCarClass.HYPERCAR }})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                modifier = Modifier.testTag("endurance_filter_hypercar"),
            )
            FilterChip(
                selected = classFilter == EnduranceCarClass.GT_PRO_AM,
                onClick = { classFilter = EnduranceCarClass.GT_PRO_AM },
                label = { Text("GT_PRO_AM (${weekend.cars.count { it.carClass == EnduranceCarClass.GT_PRO_AM }})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                modifier = Modifier.testTag("endurance_filter_gt"),
            )
        }

        TelemetryCard {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val minTableWidth = 432.dp
                Column(
                    modifier = if (maxWidth < minTableWidth) {
                        Modifier.horizontalScroll(rememberScrollState()).width(minTableWidth)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("P/CLS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(44.dp))
                        Text("CAR / ACTIVE DRIVER", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                        Text("LAPS/GAP", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(62.dp))
                        Text("NRG", style = MaterialTheme.typography.labelSmall, color = SectorGreen, modifier = Modifier.width(36.dp))
                        Text("FATIGUE", style = MaterialTheme.typography.labelSmall, color = CautionAmber, modifier = Modifier.width(48.dp))
                        Text("DRIVE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(56.dp))
                        Text("TIRE", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(38.dp))
                    }
                    HorizontalDivider(color = Slate800)
                    sortedCars.forEachIndexed { idx, car ->
                        EnduranceTimingRow(
                            pos = idx + 1,
                            car = car,
                            leaderLaps = leaderLaps,
                            leaderSeconds = leaderSeconds,
                            onClick = { selectedTeamId = car.teamId },
                        )
                        if (idx < sortedCars.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}
