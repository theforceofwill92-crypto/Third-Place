package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaAndTracksCatalog
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun MediaBroadcastTab(
    league: LeagueState,
    onSignBroadcastDeal: (String) -> Unit,
    onSignTitleSponsor: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(label = "TV Rights", value = TelemetryFormat.moneyM(league.tvRevenueM), accentColor = TelemetryCyan, modifier = Modifier.weight(1.1f))
                MetricTile(label = "Reserve", value = TelemetryFormat.moneyM(league.commercial.cashReserveM), accentColor = SectorGreen, modifier = Modifier.weight(1f))
                MetricTile(label = "Fan Reach", value = "${league.fanInterest}%", accentColor = CautionAmber, modifier = Modifier.weight(0.9f))
            }
        }

        item {
            SectionHeader(eyebrow = "Distribution Rights", title = "TV & Streaming Deals")
        }

        items(MediaAndTracksCatalog.broadcastDeals, key = { it.id }) { deal ->
            val active = league.commercial.broadcastDealId == deal.id
            TelemetryCard(borderColor = if (active) TelemetryCyan else Slate800) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LiveTv, contentDescription = null, tint = if (active) TelemetryCyan else Slate400, modifier = Modifier.size(18.dp))
                        Text(deal.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    }
                    StatusBadge(label = if (active) "ACTIVE" else deal.model, accentColor = if (active) TelemetryCyan else Slate300)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(deal.description, style = MaterialTheme.typography.bodySmall, color = Slate400)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(label = "${TelemetryFormat.moneyM(deal.annualValueM)}/yr", accentColor = SectorGreen)
                    StatusBadge(label = "+${TelemetryFormat.moneyM(deal.upfrontCashM)} upfront", accentColor = CautionAmber)
                    StatusBadge(
                        label = "Fan ${TelemetryFormat.signedInt(deal.fanReachDelta)}%",
                        accentColor = if (deal.fanReachDelta >= 0) SectorGreen else ApexRed,
                    )
                }
                if (!active) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onSignBroadcastDeal(deal.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_bc_${deal.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                    ) {
                        Text("Sign 3-Year Broadcast Deal", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(eyebrow = "Commercial Partners", title = "Series Title Sponsors")
        }

        items(MediaAndTracksCatalog.titleSponsors, key = { it.id }) { sponsor ->
            val active = league.commercial.titleSponsorId == sponsor.id
            TelemetryCard(borderColor = if (active) SectorGreen else Slate800) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = if (active) SectorGreen else Slate400,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(sponsor.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text(sponsor.tagline, style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                    }
                    StatusBadge(label = if (active) "ACTIVE" else sponsor.sector, accentColor = if (active) SectorGreen else Slate300)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(label = "${TelemetryFormat.moneyM(sponsor.annualFeeM)}/yr", accentColor = SectorGreen)
                    StatusBadge(label = "Fan ${TelemetryFormat.signedInt(sponsor.fanBonus)}%", accentColor = if (sponsor.fanBonus >= 0) SectorGreen else ApexRed)
                    StatusBadge(label = "OEM ${TelemetryFormat.signedInt(sponsor.oemBonus)}%", accentColor = TelemetryCyan)
                }
                if (!active) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onSignTitleSponsor(sponsor.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_sp_${sponsor.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SectorGreen.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                    ) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Sign Title Partnership", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
