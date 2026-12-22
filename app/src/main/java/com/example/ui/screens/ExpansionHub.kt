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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ExpansionAndSprintEngine
import com.example.engine.TelemetryFormat
import com.example.model.LeagueState
import com.example.model.TrackLayoutType
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt

@Composable
fun ExpansionHub(
    league: LeagueState,
    onSetExpansionSlots: (Int) -> Unit,
    onAcceptApplicant: (String) -> Unit,
    onDraftDriver: (String, String) -> Unit,
    onDismissDraft: () -> Unit,
    onCreateCustomTrack: (String, String, TrackLayoutType, Int, Int, Int, Double, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Expansion Bidding, 1=Custom Track Builder
    val applicants = remember(league.commercial.expansionApplicants, league.discipline) {
        ExpansionAndSprintEngine.ensureApplicants(league)
    }
    val draftTeamId = league.commercial.pendingDraftTeamId
    val draftTeam = draftTeamId?.let { id -> league.teams.find { it.id == id } }

    if (draftTeam != null) {
        val currentSeats = league.drivers.count { it.teamId == draftTeam.id }
        val pool = league.drivers.sortedWith(compareBy<com.example.model.Driver> { it.teamId != null }.thenByDescending { it.overall }).take(14)
        AlertDialog(
            onDismissRequest = onDismissDraft,
            containerColor = Slate900,
            titleContentColor = PureWhite,
            title = { Text("Expansion Draft: ${draftTeam.name} ($currentSeats/2)", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sign up to 2 drivers to launch ${draftTeam.shortName} onto the grid.", style = MaterialTheme.typography.bodySmall, color = Slate300)
                    LazyColumn(modifier = Modifier.height(250.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pool, key = { it.id }) { drv ->
                            val isFA = drv.teamId == null
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDraftDriver(draftTeam.id, drv.id) }
                                    .testTag("draft_drv_${drv.id}"),
                                color = if (isFA) SectorGreen.copy(alpha = 0.14f) else Slate800.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, if (isFA) SectorGreen else Slate800),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${drv.fullName} (OVR ${drv.overall})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    StatusBadge(label = if (isFA) "FREE AGENT" else "BUYOUT", accentColor = if (isFA) SectorGreen else CautionAmber)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismissDraft) { Text("Finish Later", color = Slate400) } },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(eyebrow = "Growth & Circuits", title = "Expansion & Venues")
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Expansion Bids" to Icons.Filled.AddBusiness, "Track Builder" to Icons.Filled.AddRoad).forEachIndexed { idx, (label, icon) ->
                    val active = subTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { subTab = idx }
                            .testTag("expansion_tab_$idx"),
                        color = if (active) TelemetryCyan.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (active) TelemetryCyan else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(icon, contentDescription = label, tint = if (active) TelemetryCyan else Slate400, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (active) TelemetryCyan else Slate400)
                        }
                    }
                }
            }
        }

        if (subTab == 0) {
            item {
                TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.45f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Open New Grid Slots", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text("Grid size: ${league.teams.size} teams • Treasury: ${TelemetryFormat.moneyM(league.commercial.cashReserveM)}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        StatusBadge(label = "${league.commercial.expansionSlotsOpen} OPEN", accentColor = if (league.commercial.expansionSlotsOpen > 0) SectorGreen else CautionAmber)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 1, 2).forEach { count ->
                            FilterChip(
                                selected = league.commercial.expansionSlotsOpen == count,
                                onClick = { onSetExpansionSlots(count) },
                                label = { Text(if (count == 0) "Closed" else "+$count Slot${if (count > 1) "s" else ""}") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SectorGreen.copy(alpha = 0.2f), selectedLabelColor = SectorGreen),
                                modifier = Modifier.testTag("exp_slots_$count"),
                            )
                        }
                    }
                }
            }
            items(applicants, key = { it.id }) { app ->
                val accent = parseTeamColor(app.primaryColorHex)
                TelemetryCard(borderColor = if (app.accepted) SectorGreen else accent.copy(alpha = 0.45f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Text("${app.archetypeTag} • ${app.engineSupplier} • ${app.baseCountry}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        StatusBadge(label = if (app.accepted) "ADMITTED" else TelemetryFormat.moneyM(app.entryFeeBidM), accentColor = if (app.accepted) SectorGreen else CautionAmber)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Projected Pace: ${app.projectedRating} OVR • Existing teams revenue share: ${app.revenueSharePenalty}% satisfaction",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate300,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!app.accepted) {
                        Button(
                            onClick = { onAcceptApplicant(app.id) },
                            enabled = league.commercial.expansionSlotsOpen > 0,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_bid_${app.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite, disabledContainerColor = Slate800, disabledContentColor = Slate400),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (league.commercial.expansionSlotsOpen > 0) "Accept Bid (+${TelemetryFormat.moneyM(app.entryFeeBidM)}) & Draft Drivers" else "Open a Grid Slot Above First", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                CustomTrackBuilderCard(onCreateCustomTrack = onCreateCustomTrack)
            }
            if (league.commercial.customTracks.isNotEmpty()) {
                item { SectionHeader(eyebrow = "Custom Venue Pool", title = "Built Circuits (${league.commercial.customTracks.size})") }
                items(league.commercial.customTracks, key = { it.id }) { trk ->
                    TelemetryCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(trk.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text("${trk.countryCode} • ${trk.layoutType.label} • ${trk.laps} laps • Overtake diff ${trk.overtakingDifficultyScore}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            StatusBadge(label = TelemetryFormat.moneyM(trk.hostingFeeM), accentColor = TelemetryCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomTrackBuilderCard(
    onCreateCustomTrack: (String, String, TrackLayoutType, Int, Int, Int, Double, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("Kyoto Harbor Circuit") }
    var country by remember { mutableStateOf("JPN") }
    var layout by remember { mutableStateOf(TrackLayoutType.STREET) }
    var laps by remember { mutableFloatStateOf(52f) }
    var overtakeDiff by remember { mutableFloatStateOf(48f) }
    var weatherVol by remember { mutableFloatStateOf(42f) }
    var feeM by remember { mutableFloatStateOf(36f) }
    var addNow by remember { mutableStateOf(true) }

    TelemetryCard(borderColor = SectorGreen.copy(alpha = 0.45f)) {
        Text("Design Custom Circuit", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Circuit Name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TelemetryCyan, unfocusedBorderColor = Slate800, focusedTextColor = PureWhite, unfocusedTextColor = PureWhite),
            modifier = Modifier.fillMaxWidth().testTag("custom_track_name"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = country,
            onValueChange = { country = it.take(3).uppercase() },
            label = { Text("Country Code (e.g. JPN, USA)") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TelemetryCyan, unfocusedBorderColor = Slate800, focusedTextColor = PureWhite, unfocusedTextColor = PureWhite),
            modifier = Modifier.fillMaxWidth().testTag("custom_track_country"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("Layout Type", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrackLayoutType.entries.forEach { t ->
                FilterChip(
                    selected = layout == t,
                    onClick = { layout = t },
                    label = { Text(t.label.substringBefore(' '), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Laps: ${laps.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = Slate300)
        Slider(value = laps, onValueChange = { laps = it }, valueRange = 20f..85f, colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan))
        Text("Overtaking Difficulty: ${overtakeDiff.roundToInt()}/100", style = MaterialTheme.typography.labelSmall, color = Slate300)
        Slider(value = overtakeDiff, onValueChange = { overtakeDiff = it }, valueRange = 1f..100f, colors = SliderDefaults.colors(thumbColor = CautionAmber, activeTrackColor = CautionAmber))
        Text("Weather Volatility: ${weatherVol.roundToInt()}/100", style = MaterialTheme.typography.labelSmall, color = Slate300)
        Slider(value = weatherVol, onValueChange = { weatherVol = it }, valueRange = 1f..100f, colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan))
        Text("Hosting Fee: ${TelemetryFormat.moneyM(feeM.toDouble())}", style = MaterialTheme.typography.labelSmall, color = Slate300)
        Slider(value = feeM, onValueChange = { feeM = it }, valueRange = 10f..90f, colors = SliderDefaults.colors(thumbColor = SectorGreen, activeTrackColor = SectorGreen))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Add directly to active calendar", style = MaterialTheme.typography.bodySmall, color = Slate300)
            Switch(checked = addNow, onCheckedChange = { addNow = it }, colors = SwitchDefaults.colors(checkedTrackColor = SectorGreen))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onCreateCustomTrack(name, country, layout, laps.roundToInt(), overtakeDiff.roundToInt(), weatherVol.roundToInt(), feeM.toDouble(), addNow) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("build_custom_track_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
        ) {
            Text("Build Circuit", fontWeight = FontWeight.Bold)
        }
    }
}
