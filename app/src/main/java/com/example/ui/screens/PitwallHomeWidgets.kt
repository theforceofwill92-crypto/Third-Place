package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.CrisisEvent
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.Team
import com.example.model.Track
import com.example.ui.components.CircuitMapCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.WeatherChip
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun SeasonCompleteCard(
    league: LeagueState,
    champDriver: Driver?,
    champTeam: Team?,
    onAdvanceNextSeason: () -> Unit,
) {
    TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.55f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldMedal.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Championship trophy",
                    tint = GoldMedal,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                StatusBadge(label = "${league.season} FINALE COMPLETE", accentColor = GoldMedal)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = champDriver?.fullName ?: "Champion Crowned",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                )
                Text(
                    text = "${champTeam?.name ?: "Constructor"} • ${champDriver?.seasonPoints ?: 0} pts",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate300,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onAdvanceNextSeason,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("advance_next_season_button"),
            colors = ButtonDefaults.buttonColors(containerColor = GoldMedal, contentColor = Slate950),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Roll Over to ${league.season + 1} Season",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
internal fun NextGrandPrixCard(
    league: LeagueState,
    nextTrack: Track,
    onGoToRace: () -> Unit,
    onQuickSimulateRace: () -> Unit,
) {
    TelemetryCard(borderColor = Slate800) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "ROUND ${league.completedRaces.size + 1} OF ${league.totalActiveRounds}", style = MaterialTheme.typography.labelSmall, color = ApexRed)
                    if (com.example.engine.CrownJewelEngine.isCrownJewelTrack(nextTrack)) StatusBadge(label = "CROWN JEWEL", accentColor = GoldMedal)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = nextTrack.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${nextTrack.city} • ${nextTrack.laps} laps • Fee ${TelemetryFormat.moneyM(nextTrack.hostingFeeM)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(label = nextTrack.layoutType.label, accentColor = TelemetryCyan)
                    WeatherChip(weather = nextTrack.primaryWeather)
                    if (league.pendingQualifying.isNotEmpty()) {
                        StatusBadge(label = "GRID SET", accentColor = SectorGreen, showDot = true)
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Slate950)
                    .border(1.dp, Slate800, RoundedCornerShape(12.dp))
                    .padding(6.dp),
            ) {
                CircuitMapCanvas(
                    points = nextTrack.layoutPoints,
                    strokeWidthDp = 5f,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onGoToRace,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("open_race_weekend_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pitwall Live",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            OutlinedButton(
                onClick = onQuickSimulateRace,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_sim_race_button"),
                border = BorderStroke(1.dp, Slate800),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
            ) {
                Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Instant Sim",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun TopDriversCard(
    topDrivers: List<Driver>,
    teamMap: Map<String, Team>,
    onGoToGrid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TelemetryCard(modifier = modifier) {
        SectionHeader(
            eyebrow = "Championship Telemetry",
            title = "Top 5 Drivers",
            trailing = {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onGoToGrid)
                        .testTag("view_full_standings_button"),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate800),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Full Grid",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryCyan,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open full grid standings",
                            tint = TelemetryCyan,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            },
        )
        Spacer(modifier = Modifier.height(10.dp))
        topDrivers.forEachIndexed { idx, driver ->
            val team = teamMap[driver.teamId]
            val teamColor = parseTeamColor(team?.primaryColorHex ?: "#00E5FF")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = when (idx) {
                        0 -> GoldMedal
                        1 -> SilverMedal
                        2 -> BronzeMedal
                        else -> Slate400
                    },
                    modifier = Modifier.width(24.dp),
                )
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(teamColor),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = driver.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${team?.shortName ?: "FA"} • ${driver.seasonWins}W • ${driver.seasonPodiums}P",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }
                Text(
                    text = "${driver.seasonPoints} PTS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (idx == 0) TelemetryCyan else PureWhite,
                )
            }
            if (idx < topDrivers.lastIndex) {
                HorizontalDivider(color = Slate800, thickness = 1.dp)
            }
        }
    }
}

@Composable
internal fun TopTeamsCard(
    topTeams: List<Team>,
    modifier: Modifier = Modifier,
) {
    TelemetryCard(modifier = modifier) {
        SectionHeader(
            eyebrow = "Constructor Race",
            title = "Top 4 Teams",
        )
        Spacer(modifier = Modifier.height(10.dp))
        topTeams.forEachIndexed { idx, team ->
            val maxPts = (topTeams.firstOrNull()?.points ?: 1).coerceAtLeast(1)
            val color = parseTeamColor(team.primaryColorHex)
            val pct = (team.points.toFloat() / maxPts.toFloat()).coerceIn(0.04f, 1f)
            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Text(
                            text = "${idx + 1}. ${team.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${team.points}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Slate800),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ActiveCrisisCard(
    crisis: CrisisEvent,
    onResolveCrisis: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CautionAmber.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "ACTIVE CRISIS • ${crisis.severity.label}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = CautionAmber,
            )
            Text(crisis.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text(
                text = crisis.summary,
                style = MaterialTheme.typography.bodySmall,
                color = Slate300,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onResolveCrisis(true) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("crisis_reform_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Enforce Reform", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onResolveCrisis(false) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("crisis_compromise_button"),
                    border = BorderStroke(1.dp, CautionAmber),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CautionAmber),
                ) {
                    Text("Back Show", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}
