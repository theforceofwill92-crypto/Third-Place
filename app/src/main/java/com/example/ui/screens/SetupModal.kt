package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.SeriesFactory
import com.example.data.StarterDatabase
import com.example.engine.TelemetryFormat
import com.example.model.CommissionerArchetype
import com.example.model.Discipline
import com.example.model.StartingEra
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupModal(
    canDismiss: Boolean,
    initialDiscipline: Discipline = Discipline.FORMULA,
    initialEra: StartingEra = StartingEra.MODERN_STREAMING,
    initialArchetype: CommissionerArchetype = CommissionerArchetype.TECH_PURIST,
    onDismiss: () -> Unit,
    onLaunchSeries: (seriesName: String, discipline: Discipline, era: StartingEra, archetype: CommissionerArchetype) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDiscipline by remember { mutableStateOf(initialDiscipline) }
    var seriesName by remember { mutableStateOf(StarterDatabase.getRuleTemplate(initialDiscipline).leagueName) }
    var nameCustomized by remember { mutableStateOf(false) }
    var selectedEra by remember { mutableStateOf(initialEra) }
    var selectedArchetype by remember { mutableStateOf(initialArchetype) }

    val preview = remember(selectedDiscipline, selectedEra, selectedArchetype) {
        SeriesFactory.previewStartingMetrics(selectedDiscipline, selectedEra, selectedArchetype)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Slate950)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusBadge(label = "APEX PITWALL SANDBOX", accentColor = ApexRed, showDot = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Series Setup",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                    )
                    Text(
                        text = "Configure your championship discipline, historic era, and commissioner mandate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                if (canDismiss) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("setup_dismiss_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close setup", tint = Slate300)
                    }
                }
            }

            // 1. Series Name
            TelemetryCard {
                SectionHeader(eyebrow = "Identity", title = "Series Name")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = seriesName,
                    onValueChange = {
                        seriesName = it
                        nameCustomized = true
                    },
                    singleLine = true,
                    placeholder = { Text("Enter championship name...", color = Slate400) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate950,
                        unfocusedContainerColor = Slate950,
                        focusedBorderColor = TelemetryCyan,
                        unfocusedBorderColor = Slate800,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("setup_series_name_input"),
                )
            }

            // 2. Racing Discipline
            TelemetryCard {
                SectionHeader(eyebrow = "Format", title = "Racing Discipline")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Discipline.entries.chunked(2).forEach { rowDiscs ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowDiscs.forEach { disc ->
                                DisciplineChipTile(
                                    discipline = disc,
                                    selected = selectedDiscipline == disc,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        selectedDiscipline = disc
                                        if (!nameCustomized) {
                                            seriesName = StarterDatabase.getRuleTemplate(disc).leagueName
                                        }
                                    },
                                )
                            }
                            if (rowDiscs.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3. Starting Era
            TelemetryCard {
                SectionHeader(eyebrow = "Timeline", title = "Starting Era")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StartingEra.entries.forEach { era ->
                        val selected = selectedEra == era
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedEra = era }
                                .testTag("setup_era_${era.name.lowercase()}"),
                            color = if (selected) CautionAmber.copy(alpha = 0.14f) else Slate950,
                            border = BorderStroke(1.dp, if (selected) CautionAmber else Slate800),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = era.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) CautionAmber else PureWhite,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatusBadge(label = "${era.startYear}", accentColor = if (selected) CautionAmber else TelemetryCyan)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(era.tagline, style = MaterialTheme.typography.bodySmall, color = Slate400)
                                Spacer(modifier = Modifier.height(6.dp))
                                val capLabel = when (val ov = era.costCapLimitOverride) {
                                    999.0 -> "NO CAP"
                                    null -> "STD CAP"
                                    else -> "$${ov.toInt()}M CAP"
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    StatusBadge(label = capLabel, accentColor = if (era == StartingEra.TURBO_80S) ApexRed else CautionAmber)
                                    StatusBadge(label = "DNF ${era.mechanicalFailureMultiplier}x", accentColor = ApexRed)
                                    StatusBadge(label = "TEST: ${era.testingFreedomLabel}", accentColor = TelemetryCyan)
                                    StatusBadge(label = "TV $${era.tvRevenueBaseM.toInt()}M", accentColor = SectorGreen)
                                    StatusBadge(label = "FAN ${TelemetryFormat.signedInt(era.fanModifier)}", accentColor = SectorGreen)
                                    StatusBadge(label = "OEM ${TelemetryFormat.signedInt(era.oemModifier)}", accentColor = TelemetryCyan)
                                    StatusBadge(label = "AUTH ${TelemetryFormat.signedInt(era.stewardAuthorityModifier)}", accentColor = FastestPurple)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Commissioner Archetype
            TelemetryCard {
                SectionHeader(eyebrow = "Leadership Mandate", title = "Commissioner Archetype")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommissionerArchetype.entries.forEach { arch ->
                        val selected = selectedArchetype == arch
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedArchetype = arch }
                                .testTag("setup_archetype_${arch.name.lowercase()}"),
                            color = if (selected) FastestPurple.copy(alpha = 0.16f) else Slate950,
                            border = BorderStroke(1.dp, if (selected) FastestPurple else Slate800),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = arch.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) FastestPurple else PureWhite,
                                    )
                                    if (selected) StatusBadge(label = "SELECTED", accentColor = FastestPurple)
                                }
                                Text(arch.tagline, style = MaterialTheme.typography.bodySmall, color = Slate400)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(label = "FAN ${TelemetryFormat.signedInt(arch.fanBonus)}", accentColor = SectorGreen)
                                    StatusBadge(label = "OEM ${TelemetryFormat.signedInt(arch.oemBonus)}", accentColor = TelemetryCyan)
                                    StatusBadge(label = "STEWARD ${TelemetryFormat.signedInt(arch.stewardAuthorityBonus)}", accentColor = CautionAmber)
                                }
                            }
                        }
                    }
                }
            }

            // Starting Metrics Preview
            TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.45f)) {
                SectionHeader(eyebrow = "Projected Launch State", title = "${selectedEra.startYear} Opening Metrics")
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(label = "Fan Interest", value = "${preview.fanInterest}%", accentColor = SectorGreen, modifier = Modifier.weight(1f))
                    MetricTile(label = "OEM Support", value = "${preview.manufacturerSupport}%", accentColor = TelemetryCyan, modifier = Modifier.weight(1f))
                    MetricTile(label = "Authority", value = "${preview.stewardAuthority}", accentColor = FastestPurple, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(label = "Cost Cap", value = TelemetryFormat.moneyM(preview.costCapM), accentColor = CautionAmber, modifier = Modifier.weight(1f))
                    MetricTile(label = "TV Rights", value = TelemetryFormat.moneyM(preview.tvRevenueM), accentColor = PureWhite, modifier = Modifier.weight(1f))
                }
            }

            // Launch Button
            Button(
                onClick = {
                    onLaunchSeries(
                        seriesName.trim().ifEmpty { StarterDatabase.getRuleTemplate(selectedDiscipline).leagueName },
                        selectedDiscipline,
                        selectedEra,
                        selectedArchetype,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_launch_series_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Launch ${selectedEra.startYear} Championship",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DisciplineChipTile(
    discipline: Discipline,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = discipline.shortLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
            selectedLabelColor = TelemetryCyan,
            containerColor = Slate950,
            labelColor = Slate300,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Slate800,
            selectedBorderColor = TelemetryCyan,
        ),
        modifier = modifier
            .height(48.dp)
            .testTag("setup_discipline_${discipline.name.lowercase()}"),
    )
}
