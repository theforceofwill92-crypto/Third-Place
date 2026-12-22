package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ExpansionAndSprintEngine
import com.example.model.LeagueState
import com.example.model.SprintConfig
import com.example.model.SprintGridFormat
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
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
fun SprintFormatEditorCard(
    league: LeagueState,
    onRatifySprintConfig: (SprintConfig) -> Unit,
) {
    var draft by remember(league.commercial.sprintConfig) { mutableStateOf(league.commercial.sprintConfig) }
    var editingSprintPts by remember { mutableStateOf(true) }
    val votes = remember(draft, league.teams) { ExpansionAndSprintEngine.computeSprintPackageVote(league, draft) }
    val forCount = votes.count { it.supports }
    val againstCount = votes.size - forCount
    val activeList = if (editingSprintPts) draft.sprintPointsSystem else draft.featurePointsSystem

    TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.5f)) {
        SectionHeader(eyebrow = "Upcoming Season Format", title = "Sprint & Custom Points Editor")
        Spacer(modifier = Modifier.height(8.dp))

        Text("SPRINT WEEKENDS", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "0", 3 to "3 Rds", 6 to "6 Rds", -1 to "All Rds").forEach { (count, label) ->
                FilterChip(
                    selected = draft.sprintCount == count,
                    onClick = { draft = draft.copy(sprintCount = count, ratifiedForSeason = false) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                    modifier = Modifier.testTag("sprint_count_$count"),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("SPRINT GRID FORMAT", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SprintGridFormat.entries.forEach { fmt ->
                FilterChip(
                    selected = draft.sprintGridFormat == fmt,
                    onClick = { draft = draft.copy(sprintGridFormat = fmt, ratifiedForSeason = false) },
                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CautionAmber.copy(alpha = 0.2f), selectedLabelColor = CautionAmber),
                    modifier = Modifier.testTag("sprint_grid_${fmt.name.lowercase()}"),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(draft.sprintGridFormat.description, style = MaterialTheme.typography.bodySmall, color = Slate300)
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = Slate800)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = editingSprintPts,
                onClick = { editingSprintPts = true },
                label = { Text("Sprint Pts (1st–10th)") },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = !editingSprintPts,
                onClick = { editingSprintPts = false },
                label = { Text("Feature Pts (1st–10th)") },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            activeList.take(10).forEachIndexed { idx, pts ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate950,
                    border = BorderStroke(1.dp, Slate800),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("P${idx + 1}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        Text("$pts", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = PureWhite)
                        Row {
                            TextButton(
                                onClick = {
                                    val updated = activeList.toMutableList().apply { this[idx] = (this[idx] - 1).coerceAtLeast(0) }
                                    draft = if (editingSprintPts) draft.copy(sprintPointsSystem = updated) else draft.copy(featurePointsSystem = updated)
                                },
                                modifier = Modifier.width(48.dp).height(48.dp),
                            ) { Text("-", color = ApexRed, fontWeight = FontWeight.Black) }
                            TextButton(
                                onClick = {
                                    val updated = activeList.toMutableList().apply { this[idx] = (this[idx] + 1).coerceAtMost(50) }
                                    draft = if (editingSprintPts) draft.copy(sprintPointsSystem = updated) else draft.copy(featurePointsSystem = updated)
                                },
                                modifier = Modifier.width(48.dp).height(48.dp),
                            ) { Text("+", color = SectorGreen, fontWeight = FontWeight.Black) }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TEAM VOTE PREVIEW", style = MaterialTheme.typography.labelSmall, color = Slate400)
            StatusBadge(label = "$forCount FOR • $againstCount AGAINST", accentColor = if (forCount >= againstCount) SectorGreen else ApexRed)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            votes.forEach { v ->
                StatusBadge(
                    label = "${v.teamName}: ${if (v.supports) "YES" else "NO"}",
                    accentColor = if (v.supports) SectorGreen else ApexRed,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onRatifySprintConfig(draft) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ratify_sprint_package_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = if (forCount >= againstCount) SectorGreen else CautionAmber, contentColor = Slate950),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (forCount >= againstCount) "Ratify Sprint & Points Package ($forCount-$againstCount)" else "Push Through Package (Overrule $forCount-$againstCount)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
