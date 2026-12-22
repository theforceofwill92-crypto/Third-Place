package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.LapTelemetryPoint
import com.example.model.LiveCarTelemetry
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

/**
 * Compact inline Canvas sparkline visualizing recent tire-life drop-off and degradation spike cues.
 */
@Composable
fun InlineTireSparkline(
    points: List<LapTelemetryPoint>,
    modifier: Modifier = Modifier,
) {
    val latestLife = points.lastOrNull()?.tireLifePct ?: 100
    val lineColor = when {
        latestLife < 30 -> ApexRed
        latestLife < 55 -> CautionAmber
        else -> SectorGreen
    }
    Box(
        modifier = modifier
            .width(34.dp)
            .height(16.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Slate950),
    ) {
        if (points.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val w = size.width
                val h = size.height
                val path = Path()
                points.forEachIndexed { idx, pt ->
                    val x = (idx.toFloat() / (points.size - 1).toFloat()) * w
                    val y = h - ((pt.tireLifePct.coerceIn(0, 100) / 100f) * h)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, lineColor, style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val last = points.last()
                drawCircle(lineColor, radius = 2.6f, center = Offset(w, h - (last.tireLifePct / 100f) * h))
            }
        }
    }
}

/**
 * Expanded dual-line tire wear & lap-time degradation chart shown when tapping a live timing row.
 */
@Composable
fun DriverTelemetryDetailDialog(
    car: LiveCarTelemetry,
    onDismiss: () -> Unit,
) {
    val pts = car.recentLaps
    val minTime = pts.minOfOrNull { it.lapTimeSeconds } ?: 0.0
    val maxTime = pts.maxOfOrNull { it.lapTimeSeconds } ?: (minTime + 1.0)
    val timeSpan = (maxTime - minTime).coerceAtLeast(0.8)
    val dropAlert = car.tireLifePct < 30 || (pts.size >= 2 && (pts.last().lapTimeSeconds - minTime) > 1.8)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = PureWhite,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("${car.driverCode} • P${car.position} Telemetry", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("${car.compound.displayName} • ${car.tireLifePct}% life • ${car.pits} stops", style = MaterialTheme.typography.labelSmall, color = Slate400)
                }
                StatusBadge(
                    label = if (dropAlert) "CLIFF ALERT" else "STABLE",
                    accentColor = if (dropAlert) ApexRed else SectorGreen,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (pts.size < 2) {
                    Text("Collecting rolling 10-lap telemetry data...", style = MaterialTheme.typography.bodySmall, color = Slate300)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Slate950)
                            .padding(12.dp),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            for (i in 0..3) {
                                val y = h * (i / 3f)
                                drawLine(Slate800, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                            }
                            val wearPath = Path()
                            val pacePath = Path()
                            pts.forEachIndexed { idx, p ->
                                val x = (idx.toFloat() / (pts.size - 1).toFloat()) * w
                                val wy = h - ((p.tireLifePct.coerceIn(0, 100) / 100f) * h)
                                val py = h - (((p.lapTimeSeconds - minTime) / timeSpan).toFloat().coerceIn(0f, 1f) * h)
                                if (idx == 0) {
                                    wearPath.moveTo(x, wy); pacePath.moveTo(x, py)
                                } else {
                                    wearPath.lineTo(x, wy); pacePath.lineTo(x, py)
                                }
                            }
                            drawPath(wearPath, if (car.tireLifePct < 30) ApexRed else SectorGreen, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(pacePath, TelemetryCyan, style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "● Tire Life (${pts.first().tireLifePct}% → ${pts.last().tireLifePct}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                            color = if (car.tireLifePct < 30) ApexRed else SectorGreen,
                        )
                        Text(
                            text = "● Pace Spike +${String.format("%.2f", pts.last().lapTimeSeconds - minTime)}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                            color = TelemetryCyan,
                        )
                    }
                    Text(
                        text = "Best recent: ${TelemetryFormat.lapTime(minTime)} • Last: ${TelemetryFormat.lapTime(pts.last().lapTimeSeconds)}" +
                            if (dropAlert) " — Imminent pit window recommended." else " — Degradation within target slope.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate300,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TelemetryCyan, fontWeight = FontWeight.Bold) }
        },
    )
}
