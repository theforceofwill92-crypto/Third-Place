package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FeederProspectsCatalog
import com.example.engine.TelemetryFormat
import com.example.model.FeederTier
import com.example.model.LeagueState
import com.example.model.ProspectDriver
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
import com.example.ui.theme.Slate900
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt

@Composable
fun FeederDirectivesTab(
    league: LeagueState,
    prospects: List<ProspectDriver>,
    onUpdateSlThreshold: (Int) -> Unit,
    onToggleMandatoryFp1: (Boolean) -> Unit,
    onUpdateScholarshipAmount: (Double) -> Unit,
    onAwardScholarship: (Double) -> Unit,
) {
    val threshold = league.commercial.superLicenseThreshold
    val fp1Enabled = league.commercial.mandatoryRookieFp1
    val grantM = league.commercial.scholarshipGrantM
    val treasuryM = league.commercial.cashReserveM
    val t2Name = FeederProspectsCatalog.tierName(league.discipline, FeederTier.TIER_2)
    val t3Name = FeederProspectsCatalog.tierName(league.discipline, FeederTier.TIER_3)
    val topT3 = prospects
        .filter { it.feederTier == FeederTier.TIER_3 && !it.scholarshipGranted }
        .sortedWith(compareByDescending<ProspectDriver> { it.feederPoints }.thenByDescending { it.potential })
        .firstOrNull()
    val eligibleCount = prospects.count { it.superLicensePoints >= threshold }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(eyebrow = "Talent Governance", title = "Development Directives")

        TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.45f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = "Super-License standard", tint = TelemetryCyan, modifier = Modifier.size(20.dp))
                Text("Super-License Minimum Threshold", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (threshold >= 35) "Strict Safety Standard" else if (threshold <= 26) "Prodigy / Pay-Driver Access" else "Balanced Pathway",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate300,
                )
                StatusBadge(label = "$threshold PTS • $eligibleCount ELIGIBLE", accentColor = if (threshold >= 35) SectorGreen else CautionAmber)
            }
            Slider(
                value = threshold.toFloat(),
                onValueChange = { onUpdateSlThreshold(it.roundToInt()) },
                valueRange = 20f..40f,
                steps = 19,
                modifier = Modifier.fillMaxWidth().testTag("sl_threshold_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = TelemetryCyan,
                    activeTrackColor = TelemetryCyan,
                    inactiveTrackColor = Slate800,
                ),
            )
            Text(
                text = "Lowering the threshold lets teenage prodigies and well-funded drivers debut earlier; raising it protects safety credibility.",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
        }

        TelemetryCard(borderColor = if (fp1Enabled) SectorGreen.copy(alpha = 0.5f) else Slate800) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Timer, contentDescription = "Mandatory rookie sessions", tint = if (fp1Enabled) SectorGreen else Slate400, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Mandatory Rookie FP1 Sessions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text(
                            text = if (fp1Enabled) "Active: +growth & +3% Fan Interest, veteran morale -2" else "Optional: Veterans keep full Friday mileage",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = fp1Enabled,
                    onCheckedChange = onToggleMandatoryFp1,
                    modifier = Modifier.testTag("mandatory_fp1_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Slate900,
                        checkedTrackColor = SectorGreen,
                        uncheckedThumbColor = Slate300,
                        uncheckedTrackColor = Slate800,
                    ),
                )
            }
        }

        TelemetryCard(borderColor = CautionAmber.copy(alpha = 0.45f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = "Series scholarship grant", tint = CautionAmber, modifier = Modifier.size(20.dp))
                Text("Series Scholarship Grant", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(modifier = Modifier.weight(1f))
                StatusBadge(label = "TREASURY ${TelemetryFormat.moneyM(treasuryM)}", accentColor = TelemetryCyan)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Fund ${topT3?.name ?: "the top $t3Name prospect"} directly into $t2Name using Series Treasury reserves (${TelemetryFormat.moneyM(grantM)}).",
                style = MaterialTheme.typography.bodySmall,
                color = Slate300,
            )
            Slider(
                value = grantM.toFloat(),
                onValueChange = { onUpdateScholarshipAmount((it * 2).roundToInt() / 2.0) },
                valueRange = 1.5f..6.0f,
                steps = 8,
                modifier = Modifier.fillMaxWidth().testTag("scholarship_amount_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = CautionAmber,
                    activeTrackColor = CautionAmber,
                    inactiveTrackColor = Slate800,
                ),
            )
            Button(
                onClick = { onAwardScholarship(grantM) },
                enabled = topT3 != null && treasuryM >= grantM,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("award_scholarship_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApexRed,
                    contentColor = PureWhite,
                    disabledContainerColor = Slate800,
                    disabledContentColor = Slate400,
                ),
            ) {
                Text(
                    text = if (topT3 != null) "Fund ${topT3.lastName} to $t2Name (${TelemetryFormat.moneyM(grantM)})" else "No Eligible $t3Name Candidate",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
