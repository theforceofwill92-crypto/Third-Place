package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.TelemetryFormat
import com.example.model.CommissionerArchetype
import com.example.model.Discipline
import com.example.model.LeagueSettings
import com.example.model.LeagueState
import com.example.model.PointsPreset
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun RulesTabContent(
    league: LeagueState,
    onUpdateSettings: (LeagueSettings) -> Unit,
    onApplyRuleTemplate: (Discipline) -> Unit,
    onUpdateArchetype: (CommissionerArchetype) -> Unit,
) {
    val s = league.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Commissioner Mandate", title = "Leadership Archetype")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommissionerArchetype.entries.forEach { arch ->
                        val selected = league.archetype == arch
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateArchetype(arch) },
                            color = if (selected) FastestPurple.copy(alpha = 0.16f) else Slate950,
                            border = BorderStroke(1.dp, if (selected) FastestPurple else Slate800),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(arch.label, style = MaterialTheme.typography.titleSmall, color = if (selected) FastestPurple else PureWhite)
                                    Text(arch.tagline, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                if (selected) StatusBadge(label = "ACTIVE", accentColor = FastestPurple)
                            }
                        }
                    }
                }
            }
        }

        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Discipline Templates", title = "One-Tap Rulebooks")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Discipline.entries.forEach { disc ->
                        FilterChip(
                            selected = s.discipline == disc,
                            onClick = { onApplyRuleTemplate(disc) },
                            label = { Text(disc.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                                selectedLabelColor = TelemetryCyan,
                            ),
                            modifier = Modifier.testTag("rule_template_${disc.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Financial Code", title = "Constructor Cost Cap")
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Global Cap Limit", style = MaterialTheme.typography.bodySmall, color = Slate300)
                    Text(TelemetryFormat.moneyM(s.costCapM), style = MaterialTheme.typography.labelLarge, color = TelemetryCyan)
                }
                Slider(
                    value = s.costCapM.toFloat(),
                    onValueChange = { onUpdateSettings(s.copy(costCapM = it.toDouble())) },
                    valueRange = 25f..200f,
                    colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan, inactiveTrackColor = Slate800),
                )
            }
        }

        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Championship Format", title = "Points Distribution")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PointsPreset.entries.forEach { preset ->
                        val selected = s.pointsPreset == preset
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings(s.copy(pointsPreset = preset)) },
                            color = if (selected) TelemetryCyan.copy(alpha = 0.14f) else Slate950,
                            border = BorderStroke(1.dp, if (selected) TelemetryCyan else Slate800),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(preset.label, style = MaterialTheme.typography.titleSmall, color = if (selected) TelemetryCyan else PureWhite)
                                    Text(preset.distribution.joinToString("-"), style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                if (selected) StatusBadge(label = "ACTIVE", accentColor = TelemetryCyan)
                            }
                        }
                    }
                }
            }
        }

        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Sporting Modifiers", title = "Race Simulation Tuning")
                Spacer(modifier = Modifier.height(8.dp))
                RuleSlider("Safety Car Frequency", String.format("%.2fx", s.safetyCarFrequency), s.safetyCarFrequency.toFloat(), 0.4f..2.0f) {
                    onUpdateSettings(s.copy(safetyCarFrequency = it.toDouble()))
                }
                RuleSlider("Mechanical Failure Rate", String.format("%.2fx", s.mechanicalFailureRate), s.mechanicalFailureRate.toFloat(), 0.3f..2.2f) {
                    onUpdateSettings(s.copy(mechanicalFailureRate = it.toDouble()))
                }
                RuleSlider("Tire Wear Multiplier", String.format("%.2fx", s.tireWearMultiplier), s.tireWearMultiplier.toFloat(), 0.6f..1.8f) {
                    onUpdateSettings(s.copy(tireWearMultiplier = it.toDouble()))
                }
                HorizontalDivider(color = Slate800, modifier = Modifier.padding(vertical = 8.dp))
                RuleSwitchRow("Sprint Weekends (+3/+2/+1 Grid)", s.sprintWeekends) {
                    onUpdateSettings(s.copy(sprintWeekends = it))
                }
                RuleSwitchRow("Balance of Performance (BoP)", s.bopEnabled) {
                    onUpdateSettings(s.copy(bopEnabled = it))
                }
                RuleSwitchRow("Green-White-Checker Overtime", s.greenWhiteChecker) {
                    onUpdateSettings(s.copy(greenWhiteChecker = it))
                }
                RuleSwitchRow("Fastest Lap Bonus (+1 pt)", s.fastestLapBonus) {
                    onUpdateSettings(s.copy(fastestLapBonus = it))
                }
                RuleSwitchRow("Mandatory 2-Stop Dry Races", s.mandatoryTwoStop) {
                    onUpdateSettings(s.copy(mandatoryTwoStop = it))
                }
                RuleSwitchRow("Double Points Season Finale", s.doublePointsFinale) {
                    onUpdateSettings(s.copy(doublePointsFinale = it))
                }
                RuleSwitchRow("Aero Development Freeze", s.aeroFreezeActive) {
                    onUpdateSettings(s.copy(aeroFreezeActive = it))
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RuleSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Slate300)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = CautionAmber)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CautionAmber, activeTrackColor = CautionAmber, inactiveTrackColor = Slate800),
        )
    }
}

@Composable
private fun RuleSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Slate950,
                checkedTrackColor = SectorGreen,
                uncheckedThumbColor = Slate400,
                uncheckedTrackColor = Slate800,
            ),
        )
    }
}
