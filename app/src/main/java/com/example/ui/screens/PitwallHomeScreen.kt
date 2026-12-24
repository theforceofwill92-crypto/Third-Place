package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CrisisLibrary
import com.example.engine.LeagueEngine
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.model.PaddockNewsItem
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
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
fun PitwallHomeScreen(
    league: LeagueState,
    onGoToRace: () -> Unit,
    onQuickSimulateRace: () -> Unit,
    onGoToGrid: () -> Unit,
    onGoToOffice: () -> Unit,
    onResolveCrisis: (Boolean) -> Unit,
    onOpenRichCrisis: () -> Unit,
    onAdvanceNextSeason: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val topDrivers = remember(league.drivers) {
        LeagueEngine.getDriverStandings(league)
            .filter { it.teamId != null || it.seasonPoints > 0 }
            .take(5)
    }
    val topTeams = remember(league.teams) {
        LeagueEngine.getConstructorStandings(league).take(4)
    }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val nextTrack = league.nextTrack
    val overCapCount = remember(league.teams, league.settings.costCapM) {
        LeagueEngine.countOverCapTeams(league)
    }
    val parity = remember(league.teams) { LeagueEngine.calculateFieldParity(league) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Command Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pitwall_hero),
                    contentDescription = stringResource(R.string.hero_banner_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Slate950.copy(alpha = 0.25f),
                                    Slate950.copy(alpha = 0.65f),
                                    Slate950,
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusBadge(
                            label = league.discipline.shortLabel,
                            accentColor = ApexRed,
                            showDot = true,
                        )
                        StatusBadge(
                            label = "SEASON ${league.season}",
                            accentColor = TelemetryCyan,
                        )
                        StatusBadge(
                            label = "REP ${league.commissionerReputation}",
                            accentColor = if (league.commissionerReputation >= 75) SectorGreen else CautionAmber,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = league.settings.leagueName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${league.startingEra.shortLabel} • ${league.archetype.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Next Grand Prix / Season Complete Command Card
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (league.seasonComplete || nextTrack == null) {
                    SeasonCompleteCard(
                        league = league,
                        champDriver = topDrivers.firstOrNull(),
                        champTeam = topTeams.firstOrNull(),
                        onAdvanceNextSeason = onAdvanceNextSeason,
                    )
                } else {
                    NextGrandPrixCard(
                        league = league,
                        nextTrack = nextTrack,
                        onGoToRace = onGoToRace,
                        onQuickSimulateRace = onQuickSimulateRace,
                    )
                }
            }
        }

        // KPI Telemetry Strip + Commissioner Pillars
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = "Fan Interest",
                        value = "${league.fanInterest}%",
                        accentColor = if (league.fanInterest >= 75) SectorGreen else CautionAmber,
                        subtext = "Broadcast draw",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "OEM Support",
                        value = "${league.manufacturerSupport}%",
                        accentColor = if (league.manufacturerSupport >= 75) TelemetryCyan else CautionAmber,
                        subtext = if (league.settings.bopEnabled) "BoP active" else "Open aero",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "TV Revenue",
                        value = TelemetryFormat.moneyM(league.tvRevenueM),
                        accentColor = PureWhite,
                        subtext = "Annual rights",
                        modifier = Modifier.weight(1f),
                    )
                }
                league.activeCrisis?.let { crisis ->
                    ActiveCrisisCard(
                        crisis = crisis,
                        onResolveCrisis = onResolveCrisis,
                    )
                }
                CrisisLibrary.findById(league.commercial.activeRichCrisisId)?.let { rc ->
                    TelemetryCard(borderColor = ApexRed.copy(alpha = 0.75f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusBadge(label = "PENDING CRISIS", accentColor = ApexRed, showDot = true)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(rc.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenRichCrisis)
                                    .testTag("open_pending_crisis_btn"),
                                color = ApexRed,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text("Respond", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = "Progress",
                        value = "${league.completedRaces.size}/${league.totalActiveRounds}",
                        accentColor = TelemetryCyan,
                        subtext = "Grands Prix run",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Cost Cap",
                        value = TelemetryFormat.moneyM(league.settings.costCapM),
                        accentColor = if (overCapCount > 0) CautionAmber else SectorGreen,
                        subtext = if (overCapCount > 0) "$overCapCount team(s) over" else "All compliant",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = "Field Parity",
                        value = "$parity%",
                        accentColor = PureWhite,
                        subtext = "Aero spread index",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Stewards",
                        value = "${league.pendingIncidentCount}",
                        accentColor = if (league.pendingIncidentCount > 0) ApexRed else SectorGreen,
                        subtext = if (league.pendingIncidentCount > 0) "Open inquiries" else "Docket clear",
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onGoToOffice),
                    )
                }
            }
        }

        // Top 5 Drivers Snapshot
        item {
            TopDriversCard(
                topDrivers = topDrivers,
                teamMap = teamMap,
                onGoToGrid = onGoToGrid,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Top Constructors Mini-Strip
        item {
            TopTeamsCard(
                topTeams = topTeams,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Active Rivalries
        if (league.commercial.rivalries.isNotEmpty()) { item { RivalryHomeCard(league = league, modifier = Modifier.padding(horizontal = 16.dp)) } }
        if (league.commercial.development.upgradeHistory.isNotEmpty()) { item { PaddockUpgradeTickerCard(league = league, modifier = Modifier.padding(horizontal = 16.dp)) } }

        // Pending Stewards Alert CTA if any
        if (league.pendingIncidentCount > 0) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onGoToOffice)
                            .testTag("pending_stewards_alert"),
                        shape = RoundedCornerShape(14.dp),
                        color = ApexRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ApexRed.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = "Stewards review",
                                tint = ApexRed,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${league.pendingIncidentCount} Steward Case(s) Awaiting Verdict",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                )
                                Text(
                                    text = "Tap to issue penalties, fines, or no further action.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate300,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ApexRed,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Paddock Wire Feed
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(eyebrow = "Telemetry Feed", title = "Paddock Wire")
            }
        }

        items(league.newsFeed.take(6), key = { it.id }) { item ->
            PaddockNewsRow(item = item, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun PaddockNewsRow(
    item: PaddockNewsItem,
    modifier: Modifier = Modifier,
) {
    val accent = when (item.highlightColor) {
        "RED" -> ApexRed
        "AMBER" -> CautionAmber
        "GREEN" -> SectorGreen
        "PURPLE" -> FastestPurple
        else -> TelemetryCyan
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Slate900,
        border = BorderStroke(1.dp, Slate800),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                    Text(
                        text = if (item.roundNumber > 0) "S${item.season} • RD ${item.roundNumber}" else "S${item.season} • PRE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
