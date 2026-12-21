package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.TrendSeries
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import kotlin.math.ceil

@Composable
fun ChampionshipTrendChart(
    title: String,
    eyebrow: String,
    seriesList: List<TrendSeries>,
    roundCount: Int,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember(seriesList) { mutableStateOf<String?>(null) }

    TelemetryCard(modifier = modifier, borderColor = TelemetryCyan.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            }
            if (roundCount > 0) {
                StatusBadge(label = "$roundCount RD${if (roundCount == 1) "" else "S"}", accentColor = TelemetryCyan)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (seriesList.isEmpty() || roundCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Slate950),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.ShowChart, contentDescription = null, tint = Slate400, modifier = Modifier.size(28.dp))
                    Text("Complete Round 1 to plot live championship telemetry.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            }
        } else {
            val maxPts = seriesList.flatMap { it.pointsByRound }.maxOrNull()?.coerceAtLeast(10) ?: 25
            val yCeiling = (ceil(maxPts / 25.0) * 25.0).toFloat().coerceAtLeast(25f)
            val totalSteps = (seriesList.firstOrNull()?.pointsByRound?.size ?: 1) - 1

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Slate950)
                    .padding(start = 34.dp, end = 14.dp, top = 14.dp, bottom = 22.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Horizontal grid lines (4 intervals)
                    for (step in 0..4) {
                        val y = h - (h * step / 4f)
                        drawLine(
                            color = Slate800,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = if (step == 0) 2f else 1f,
                        )
                    }
                    // Draw unselected lines first so highlighted line renders crisp on top
                    val ordered = seriesList.sortedBy { if (it.id == selectedId) 1 else 0 }
                    ordered.forEach { s ->
                        val isDimmed = selectedId != null && selectedId != s.id
                        val color = parseTeamColor(s.colorHex).copy(alpha = if (isDimmed) 0.22f else 1f)
                        val strokeWidth = if (s.id == selectedId) 6f else 3.5f
                        val path = Path()
                        s.pointsByRound.forEachIndexed { idx, pts ->
                            val x = if (totalSteps <= 0) w else (idx.toFloat() / totalSteps.toFloat()) * w
                            val y = h - ((pts.toFloat() / yCeiling) * h)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        // Marker dots at every round for selected series, or end-cap dot otherwise
                        s.pointsByRound.forEachIndexed { idx, pts ->
                            if (s.id == selectedId || idx == s.pointsByRound.lastIndex) {
                                val x = if (totalSteps <= 0) w else (idx.toFloat() / totalSteps.toFloat()) * w
                                val y = h - ((pts.toFloat() / yCeiling) * h)
                                drawCircle(
                                    color = color,
                                    radius = if (s.id == selectedId) 6f else 5f,
                                    center = Offset(x, y),
                                )
                            }
                        }
                    }
                }
            }

            // Axis bounds caption
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "R0 • 0 PTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                    color = Slate400,
                )
                Text(
                    text = "MAX ${yCeiling.toInt()} PTS • R$totalSteps",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                    color = Slate400,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                seriesList.forEach { s ->
                    val active = selectedId == s.id
                    val accent = parseTeamColor(s.colorHex)
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedId = if (active) null else s.id }
                            .testTag("chart_legend_${s.id}"),
                        color = if (active) accent.copy(alpha = 0.2f) else Slate900,
                        border = BorderStroke(1.dp, if (active) accent else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(accent, CircleShape))
                            Text(
                                text = s.shortCode,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) PureWhite else Slate400,
                            )
                            Text(
                                text = "${s.latestPoints}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = accent,
                            )
                        }
                    }
                }
            }
            selectedId?.let { id ->
                seriesList.find { it.id == id }?.let { picked ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${picked.label}: " + picked.pointsByRound.drop(1).mapIndexed { i, p -> "R${i + 1}:$p" }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                        color = parseTeamColor(picked.colorHex),
                    )
                }
            }
        }
    }
}
