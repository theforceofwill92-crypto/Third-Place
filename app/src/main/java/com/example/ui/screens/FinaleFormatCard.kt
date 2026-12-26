package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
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
import com.example.engine.CrownJewelEngine
import com.example.engine.TelemetryFormat
import com.example.model.FinaleFormat
import com.example.model.LeagueState
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun FinaleFormatGovernanceCard(
    league: LeagueState,
    onSetFinaleFormat: (FinaleFormat) -> Unit,
) {
    val active = CrownJewelEngine.effectiveFinaleFormat(league.settings)
    TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = "Championship finale format", tint = GoldMedal, modifier = Modifier.size(18.dp))
                Text("Championship Finale Format", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            }
            StatusBadge(label = active.shortLabel, accentColor = GoldMedal)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Vote on how the world title is decided at the final round:", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FinaleFormat.entries.forEach { format ->
                val isSelected = active == format
                val accent = when (format) {
                    FinaleFormat.STANDARD_POINTS -> SectorGreen
                    FinaleFormat.DOUBLE_POINTS_FINALE -> CautionAmber
                    FinaleFormat.PLAYOFF_FINAL_FOUR -> FastestPurple
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSetFinaleFormat(format) }
                        .testTag("finale_format_${format.name.lowercase()}"),
                    color = if (isSelected) accent.copy(alpha = 0.14f) else Slate950,
                    border = BorderStroke(1.dp, if (isSelected) accent else Slate800),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(format.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (isSelected) accent else PureWhite)
                            StatusBadge(label = if (isSelected) "ENACTED" else "VOTE", accentColor = if (isSelected) accent else TelemetryCyan)
                        }
                        Text(format.description, style = MaterialTheme.typography.bodySmall, color = Slate300)
                        Text(
                            text = "Fan ${TelemetryFormat.signedInt(format.fanDelta)}% • OEM ${TelemetryFormat.signedInt(format.oemDelta)}% • Approval ${TelemetryFormat.signedInt(format.approvalDelta)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }
            }
        }
    }
}
