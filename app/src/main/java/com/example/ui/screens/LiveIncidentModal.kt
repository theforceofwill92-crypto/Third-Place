package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.model.Driver
import com.example.model.IncidentSeverity
import com.example.model.IncidentTicket
import com.example.model.StewardRulingType
import com.example.model.Team
import com.example.ui.components.StatusBadge
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun LiveIncidentModal(
    incident: IncidentTicket,
    driver: Driver?,
    team: Team?,
    onSelectRuling: (StewardRulingType) -> Unit,
) {
    val accentColor = when (incident.severity) {
        IncidentSeverity.MAJOR -> ApexRed
        IncidentSeverity.MODERATE -> CautionAmber
        IncidentSeverity.MINOR -> TelemetryCyan
    }
    val teamColor = parseTeamColor(team?.primaryColorHex ?: "#00E5FF")

    Dialog(
        onDismissRequest = { /* Stewards must issue a ruling to resume the race */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("live_incident_modal"),
            shape = RoundedCornerShape(18.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.75f)),
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(
                        label = "STEWARDS • PAUSED",
                        accentColor = ApexRed,
                        showDot = true,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(
                            label = incident.severity.label.uppercase(),
                            accentColor = accentColor,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Slate950)
                                .border(1.dp, Slate800, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "LAP ${incident.createdAtLap}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = PureWhite,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = incident.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(teamColor),
                        )
                        Text(
                            text = "${driver?.fullName ?: "Driver"} (${driver?.code ?: "DRV"}) • ${team?.shortName ?: "Team"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TelemetryCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = incident.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate300,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Slate950)
                        .border(1.dp, Slate800, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReportProblem,
                            contentDescription = "Telemetry note",
                            tint = CautionAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = incident.telemetryNote,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = Slate300,
                        )
                    }
                }

                HorizontalDivider(color = Slate800)

                Text(
                    text = "ISSUE RULING TO RESUME RACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RulingOptionButton(
                        label = "Racing Incident",
                        impactHint = if (incident.severity == IncidentSeverity.MAJOR) {
                            "Team +3% • Fans -1% • Authority -1"
                        } else {
                            "Team +3% • Fans +2% • Authority +1"
                        },
                        icon = Icons.Outlined.Balance,
                        accent = SectorGreen,
                        filled = false,
                        testTag = "live_ruling_racing_incident",
                        onClick = { onSelectRuling(StewardRulingType.NO_FURTHER_ACTION) },
                    )
                    RulingOptionButton(
                        label = "5-Second Time Penalty",
                        impactHint = "+5.0s live gap • Authority +2 • Team -4%",
                        icon = Icons.Filled.Timer,
                        accent = CautionAmber,
                        filled = true,
                        testTag = "live_ruling_5s_penalty",
                        onClick = { onSelectRuling(StewardRulingType.TIME_PENALTY_5S) },
                    )
                    RulingOptionButton(
                        label = "Grid Drop Next Race",
                        impactHint = "5-place drop next round • Authority +2 • Team -3%",
                        icon = Icons.Filled.Gavel,
                        accent = ApexRed,
                        filled = false,
                        testTag = "live_ruling_grid_drop",
                        onClick = { onSelectRuling(StewardRulingType.GRID_DROP_5) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RulingOptionButton(
    label: String,
    impactHint: String,
    icon: ImageVector,
    accent: Color,
    filled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    if (filled) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Slate950,
            ),
        ) {
            RulingButtonContent(
                label = label,
                impactHint = impactHint,
                icon = icon,
                primaryColor = Slate950,
                hintColor = Slate950.copy(alpha = 0.78f),
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.75f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Slate950.copy(alpha = 0.65f),
                contentColor = accent,
            ),
        ) {
            RulingButtonContent(
                label = label,
                impactHint = impactHint,
                icon = icon,
                primaryColor = PureWhite,
                hintColor = Slate400,
            )
        }
    }
}

@Composable
private fun RulingButtonContent(
    label: String,
    impactHint: String,
    icon: ImageVector,
    primaryColor: Color,
    hintColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = impactHint,
                style = MaterialTheme.typography.labelSmall,
                color = hintColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
    }
}
