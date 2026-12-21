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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaAndTracksCatalog
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.model.RookieProspect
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
internal fun SillySeasonTab(
    league: LeagueState,
    onPromoteRookie: (RookieProspect, String) -> Unit,
) {
    var promotingRookie by remember { mutableStateOf<RookieProspect?>(null) }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val expiringDrivers = remember(league.drivers) {
        league.drivers.filter { it.teamId != null && it.contractYears <= 1 }.sortedBy { it.contractYears }
    }
    val lowMoraleDrivers = remember(league.drivers) {
        league.drivers.filter { it.teamId != null && it.morale < 72 }.sortedBy { it.morale }
    }
    val availableRookies = remember(league.drivers) {
        val signedIds = league.drivers.map { it.id }.toSet()
        MediaAndTracksCatalog.rookiePool.filter { it.id !in signedIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (league.commercial.sillySeasonEvents.isNotEmpty()) {
            item { SectionHeader(eyebrow = "AI Signings & Rumors", title = "Latest Movement") }
            items(league.commercial.sillySeasonEvents.take(5)) { line ->
                TelemetryCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = FastestPurple, modifier = Modifier.size(16.dp))
                        Text(line, style = MaterialTheme.typography.bodySmall, color = Slate300)
                    }
                }
            }
        }

        if (lowMoraleDrivers.isNotEmpty()) {
            item { SectionHeader(eyebrow = "Retention Alerts", title = "Driver Morale Warnings") }
            items(lowMoraleDrivers, key = { "mor_${it.id}" }) { drv ->
                val tm = teamMap[drv.teamId]
                TelemetryCard(borderColor = ApexRed.copy(alpha = 0.55f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Warning, contentDescription = "Morale warning", tint = ApexRed, modifier = Modifier.size(18.dp))
                            Column {
                                Text(drv.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text("${tm?.shortName ?: "FA"} • ${drv.contractYears}yr left", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                        StatusBadge(label = "MORALE ${drv.morale}%", accentColor = ApexRed)
                    }
                }
            }
        }

        item { SectionHeader(eyebrow = "Contract Year", title = "Expiring Seats (${expiringDrivers.size})") }
        if (expiringDrivers.isEmpty()) {
            item {
                TelemetryCard {
                    Text("No drivers currently in their final contract year.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            }
        } else {
            items(expiringDrivers, key = { "exp_${it.id}" }) { drv ->
                val tm = teamMap[drv.teamId]
                TelemetryCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.width(3.dp).height(20.dp).background(parseTeamColor(tm?.primaryColorHex ?: "#00E5FF")))
                            Column {
                                Text(drv.fullName, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tm?.name ?: "Free Agent"} • ${TelemetryFormat.moneyM(drv.salaryM)}/yr", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                        StatusBadge(label = "${drv.contractYears}YR • ${drv.overall} OVR", accentColor = CautionAmber)
                    }
                }
            }
        }

        item { SectionHeader(eyebrow = "Feeder Series", title = "Rookie Promotions") }
        items(availableRookies, key = { it.id }) { rookie ->
            TelemetryCard(borderColor = FastestPurple.copy(alpha = 0.45f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rookie.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("Age ${rookie.age} • ${rookie.academyOrigin} • ${TelemetryFormat.moneyM(rookie.salaryM)}/yr", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    StatusBadge(label = "${rookie.overall} OVR", accentColor = FastestPurple)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { promotingRookie = rookie },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("promote_${rookie.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FastestPurple, contentColor = PureWhite),
                ) {
                    Text("Promote to Grid Seat", fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    promotingRookie?.let { rookie ->
        Dialog(onDismissRequest = { promotingRookie = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = Slate900,
                border = BorderStroke(1.dp, FastestPurple.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Assign ${rookie.fullName}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    Text("Replaces the team's lowest-retention driver if both seats are filled.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    HorizontalDivider(color = Slate800)
                    league.teams.forEach { team ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPromoteRookie(rookie, team.id); promotingRookie = null }
                                .testTag("assign_rookie_${team.id}"),
                            color = Slate950,
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.width(3.dp).height(18.dp).background(parseTeamColor(team.primaryColorHex)))
                                    Text(team.name, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                }
                                StatusBadge(label = "SIGN", accentColor = SectorGreen)
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(onClick = { promotingRookie = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Cancel", color = TelemetryCyan)
                        }
                    }
                }
            }
        }
    }
}
