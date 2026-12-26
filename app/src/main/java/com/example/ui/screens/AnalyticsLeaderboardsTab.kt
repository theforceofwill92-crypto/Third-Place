package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AnalyticsEngine
import com.example.model.LeaderboardSort
import com.example.model.LeagueState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsLeaderboardsTab(
    league: LeagueState,
    modifier: Modifier = Modifier,
) {
    var sort by remember { mutableStateOf(LeaderboardSort.WINS) }
    val rows = remember(league.drivers, league.commercial.hallOfFame, league.seasonHistory, sort) {
        AnalyticsEngine.buildCareerLeaderboard(league, sort).take(15)
    }
    val snapshots = remember(league.commercial.roundSnapshots, league.completedRaces) {
        AnalyticsEngine.getOrDeriveSnapshots(league)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TelemetryCard {
            SectionHeader(eyebrow = "Active Roster & Hall of Fame", title = "All-Time Leaderboards")
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LeaderboardSort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { sort = option },
                        label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                            selectedLabelColor = TelemetryCyan,
                        ),
                        modifier = Modifier.testTag("analytics_sort_${option.name.lowercase()}"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(24.dp))
                Text("DRIVER / LEGEND", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                Text("W", style = MaterialTheme.typography.labelSmall, color = if (sort == LeaderboardSort.WINS) TelemetryCyan else Slate400, modifier = Modifier.width(34.dp))
                Text("POD%", style = MaterialTheme.typography.labelSmall, color = if (sort == LeaderboardSort.PODIUM_PCT) TelemetryCyan else Slate400, modifier = Modifier.width(48.dp))
                Text("TITLES", style = MaterialTheme.typography.labelSmall, color = if (sort == LeaderboardSort.TITLES) TelemetryCyan else Slate400, modifier = Modifier.width(44.dp))
            }
            HorizontalDivider(color = Slate800)
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 0) GoldMedal else Slate400,
                        modifier = Modifier.width(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (row.isHallOfFame) StatusBadge(label = "HOF", accentColor = CautionAmber)
                        }
                        Text(row.teamLabel, style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = "${row.careerWins}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = if (sort == LeaderboardSort.WINS) FontWeight.Bold else FontWeight.Normal),
                        color = if (sort == LeaderboardSort.WINS) TelemetryCyan else PureWhite,
                        modifier = Modifier.width(34.dp),
                    )
                    Text(
                        text = String.format("%.0f%%", row.podiumPct),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = if (sort == LeaderboardSort.PODIUM_PCT) FontWeight.Bold else FontWeight.Normal),
                        color = if (sort == LeaderboardSort.PODIUM_PCT) SectorGreen else Slate300,
                        modifier = Modifier.width(48.dp),
                    )
                    Text(
                        text = "${row.titles}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = if (sort == LeaderboardSort.TITLES) FontWeight.Bold else FontWeight.Normal),
                        color = if (row.titles > 0) GoldMedal else Slate400,
                        modifier = Modifier.width(44.dp),
                    )
                }
                if (idx < rows.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.6f))
            }
        }

        // TV & Fan Interest Trends
        TelemetryCard {
            SectionHeader(eyebrow = "Audience Telemetry", title = "Season TV & Fan Trends")
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusBadge(label = "FAN INTEREST %", accentColor = SectorGreen)
                StatusBadge(label = "TV RATING IDX", accentColor = FastestPurple)
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (snapshots.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)).background(Slate950), contentAlignment = Alignment.Center) {
                    Text("Run a race weekend to track broadcast & fan interest trends.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp)).background(Slate950).padding(12.dp)) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        for (i in 0..3) {
                            val y = h - (i / 3f) * h
                            drawLine(Slate800, Offset(0f, y), Offset(w, y), 1f, pathEffect = dash)
                        }
                        val stepX = if (snapshots.size <= 1) 0f else w / (snapshots.size - 1).toFloat()
                        val fanPath = Path()
                        val tvPath = Path()
                        snapshots.forEachIndexed { idx, s ->
                            val x = if (snapshots.size <= 1) w / 2f else idx * stepX
                            val fanY = h - (s.fanInterest / 100f) * (h - 8f) - 4f
                            val tvY = h - (s.tvRating / 100f) * (h - 8f) - 4f
                            if (idx == 0) { fanPath.moveTo(x, fanY); tvPath.moveTo(x, tvY) }
                            else { fanPath.lineTo(x, fanY); tvPath.lineTo(x, tvY) }
                            drawCircle(SectorGreen, 4.5f, Offset(x, fanY))
                            drawCircle(FastestPurple, 4.5f, Offset(x, tvY))
                        }
                        if (snapshots.size > 1) {
                            drawPath(fanPath, SectorGreen, style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(tvPath, FastestPurple, style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val last = snapshots.last()
                Text(
                    text = "Latest Rd ${last.round}: Fan ${last.fanInterest}% • TV Rating Index ${last.tvRating}/100",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                    color = Slate300,
                )
            }
        }
    }
}
