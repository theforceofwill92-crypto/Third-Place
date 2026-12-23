package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.RainIntensity
import com.example.model.WeatherRadarState
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun WeatherRadarWidget(
    radar: WeatherRadarState,
    modifier: Modifier = Modifier,
) {
    val accent = when (radar.rainIntensity) {
        RainIntensity.MONSOON -> ApexRed
        RainIntensity.DOWNPOUR -> TelemetryCyan
        RainIntensity.DRIZZLE -> CautionAmber
        RainIntensity.DRY -> SectorGreen
    }
    val sweepTransition = rememberInfiniteTransition(label = "radar_sweep")
    val angle by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep_angle",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Slate950)
            .border(1.dp, if (radar.crossoverAlert != null) CautionAmber else Slate800, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .testTag("weather_radar_widget"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Animated Sweep Canvas
            Canvas(modifier = Modifier.size(54.dp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = Slate800, radius = radius, center = center, style = Stroke(1.5f))
                drawCircle(color = Slate800.copy(alpha = 0.7f), radius = radius * 0.62f, center = center, style = Stroke(1f))
                drawLine(Slate800, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)
                drawLine(Slate800, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)
                if (radar.trackWetness > 5) {
                    val cellRadius = radius * (0.28f + (radar.trackWetness / 100f) * 0.52f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.72f), accent.copy(alpha = 0.08f)),
                            center = Offset(center.x - radius * 0.16f, center.y - radius * 0.12f),
                            radius = cellRadius,
                        ),
                        radius = cellRadius,
                        center = Offset(center.x - radius * 0.16f, center.y - radius * 0.12f),
                    )
                }
                drawArc(
                    color = TelemetryCyan.copy(alpha = 0.35f),
                    startAngle = angle - 48f,
                    sweepAngle = 48f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = "Track wetness", tint = accent, modifier = Modifier.size(14.dp))
                        Text(
                            text = "RADAR • ${radar.rainIntensity.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                    Text(
                        text = "${radar.trackWetness}% WET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = PureWhite,
                    )
                }
                val etaText = when {
                    radar.incomingRainEtaLaps != null -> "Rain cell ETA: ~${radar.incomingRainEtaLaps} laps"
                    radar.trackWetness >= 30 -> "Crossover active: Inters/Wets optimal"
                    else -> "Dry line clear • Next 5 laps:"
                }
                Text(text = etaText, style = MaterialTheme.typography.labelSmall, color = Slate400)

                // 5-lap forecast bars
                Row(
                    modifier = Modifier.fillMaxWidth().height(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    radar.forecastWetness.take(5).forEachIndexed { idx, pct ->
                        val barColor = when {
                            pct >= 70 -> ApexRed
                            pct >= 30 -> TelemetryCyan
                            pct >= 15 -> CautionAmber
                            else -> SectorGreen.copy(alpha = 0.5f)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((3 + (pct / 100f) * 14).dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(barColor),
                            )
                        }
                    }
                }
            }
        }

        if (radar.crossoverAlert != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(CautionAmber.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = radar.crossoverAlert,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CautionAmber,
                )
            }
        }
    }
}

@Composable
fun TimingDuelBadge() {
    Icon(
        imageVector = Icons.Filled.LocalFireDepartment,
        contentDescription = "Rivalry duel active",
        tint = ApexRed,
        modifier = Modifier.size(13.dp),
    )
}

@Composable
fun TimingGamblePill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(CautionAmber.copy(alpha = 0.22f))
            .padding(horizontal = 3.dp, vertical = 1.dp),
    ) {
        Text(
            text = "GMBL",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = CautionAmber,
        )
    }
}

@Composable
fun RaceControlLogRow(entry: com.example.model.RaceLogEntry, modifier: Modifier = Modifier) {
    val accent = when (entry.accentType) {
        "DANGER" -> ApexRed
        "WARN" -> CautionAmber
        "GREEN" -> SectorGreen
        "PURPLE" -> com.example.ui.theme.FastestPurple
        "CYAN" -> TelemetryCyan
        else -> Slate400
    }
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = com.example.ui.theme.Slate900,
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate800),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.16f)).padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Text("L${entry.lap}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.headline, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = Slate400, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}
