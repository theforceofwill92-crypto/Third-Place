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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.TelemetryFormat
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.Team
import com.example.ui.components.RatingBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun TeamsDirectoryTab(
    league: LeagueState,
    sortedTeams: List<Team>,
    onEditTeam: (Team) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(sortedTeams, key = { it.id }) { team ->
            val color = parseTeamColor(team.primaryColorHex)
            val overCap = team.spendingM > league.settings.costCapM
            val teamDrivers = league.drivers.filter { it.teamId == team.id }
            TelemetryCard(
                borderColor = if (overCap) ApexRed.copy(alpha = 0.55f) else Slate800,
                modifier = Modifier.clickable { onEditTeam(team) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color),
                        )
                        Column {
                            Text(
                                text = team.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${team.baseCountry} • TP: ${team.principalName} • ${team.engineSupplier}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "OVR ${team.carOverall}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                        )
                        if (overCap) {
                            StatusBadge(label = "OVER CAP", accentColor = ApexRed)
                        } else {
                            Text(
                                text = TelemetryFormat.moneyM(team.spendingM),
                                style = MaterialTheme.typography.labelSmall,
                                color = SectorGreen,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                RatingBar(label = "POWER", value = team.powerUnit, barColor = color)
                Spacer(modifier = Modifier.height(4.dp))
                RatingBar(label = "AERO", value = team.aero, barColor = TelemetryCyan)
                Spacer(modifier = Modifier.height(4.dp))
                RatingBar(label = "CHASSIS", value = team.chassis, barColor = SectorGreen)
                Spacer(modifier = Modifier.height(4.dp))
                RatingBar(label = "RELIAB", value = team.reliability, barColor = CautionAmber)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Seats: ${teamDrivers.joinToString(" / ") { it.code }.ifEmpty { "Empty" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate300,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Tune team", tint = TelemetryCyan, modifier = Modifier.size(14.dp))
                        Text("Adjust Specs", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
internal fun TeamSpecDialog(
    team: Team,
    costCapM: Double,
    onDismiss: () -> Unit,
    onSave: (Team) -> Unit,
) {
    var pu by remember { mutableStateOf(team.powerUnit.toFloat()) }
    var aero by remember { mutableStateOf(team.aero.toFloat()) }
    var chassis by remember { mutableStateOf(team.chassis.toFloat()) }
    var reliability by remember { mutableStateOf(team.reliability.toFloat()) }
    var spending by remember { mutableStateOf(team.spendingM.toFloat()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Slate900,
            border = BorderStroke(1.dp, Slate700),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("COMMISSIONER AUDIT", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Text(team.name, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Slate400)
                    }
                }
                SpecSlider("Power Unit", pu, { pu = it })
                SpecSlider("Aerodynamics", aero, { aero = it })
                SpecSlider("Chassis", chassis, { chassis = it })
                SpecSlider("Reliability", reliability, { reliability = it })
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Reported Spend", style = MaterialTheme.typography.labelMedium, color = Slate300)
                    Text(
                        text = "${TelemetryFormat.moneyM(spending.toDouble())} / ${TelemetryFormat.moneyM(costCapM)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (spending > costCapM) ApexRed else SectorGreen,
                    )
                }
                Slider(
                    value = spending,
                    onValueChange = { spending = it },
                    valueRange = 80f..190f,
                    colors = SliderDefaults.colors(thumbColor = ApexRed, activeTrackColor = ApexRed, inactiveTrackColor = Slate800),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        border = BorderStroke(1.dp, Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Cancel", color = Slate300)
                    }
                    Button(
                        onClick = {
                            onSave(
                                team.copy(
                                    powerUnit = pu.toInt(),
                                    aero = aero.toInt(),
                                    chassis = chassis.toInt(),
                                    reliability = reliability.toInt(),
                                    spendingM = spending.toDouble(),
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Save Specs", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Slate300)
            Text("${value.toInt()}", style = MaterialTheme.typography.labelLarge, color = TelemetryCyan)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 65f..99f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan, inactiveTrackColor = Slate800),
        )
    }
}

@Composable
internal fun DriverTransferDialog(
    driver: Driver,
    teams: List<Team>,
    onDismiss: () -> Unit,
    onAssign: (String?) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Slate900,
            border = BorderStroke(1.dp, Slate700),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DRIVER MARKET CONTRACT", style = MaterialTheme.typography.labelSmall, color = FastestPurple)
                        Text(driver.fullName, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Slate400)
                    }
                }
                RatingBar(label = "PACE", value = driver.pace, barColor = TelemetryCyan)
                RatingBar(label = "RACECRAFT", value = driver.racecraft, barColor = SectorGreen)
                RatingBar(label = "CONSIST", value = driver.consistency, barColor = FastestPurple)
                RatingBar(label = "WET SKILL", value = driver.wetSkill, barColor = CautionAmber)
                RatingBar(label = "TIRE MGMT", value = driver.tireMgmt, barColor = ApexRed)
                HorizontalDivider(color = Slate800)
                Text("Assign to Constructor (auto-releases lowest rated if full):", style = MaterialTheme.typography.labelSmall, color = Slate400)
                teams.forEach { t ->
                    val isCurrent = driver.teamId == t.id
                    val c = parseTeamColor(t.primaryColorHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isCurrent) { onAssign(t.id) },
                        color = if (isCurrent) c.copy(alpha = 0.16f) else Slate950,
                        border = BorderStroke(1.dp, if (isCurrent) c else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall, color = if (isCurrent) c else PureWhite)
                            Text(
                                text = if (isCurrent) "CURRENT" else "SIGN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrent) c else TelemetryCyan,
                            )
                        }
                    }
                }
                if (driver.teamId != null) {
                    OutlinedButton(
                        onClick = { onAssign(null) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        border = BorderStroke(1.dp, ApexRed.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexRed),
                    ) {
                        Text("Release to Free Agency")
                    }
                }
            }
        }
    }
}
