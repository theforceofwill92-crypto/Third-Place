package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DevelopmentEngine
import com.example.engine.LeagueEngine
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
fun DevelopmentAtrPanel(
    league: LeagueState,
    onToggleAtr: (Boolean) -> Unit,
    onToggleEngineFreeze: (Boolean) -> Unit,
) {
    val dev = league.commercial.development
    val sortedTeams = remember(league.teams) { LeagueEngine.getConstructorStandings(league) }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Aero & Dyno Governance", title = "R&D & ATR Controls")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sliding-Scale ATR (70%–115%)", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("Leaders get fewer wind-tunnel runs; backmarkers get extra dev time.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                    Switch(
                        checked = dev.atrHandicapEnabled,
                        onCheckedChange = onToggleAtr,
                        colors = SwitchDefaults.colors(checkedThumbColor = TelemetryCyan, checkedTrackColor = TelemetryCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("atr_handicap_toggle"),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Slate800)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mid-Season Engine Freeze", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("Blocks Power Unit upgrades to curb runaway OEM arms races.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                    Switch(
                        checked = dev.midSeasonEngineFreeze,
                        onCheckedChange = onToggleEngineFreeze,
                        colors = SwitchDefaults.colors(checkedThumbColor = CautionAmber, checkedTrackColor = CautionAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("engine_freeze_toggle"),
                    )
                }
            }
        }

        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Wind-Tunnel Allocation", title = "ATR Handicap Grid")
                Spacer(modifier = Modifier.height(8.dp))
                sortedTeams.forEachIndexed { idx, team ->
                    val pct = DevelopmentEngine.getAtrPercent(league, team.id)
                    val headroom = (league.settings.costCapM - team.spendingM).coerceAtLeast(0.0)
                    val barColor = if (pct >= 105) SectorGreen else if (pct <= 80) CautionAmber else TelemetryCyan
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("P${idx + 1}", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(22.dp))
                        Box(modifier = Modifier.width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(parseTeamColor(team.primaryColorHex)))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(team.shortName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text(
                                    text = "$pct% ATR • ${TelemetryFormat.moneyM(headroom)} cap left",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                                    color = barColor,
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Slate800)) {
                                Box(modifier = Modifier.fillMaxWidth((pct / 115f).coerceIn(0.1f, 1f)).height(5.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(eyebrow = "Delivered Spec Packs", title = "Recent Upgrade History") }

        if (dev.upgradeHistory.isEmpty()) {
            item {
                TelemetryCard {
                    Text("No mid-season upgrades delivered yet. AI constructors push major packages after Round 1.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            }
        } else {
            items(dev.upgradeHistory.take(10), key = { it.id }) { pkg ->
                val tm = teamMap[pkg.teamId]
                val ok = pkg.correlationSuccess
                TelemetryCard(borderColor = if (ok) SectorGreen.copy(alpha = 0.45f) else ApexRed.copy(alpha = 0.6f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tm?.shortName ?: "TM"} • ${pkg.packageName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Rd ${pkg.roundDelivered} • ${pkg.subsystem.label} • ${TelemetryFormat.moneyM(pkg.costCapImpact)}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        StatusBadge(
                            label = if (ok) "+${pkg.ratingDelta} OK" else "${pkg.ratingDelta} FAIL",
                            accentColor = if (ok) SectorGreen else ApexRed,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun PaddockUpgradeTickerCard(
    league: LeagueState,
    modifier: Modifier = Modifier,
) {
    val upgrades = league.commercial.development.upgradeHistory.take(3)
    if (upgrades.isEmpty()) return
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }

    TelemetryCard(modifier = modifier.testTag("paddock_upgrade_ticker")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.TrendingUp, contentDescription = "Upgrade ticker", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
            Text("PADDOCK UPGRADE TICKER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TelemetryCyan)
        }
        Spacer(modifier = Modifier.height(6.dp))
        upgrades.forEachIndexed { idx, pkg ->
            val ok = pkg.correlationSuccess
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Rd ${pkg.roundDelivered} ${teamMap[pkg.teamId]?.shortName ?: "TM"}: ${pkg.packageName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                StatusBadge(if (ok) "+${pkg.ratingDelta} ${pkg.subsystem.label.take(4)}" else "FAIL ${pkg.ratingDelta}", if (ok) SectorGreen else ApexRed)
            }
            if (idx < upgrades.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.55f))
        }
    }
}
