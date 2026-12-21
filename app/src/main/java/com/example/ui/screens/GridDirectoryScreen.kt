package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.engine.ChampionshipChartEngine
import com.example.engine.LeagueEngine
import com.example.engine.TelemetryFormat
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.Team
import com.example.ui.components.ChampionshipTrendChart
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
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun GridDirectoryScreen(
    league: LeagueState,
    onUpdateTeamSpecs: (Team) -> Unit,
    onAssignDriver: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Standings, 1=Teams, 2=Drivers
    var standingsMode by remember { mutableIntStateOf(0) } // 0=Drivers, 1=Constructors
    var driverFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Free Agents
    var driverQuery by remember { mutableStateOf("") }
    var editingTeam by remember { mutableStateOf<Team?>(null) }
    var managingDriver by remember { mutableStateOf<Driver?>(null) }

    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val sortedDrivers = remember(league.drivers) { LeagueEngine.getDriverStandings(league) }
    val sortedTeams = remember(league.teams) { LeagueEngine.getConstructorStandings(league) }

    val filteredDrivers = remember(league.drivers, driverFilter, driverQuery) {
        league.drivers.filter { d ->
            val matchFilter = when (driverFilter) {
                1 -> d.teamId != null
                2 -> d.teamId == null
                else -> true
            }
            val q = driverQuery.trim().lowercase()
            val matchQuery = q.isEmpty() || d.fullName.lowercase().contains(q) || d.code.lowercase().contains(q) || (teamMap[d.teamId]?.shortName?.lowercase()?.contains(q) == true)
            matchFilter && matchQuery
        }.sortedByDescending { it.overall }
    }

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
                eyebrow = "Season ${league.season} Paddock",
                title = "Grid & Standings",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Standings", "Teams", "Drivers").forEachIndexed { idx, label ->
                    val selected = selectedSegment == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedSegment = idx }
                            .testTag("grid_tab_${label.lowercase()}"),
                        color = if (selected) TelemetryCyan.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (selected) TelemetryCyan else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) TelemetryCyan else Slate400,
                            )
                        }
                    }
                }
            }
        }

        when (selectedSegment) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = standingsMode == 0,
                                onClick = { standingsMode = 0 },
                                label = { Text("Drivers (WDC)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApexRed.copy(alpha = 0.2f),
                                    selectedLabelColor = ApexRed,
                                ),
                                modifier = Modifier.testTag("wdc_toggle"),
                            )
                            FilterChip(
                                selected = standingsMode == 1,
                                onClick = { standingsMode = 1 },
                                label = { Text("Constructors (WCC)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApexRed.copy(alpha = 0.2f),
                                    selectedLabelColor = ApexRed,
                                ),
                                modifier = Modifier.testTag("wcc_toggle"),
                            )
                        }
                    }

                    item {
                        val trendSeries = remember(league.completedRaces, league.drivers, league.teams, standingsMode) {
                            if (standingsMode == 0) {
                                ChampionshipChartEngine.computeDriverTrendlines(league, topN = 5)
                            } else {
                                ChampionshipChartEngine.computeConstructorTrendlines(league, topN = 5)
                            }
                        }
                        ChampionshipTrendChart(
                            eyebrow = "Season Telemetry",
                            title = if (standingsMode == 0) "Driver Points Progression (Top 5)" else "Constructor Trendlines (Top 5)",
                            seriesList = trendSeries,
                            roundCount = league.completedRaces.size,
                        )
                    }

                    item {
                        TelemetryCard {
                            if (standingsMode == 0) {
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                    Text("POS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(30.dp))
                                    Text("DRIVER", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                                    Text("W", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(26.dp))
                                    Text("PD", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(28.dp))
                                    Text("PTS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(42.dp))
                                }
                                HorizontalDivider(color = Slate800)
                                sortedDrivers.filter { it.teamId != null || it.seasonPoints > 0 }.forEachIndexed { idx, d ->
                                    val t = teamMap[d.teamId]
                                    val c = parseTeamColor(t?.primaryColorHex ?: "#64748B")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { managingDriver = d }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when (idx) {
                                                0 -> GoldMedal
                                                1 -> SilverMedal
                                                2 -> BronzeMedal
                                                else -> Slate400
                                            },
                                            modifier = Modifier.width(30.dp),
                                        )
                                        Box(modifier = Modifier.width(3.dp).height(24.dp).background(c))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(d.fullName, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${t?.shortName ?: "FA"} • #${d.number} • DNF ${d.seasonDnfs}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        Text("${d.seasonWins}", style = MaterialTheme.typography.labelMedium, color = Slate300, modifier = Modifier.width(26.dp))
                                        Text("${d.seasonPodiums}", style = MaterialTheme.typography.labelMedium, color = Slate300, modifier = Modifier.width(28.dp))
                                        Text(
                                            text = "${d.seasonPoints}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (idx == 0) TelemetryCyan else PureWhite,
                                            modifier = Modifier.width(42.dp),
                                        )
                                    }
                                    if (idx < sortedDrivers.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                    Text("POS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(30.dp))
                                    Text("CONSTRUCTOR", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                                    Text("W", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(26.dp))
                                    Text("PD", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(28.dp))
                                    Text("PTS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(42.dp))
                                }
                                HorizontalDivider(color = Slate800)
                                sortedTeams.forEachIndexed { idx, t ->
                                    val c = parseTeamColor(t.primaryColorHex)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingTeam = t }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when (idx) {
                                                0 -> GoldMedal
                                                1 -> SilverMedal
                                                2 -> BronzeMedal
                                                else -> Slate400
                                            },
                                            modifier = Modifier.width(30.dp),
                                        )
                                        Box(modifier = Modifier.width(4.dp).height(26.dp).background(c))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.name, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${t.engineSupplier} • OVR ${t.carOverall}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        Text("${t.wins}", style = MaterialTheme.typography.labelMedium, color = Slate300, modifier = Modifier.width(26.dp))
                                        Text("${t.podiums}", style = MaterialTheme.typography.labelMedium, color = Slate300, modifier = Modifier.width(28.dp))
                                        Text(
                                            text = "${t.points}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (idx == 0) TelemetryCyan else PureWhite,
                                            modifier = Modifier.width(42.dp),
                                        )
                                    }
                                    if (idx < sortedTeams.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            1 -> TeamsDirectoryTab(
                league = league,
                sortedTeams = sortedTeams,
                onEditTeam = { editingTeam = it },
            )

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = driverQuery,
                            onValueChange = { driverQuery = it },
                            placeholder = { Text("Search driver, code, or team...", style = MaterialTheme.typography.bodySmall, color = Slate400) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search drivers", tint = Slate400) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900,
                                focusedBorderColor = TelemetryCyan,
                                unfocusedBorderColor = Slate800,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("driver_search_input"),
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All (${league.drivers.size})", "Active", "Free Agents").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = driverFilter == idx,
                                    onClick = { driverFilter = idx },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FastestPurple.copy(alpha = 0.2f),
                                        selectedLabelColor = FastestPurple,
                                    ),
                                )
                            }
                        }
                    }
                    items(filteredDrivers, key = { it.id }) { driver ->
                        val team = teamMap[driver.teamId]
                        val color = parseTeamColor(team?.primaryColorHex ?: "#64748B")
                        TelemetryCard(modifier = Modifier.clickable { managingDriver = driver }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(color.copy(alpha = 0.16f))
                                            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "#${driver.number}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = color,
                                        )
                                    }
                                    Column {
                                        Text(driver.fullName, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${team?.name ?: "Free Agent"} • ${driver.nationality} • Age ${driver.age}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate400,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${driver.overall}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = TelemetryCyan,
                                    )
                                    Text("${TelemetryFormat.moneyM(driver.salaryM)}/yr", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusBadge(label = "PACE ${driver.pace}", accentColor = TelemetryCyan)
                                StatusBadge(label = "CRAFT ${driver.racecraft}", accentColor = SectorGreen)
                                StatusBadge(label = "WET ${driver.wetSkill}", accentColor = CautionAmber)
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = "Transfer driver", tint = FastestPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    editingTeam?.let { team ->
        TeamSpecDialog(
            team = team,
            costCapM = league.settings.costCapM,
            onDismiss = { editingTeam = null },
            onSave = {
                onUpdateTeamSpecs(it)
                editingTeam = null
            },
        )
    }

    managingDriver?.let { driver ->
        DriverTransferDialog(
            driver = driver,
            teams = league.teams,
            onDismiss = { managingDriver = null },
            onAssign = { targetTeamId ->
                onAssignDriver(driver.id, targetTeamId)
                managingDriver = null
            },
        )
    }
}
