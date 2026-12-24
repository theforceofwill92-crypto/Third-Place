package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AnalyticsEngine
import com.example.model.LeagueState
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt

private data class ChartSeries(
    val id: String,
    val label: String,
    val color: Color,
    val pointsByRound: List<Int>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsTitleFightTab(
    league: LeagueState,
    modifier: Modifier = Modifier,
) {
    var showConstructors by remember { mutableStateOf(false) }
    var topFiveOnly by remember { mutableStateOf(true) }
    val snapshots = remember(league.commercial.roundSnapshots, league.completedRaces) {
        AnalyticsEngine.getOrDeriveSnapshots(league)
    }
    var selectedIdx by remember(snapshots.size) { mutableIntStateOf((snapshots.size - 1).coerceAtLeast(0)) }

    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val driverMap = remember(league.drivers) { league.drivers.associateBy { it.id } }

    val seriesList = remember(snapshots, showConstructors, topFiveOnly, teamMap, driverMap) {
        if (snapshots.isEmpty()) return@remember emptyList()
        val lastSnap = snapshots.last()
        val raw = if (showConstructors) {
            lastSnap.teamStandings.map { standing ->
                val tm = teamMap[standing.teamId]
                ChartSeries(
                    id = standing.teamId,
                    label = tm?.shortName ?: "TM",
                    color = parseTeamColor(tm?.primaryColorHex ?: "#00E5FF"),
                    pointsByRound = snapshots.map { s -> s.teamStandings.find { it.teamId == standing.teamId }?.points ?: 0 },
                )
            }
        } else {
            lastSnap.driverStandings.map { standing ->
                val drv = driverMap[standing.driverId]
                val tm = teamMap[drv?.teamId]
                ChartSeries(
                    id = standing.driverId,
                    label = drv?.code ?: "DRV",
                    color = parseTeamColor(tm?.primaryColorHex ?: "#00E5FF"),
                    pointsByRound = snapshots.map { s -> s.driverStandings.find { it.driverId == standing.driverId }?.points ?: 0 },
                )
            }
        }
        if (topFiveOnly) raw.take(5) else raw
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TelemetryCard {
            SectionHeader(eyebrow = "Cumulative Points", title = "Title Fight Progression")
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = !showConstructors,
                    onClick = { showConstructors = false },
                    label = { Text("Drivers/Riders", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                    modifier = Modifier.testTag("analytics_mode_drivers"),
                )
                FilterChip(
                    selected = showConstructors,
                    onClick = { showConstructors = true },
                    label = { Text("Constructors", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                    modifier = Modifier.testTag("analytics_mode_teams"),
                )
                FilterChip(
                    selected = topFiveOnly,
                    onClick = { topFiveOnly = !topFiveOnly },
                    label = { Text(if (topFiveOnly) "Top 5 Only" else "Full Grid", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                    modifier = Modifier.testTag("analytics_filter_top5"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (snapshots.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)).background(Slate950),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Complete Round 1 to populate live telemetry curves.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            } else {
                val maxPts = (seriesList.flatMap { it.pointsByRound }.maxOrNull() ?: 25).coerceAtLeast(25)
                val safeIdx = selectedIdx.coerceIn(0, snapshots.lastIndex)
                val activeSnap = snapshots[safeIdx]

                // Interactive Multi-Line Canvas Chart
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Slate950)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .pointerInput(snapshots.size) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIdx = (frac * (snapshots.size - 1)).roundToInt().coerceIn(0, snapshots.lastIndex)
                            }
                        }
                        .pointerInput(snapshots.size) {
                            detectHorizontalDragGestures { change, _ ->
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIdx = (frac * (snapshots.size - 1)).roundToInt().coerceIn(0, snapshots.lastIndex)
                            }
                        }
                        .testTag("analytics_title_chart"),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        for (g in 0..4) {
                            val y = h - (g / 4f) * h
                            drawLine(Slate800, Offset(0f, y), Offset(w, y), 1f, pathEffect = dash)
                        }
                        val stepX = if (snapshots.size <= 1) 0f else w / (snapshots.size - 1).toFloat()
                        val crossX = if (snapshots.size <= 1) w / 2f else safeIdx * stepX
                        drawLine(TelemetryCyan.copy(alpha = 0.65f), Offset(crossX, 0f), Offset(crossX, h), 2f, pathEffect = dash)

                        seriesList.forEach { series ->
                            val path = Path()
                            series.pointsByRound.forEachIndexed { idx, pts ->
                                val x = if (snapshots.size <= 1) w / 2f else idx * stepX
                                val y = h - (pts.toFloat() / maxPts.toFloat()) * (h - 8f) - 4f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            if (snapshots.size > 1) {
                                drawPath(path, color = series.color, style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            val activePts = series.pointsByRound.getOrElse(safeIdx) { 0 }
                            val dotY = h - (activePts.toFloat() / maxPts.toFloat()) * (h - 8f) - 4f
                            drawCircle(color = series.color, radius = 6f, center = Offset(crossX, dotY))
                            drawCircle(color = Slate950, radius = 2.5f, center = Offset(crossX, dotY))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap or drag chart to inspect any round • Scale: 0–$maxPts pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Crosshair Readout Card
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Slate950).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "RD ${activeSnap.round} • ${activeSnap.trackName}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TelemetryCyan,
                        )
                        Text(
                            text = "FAN ${activeSnap.fanInterest}% • TV ${activeSnap.tvRating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                            color = Slate300,
                        )
                    }
                    HorizontalDivider(color = Slate800)
                    val sortedAtRound = seriesList.map { it to it.pointsByRound.getOrElse(safeIdx) { 0 } }
                        .sortedByDescending { it.second }
                    val leaderPts = sortedAtRound.firstOrNull()?.second ?: 0
                    sortedAtRound.take(6).forEachIndexed { idx, (series, pts) ->
                        val gap = pts - leaderPts
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(series.color))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "P${idx + 1} ${series.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$pts pts",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.width(64.dp),
                            )
                            Text(
                                text = if (idx == 0) "LEAD" else "$gap",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                                color = if (idx == 0) TelemetryCyan else Slate400,
                                modifier = Modifier.width(42.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
