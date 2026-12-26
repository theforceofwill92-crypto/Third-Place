package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HallOfFameInductee
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400

@Composable
internal fun HallOfFameArchiveSection(
    inductees: List<HallOfFameInductee>,
    crownJewelWinners: List<com.example.model.CrownJewelWinnerEntry> = emptyList(),
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (crownJewelWinners.isNotEmpty()) {
            SectionHeader(eyebrow = "Marquee Honor Roll", title = "Crown Jewel Winners (${crownJewelWinners.size})")
            crownJewelWinners.take(8).forEach { w ->
                TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.55f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${w.trackName} • S${w.season}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text("${w.driverName} (${w.teamShortName}) • Prestige ${w.prestigeRating}", style = MaterialTheme.typography.labelSmall, color = GoldMedal)
                        }
                        StatusBadge(label = "CROWN JEWEL", accentColor = GoldMedal)
                    }
                }
            }
        }
        if (inductees.isEmpty()) return@Column
        SectionHeader(eyebrow = "Immortalized Legends", title = "Hall of Fame (${inductees.size})")
        inductees.forEach { legend ->
            TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.MilitaryTech, contentDescription = "Hall of Fame legend", tint = GoldMedal)
                        Text(legend.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    }
                    StatusBadge(label = legend.hallOfFameTier.label, accentColor = GoldMedal)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${legend.nationality} • ${legend.discipline.shortLabel} • Retired ${legend.retiredYear} • ${legend.iconicTeam}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate300,
                )
                Text(
                    text = "${legend.totalChampionships} Titles • ${legend.careerWins} Wins • ${legend.careerPodiums} Podiums",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldMedal,
                )
                Text(
                    text = legend.inductionQuote,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = Slate400,
                )
            }
        }
    }
}
