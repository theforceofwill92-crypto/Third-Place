package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.NextSeasonRuleTemplate
import com.example.model.ConcessionTier
import com.example.model.LeagueState
import com.example.model.RegulationEffectType
import com.example.model.RegulationStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun MotoGpConcessionsPanel(
    league: LeagueState,
    onSetConcession: (String, ConcessionTier) -> Unit,
    onProposeWingletBan: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TelemetryCard(borderColor = CautionAmber.copy(alpha = 0.5f)) {
            SectionHeader(eyebrow = "MotoGP Governance", title = "Manufacturer Concessions")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Grant or revoke mid-season engine & testing concessions for struggling factories. Satellite outfits inherit factory spec.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val banActive = league.settings.rideHeightBanActive
            val banOpen = league.regulations.any { it.effectType == RegulationEffectType.RIDE_HEIGHT_WINGLET_BAN && it.status == RegulationStatus.OPEN }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ride-Height & Winglet Ban", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                StatusBadge(
                    label = when {
                        banActive -> "ENACTED"
                        banOpen -> "IN BALLOT"
                        else -> "NOT ACTIVE"
                    },
                    accentColor = if (banActive) SectorGreen else CautionAmber,
                )
            }
            if (!banActive && !banOpen) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onProposeWingletBan,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("propose_winglet_ban_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Propose Ride-Height & Winglet Ban", fontWeight = FontWeight.Bold) }
            }
        }

        league.teams.forEach { team ->
            TelemetryCard(borderColor = if (team.isSatellite) Slate800 else TelemetryCyan.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.width(3.dp).height(20.dp).background(parseTeamColor(team.primaryColorHex)))
                        Column {
                            Text(team.name, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = "${if (team.isSatellite) "Satellite" else "Factory"} • ${team.engineSupplier} • PU ${team.powerUnit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                    }
                    StatusBadge(label = team.concessionTier.badge, accentColor = if (team.concessionTier == ConcessionTier.NONE) Slate300 else CautionAmber)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConcessionTier.entries.forEach { tier ->
                        val active = team.concessionTier == tier
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSetConcession(team.id, tier) }
                                .testTag("conc_${team.id}_${tier.name.lowercase()}"),
                            color = if (active) CautionAmber.copy(alpha = 0.22f) else Slate950,
                            border = BorderStroke(1.dp, if (active) CautionAmber else Slate800),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = tier.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) CautionAmber else Slate300,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
