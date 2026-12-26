package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CrisisLibrary
import com.example.data.DisciplineCrisisExpansion
import com.example.model.Discipline
import com.example.model.IncidentSeverity
import com.example.ui.components.StatusBadge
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

@Composable
fun CommissionerDebugDrawer(
    onDismiss: () -> Unit,
    onInjectTreasury: () -> Unit,
    onForceWetWeather: () -> Unit,
    onSkipToFinale: () -> Unit,
    onOpenPreSeasonTesting: () -> Unit,
    onTriggerCrisis: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.9f)
                    .clickable(enabled = false) {}
                    .testTag("commissioner_debug_drawer"),
                color = Slate900,
                border = BorderStroke(1.dp, Slate800),
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            ) {
                Column(modifier = Modifier.fillMaxHeight().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = CautionAmber, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Commissioner Tools", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text("Sandbox & Crisis Debug Drawer", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_debug_drawer_btn")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close debug drawer", tint = Slate300)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Slate800)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("QUICK OVERRIDES", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DebugActionButton(
                            label = "Inject Treasury (+$50M)",
                            icon = Icons.Filled.AttachMoney,
                            accent = SectorGreen,
                            testTag = "debug_inject_treasury_btn",
                            onClick = { onInjectTreasury(); onDismiss() },
                        )
                        DebugActionButton(
                            label = "Force Wet Weather (Next Race)",
                            icon = Icons.Filled.Thunderstorm,
                            accent = TelemetryCyan,
                            testTag = "debug_force_wet_btn",
                            onClick = { onForceWetWeather(); onDismiss() },
                        )
                        DebugActionButton(
                            label = "Skip to Season Finale",
                            icon = Icons.Filled.FastForward,
                            accent = CautionAmber,
                            testTag = "debug_skip_finale_btn",
                            onClick = { onSkipToFinale(); onDismiss() },
                        )
                        DebugActionButton(
                            label = "Launch Pre-Season Testing",
                            icon = Icons.Filled.Speed,
                            accent = TelemetryCyan,
                            testTag = "debug_preseason_testing_btn",
                            onClick = { onOpenPreSeasonTesting(); onDismiss() },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Slate800)
                    Spacer(modifier = Modifier.height(10.dp))
                    val debugCrises = CrisisLibrary.allScenariosWithExpansion
                    Text("TRIGGER ANY CRISIS (${debugCrises.size})", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(debugCrises, key = { it.id }) { scenario ->
                            val disciplineTag = DisciplineCrisisExpansion.disciplineById(scenario.id)
                            val sevColor = when (scenario.severity) {
                                IncidentSeverity.MAJOR -> ApexRed
                                IncidentSeverity.MODERATE -> CautionAmber
                                IncidentSeverity.MINOR -> TelemetryCyan
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onTriggerCrisis(scenario.id)
                                        onDismiss()
                                    }
                                    .testTag("debug_crisis_${scenario.id}"),
                                color = Slate950,
                                border = BorderStroke(1.dp, Slate800),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = scenario.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = scenario.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (disciplineTag) {
                                                Discipline.FORMULA -> FastestPurple
                                                Discipline.MOTO_GP -> ApexRed
                                                Discipline.RALLY -> CautionAmber
                                                Discipline.ENDURANCE -> SectorGreen
                                                Discipline.STOCK_CAR -> TelemetryCyan
                                                else -> Slate400
                                            },
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(label = scenario.severity.label, accentColor = sevColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent.copy(alpha = 0.16f),
            contentColor = accent,
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}
