package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AnalyticsEngine
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun AnalyticsEfficiencyTab(
    league: LeagueState,
    modifier: Modifier = Modifier,
) {
    val (rows, averages) = remember(league.teams, league.startingEra, league.settings.costCapM) {
        AnalyticsEngine.buildCostEfficiencyRows(league)
    }
    val (avgSpend, avgPts) = averages
    var selectedTeamId by remember(rows) { mutableStateOf(rows.firstOrNull()?.team?.id) }
    val selectedRow = rows.find { it.team.id == selectedTeamId } ?: rows.firstOrNull()
    val useBudgetLabel = rows.firstOrNull()?.isUsingBudget == true

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TelemetryCard {
            SectionHeader(
                eyebrow = if (useBudgetLabel) "Uncapped Era Budget vs Points" else "Cost-Cap Spend vs Points",
                title = "Efficiency Matrix",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Dot size reflects sponsor satisfaction. Dashed lines mark grid averages (${TelemetryFormat.moneyM(avgSpend)} / ${avgPts.toInt()} pts).",
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )
            Spacer(modifier = Modifier.height(10.dp))

            val minSpend = ((rows.minOfOrNull { it.spendOrBudgetM } ?: 40.0) * 0.9).coerceAtLeast(10.0)
            val maxSpend = ((rows.maxOfOrNull { it.spendOrBudgetM } ?: 150.0) * 1.08).coerceAtLeast(minSpend + 10.0)
            val maxPts = (rows.maxOfOrNull { it.points } ?: 50).coerceAtLeast(20).toFloat() * 1.12f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Slate950)
                    .padding(14.dp)
                    .testTag("analytics_efficiency_chart"),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                    val avgX = (((avgSpend - minSpend) / (maxSpend - minSpend)).toFloat()).coerceIn(0.15f, 0.85f) * w
                    val avgY = (1f - (avgPts.toFloat() / maxPts)).coerceIn(0.15f, 0.85f) * h
                    drawLine(Slate800, Offset(avgX, 0f), Offset(avgX, h), 2f, pathEffect = dash)
                    drawLine(Slate800, Offset(0f, avgY), Offset(w, avgY), 2f, pathEffect = dash)

                    rows.forEach { row ->
                        val x = (((row.spendOrBudgetM - minSpend) / (maxSpend - minSpend)).toFloat()).coerceIn(0.06f, 0.94f) * w
                        val y = (1f - (row.points.toFloat() / maxPts)).coerceIn(0.06f, 0.94f) * h
                        val r = (7f + (row.team.sponsorSatisfaction / 100f) * 9f)
                        val c = parseTeamColor(row.team.primaryColorHex)
                        val isSel = row.team.id == selectedRow?.team?.id
                        if (isSel) drawCircle(PureWhite.copy(alpha = 0.85f), radius = r + 3.5f, center = Offset(x, y))
                        drawCircle(c.copy(alpha = if (isSel) 1f else 0.78f), radius = r, center = Offset(x, y))
                    }
                }
                // Quadrant corner labels
                Text("Giant Killers (High ROI)", style = MaterialTheme.typography.labelSmall, color = SectorGreen, modifier = Modifier.align(Alignment.TopStart))
                Text("Title Juggernauts", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.align(Alignment.TopEnd))
                Text("Midfield Cruisers", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.align(Alignment.BottomStart))
                Text("Burners", style = MaterialTheme.typography.labelSmall, color = ApexRed, modifier = Modifier.align(Alignment.BottomEnd))
            }

            if (selectedRow != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val qColor = when (selectedRow.quadrant) {
                    "Giant Killers" -> SectorGreen
                    "Title Juggernauts" -> TelemetryCyan
                    "Underperforming Burners" -> ApexRed
                    else -> CautionAmber
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Slate950).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedRow.team.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text(
                            text = "${if (selectedRow.isUsingBudget) "Budget" else "Spend"} ${TelemetryFormat.moneyM(selectedRow.spendOrBudgetM)} • ${selectedRow.points} pts • Sponsor ${selectedRow.team.sponsorSatisfaction}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                            color = Slate300,
                        )
                    }
                    StatusBadge(label = selectedRow.quadrant.uppercase(), accentColor = qColor)
                }
            }
        }

        // Cost-Per-Point Table
        TelemetryCard {
            SectionHeader(eyebrow = "ROI Ranking", title = "Cost Per Point (\$M / Pt)")
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(24.dp))
                Text("TEAM", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                Text(if (useBudgetLabel) "BDGT" else "SPEND", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(56.dp))
                Text("PTS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(40.dp))
                Text("\$M/PT", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(58.dp))
            }
            HorizontalDivider(color = Slate800)
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTeamId = row.team.id }
                        .background(if (row.team.id == selectedRow?.team?.id) TelemetryCyan.copy(alpha = 0.08f) else Slate950.copy(alpha = 0f))
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = Slate400, modifier = Modifier.width(24.dp))
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(parseTeamColor(row.team.primaryColorHex)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(row.team.shortName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = TelemetryFormat.moneyM(row.spendOrBudgetM),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                        color = Slate300,
                        maxLines = 1,
                        modifier = Modifier.width(56.dp),
                    )
                    Text(
                        text = "${row.points}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                        color = PureWhite,
                        maxLines = 1,
                        modifier = Modifier.width(40.dp),
                    )
                    Text(
                        text = if (row.points > 0) String.format("$%.2f", row.costPerPointM) else "—",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                        color = when {
                            row.points == 0 -> Slate400
                            row.quadrant == "Giant Killers" -> SectorGreen
                            row.quadrant == "Underperforming Burners" -> ApexRed
                            else -> TelemetryCyan
                        },
                        maxLines = 1,
                        modifier = Modifier.width(58.dp),
                    )
                }
                if (idx < rows.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.6f))
            }
        }
    }
}
