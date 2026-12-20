package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.LiveCarTelemetry
import com.example.model.TrackFlag
import com.example.model.TrackPoint
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun CircuitMapCanvas(
    points: List<TrackPoint>,
    modifier: Modifier = Modifier,
    cars: List<LiveCarTelemetry> = emptyList(),
    trackFlag: TrackFlag = TrackFlag.GREEN,
    showGlow: Boolean = true,
    strokeWidthDp: Float = 8f,
) {
    val accentColor = when (trackFlag) {
        TrackFlag.GREEN -> TelemetryCyan
        TrackFlag.YELLOW, TrackFlag.VSC, TrackFlag.SC -> CautionAmber
        TrackFlag.RED -> ApexRed
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (points.size < 3) return@Canvas
        val pad = strokeWidthDp * 1.9f
        val w = (size.width - pad * 2f).coerceAtLeast(1f)
        val h = (size.height - pad * 2f).coerceAtLeast(1f)

        val mapped = points.map { Offset(pad + it.x * w, pad + it.y * h) }
        val path = Path().apply {
            val n = mapped.size
            val firstMid = Offset(
                (mapped[n - 1].x + mapped[0].x) / 2f,
                (mapped[n - 1].y + mapped[0].y) / 2f,
            )
            moveTo(firstMid.x, firstMid.y)
            for (i in 0 until n) {
                val curr = mapped[i]
                val next = mapped[(i + 1) % n]
                val mid = Offset((curr.x + next.x) / 2f, (curr.y + next.y) / 2f)
                quadraticTo(curr.x, curr.y, mid.x, mid.y)
            }
            close()
        }

        // Subtle outer track glow
        if (showGlow) {
            drawPath(
                path = path,
                color = accentColor.copy(alpha = 0.16f),
                style = Stroke(width = strokeWidthDp * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Outer asphalt shoulder
        drawPath(
            path = path,
            color = Slate700.copy(alpha = 0.85f),
            style = Stroke(width = strokeWidthDp * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Core telemetry racing line
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.82f),
            style = Stroke(width = strokeWidthDp * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val pathMeasure = PathMeasure()
        pathMeasure.setPath(path, forceClosed = true)
        val totalLen = pathMeasure.length

        // Start/Finish marker
        if (totalLen > 0f) {
            val sfPos = pathMeasure.getPosition(0f)
            drawCircle(color = ApexRed, radius = strokeWidthDp * 0.75f, center = sfPos)
            drawCircle(color = PureWhite, radius = strokeWidthDp * 0.35f, center = sfPos)

            // Live car dots moving along the circuit
            cars.asReversed().forEach { car ->
                if (car.status == "DNF" || car.status == "DSQ") return@forEach
                val dist = (car.trackProgress.coerceIn(0f, 1f) * totalLen) % totalLen
                val pos = pathMeasure.getPosition(dist)
                val teamColor = parseTeamColor(car.teamColorHex, TelemetryCyan)
                val dotRadius = if (car.position == 1) strokeWidthDp * 0.88f else strokeWidthDp * 0.68f
                drawCircle(color = Slate950, radius = dotRadius + 2.2f, center = pos)
                drawCircle(color = teamColor, radius = dotRadius, center = pos)
                if (car.position == 1) {
                    drawCircle(color = PureWhite, radius = dotRadius * 0.38f, center = pos)
                }
            }
        }
    }
}
