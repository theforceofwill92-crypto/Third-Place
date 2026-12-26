package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.components.InlineTireSparkline
import com.example.ui.components.StatusBadge
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.*
import java.util.Locale

@Composable
internal fun EnduranceTimingRow(
    pos: Int,
    car: EnduranceCarStatus,
    leaderLaps: Int,
    leaderSeconds: Double,
    onClick: () -> Unit,
) {
    val active = car.activeDriver
    val teamColor = parseTeamColor(car.teamColorHex)
    val classColor = if (car.carClass == EnduranceCarClass.HYPERCAR) TelemetryCyan else SectorGreen
    val gradeColor = when (active.licenseGrade) {
        EnduranceLicenseGrade.PLATINUM -> FastestPurple
        EnduranceLicenseGrade.GOLD -> GoldMedal
        EnduranceLicenseGrade.SILVER -> Slate300
        EnduranceLicenseGrade.BRONZE -> CautionAmber
    }
    val fatigueColor = when {
        active.fatigue >= 80 -> ApexRed
        active.fatigue >= 55 -> CautionAmber
        else -> SectorGreen
    }
    val lapDiff = leaderLaps - car.lapsCompleted
    val gapLabel = when {
        car.retired -> "OUT"
        pos == 1 -> "LEAD"
        lapDiff > 0 -> "-${lapDiff}L"
        else -> String.format(Locale.US, "+%.0fs", (car.totalSeconds - leaderSeconds).coerceAtLeast(0.0))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag("endurance_row_${car.teamId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(44.dp)) {
            Text(
                text = if (car.retired) "DNF" else "P$pos",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (car.retired) ApexRed else if (pos == 1) GoldMedal else PureWhite,
                maxLines = 1,
            )
            Surface(color = classColor.copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = car.carClass.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = classColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    maxLines = 1,
                )
            }
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(3.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(teamColor))
            Spacer(modifier = Modifier.width(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = car.teamName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (car.retired) Slate400 else PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (car.inGarageRepairMinutes > 0) StatusBadge("GAR", ApexRed)
                    else if (car.forceServiceNextStop) StatusBadge("SRV", CautionAmber)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(color = gradeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(3.dp)) {
                        Text(
                            text = active.licenseGrade.shortCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = gradeColor,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    Text(
                        text = active.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Slate300,
                        maxLines = 1,
                    )
                    if (car.halfDistanceBonusPts > 0) {
                        Text("+${car.halfDistanceBonusPts}", style = MaterialTheme.typography.labelSmall, color = FastestPurple)
                    }
                }
            }
        }
        Column(modifier = Modifier.width(62.dp)) {
            Text(
                text = "${car.lapsCompleted} L",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                color = PureWhite,
                maxLines = 1,
            )
            Text(
                text = gapLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                color = if (pos == 1) TelemetryCyan else if (car.retired) ApexRed else Slate400,
                maxLines = 1,
            )
        }
        Text(
            text = "${car.virtualEnergyPercent}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
            color = when {
                car.virtualEnergyPercent <= 20 -> ApexRed
                car.virtualEnergyPercent <= 45 -> CautionAmber
                else -> SectorGreen
            },
            modifier = Modifier.width(36.dp),
            maxLines = 1,
        )
        Column(modifier = Modifier.width(48.dp).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${active.fatigue}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                color = fatigueColor,
                maxLines = 1,
            )
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Slate800)) {
                Box(modifier = Modifier.fillMaxWidth((active.fatigue / 100f).coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(fatigueColor))
            }
        }
        Text(
            text = "${active.minutesDriven}/${active.maxDriveMinutes}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
            color = if (active.minutesDriven >= active.maxDriveMinutes) ApexRed else Slate300,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
        )
        Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.CenterEnd) {
            InlineTireSparkline(points = car.recentLaps)
        }
    }
}

@Composable
internal fun EndurancePitBoxDialog(
    car: EnduranceCarStatus,
    onRequestEarlyService: () -> Unit,
    onDismiss: () -> Unit,
) {
    val teamColor = parseTeamColor(car.teamColorHex)
    val wearColor = when {
        car.chassisWear >= 70 -> ApexRed
        car.chassisWear >= 40 -> CautionAmber
        else -> SectorGreen
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Slate900,
            border = BorderStroke(1.dp, teamColor.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PIT BOX STINT CARD", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Text(car.teamName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusBadge(
                        label = car.carClass.shortLabel,
                        accentColor = if (car.carClass == EnduranceCarClass.HYPERCAR) TelemetryCyan else SectorGreen,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Chassis & Brake Wear", style = MaterialTheme.typography.labelSmall, color = Slate300)
                        Text("${car.chassisWear}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily), color = wearColor)
                    }
                    LinearProgressIndicator(
                        progress = { (car.chassisWear / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = wearColor,
                        trackColor = Slate800,
                    )
                    if (car.inGarageRepairMinutes > 0) {
                        Text("In Garage Repair: ${car.inGarageRepairMinutes} min remaining", style = MaterialTheme.typography.labelSmall, color = ApexRed)
                    }
                }

                HorizontalDivider(color = Slate800)
                Text("3-DRIVER ENDURANCE LINEUP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate400)

                car.lineup.forEachIndexed { idx, slot ->
                    val isActive = idx == car.activeSlotIndex
                    val fColor = if (slot.fatigue >= 80) ApexRed else if (slot.fatigue >= 55) CautionAmber else SectorGreen
                    Surface(
                        color = Slate950,
                        border = BorderStroke(1.dp, if (isActive) TelemetryCyan else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${slot.name} (${slot.licenseGrade.label})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isActive) StatusBadge("ON TRACK", TelemetryCyan)
                            }
                            Text("Night Skill ${slot.nightSkill} • Fatigue ${slot.fatigue}% • ${slot.minutesDriven}/${slot.maxDriveMinutes}m", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            LinearProgressIndicator(
                                progress = { (slot.fatigue / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = fColor,
                                trackColor = Slate800,
                            )
                            LinearProgressIndicator(
                                progress = { (slot.minutesDriven.toFloat() / slot.maxDriveMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = TelemetryCyan,
                                trackColor = Slate800,
                            )
                        }
                    }
                }

                Button(
                    onClick = onRequestEarlyService,
                    enabled = !car.retired && !car.forceServiceNextStop,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("endurance_force_service_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CautionAmber, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (car.forceServiceNextStop) "Service Queued for Next Stop" else "Driver Change + Brake/Gearbox Service",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                ) {
                    Text("Close", color = TelemetryCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
