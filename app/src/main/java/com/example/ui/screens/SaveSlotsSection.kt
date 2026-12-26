package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Discipline
import com.example.repository.SaveSlotMeta
import com.example.ui.components.RaceHaptics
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
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveSlotsSection(
    saveSlots: List<SaveSlotMeta>,
    onSwitchSlot: (String) -> Unit,
    onSaveCurrentToSlot: (String) -> Unit,
    onStartNewInSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onLoadCustomPreset: (Discipline) -> Unit,
) {
    val view = LocalView.current
    var pendingDelete by remember { mutableStateOf<SaveSlotMeta?>(null) }

    pendingDelete?.let { slot ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Slate900,
            titleContentColor = PureWhite,
            title = { Text("Delete Slot ${slot.slotNumber}?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    text = "This permanently removes ${slot.seriesName} (S${slot.season}) from Slot ${slot.slotNumber}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate300,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        RaceHaptics.verdictIssued(view)
                        onDeleteSlot(slot.slotId)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = Slate400) }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    TelemetryCard(borderColor = TelemetryCyan.copy(alpha = 0.45f)) {
        SectionHeader(eyebrow = "Quick Switcher", title = "Local Save Slots (${saveSlots.count { it.isOccupied }}/${saveSlots.size})")
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            saveSlots.forEach { slot ->
                val border = if (slot.isActive) SectorGreen else Slate800
                TelemetryCard(borderColor = border.copy(alpha = if (slot.isActive) 0.75f else 1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (slot.isOccupied) "SLOT ${slot.slotNumber} • ${slot.seriesName}" else "SLOT ${slot.slotNumber} • Empty",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (slot.isOccupied) PureWhite else Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (slot.isOccupied) {
                                val dateText = SimpleDateFormat("MMM d HH:mm", Locale.US).format(Date(slot.lastSavedTimestamp))
                                val kb = String.format(Locale.US, "%.1f KB", slot.sizeBytes / 1024.0)
                                val appColor = when {
                                    slot.commissionerApprovalPct >= 70 -> SectorGreen
                                    slot.commissionerApprovalPct >= 50 -> CautionAmber
                                    else -> ApexRed
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusBadge(label = slot.discipline.shortLabel, accentColor = TelemetryCyan)
                                    StatusBadge(label = slot.eraBadge, accentColor = CautionAmber)
                                    StatusBadge(label = "APP ${slot.commissionerApprovalPct}%", accentColor = appColor)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "S${slot.season} RD ${slot.completedRounds}/${slot.totalRounds} • $kb • $dateText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            } else {
                                Text("Available for a new series or backup copy.", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                        StatusBadge(
                            label = when {
                                slot.isActive -> "ACTIVE"
                                slot.isOccupied -> "SAVED"
                                else -> "EMPTY"
                            },
                            accentColor = when {
                                slot.isActive -> SectorGreen
                                slot.isOccupied -> TelemetryCyan
                                else -> CautionAmber
                            },
                            showDot = slot.isActive,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (slot.isOccupied && !slot.isActive) {
                            Button(
                                onClick = {
                                    RaceHaptics.lightTick(view)
                                    onSwitchSlot(slot.slotId)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("load_${slot.slotId}"),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        if (!slot.isOccupied) {
                            Button(
                                onClick = {
                                    RaceHaptics.lightTick(view)
                                    onStartNewInSlot(slot.slotId)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("new_${slot.slotId}"),
                                colors = ButtonDefaults.buttonColors(containerColor = ApexRed, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Series", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        if (!slot.isActive) {
                            OutlinedButton(
                                onClick = {
                                    RaceHaptics.verdictIssued(view)
                                    onSaveCurrentToSlot(slot.slotId)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("copy_${slot.slotId}"),
                                border = BorderStroke(1.dp, Slate800),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                            ) {
                                Icon(Icons.Filled.FileCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (slot.isOccupied) "Overwrite" else "Copy Here", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        if (slot.isOccupied && !slot.isActive) {
                            IconButton(
                                onClick = { pendingDelete = slot },
                                modifier = Modifier.testTag("delete_${slot.slotId}"),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete slot ${slot.slotNumber}", tint = ApexRed)
                            }
                        }
                    }
                }
            }
        }
    }
    TelemetryCard(borderColor = CautionAmber.copy(alpha = 0.45f)) {
        SectionHeader(eyebrow = "Ported Preset Data", title = "Custom Starter Series")
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Formula (8 teams), Stock Car Cup ($45M BoP), and Premier MotoGP (6 teams, 12 riders, 8 bike circuits).",
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { RaceHaptics.lightTick(view); onLoadCustomPreset(Discipline.FORMULA) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("load_custom_formula"),
                border = BorderStroke(1.dp, TelemetryCyan),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TelemetryCyan),
            ) { Text("Formula", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
            OutlinedButton(
                onClick = { RaceHaptics.lightTick(view); onLoadCustomPreset(Discipline.STOCK_CAR) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("load_custom_stock"),
                border = BorderStroke(1.dp, CautionAmber),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CautionAmber),
            ) { Text("Stock Cup", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
            OutlinedButton(
                onClick = { RaceHaptics.lightTick(view); onLoadCustomPreset(Discipline.MOTO_GP) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("load_custom_motogp"),
                border = BorderStroke(1.dp, ApexRed),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexRed),
            ) { Text("MotoGP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
        }
    }
    }
}
