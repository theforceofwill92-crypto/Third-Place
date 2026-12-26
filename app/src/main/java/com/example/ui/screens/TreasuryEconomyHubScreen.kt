package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.LeagueEngine
import com.example.engine.TelemetryFormat
import com.example.engine.TreasuryEconomyEngine
import com.example.model.LeagueState
import com.example.model.PrizeDistributionModel
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun TreasuryEconomyHubScreen(
    league: LeagueState,
    onSetPrizeModel: (PrizeDistributionModel) -> Unit,
    onLaunchInitiative: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Ledger, 1=Prize Pool, 2=Global Growth
    val tr = league.commercial.treasury
    val markets = remember(tr.regionalMarkets, league.tvRevenueM) { TreasuryEconomyEngine.getMarkets(league) }
    val totalFansM = remember(markets) { markets.sumOf { it.fanBaseMillions } }
    val ledger = tr.financialLedger.ifEmpty {
        TreasuryEconomyEngine.ensureSeeded(league).commercial.treasury.financialLedger
    }
    val sortedTeams = remember(league.teams) { LeagueEngine.getConstructorStandings(league) }
    val totalPoolM = (sortedTeams.size * 102.0).coerceAtLeast(600.0)
    val shares = remember(sortedTeams.size, tr.prizeModel, totalPoolM) {
        TreasuryEconomyEngine.computePrizePoolShares(totalPoolM, sortedTeams.size, tr.prizeModel)
    }

    Column(modifier = modifier.fillMaxSize().background(Slate950)) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(eyebrow = "Series Economics", title = "Treasury & Growth Hub")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile("Treasury", TelemetryFormat.moneyM(league.commercial.cashReserveM), SectorGreen, "Cash reserve", Modifier.weight(1f))
                MetricTile("TV Rights", TelemetryFormat.moneyM(league.tvRevenueM), TelemetryCyan, "Annual total", Modifier.weight(1f))
                MetricTile("Global Fans", String.format("%.0fM", totalFansM), GoldMedal, "5 markets", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Ledger", "Prize Pool", "Growth").forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Surface(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { tab = idx }.testTag("treasury_tab_$idx"),
                        color = if (selected) SectorGreen.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (selected) SectorGreen else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (selected) SectorGreen else Slate400, maxLines = 1)
                        }
                    }
                }
            }
        }

        when (tab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val income = ledger.filter { it.amountM >= 0 }.sumOf { it.amountM }
                    val expense = ledger.filter { it.amountM < 0 }.sumOf { it.amountM }
                    TelemetryCard(borderColor = SectorGreen.copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AccountBalance, contentDescription = "Cash flow summary", tint = SectorGreen, modifier = Modifier.size(18.dp))
                                Text("Cash-Flow Snapshot", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            }
                            StatusBadge(label = tr.prizeModel.shortLabel, accentColor = TelemetryCyan)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Inflows: +${TelemetryFormat.moneyM(income)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = SectorGreen)
                            Text("Outflows: ${TelemetryFormat.moneyM(expense)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = ApexRed)
                        }
                    }
                }
                item { SectionHeader(eyebrow = "Audit Trail", title = "Income & Expense Ledger") }
                items(ledger) { entry ->
                    val isInc = entry.amountM >= 0
                    TelemetryCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(if (isInc) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, contentDescription = null, tint = if (isInc) SectorGreen else ApexRed, modifier = Modifier.size(16.dp))
                                Column {
                                    Text(entry.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (entry.round == 0) "Pre-Season" else "Round ${entry.round}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                            }
                            Text(
                                text = "${if (isInc) "+" else ""}${TelemetryFormat.moneyM(entry.amountM)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                color = if (isInc) SectorGreen else ApexRed,
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { SectionHeader(eyebrow = "Governance", title = "Prize Distribution Model") }
                items(PrizeDistributionModel.entries, key = { it.name }) { model ->
                    val active = tr.prizeModel == model
                    TelemetryCard(borderColor = if (active) GoldMedal else Slate800) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(model.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (active) GoldMedal else PureWhite)
                            StatusBadge(label = if (active) "ACTIVE" else model.shortLabel, accentColor = if (active) GoldMedal else Slate400)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(model.description, style = MaterialTheme.typography.bodySmall, color = Slate300)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("OEM ${TelemetryFormat.signedInt(model.oemDelta)} • Approval ${TelemetryFormat.signedInt(model.approvalDelta)} • Fan ${TelemetryFormat.signedInt(model.fanDelta)}", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        if (!active) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onSetPrizeModel(model) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("prize_model_${model.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldMedal, contentColor = Slate950),
                            ) { Text("Adopt ${model.shortLabel}", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                item {
                    TelemetryCard {
                        SectionHeader(eyebrow = "${TelemetryFormat.moneyM(totalPoolM)} Pool", title = "Projected Team Shares")
                        Spacer(modifier = Modifier.height(8.dp))
                        val maxShare = (shares.maxOrNull() ?: 120.0).coerceAtLeast(1.0)
                        sortedTeams.forEachIndexed { idx, team ->
                            val share = shares.getOrElse(idx) { 50.0 }
                            val frac = (share / maxShare).toFloat().coerceIn(0.05f, 1f)
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("P${idx + 1} ${team.shortName}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    Text(TelemetryFormat.moneyM(share), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = GoldMedal)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Slate800)) {
                                    Box(modifier = Modifier.fillMaxWidth(frac).height(6.dp).background(parseTeamColor(team.primaryColorHex)))
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { SectionHeader(eyebrow = "Global Footprint", title = "Regional Fan Markets") }
                item {
                    TelemetryCard {
                        markets.forEachIndexed { idx, m ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Public, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(m.region.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                        Text("${String.format("%.1f", m.fanBaseMillions)}M fans • TV ${TelemetryFormat.moneyM(m.tvDealValueM)}/yr", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                }
                                StatusBadge(label = "${if (m.growthTrend >= 0) "+" else ""}${m.growthTrend}%", accentColor = if (m.growthTrend >= 5) SectorGreen else if (m.growthTrend >= 0) CautionAmber else ApexRed)
                            }
                            if (idx < markets.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.6f))
                        }
                    }
                }
                item { SectionHeader(eyebrow = "Strategic Spend", title = "Growth & Docuseries Investments") }
                items(TreasuryEconomyEngine.initiativesCatalog, key = { it.id }) { init ->
                    val funded = init.id in tr.launchedInitiativeIds
                    val affordable = league.commercial.cashReserveM >= init.costM
                    TelemetryCard(borderColor = if (funded) SectorGreen.copy(alpha = 0.5f) else FastestPurple.copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = if (funded) SectorGreen else FastestPurple, modifier = Modifier.size(18.dp))
                                Text(init.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            }
                            StatusBadge(label = if (funded) "FUNDED" else TelemetryFormat.moneyM(init.costM), accentColor = if (funded) SectorGreen else CautionAmber)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(init.subtitle, style = MaterialTheme.typography.bodySmall, color = Slate300)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${init.targetRegion.label} +${init.fanBaseGainM}M fans • TV +${TelemetryFormat.moneyM(init.tvDealGainM)}/yr • Fan ${TelemetryFormat.signedInt(init.fanInterestDelta)}% • Approval ${TelemetryFormat.signedInt(init.approvalDelta)}%", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        if (!funded) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onLaunchInitiative(init.id) },
                                enabled = affordable,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("launch_${init.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FastestPurple, contentColor = PureWhite),
                            ) { Text(if (affordable) "Fund Initiative (${TelemetryFormat.moneyM(init.costM)})" else "Insufficient Treasury", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
