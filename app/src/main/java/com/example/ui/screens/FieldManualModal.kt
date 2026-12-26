package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate925
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

private data class GlossaryEntry(
    val badge: String,
    val title: String,
    val body: String,
    val accent: Color,
)

private val fieldManualEntries = listOf(
    GlossaryEntry(
        badge = "APP",
        title = "Commissioner Approval",
        body = "Measures paddock trust in your stewardship. Fair rulings, timely reforms, and balanced calendars keep it high; chaotic politics or ignored crises lower it.",
        accent = SectorGreen,
    ),
    GlossaryEntry(
        badge = "FAN",
        title = "Fan Interest",
        body = "Drives broadcast revenue, ticket demand, and global market growth. Rivalries, Crown Jewels, wet drama, and competitive title fights boost interest.",
        accent = TelemetryCyan,
    ),
    GlossaryEntry(
        badge = "OEM",
        title = "Manufacturer Support",
        body = "Reflects factory engine and chassis supplier confidence. High OEM backing sustains prize money and prevents breakaway threats.",
        accent = SectorGreen,
    ),
    GlossaryEntry(
        badge = "CAP",
        title = "Cost Cap & Sanctions",
        body = "Caps annual team spending to keep the grid competitive. Breaches can be sanctioned with fines, ATR wind-tunnel cuts, or championship deductions.",
        accent = CautionAmber,
    ),
    GlossaryEntry(
        badge = "BoP",
        title = "Balance of Performance",
        body = "Applies ballast weight or power restrictions to dominate cars so endurance and stock-car grids stay close on pace.",
        accent = TelemetryCyan,
    ),
    GlossaryEntry(
        badge = "CONC",
        title = "MotoGP Concessions",
        body = "Struggling manufacturers placed in Rank C or Rank D receive extra testing days, power bonuses, and open engine development to catch up.",
        accent = ApexRed,
    ),
    GlossaryEntry(
        badge = "SCHISM",
        title = "Breakaway Threats",
        body = "If OEM support drops or teams rebel over rules, a rival series threat rises. Use the Breakaway War Room banner to defuse the schism before teams split.",
        accent = ApexRed,
    ),
    GlossaryEntry(
        badge = "R&D",
        title = "ATR & Engine Freeze",
        body = "Aerodynamic Testing Restrictions give lower-ranked teams more wind-tunnel time (up to 115%). Freezing engines locks power unit specs mid-cycle to save costs.",
        accent = FastestPurple,
    ),
    GlossaryEntry(
        badge = "GOLD",
        title = "Crown Jewels & Finale Formats",
        body = "Iconic marquee rounds award prestige bonuses and heighten rivalry stakes. Configure the finale as Standard Points, Double Points, or a Playoff Final Four.",
        accent = GoldMedal,
    ),
    GlossaryEntry(
        badge = "TRAIT",
        title = "Driver Traits & Team Orders",
        body = "Traits like Rain Master, Tire Whisperer, Hothead, and Pay Driver shape race pace and budgets. Coded team orders can trigger paddock controversies.",
        accent = CautionAmber,
    ),
    GlossaryEntry(
        badge = "LIVE",
        title = "Auto-Steward & Playback Speeds",
        body = "Watch laps at 1x, 4x, or 10x, or jump to the Instant Flag. When Auto-Steward is OFF, playback pauses on Red Flags, Steward reviews, and Rain Crossovers.",
        accent = TelemetryCyan,
    ),
)

@Composable
fun FieldManualModal(
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 680.dp)
                .testTag("field_manual_modal"),
            shape = RoundedCornerShape(18.dp),
            color = Slate925,
            border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate950)
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "COMMISSIONER FIELD MANUAL",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                            )
                            Text(
                                text = "Quick telemetry & rulebook glossary",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_field_manual_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close field manual",
                            tint = Slate400,
                        )
                    }
                }
                HorizontalDivider(color = Slate800)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    fieldManualEntries.forEach { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Slate900,
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusBadge(label = entry.badge, accentColor = entry.accent)
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite,
                                    )
                                }
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate300,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
