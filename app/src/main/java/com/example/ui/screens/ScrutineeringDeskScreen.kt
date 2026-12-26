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
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CostCapAuditRow
import com.example.engine.CostCapSanction
import com.example.engine.LeagueEngine
import com.example.engine.NextSeasonRuleTemplate
import com.example.engine.RegulationEngine
import com.example.engine.TelemetryFormat
import com.example.model.ConcessionTier
import com.example.model.Discipline
import com.example.model.LeagueState
import com.example.model.RegulationStatus
import com.example.model.Team
import com.example.ui.components.MetricTile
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
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ScrutineeringDeskScreen(
    league: LeagueState,
    onApplyTeamBop: (String, Int, Int) -> Unit,
    onAutoBalanceBop: () -> Unit,
    onResetAllBop: () -> Unit,
    onIssueCostCapSanction: (String, CostCapSanction) -> Unit,
    onProposeRegulation: (NextSeasonRuleTemplate) -> Unit,
    onResolveRegulation: (String, Boolean) -> Unit,
    onRatifySprintConfig: (com.example.model.SprintConfig) -> Unit,
    onSetConcession: (String, ConcessionTier) -> Unit = { _, _ -> },
    onToggleAtr: (Boolean) -> Unit = {},
    onToggleEngineFreeze: (Boolean) -> Unit = {},
    onSetFinaleFormat: (com.example.model.FinaleFormat) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var sectionIndex by remember { mutableIntStateOf(0) } // 0=BoP, 1=Cost Cap, 2=Rulebook
    val sortedTeams = remember(league.teams) { LeagueEngine.getConstructorStandings(league) }
    val auditRows = remember(league.teams, league.settings.costCapM) { RegulationEngine.auditTeams(league) }
    val overCapCount = remember(auditRows) { auditRows.count { it.status == "BREACH" } }
    val openVotes = remember(league.regulations) { league.regulations.count { it.status == RegulationStatus.OPEN } }
    val parityScore = remember(league.teams) {
        val ratings = league.teams.map { it.effectiveCarOverall }
        if (ratings.isEmpty()) 100 else (100 - ((ratings.maxOrNull() ?: 90) - (ratings.minOrNull() ?: 75)) * 3).coerceIn(25, 100)
    }

    Column(modifier = modifier.fillMaxSize().background(Slate950)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(label = "BoP Parity", value = "$parityScore%", accentColor = TelemetryCyan, modifier = Modifier.weight(1f))
                MetricTile(
                    label = "Cap Breaches",
                    value = "$overCapCount",
                    accentColor = if (overCapCount > 0) ApexRed else SectorGreen,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(label = "Open Votes", value = "$openVotes", accentColor = CautionAmber, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("BoP Sliders", "Cost Cap", "Rulebook", "R&D / ATR").forEachIndexed { idx, label ->
                    val selected = sectionIndex == idx
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { sectionIndex = idx }
                            .testTag("scrutineer_subtab_$idx"),
                        color = if (selected) TelemetryCyan.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (selected) TelemetryCyan else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) TelemetryCyan else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        when (sectionIndex) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (league.discipline == Discipline.MOTO_GP) {
                    item {
                        MotoGpConcessionsPanel(
                            league = league,
                            onSetConcession = onSetConcession,
                            onProposeWingletBan = { onProposeRegulation(NextSeasonRuleTemplate.RIDE_HEIGHT_WINGLET_BAN) },
                        )
                    }
                }
                item {
                    TelemetryCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Balance of Performance", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    text = "Ballast & power cuts tighten racing (+Fans, -OEM support on leaders).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onAutoBalanceBop,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("bop_auto_balance_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                            ) {
                                Icon(Icons.Filled.Balance, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-Balance", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onResetAllBop,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("bop_clear_all_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Slate800),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear BoP", maxLines = 1)
                            }
                        }
                    }
                }
                items(sortedTeams.withIndex().toList(), key = { it.value.id }) { (rankIdx, team) ->
                    BopTeamSliderCard(
                        rank = rankIdx + 1,
                        team = team,
                        onApply = { ballast, powerPct -> onApplyTeamBop(team.id, ballast, powerPct) },
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    SectionHeader(
                        eyebrow = "Financial Regulations • ${TelemetryFormat.moneyM(league.settings.costCapM)} Cap",
                        title = "Cost Cap Audit",
                    )
                }
                items(auditRows, key = { it.team.id }) { row ->
                    CostCapAuditCard(
                        row = row,
                        onIssueSanction = { sanction -> onIssueCostCapSanction(row.team.id, sanction) },
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            2 -> ScrutineeringRulebookSection(
                league = league,
                onProposeRegulation = onProposeRegulation,
                onResolveRegulation = onResolveRegulation,
                onRatifySprintConfig = onRatifySprintConfig,
                onSetFinaleFormat = onSetFinaleFormat,
            )

            else -> DevelopmentAtrPanel(
                league = league,
                onToggleAtr = onToggleAtr,
                onToggleEngineFreeze = onToggleEngineFreeze,
            )
        }
    }
}

@Composable
private fun BopTeamSliderCard(
    rank: Int,
    team: Team,
    onApply: (Int, Int) -> Unit,
) {
    var ballast by remember(team.id, team.bopBallastKg) { mutableFloatStateOf(team.bopBallastKg.toFloat()) }
    var powerPct by remember(team.id, team.bopPowerRestrictionPct) { mutableFloatStateOf(team.bopPowerRestrictionPct.toFloat()) }
    val ballastInt = ballast.roundToInt()
    val powerInt = powerPct.roundToInt()
    val dirty = ballastInt != team.bopBallastKg || powerInt != team.bopPowerRestrictionPct
    val previewEff = ((team.powerUnit - powerInt * 1.15).coerceAtLeast(60.0) * 0.34 +
        team.aero * 0.36 + team.chassis * 0.30 - ballastInt * 0.09).toInt().coerceIn(55, 99)
    val teamColor = parseTeamColor(team.primaryColorHex)

    TelemetryCard(borderColor = if (dirty) TelemetryCyan.copy(alpha = 0.65f) else Slate800) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text("P$rank", style = MaterialTheme.typography.labelLarge, color = if (rank <= 3) CautionAmber else Slate400)
                Box(modifier = Modifier.width(3.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(teamColor))
                Column {
                    Text(team.name, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${team.points} pts • Base ${team.carOverall} OVR", style = MaterialTheme.typography.labelSmall, color = Slate400)
                }
            }
            StatusBadge(
                label = "EFF $previewEff",
                accentColor = if (previewEff < team.carOverall) CautionAmber else SectorGreen,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Weight Ballast", style = MaterialTheme.typography.labelSmall, color = Slate300)
            Text(
                text = "+$ballastInt kg",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                color = if (ballastInt > 0) CautionAmber else Slate400,
            )
        }
        Slider(
            value = ballast,
            onValueChange = { ballast = it },
            valueRange = 0f..50f,
            steps = 9,
            colors = SliderDefaults.colors(thumbColor = CautionAmber, activeTrackColor = CautionAmber, inactiveTrackColor = Slate800),
            modifier = Modifier.testTag("bop_ballast_${team.id}"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Power Restriction", style = MaterialTheme.typography.labelSmall, color = Slate300)
            Text(
                text = "-$powerInt% PU",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                color = if (powerInt > 0) ApexRed else Slate400,
            )
        }
        Slider(
            value = powerPct,
            onValueChange = { powerPct = it },
            valueRange = 0f..12f,
            steps = 11,
            colors = SliderDefaults.colors(thumbColor = ApexRed, activeTrackColor = ApexRed, inactiveTrackColor = Slate800),
            modifier = Modifier.testTag("bop_power_${team.id}"),
        )
        if (dirty) {
            Button(
                onClick = { onApply(ballastInt, powerInt) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bop_apply_${team.id}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
            ) {
                Text("Apply BoP (+${ballastInt}kg / -$powerInt% PU)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CostCapAuditCard(
    row: CostCapAuditRow,
    onIssueSanction: (CostCapSanction) -> Unit,
) {
    val team = row.team
    val progress = (team.spendingM / row.limitM.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1.25f)
    val accent = when (row.status) {
        "BREACH" -> ApexRed
        "AT_RISK" -> CautionAmber
        else -> SectorGreen
    }
    val deltaText = if (row.spendDeltaM > 0) "+${TelemetryFormat.moneyM(row.spendDeltaM)} OVER" else "-${TelemetryFormat.moneyM(abs(row.spendDeltaM))} LEFT"

    TelemetryCard(borderColor = if (row.status == "BREACH") ApexRed.copy(alpha = 0.6f) else Slate800) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.width(3.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(parseTeamColor(team.primaryColorHex)))
                Column {
                    Text(team.name, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${TelemetryFormat.moneyM(team.spendingM)} / ${TelemetryFormat.moneyM(row.limitM)} • ${team.points} pts",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"),
                        color = Slate400,
                    )
                }
            }
            StatusBadge(label = row.status.replace('_', ' '), accentColor = accent, showDot = row.status == "BREACH")
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress.coerceAtMost(1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = accent,
            trackColor = Slate800,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(deltaText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (team.windTunnelBanPct > 0) {
                    StatusBadge(label = "-${team.windTunnelBanPct}% AERO BAN", accentColor = CautionAmber)
                }
                if (team.complianceWarnings > 0) {
                    Text("${team.complianceWarnings} warn", style = MaterialTheme.typography.labelSmall, color = Slate400)
                }
            }
        }
        if (row.status != "CLEAR") {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Slate800)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text("ISSUE COMPLIANCE SANCTION", style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CostCapSanction.entries.forEach { sanction ->
                    val btnColor = when (sanction) {
                        CostCapSanction.POINT_DEDUCTION -> ApexRed
                        CostCapSanction.TESTING_BAN -> CautionAmber
                        CostCapSanction.FINE_5M -> TelemetryCyan
                    }
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onIssueSanction(sanction) }
                            .testTag("cap_sanction_${team.id}_${sanction.name.lowercase()}"),
                        color = btnColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, btnColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(sanction.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = btnColor)
                        }
                    }
                }
            }
        }
    }
}
