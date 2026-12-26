package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.NextSeasonRuleTemplate
import com.example.engine.RegulationEngine
import com.example.model.LeagueState
import com.example.model.RegulationProposal
import com.example.model.RegulationStatus
import com.example.model.SprintConfig
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun ScrutineeringRulebookSection(
    league: LeagueState,
    onProposeRegulation: (NextSeasonRuleTemplate) -> Unit,
    onResolveRegulation: (String, Boolean) -> Unit,
    onRatifySprintConfig: (SprintConfig) -> Unit,
    onSetFinaleFormat: (com.example.model.FinaleFormat) -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            FinaleFormatGovernanceCard(league = league, onSetFinaleFormat = onSetFinaleFormat)
        }
        item {
            SprintFormatEditorCard(league = league, onRatifySprintConfig = onRatifySprintConfig)
        }
        item {
            SectionHeader(
                eyebrow = "Next Season • ${league.season + 1} Ballot",
                title = "Propose Rule Change",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NextSeasonRuleTemplate.entries.forEach { template ->
                    val alreadyOpen = league.regulations.any {
                        it.status == RegulationStatus.OPEN && it.effectType == template.effectType
                    }
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !alreadyOpen) { onProposeRegulation(template) }
                            .testTag("propose_${template.name.lowercase()}"),
                        color = if (alreadyOpen) Slate900.copy(alpha = 0.5f) else TelemetryCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (alreadyOpen) Slate800 else TelemetryCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = null,
                                tint = if (alreadyOpen) Slate400 else TelemetryCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = template.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (alreadyOpen) Slate400 else PureWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(eyebrow = "Active & Archived Ballots", title = "Team Voting Outcomes")
        }

        items(league.regulations, key = { it.id }) { prop ->
            RuleProposalCard(
                league = league,
                proposal = prop,
                onResolve = { enact -> onResolveRegulation(prop.id, enact) },
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RuleProposalCard(
    league: LeagueState,
    proposal: RegulationProposal,
    onResolve: (Boolean) -> Unit,
) {
    var expandedVotes by remember(proposal.id) { mutableStateOf(false) }
    val voteBreakdown = remember(league.teams, league.settings.costCapM, proposal.effectType) {
        RegulationEngine.computeTeamVotes(league, proposal.effectType)
    }
    val totalVotes = (proposal.votesFor + proposal.votesAgainst).coerceAtLeast(1)
    val forFraction = proposal.votesFor.toFloat() / totalVotes.toFloat()
    val badgeColor = when (proposal.status) {
        RegulationStatus.OPEN -> TelemetryCyan
        RegulationStatus.PASSED -> SectorGreen
        RegulationStatus.VETOED, RegulationStatus.REJECTED -> ApexRed
    }

    TelemetryCard(borderColor = if (proposal.status == RegulationStatus.OPEN) Slate800 else badgeColor.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.HowToVote, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                Text(proposal.code, style = MaterialTheme.typography.labelLarge, color = badgeColor)
            }
            StatusBadge(label = proposal.status.label, accentColor = badgeColor)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(proposal.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
        Text(proposal.description, style = MaterialTheme.typography.bodySmall, color = Slate300)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Impact: ${proposal.effectSummary}", style = MaterialTheme.typography.labelSmall, color = CautionAmber)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FOR: ${proposal.votesFor} Teams", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SectorGreen)
            Text("AGAINST: ${proposal.votesAgainst} Teams", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ApexRed)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ApexRed.copy(alpha = 0.55f)),
        ) {
            Box(modifier = Modifier.fillMaxWidth(forFraction).height(7.dp).background(SectorGreen))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expandedVotes = !expandedVotes }
                .testTag("toggle_votes_${proposal.id}"),
            color = Slate950,
            border = BorderStroke(1.dp, Slate800),
            shape = RoundedCornerShape(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Team-by-Team Ballot Rationale", style = MaterialTheme.typography.labelMedium, color = Slate300)
                Icon(
                    imageVector = if (expandedVotes) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expandedVotes) "Collapse votes" else "Expand votes",
                    tint = TelemetryCyan,
                )
            }
        }
        AnimatedVisibility(visible = expandedVotes) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                voteBreakdown.forEach { vote ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.width(3.dp).height(16.dp).background(parseTeamColor(vote.colorHex)))
                            Text(vote.shortName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text("• ${vote.reason}", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            text = if (vote.votedFor) "FOR" else "NO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (vote.votedFor) SectorGreen else ApexRed,
                        )
                    }
                    HorizontalDivider(color = Slate800.copy(alpha = 0.6f))
                }
            }
        }
        if (proposal.status == RegulationStatus.OPEN) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onResolve(true) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("enact_${proposal.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enact", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onResolve(false) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("veto_${proposal.id}"),
                    border = BorderStroke(1.dp, ApexRed),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexRed),
                ) {
                    Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Veto", fontWeight = FontWeight.Bold)
                }
            }
        } else if (proposal.commissionerNote != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(proposal.commissionerNote, style = MaterialTheme.typography.labelSmall, color = Slate400)
        }
    }
}
