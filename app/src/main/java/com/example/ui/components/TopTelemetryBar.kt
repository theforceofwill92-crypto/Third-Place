package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate925
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun TopTelemetryBar(
    league: LeagueState,
    onOpenPaddockMenu: () -> Unit,
    onOpenDebugDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val roundLabel = if (league.seasonComplete) {
        "S${league.season} END"
    } else {
        "RD ${league.completedRaces.size + 1}/${league.totalActiveRounds}"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Slate925),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = league.settings.leagueName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${league.season} • $roundLabel • ${league.discipline.shortLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum",
                    ),
                    color = TelemetryCyan,
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenPaddockMenu,
                    modifier = Modifier.testTag("paddock_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open paddock navigation menu",
                        tint = TelemetryCyan,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onOpenDebugDrawer,
                    modifier = Modifier.testTag("debug_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = "Open commissioner debug tools",
                        tint = Slate400,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeaderMetricPill("APP", "${league.commissionerReputation}%", if (league.commissionerReputation >= 70) SectorGreen else ApexRed)
            HeaderMetricPill("FAN", "${league.fanInterest}%", if (league.fanInterest >= 70) TelemetryCyan else CautionAmber)
            HeaderMetricPill("OEM", "${league.manufacturerSupport}%", if (league.manufacturerSupport >= 70) SectorGreen else CautionAmber)
            HeaderMetricPill("TREAS", TelemetryFormat.moneyM(league.commercial.cashReserveM), PureWhite)
        }
        HorizontalDivider(color = Slate800, thickness = 1.dp)
    }
}

@Composable
private fun HeaderMetricPill(
    label: String,
    value: String,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Slate950)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
        )
    }
}
