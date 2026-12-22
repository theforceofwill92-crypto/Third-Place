package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TrackFlag
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate950
import kotlinx.coroutines.delay

/**
 * Visual horizontal shake fallback for devices without vibration hardware.
 */
@Composable
fun Modifier.shakeOnTrigger(triggerKey: Int): Modifier {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f).forEach { target ->
                offsetX.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }
    return this.graphicsLayer { translationX = offsetX.value }
}

/**
 * Full-width animated flashing overlays for Yellow/VSC/Safety Car, Red Flag countdown,
 * and Steward Penalty Verdict flashes.
 */
@Composable
fun RaceControlFlagOverlays(
    trackFlag: TrackFlag?,
    verdictFlashText: String?,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "flag_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    var redCountdown by remember(trackFlag) { mutableIntStateOf(if (trackFlag == TrackFlag.RED) 15 else 0) }
    LaunchedEffect(trackFlag) {
        if (trackFlag == TrackFlag.RED) {
            redCountdown = 15
            while (redCountdown > 0) {
                delay(1000L)
                redCountdown--
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. Steward Penalty Verdict Flash
        AnimatedVisibility(
            visible = verdictFlashText != null,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(260)) + shrinkVertically(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Slate950,
                border = BorderStroke(2.dp, CautionAmber.copy(alpha = pulseAlpha)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = "Steward verdict", tint = CautionAmber, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("STEWARDS VERDICT FLASH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = CautionAmber)
                        Text(verdictFlashText ?: "", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    }
                    Surface(color = PureWhite, shape = RoundedCornerShape(4.dp)) {
                        Text("OFFICIAL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Slate950, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }

        // 2. Red Flag Flashing Crimson Alert
        AnimatedVisibility(
            visible = trackFlag == TrackFlag.RED,
            enter = fadeIn(tween(120)) + expandVertically(),
            exit = fadeOut(tween(220)) + shrinkVertically(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HazardStripeBar(primary = ApexRed.copy(alpha = pulseAlpha), secondary = PureWhite)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ApexRed.copy(alpha = 0.88f * pulseAlpha))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Report, contentDescription = "Red flag alert", tint = PureWhite, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RED FLAG • SESSION SUSPENDED", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = PureWhite)
                        Text("Free tire & repair window open on grid", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.9f))
                    }
                    Surface(color = Slate950.copy(alpha = 0.85f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = if (redCountdown > 0) "T-${redCountdown}s" else "READY",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                HazardStripeBar(primary = ApexRed.copy(alpha = pulseAlpha), secondary = PureWhite)
            }
        }

        // 3. Yellow / VSC / Safety Car Pulse Banner
        AnimatedVisibility(
            visible = trackFlag == TrackFlag.SC || trackFlag == TrackFlag.VSC || trackFlag == TrackFlag.YELLOW,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(220)) + shrinkVertically(),
        ) {
            val title = when (trackFlag) {
                TrackFlag.SC -> "SAFETY CAR DEPLOYED • PACK BUNCHING"
                TrackFlag.VSC -> "VIRTUAL SAFETY CAR / SLOW ZONE"
                else -> "LOCAL YELLOW • NO OVERTAKING"
            }
            val deltaText = when (trackFlag) {
                TrackFlag.SC -> "DELTA -40% • PIT WINDOW OPEN"
                TrackFlag.VSC -> "HOLD POSITIVE DELTA • NO PASSING"
                else -> "SLOW THROUGH INCIDENT SECTOR"
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                HazardStripeBar(primary = CautionAmber.copy(alpha = pulseAlpha), secondary = Slate950)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CautionAmber.copy(alpha = 0.22f * pulseAlpha + 0.10f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Caution flag", tint = CautionAmber, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = CautionAmber)
                        Text(deltaText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = PureWhite)
                    }
                }
                HazardStripeBar(primary = CautionAmber.copy(alpha = pulseAlpha), secondary = Slate950)
            }
        }
    }
}

@Composable
private fun HazardStripeBar(primary: Color, secondary: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
        val step = 18.dp.toPx()
        var x = 0f
        var toggle = false
        while (x < size.width) {
            drawRect(
                color = if (toggle) primary else secondary,
                topLeft = Offset(x, 0f),
                size = Size(step, size.height),
            )
            x += step
            toggle = !toggle
        }
    }
}
