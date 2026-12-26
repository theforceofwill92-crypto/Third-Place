package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.InlineTireSparkline
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.*
import java.util.Locale

data class StockCarActions(
    val onAdvanceLaps: (Int) -> Unit = {},
    val onDeployFlag: (TrackFlag) -> Unit = {},
    val onWaveStageCaution: () -> Unit = {},
    val onChooseConeRestart: () -> Unit = {},
    val onFinishInstant: () -> Unit = {},
)

@Composable
internal fun StockCarChooseConeStrip(
    weekend: StockCarWeekendState,
    onExecuteRestart: () -> Unit,
) {
    val activeCars = weekend.entries.filter { !it.retired }
        .sortedWith(compareBy<StockCarEntryStatus> { it.penaltyTailLine }.thenByDescending { it.lapsCompleted }.thenBy { it.totalSeconds })
    val insideLine = activeCars.filter { it.restartLane == StockCarRestartLane.INSIDE }.take(4)
    val outsideLine = activeCars.filter { it.restartLane == StockCarRestartLane.OUTSIDE }.take(4)
    val freePassCar = weekend.entries.find { it.luckyDogEligible }

    TelemetryCard(borderColor = CautionAmber.copy(alpha = 0.7f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("CHOOSE-CONE PREVIEW STRIP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CautionAmber)
                Text(
                    text = if (freePassCar != null) "Free Pass: ${freePassCar.driverCode} gets lap back" else "Double-file restart lanes locked",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate300,
                )
            }
            StatusBadge("CAUTION", CautionAmber, showDot = true)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("INSIDE LANE (IN)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TelemetryCyan)
                insideLine.forEach { e ->
                    Surface(color = Slate950, border = BorderStroke(1.dp, if (e.penaltyTailLine) ApexRed else Slate800), shape = RoundedCornerShape(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.driverCode, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text(if (e.penaltyTailLine) "TAIL" else if (e.luckyDogEligible) "FP" else "OK", style = MaterialTheme.typography.labelSmall, color = if (e.penaltyTailLine) ApexRed else if (e.luckyDogEligible) SectorGreen else Slate400)
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("OUTSIDE LANE (OUT)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FastestPurple)
                outsideLine.forEach { e ->
                    Surface(color = Slate950, border = BorderStroke(1.dp, if (e.penaltyTailLine) ApexRed else Slate800), shape = RoundedCornerShape(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.driverCode, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text(if (e.penaltyTailLine) "TAIL" else if (e.luckyDogEligible) "FP" else "OK", style = MaterialTheme.typography.labelSmall, color = if (e.penaltyTailLine) ApexRed else if (e.luckyDogEligible) SectorGreen else Slate400)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onExecuteRestart,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_choose_cone_restart_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text("Grant Free Pass & Wave Green Flag", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun StockCarTimingRow(
    pos: Int,
    entry: StockCarEntryStatus,
    leaderLaps: Int,
    leaderSeconds: Double,
    showDraftTag: Boolean,
) {
    val teamColor = parseTeamColor(entry.teamColorHex)
    val lapDiff = leaderLaps - entry.lapsCompleted
    val gapLabel = when {
        entry.retired -> "OUT"
        pos == 1 -> "LEAD"
        lapDiff > 0 -> "-${lapDiff}L"
        else -> String.format(Locale.US, "+%.2fs", (entry.totalSeconds - leaderSeconds).coerceAtLeast(0.0))
    }
    val trainLabel = if (!showDraftTag) "—" else entry.draftTrainId ?: "SOLO"
    val trainColor = when {
        !showDraftTag -> Slate400
        entry.draftTrainId == "TRN-A" -> TelemetryCyan
        entry.draftTrainId == "TRN-B" -> FastestPurple
        entry.draftTrainId != null -> SectorGreen
        else -> Slate400
    }
    val tempColor = when {
        entry.engineTempC >= 120 -> ApexRed
        entry.engineTempC >= 112 -> CautionAmber
        else -> Slate300
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("stock_row_${entry.driverCode}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(38.dp)) {
            Text(
                text = if (entry.retired) "DNF" else "P$pos",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (entry.retired) ApexRed else if (pos == 1) GoldMedal else PureWhite,
                maxLines = 1,
            )
            if (entry.stagePointsEarned > 0) {
                Text("+${entry.stagePointsEarned}", style = MaterialTheme.typography.labelSmall, color = GoldMedal, maxLines = 1)
            }
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(3.dp).height(28.dp).clip(RoundedCornerShape(2.dp)).background(teamColor))
            Spacer(modifier = Modifier.width(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = entry.driverCode,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (entry.retired) Slate400 else PureWhite,
                        maxLines = 1,
                    )
                    if (entry.luckyDogEligible) StatusBadge("FP", SectorGreen)
                    if (entry.pitSpeedingCount > 0 || entry.penaltyTailLine) StatusBadge("SPD", ApexRed)
                }
                Text(
                    text = entry.driverName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = trainLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily),
            color = trainColor,
            modifier = Modifier.width(46.dp),
            maxLines = 1,
        )
        Text(
            text = entry.restartLane.shortCode,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (entry.restartLane == StockCarRestartLane.INSIDE) TelemetryCyan else FastestPurple,
            modifier = Modifier.width(32.dp),
            maxLines = 1,
        )
        Column(modifier = Modifier.width(60.dp)) {
            Text(
                text = "L${entry.lapsCompleted}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                color = PureWhite,
                maxLines = 1,
            )
            Text(
                text = gapLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                color = if (pos == 1) TelemetryCyan else if (entry.retired) ApexRed else Slate400,
                maxLines = 1,
            )
        }
        Text(
            text = "${entry.engineTempC}°",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
            color = tempColor,
            modifier = Modifier.width(34.dp),
            maxLines = 1,
        )
        Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.CenterEnd) {
            InlineTireSparkline(points = entry.recentLaps)
        }
    }
}
