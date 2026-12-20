package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.Driver
import com.example.model.Team
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.LiveRacePhase

internal fun LazyListScope.finishedRaceSection(
    livePhase: LiveRacePhase.Finished,
    driverMap: Map<String, Driver>,
    teamMap: Map<String, Team>,
    onAcknowledgeFinished: () -> Unit,
    onGoToStewards: () -> Unit,
) {
    val res = livePhase.result
    val podium = res.results.take(3)
    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            TelemetryCard(borderColor = SectorGreen.copy(alpha = 0.5f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Race finished",
                        tint = SectorGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "CHEQUERED FLAG • OFFICIAL",
                        style = MaterialTheme.typography.labelLarge,
                        color = SectorGreen,
                    )
                    if (res.isDoublePoints) {
                        StatusBadge(label = "2X PTS", accentColor = GoldMedal)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                podium.forEachIndexed { idx, item ->
                    val d = driverMap[item.driverId]
                    val t = teamMap[item.teamId]
                    val medal = when (idx) {
                        0 -> GoldMedal
                        1 -> SilverMedal
                        else -> BronzeMedal
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "P${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = medal,
                            modifier = Modifier.width(34.dp),
                        )
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(parseTeamColor(t?.primaryColorHex ?: "#00E5FF")),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = d?.fullName ?: item.driverId,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                            )
                            Text(
                                text = "${t?.name ?: ""} • ${item.pits} stop(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                        Text(
                            text = "+${item.pointsAwarded} PTS",
                            style = MaterialTheme.typography.labelLarge,
                            color = TelemetryCyan,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = "Fastest Lap",
                        value = driverMap[res.fastestLapDriverId]?.code ?: "—",
                        accentColor = FastestPurple,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Safety Cars",
                        value = "${res.safetyCarCount}",
                        accentColor = CautionAmber,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Stewards",
                        value = "${livePhase.incidentCount}",
                        accentColor = if (livePhase.incidentCount > 0) ApexRed else SectorGreen,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcknowledgeFinished,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("next_weekend_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ApexRed),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Next Grand Prix", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    if (livePhase.incidentCount > 0) {
                        OutlinedButton(
                            onClick = onGoToStewards,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("review_incidents_button"),
                            border = BorderStroke(1.dp, CautionAmber),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CautionAmber),
                        ) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stewards", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }

    item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(eyebrow = "Full Results", title = "Official Classification")
        }
    }
    item {
        TelemetryCard(modifier = Modifier.padding(horizontal = 16.dp)) {
            res.results.forEachIndexed { idx, row ->
                val d = driverMap[row.driverId]
                val t = teamMap[row.teamId]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (row.status == "FIN") "${row.finalPosition}" else row.status,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (row.status == "FIN") PureWhite else ApexRed,
                        modifier = Modifier.width(34.dp),
                    )
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(parseTeamColor(t?.primaryColorHex ?: "#00E5FF")),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "${d?.code ?: "DRV"} ${d?.lastName ?: ""}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (row.fastestLap) {
                                StatusBadge(label = "FL", accentColor = FastestPurple)
                            }
                        }
                        Text(
                            text = if (row.status == "DNF") (row.dnfReason ?: "Retired") else "Grid P${row.startPosition} (${TelemetryFormat.signedInt(row.positionsGained)}) • ${row.pits} pit",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Text(
                        text = if (row.pointsAwarded > 0) "+${row.pointsAwarded}" else "0",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (row.pointsAwarded > 0) TelemetryCyan else Slate400,
                    )
                }
                if (idx < res.results.lastIndex) HorizontalDivider(color = Slate800)
            }
        }
    }
}
