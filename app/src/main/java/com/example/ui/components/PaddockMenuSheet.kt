package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FeederProspectsCatalog
import com.example.model.LeagueState
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.PitwallTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaddockMenuSheet(
    league: LeagueState,
    activeTab: PitwallTab,
    onSelectTab: (PitwallTab) -> Unit,
    onOpenSaveManager: () -> Unit = { onSelectTab(PitwallTab.SAVE) },
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val eligibleCount = FeederProspectsCatalog.ensureSeeded(league)
        .count { it.superLicensePoints >= league.commercial.superLicenseThreshold }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Slate900,
        contentColor = PureWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader(eyebrow = "Apex Pitwall Hub", title = "Dedicated Paddock Menus")
            Spacer(modifier = Modifier.height(2.dp))
            MenuRow(
                tab = PitwallTab.ACADEMY,
                title = "Feeder Series & Academy",
                subtitle = "Tier 2/3 standings, factory juniors & Super-License directives",
                icon = Icons.Filled.School,
                accent = SectorGreen,
                badge = if (eligibleCount > 0) "$eligibleCount ELIGIBLE" else null,
                selected = activeTab == PitwallTab.ACADEMY,
                onClick = { onSelectTab(PitwallTab.ACADEMY); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.MEDIA,
                title = "Calendar & Media Hub",
                subtitle = "Circuit contracts, broadcast rights, sponsors & silly season",
                icon = Icons.Filled.CalendarMonth,
                accent = TelemetryCyan,
                badge = if (league.commercial.activeRichCrisisId != null) "CRISIS" else null,
                selected = activeTab == PitwallTab.MEDIA,
                onClick = { onSelectTab(PitwallTab.MEDIA); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.EXPANSION,
                title = "Expansion & Venues",
                subtitle = "Open new grid slots, draft drivers & build custom circuits",
                icon = Icons.Filled.AddBusiness,
                accent = CautionAmber,
                badge = if (league.commercial.expansionSlotsOpen > 0) "${league.commercial.expansionSlotsOpen} OPEN" else null,
                selected = activeTab == PitwallTab.EXPANSION,
                onClick = { onSelectTab(PitwallTab.EXPANSION); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.ANALYTICS,
                title = "Global Telemetry & Analytics",
                subtitle = "Title fight curves, cost-cap ROI matrix & all-time leaderboards",
                icon = Icons.Filled.ShowChart,
                accent = TelemetryCyan,
                badge = if (league.commercial.roundSnapshots.isNotEmpty()) "${league.commercial.roundSnapshots.size} RDS" else null,
                selected = activeTab == PitwallTab.ANALYTICS,
                onClick = { onSelectTab(PitwallTab.ANALYTICS); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.TREASURY,
                title = "Treasury & Growth Hub",
                subtitle = "Cash-flow ledger, prize pool models & regional fan markets",
                icon = Icons.Filled.AccountBalance,
                accent = SectorGreen,
                badge = com.example.engine.TelemetryFormat.moneyM(league.commercial.cashReserveM),
                selected = activeTab == PitwallTab.TREASURY,
                onClick = { onSelectTab(PitwallTab.TREASURY); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.OFFICE,
                title = "Commissioner Office",
                subtitle = "Steward verdicts, BoP scrutineering, cost cap & sporting rules",
                icon = Icons.Filled.Gavel,
                accent = ApexRed,
                badge = if (league.pendingIncidentCount > 0) "${league.pendingIncidentCount} OPEN" else null,
                selected = activeTab == PitwallTab.OFFICE,
                onClick = { onSelectTab(PitwallTab.OFFICE); onDismiss() },
            )
            MenuRow(
                tab = PitwallTab.GRID,
                title = "Standings & Telemetry Charts",
                subtitle = "Cumulative WDC/WCC points trendlines, teams & driver market",
                icon = Icons.Filled.Groups,
                accent = CautionAmber,
                badge = null,
                selected = activeTab == PitwallTab.GRID,
                onClick = { onSelectTab(PitwallTab.GRID); onDismiss() },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactMenuTile("Pitwall", Icons.Filled.Home, PitwallTab.HOME, activeTab == PitwallTab.HOME, Modifier.weight(1f)) {
                    onSelectTab(PitwallTab.HOME); onDismiss()
                }
                CompactMenuTile("Race", Icons.Filled.Flag, PitwallTab.RACE, activeTab == PitwallTab.RACE, Modifier.weight(1f)) {
                    onSelectTab(PitwallTab.RACE); onDismiss()
                }
                CompactMenuTile("Saves", Icons.Filled.Save, PitwallTab.SAVE, activeTab == PitwallTab.SAVE, Modifier.weight(1f)) {
                    onDismiss(); onOpenSaveManager()
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    tab: PitwallTab,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("menu_${tab.name.lowercase()}"),
        color = if (selected) accent.copy(alpha = 0.14f) else Slate950,
        border = BorderStroke(1.dp, if (selected) accent else Slate800),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    if (badge != null) StatusBadge(label = badge, accentColor = accent)
                }
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CompactMenuTile(
    label: String,
    icon: ImageVector,
    tab: PitwallTab,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("menu_${tab.name.lowercase()}"),
        color = if (selected) TelemetryCyan.copy(alpha = 0.14f) else Slate950,
        border = BorderStroke(1.dp, if (selected) TelemetryCyan else Slate800),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) TelemetryCyan else Slate400, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (selected) TelemetryCyan else PureWhite)
        }
    }
}
