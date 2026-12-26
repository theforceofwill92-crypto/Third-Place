package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.repository.SaveSlotMeta
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveArchiveScreen(
    league: LeagueState,
    saveSizeBytes: Long,
    saveSlots: List<SaveSlotMeta>,
    onSwitchSlot: (String) -> Unit,
    onSaveCurrentToSlot: (String) -> Unit,
    onStartNewInSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onResetChampionship: () -> Unit,
    onStartSeriesPreset: (com.example.model.SeriesPreset) -> Unit,
    onLoadCustomPreset: (com.example.model.Discipline) -> Unit,
    onOpenSetupWizard: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteInput by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Zero-permission Android Storage Access Framework (SAF) export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            try {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Exported championship JSON save file.")
            } catch (e: Exception) {
                onShowMessage("Could not write file: ${e.message ?: "error"}")
            }
        }
    }

    // Zero-permission SAF import launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (text != null) {
                    onImportJson(text)
                }
            } catch (e: Exception) {
                onShowMessage("Could not read file: ${e.message ?: "error"}")
            }
        }
    }

    val lastSavedFormatted = remember(league.lastSavedTimestamp) {
        SimpleDateFormat("MMM d • HH:mm:ss", Locale.US).format(Date(league.lastSavedTimestamp))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                eyebrow = "Persistence & Archives",
                title = "Save Manager",
            )
        }

        item {
            SaveSlotsSection(
                saveSlots = saveSlots,
                onSwitchSlot = onSwitchSlot,
                onSaveCurrentToSlot = onSaveCurrentToSlot,
                onStartNewInSlot = onStartNewInSlot,
                onDeleteSlot = onDeleteSlot,
                onLoadCustomPreset = onLoadCustomPreset,
            )
        }

        // Starter Championship Presets
        item {
            TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.4f)) {
                SectionHeader(eyebrow = "New Championship", title = "Series Presets")
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenSetupWizard,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_setup_wizard_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Custom New Series Wizard (Era & Mandate)", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.model.SeriesPreset.entries.forEach { preset ->
                        val isActive = league.settings.leagueName == preset.title
                        OutlinedButton(
                            onClick = { onStartSeriesPreset(preset) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preset_${preset.id}"),
                            border = BorderStroke(1.dp, if (isActive) TelemetryCyan else Slate800),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isActive) TelemetryCyan.copy(alpha = 0.14f) else Slate950,
                                contentColor = PureWhite,
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(preset.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (isActive) TelemetryCyan else PureWhite)
                                    StatusBadge(label = if (isActive) "ACTIVE" else preset.discipline.shortLabel, accentColor = if (isActive) TelemetryCyan else CautionAmber)
                                }
                                Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                    }
                }
            }
        }

        // Local Save Health Card
        item {
            TelemetryCard(borderColor = SectorGreen.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Save, contentDescription = "Autosave active", tint = SectorGreen, modifier = Modifier.size(20.dp))
                        Text("Local Autosave Active", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    StatusBadge(label = "JSON V${league.schemaVersion}", accentColor = SectorGreen, showDot = true)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(label = "Season", value = "${league.season}", accentColor = TelemetryCyan, modifier = Modifier.weight(1f))
                    MetricTile(label = "Races", value = "${league.completedRaces.size}", accentColor = PureWhite, modifier = Modifier.weight(1f))
                    MetricTile(label = "Size", value = "${(saveSizeBytes / 1024.0).let { String.format(Locale.US, "%.1f KB", it) }}", accentColor = CautionAmber, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Last synced locally: $lastSavedFormatted", style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
        }

        // JSON Export / Import Actions
        item {
            TelemetryCard {
                SectionHeader(eyebrow = "Portable Backup", title = "JSON Export & Import")
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { exportLauncher.launch("apex_pitwall_s${league.season}.json") },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_json_file_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export JSON Save File", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_json_file_button"),
                    border = BorderStroke(1.dp, TelemetryCyan),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import JSON Save File", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val json = onExportJson()
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Apex Pitwall Save", json))
                            onShowMessage("Copied full JSON save to clipboard.")
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("copy_json_button"),
                        border = BorderStroke(1.dp, Slate800),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy JSON", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            pasteInput = ""
                            showPasteDialog = true
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("paste_json_button"),
                        border = BorderStroke(1.dp, Slate800),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste JSON", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Legacy Archive
        item {
            SectionHeader(eyebrow = "Hall of Champions", title = "Legacy Archive")
        }

        if (league.seasonHistory.isEmpty()) {
            item {
                TelemetryCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldMedal.copy(alpha = 0.7f), modifier = Modifier.size(32.dp))
                        Text("No Completed Seasons Yet", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            text = "Finish all ${league.totalActiveRounds} Grands Prix to etch the champion into history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
            }
        } else {
            items(league.seasonHistory, key = { it.season }) { entry ->
                TelemetryCard(borderColor = GoldMedal.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(label = "${entry.season} CHAMPION", accentColor = GoldMedal)
                        Text("${entry.totalRaces} Races", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${entry.championDriverName} (${entry.championDriverTeam})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                    Text(
                        text = "WDC: ${entry.championDriverPoints} pts • WCC: ${entry.championTeamName} (${entry.championTeamPoints} pts)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate300,
                    )
                    Text(
                        text = "Most Wins: ${entry.mostWinsDriver} • Title Margin: ${entry.closestMarginPoints} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan,
                    )
                }
            }
        }

        if (league.commercial.hallOfFame.isNotEmpty() || league.commercial.crownJewelWinners.isNotEmpty()) {
            item { HallOfFameArchiveSection(league.commercial.hallOfFame, league.commercial.crownJewelWinners) }
        }

        if (league.commercial.historicMilestones.isNotEmpty()) {
            item { SectionHeader(eyebrow = "Commissioner History", title = "Historic Milestones") }
            items(league.commercial.historicMilestones.take(12)) { milestone ->
                TelemetryCard {
                    Text(milestone, style = MaterialTheme.typography.bodySmall, color = Slate300)
                }
            }
        }

        // Reset League
        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_league_button"),
                border = BorderStroke(1.dp, ApexRed.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexRed),
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset Championship Save", fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = Slate900,
            title = { Text("Import JSON Save", color = PureWhite) },
            text = {
                OutlinedTextField(
                    value = pasteInput,
                    onValueChange = { pasteInput = it },
                    placeholder = { Text("Paste exported Apex Pitwall JSON here...", color = Slate400) },
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TelemetryCyan,
                        unfocusedBorderColor = Slate800,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onImportJson(pasteInput)) showPasteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                ) {
                    Text("Import", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel", color = Slate400)
                }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Slate900,
            title = { Text("Reset Championship?", color = PureWhite) },
            text = {
                Text(
                    "This wipes your local progress and initializes a fresh 2026 grid. Export a JSON backup first if you want to keep this save.",
                    color = Slate300,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetChampionship()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = Slate400)
                }
            },
        )
    }
}
