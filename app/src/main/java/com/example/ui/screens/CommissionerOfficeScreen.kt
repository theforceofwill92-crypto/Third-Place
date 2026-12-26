package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CostCapSanction
import com.example.engine.NextSeasonRuleTemplate
import com.example.model.CommissionerArchetype
import com.example.model.Discipline
import com.example.model.IncidentSeverity
import com.example.model.IncidentStatus
import com.example.model.LeagueSettings
import com.example.model.LeagueState
import com.example.model.RookieProspect
import com.example.model.StewardRulingType
import com.example.model.Track
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun CommissionerOfficeScreen(
    league: LeagueState,
    onRuleIncident: (String, StewardRulingType) -> Unit,
    onResolveRegulation: (String, Boolean) -> Unit,
    onProposeRegulation: (NextSeasonRuleTemplate) -> Unit,
    onApplyTeamBop: (String, Int, Int) -> Unit,
    onAutoBalanceBop: () -> Unit,
    onResetAllBop: () -> Unit,
    onIssueCostCapSanction: (String, CostCapSanction) -> Unit,
    onRatifySprintConfig: (com.example.model.SprintConfig) -> Unit,
    onSetConcession: (String, com.example.model.ConcessionTier) -> Unit = { _, _ -> },
    onToggleAtr: (Boolean) -> Unit = {},
    onToggleEngineFreeze: (Boolean) -> Unit = {},
    onSetFinaleFormat: (com.example.model.FinaleFormat) -> Unit = {},
    onOpenAcademy: () -> Unit,
    onOpenMediaHub: () -> Unit,
    onOpenExpansion: () -> Unit,
    onUpdateSettings: (LeagueSettings) -> Unit,
    onApplyRuleTemplate: (Discipline) -> Unit,
    onUpdateArchetype: (CommissionerArchetype) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Stewards, 1=Scrutineering, 2=Rules
    val driverMap = remember(league.drivers) { league.drivers.associateBy { it.id } }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Slate950),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader(
                eyebrow = "Governance & Code",
                title = "Commissioner Office",
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenAcademy).testTag("office_open_academy"),
                    color = SectorGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SectorGreen.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.School, contentDescription = "Open Academy", tint = SectorGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Academy", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SectorGreen)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenMediaHub).testTag("office_open_media"),
                    color = TelemetryCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Open Media Hub", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Media", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TelemetryCyan)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenExpansion).testTag("office_open_expansion"),
                    color = CautionAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.AddBusiness, contentDescription = "Open Expansion & Venues", tint = CautionAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Expansion", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CautionAmber)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Stewards (${league.pendingIncidentCount})",
                    "Scrutineering",
                    "Rules",
                ).forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                            .testTag("office_tab_$idx"),
                        color = if (selected) ApexRed.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (selected) ApexRed else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ApexRed else Slate400,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val pending = league.activeIncidents.filter { it.status == IncidentStatus.PENDING }
                val resolved = league.activeIncidents.filter { it.status == IncidentStatus.RESOLVED }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (pending.isEmpty() && resolved.isEmpty()) {
                        item {
                            TelemetryCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = SectorGreen, modifier = Modifier.size(36.dp))
                                    Text("Stewards Docket Clear", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(
                                        text = "On-track telemetry incidents from Grands Prix appear here for commissioner verdict.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate400,
                                    )
                                }
                            }
                        }
                    }

                    items(pending, key = { it.id }) { ticket ->
                        val drv = driverMap[ticket.driverId]
                        val team = teamMap[ticket.teamId]
                        val sevColor = when (ticket.severity) {
                            IncidentSeverity.MAJOR -> ApexRed
                            IncidentSeverity.MODERATE -> CautionAmber
                            IncidentSeverity.MINOR -> TelemetryCyan
                        }
                        TelemetryCard(borderColor = sevColor.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusBadge(label = ticket.severity.label, accentColor = sevColor, showDot = true)
                                Text(
                                    text = "RD ${ticket.roundNumber} • LAP ${ticket.createdAtLap}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(ticket.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = "${drv?.fullName ?: ticket.driverId} (${team?.shortName ?: ""}) • ${ticket.trackName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = parseTeamColor(team?.primaryColorHex ?: "#00E5FF"),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ticket.summary, style = MaterialTheme.typography.bodySmall, color = Slate300)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ticket.telemetryNote, style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("ISSUE VERDICT:", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StewardRulingType.entries.forEach { ruling ->
                                    val accent = when (ruling) {
                                        StewardRulingType.NO_FURTHER_ACTION -> SectorGreen
                                        StewardRulingType.DISQUALIFY -> ApexRed
                                        StewardRulingType.FINE_2M, StewardRulingType.GRID_DROP_5 -> FastestPurple
                                        else -> CautionAmber
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onRuleIncident(ticket.id, ruling) }
                                            .testTag("ruling_${ruling.name.lowercase()}"),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = ruling.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (resolved.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            SectionHeader(eyebrow = "Archive", title = "Resolved Decisions")
                        }
                        items(resolved.take(8), key = { it.id }) { ticket ->
                            val drv = driverMap[ticket.driverId]
                            TelemetryCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${drv?.code ?: "DRV"} • ${ticket.title}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                        Text("Rd ${ticket.roundNumber} • ${ticket.trackName}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                    StatusBadge(
                                        label = ticket.ruling?.label ?: "CLOSED",
                                        accentColor = if (ticket.ruling == StewardRulingType.NO_FURTHER_ACTION) SectorGreen else CautionAmber,
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            1 -> ScrutineeringDeskScreen(
                league = league,
                onApplyTeamBop = onApplyTeamBop,
                onAutoBalanceBop = onAutoBalanceBop,
                onResetAllBop = onResetAllBop,
                onIssueCostCapSanction = onIssueCostCapSanction,
                onProposeRegulation = onProposeRegulation,
                onResolveRegulation = onResolveRegulation,
                onRatifySprintConfig = onRatifySprintConfig,
                onSetConcession = onSetConcession,
                onToggleAtr = onToggleAtr,
                onToggleEngineFreeze = onToggleEngineFreeze,
                onSetFinaleFormat = onSetFinaleFormat,
            )

            else -> RulesTabContent(
                league = league,
                onUpdateSettings = onUpdateSettings,
                onApplyRuleTemplate = onApplyRuleTemplate,
                onUpdateArchetype = onUpdateArchetype,
            )
        }
    }
}
