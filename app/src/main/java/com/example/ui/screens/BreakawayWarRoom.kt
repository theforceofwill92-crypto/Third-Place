package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.FlagChimeType
import com.example.audio.TelemetryAudio
import com.example.engine.TelemetryFormat
import com.example.model.BreakawayAction
import com.example.model.LeagueState
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate925
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreakawayWarRoomDialog(
    league: LeagueState,
    onPerformAction: (BreakawayAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val breakaway = league.commercial.breakaway
    val accent = if (breakaway.isActive || breakaway.threatLevel >= 70) ApexRed else CautionAmber
    val pulseTransition = rememberInfiniteTransition(label = "breakaway_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (breakaway.isActive || breakaway.threatLevel >= 60) 0.55f else 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    val rebelTeams = league.teams.filter { it.id in breakaway.rebelTeamIds }
    val poachedDrivers = league.drivers.filter { it.id in breakaway.poachedDriverIds }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate925,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(
                            label = if (breakaway.isActive) "SCHISM ACTIVE" else "PADDOCK THREAT WAR ROOM",
                            accentColor = accent,
                            showDot = true,
                        )
                        Text(
                            text = breakaway.rivalSeriesName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                        Text(
                            text = breakaway.lastEventNote.ifBlank {
                                "Dissenting constructors are organizing a rival sanctioning body. Act before TV rights fracture."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate300,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("breakaway_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close breakaway war room", tint = Slate300)
                    }
                }

                // Pulsing Threat Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Slate950)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp).alpha(pulseAlpha))
                            Text(
                                text = "BREAKAWAY ESCALATION",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                        Text(
                            text = "${breakaway.threatLevel}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = accent,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Slate800),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (breakaway.threatLevel / 100f).coerceIn(0f, 1f))
                                .height(10.dp)
                                .alpha(pulseAlpha)
                                .clip(RoundedCornerShape(5.dp))
                                .background(accent),
                        )
                    }
                    Text(
                        text = "Lost top-team votes: ${breakaway.consecutiveLostVotes} • OEM Support: ${league.manufacturerSupport}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }

                // Broadcast & Treasury Tiles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(
                        label = "League TV",
                        value = TelemetryFormat.moneyM(league.tvRevenueM),
                        accentColor = TelemetryCyan,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Rival Share",
                        value = "${breakaway.rivalTvShare}%",
                        accentColor = if (breakaway.rivalTvShare > 0) ApexRed else SectorGreen,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Treasury",
                        value = TelemetryFormat.moneyM(league.commercial.cashReserveM),
                        accentColor = PureWhite,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Rebel Roster (when active)
                if (rebelTeams.isNotEmpty() || poachedDrivers.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ApexRed.copy(alpha = 0.08f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "DEFECTED CONSTRUCTORS & TALENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ApexRed,
                        )
                        if (rebelTeams.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rebelTeams.forEach { team ->
                                    StatusBadge(label = team.shortName, accentColor = ApexRed)
                                }
                            }
                        }
                        if (poachedDrivers.isNotEmpty()) {
                            Text(
                                text = "Poached: ${poachedDrivers.joinToString(", ") { it.fullName }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate300,
                            )
                        }
                    }
                }

                // Counter-Moves
                Text(
                    text = "COMMISSIONER COUNTER-MOVES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TelemetryCyan,
                )

                CounterMoveCard(
                    icon = Icons.Filled.Handshake,
                    title = "Sign Concorde Accord",
                    subtitle = "Concede revenue share & technical veto power to unify the grid and recover TV rights.",
                    accent = SectorGreen,
                    badges = listOf(
                        "COST ${TelemetryFormat.moneyM(breakaway.truceCostM)}" to CautionAmber,
                        "OEM +18%" to SectorGreen,
                        "ENDS SCHISM" to TelemetryCyan,
                    ),
                    testTag = "breakaway_action_accord",
                    onClick = {
                        TelemetryAudio.playFlagChime(FlagChimeType.GREEN)
                        onPerformAction(BreakawayAction.SIGN_ACCORD)
                    },
                )

                CounterMoveCard(
                    icon = Icons.Filled.SwapHoriz,
                    title = "Poach Rebel Talent & Tracks",
                    subtitle = "Sign venue exclusivity contracts and subsidize loyal privateers to starve the rival calendar.",
                    accent = TelemetryCyan,
                    badges = listOf(
                        "COST $25.0M" to CautionAmber,
                        "THREAT -30%" to TelemetryCyan,
                        "TV +$16M" to SectorGreen,
                    ),
                    testTag = "breakaway_action_poach",
                    onClick = {
                        TelemetryAudio.playStewardGavel()
                        onPerformAction(BreakawayAction.POACH_ASSETS)
                    },
                )

                CounterMoveCard(
                    icon = Icons.Filled.Gavel,
                    title = "Regulatory Hardball",
                    subtitle = "Threaten super-license revocations to crush the rebellion—or trigger an immediate OEM walkout.",
                    accent = ApexRed,
                    badges = listOf(
                        "FREE" to SectorGreen,
                        "50/50 CRUSH VS SCHISM" to ApexRed,
                        "AUTH +8 ON WIN" to TelemetryCyan,
                    ),
                    testTag = "breakaway_action_hardball",
                    onClick = {
                        TelemetryAudio.playFlagChime(FlagChimeType.RED)
                        onPerformAction(BreakawayAction.REGULATORY_HARDBALL)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CounterMoveCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    badges: List<Pair<String, Color>>,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Slate950,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                )
            }
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Slate400)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                badges.forEach { (label, color) ->
                    StatusBadge(label = label, accentColor = color)
                }
            }
        }
    }
}
