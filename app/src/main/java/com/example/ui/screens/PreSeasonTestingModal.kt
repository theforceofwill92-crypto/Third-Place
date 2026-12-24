package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.FlagChimeType
import com.example.audio.TelemetryAudio
import com.example.engine.PreSeasonTestingEngine
import com.example.engine.TelemetryFormat
import com.example.model.InnovationStatus
import com.example.model.LeagueState
import com.example.model.TestingDayType
import com.example.model.TestingLeaderboardRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.parseTeamColor
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate925
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreSeasonTestingModal(
    league: LeagueState,
    onResolveInnovation: (String, InnovationStatus) -> Unit,
    onCompleteTesting: () -> Unit,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var activeDay by remember { mutableStateOf(TestingDayType.DAY_1_SHAKEDOWN) }
    var dayResults by remember(league.season) { mutableStateOf<Map<TestingDayType, List<TestingLeaderboardRow>>>(emptyMap()) }
    val innovations = league.commercial.pendingInnovations.ifEmpty {
        remember(league.season, league.discipline) { PreSeasonTestingEngine.generateInnovations(league) }
    }
    val pendingCount = innovations.count { it.status == InnovationStatus.PENDING_RULING }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 620.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate925,
            border = BorderStroke(1.5.dp, TelemetryCyan.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge(label = "${league.season} WINTER TESTING", accentColor = TelemetryCyan, showDot = true)
                        Text(
                            text = when (step) {
                                0 -> "Livery Unveiling & Spec Sheet"
                                1 -> "3-Day Shakedown Telemetry"
                                else -> "Technical Innovation Rulings"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("preseason_close_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close pre-season testing", tint = Slate300)
                    }
                }

                // Step Indicator Pips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1. Unveiling", "2. Shakedown", "3. Rulings").forEachIndexed { idx, label ->
                        val active = step == idx
                        val done = idx < step
                        Surface(
                            modifier = Modifier.weight(1f).height(34.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                active -> TelemetryCyan.copy(alpha = 0.2f)
                                done -> SectorGreen.copy(alpha = 0.16f)
                                else -> Slate950
                            },
                            border = BorderStroke(1.dp, if (active) TelemetryCyan else if (done) SectorGreen else Slate800),
                            onClick = { step = idx },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) TelemetryCyan else if (done) SectorGreen else Slate400,
                                )
                            }
                        }
                    }
                }

                when (step) {
                    0 -> {
                        Text(
                            text = "Inspect each constructor's ${league.season} livery stripe, upgraded subsystems, and new driver lineup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                        league.teams.forEach { team ->
                            val drivers = league.drivers.filter { it.teamId == team.id }
                            val rookieTag = drivers.any { it.age <= 22 || it.careerWins == 0 }
                            val c1 = parseTeamColor(team.primaryColorHex)
                            val c2 = parseTeamColor(team.accentColorHex)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate950,
                                border = BorderStroke(1.dp, Slate800),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.height(18.dp).width(24.dp).clip(RoundedCornerShape(4.dp))) {
                                            Box(modifier = Modifier.weight(1f).height(18.dp).background(c1))
                                            Box(modifier = Modifier.weight(1f).height(18.dp).background(c2))
                                        }
                                        Text(team.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (rookieTag) StatusBadge(label = "ROOKIE", accentColor = FastestPurple)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge("AERO ${team.aero}", TelemetryCyan)
                                        StatusBadge("PU ${team.powerUnit}", CautionAmber)
                                        StatusBadge("REL ${team.reliability}", SectorGreen)
                                    }
                                    Text(
                                        text = drivers.joinToString(" • ") { "${it.code} ${it.lastName} (${it.age})" }.ifBlank { "Drivers TBD" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TestingDayType.entries.forEach { day ->
                                FilterChip(
                                    selected = activeDay == day,
                                    onClick = {
                                        activeDay = day
                                        if (day !in dayResults) {
                                            dayResults = dayResults + (day to PreSeasonTestingEngine.simulateTestingDay(league, day))
                                            TelemetryAudio.playPitBoxBeep()
                                        }
                                    },
                                    label = { Text(day.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f), selectedLabelColor = TelemetryCyan),
                                    modifier = Modifier.weight(1f).testTag("testing_${day.name.lowercase()}"),
                                )
                            }
                        }
                        val rows = dayResults[activeDay]
                        if (rows == null) {
                            Button(
                                onClick = {
                                    dayResults = dayResults + (activeDay to PreSeasonTestingEngine.simulateTestingDay(league, activeDay))
                                    TelemetryAudio.playPitBoxBeep()
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_testing_day_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Run ${activeDay.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            Text(activeDay.subtitle, style = MaterialTheme.typography.labelSmall, color = Slate400)
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Slate950).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text("P", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(22.dp))
                                    Text("TEAM / DRV", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.weight(1f))
                                    Text("BEST LAP", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan, modifier = Modifier.width(68.dp))
                                    Text("LAPS", style = MaterialTheme.typography.labelSmall, color = Slate400, modifier = Modifier.width(40.dp))
                                }
                                HorizontalDivider(color = Slate800)
                                rows.forEachIndexed { idx, row ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = if (idx == 0) GoldMedal else Slate300, modifier = Modifier.width(22.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(parseTeamColor(row.primaryColorHex)))
                                                Text("${row.driverCode} • ${row.teamName}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite, maxLines = 1)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (row.sandbaggingSuspicion) StatusBadge("SANDBAGGING", CautionAmber)
                                                if (row.redFlags > 0) StatusBadge("${row.redFlags} RED FLAG", ApexRed)
                                            }
                                        }
                                        Text(TelemetryFormat.lapTime(row.fastestLapSec), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold), color = if (idx == 0) FastestPurple else PureWhite, modifier = Modifier.width(68.dp))
                                        Text("${row.totalLaps}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = Slate300, modifier = Modifier.width(40.dp))
                                    }
                                    if (idx < rows.lastIndex) HorizontalDivider(color = Slate800.copy(alpha = 0.55f))
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Scrutineering flagged ${innovations.size} grey-area concepts during testing. Issue pre-season rulings to unlock Round 1.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                        innovations.forEach { innov ->
                            val tmName = teamMap[innov.teamId]?.name ?: "Constructor"
                            val decided = innov.status != InnovationStatus.PENDING_RULING
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate950,
                                border = BorderStroke(1.dp, if (decided) SectorGreen.copy(alpha = 0.5f) else CautionAmber.copy(alpha = 0.6f)),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(innov.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite, modifier = Modifier.weight(1f))
                                        StatusBadge(label = innov.status.label.uppercase(), accentColor = if (decided) SectorGreen else CautionAmber)
                                    }
                                    Text("$tmName • ${innov.description}", style = MaterialTheme.typography.bodySmall, color = Slate400)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusBadge("${innov.subsystem.label} +${innov.ratingBoost}", TelemetryCyan)
                                        StatusBadge("Controversy ${innov.controversyLevel}%", ApexRed)
                                    }
                                    if (!decided) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            RulingBtn("Legal", SectorGreen, Modifier.weight(1f), "innov_legal_${innov.id}") {
                                                TelemetryAudio.playStewardGavel()
                                                onResolveInnovation(innov.id, InnovationStatus.LEGALIZED)
                                            }
                                            RulingBtn("5-Rd Ban", CautionAmber, Modifier.weight(1f), "innov_phase_${innov.id}") {
                                                TelemetryAudio.playStewardGavel()
                                                onResolveInnovation(innov.id, InnovationStatus.PHASE_OUT_5)
                                            }
                                            RulingBtn("Ban TD", ApexRed, Modifier.weight(1f), "innov_ban_${innov.id}") {
                                                TelemetryAudio.playStewardGavel()
                                                onResolveInnovation(innov.id, InnovationStatus.BANNED)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Navigation
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text("Back", color = Slate300) }
                    }
                    Button(
                        onClick = {
                            if (step < 2) step++
                            else {
                                TelemetryAudio.playFlagChime(FlagChimeType.GREEN)
                                onCompleteTesting()
                            }
                        },
                        enabled = step < 2 || pendingCount == 0,
                        modifier = Modifier.weight(1.6f).height(48.dp).testTag("preseason_next_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = if (step == 2) SectorGreen else ApexRed, contentColor = if (step == 2) Slate950 else PureWhite),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (step == 2) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pendingCount > 0) "Rule $pendingCount Left" else "Open Round 1 Pitwall", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        } else {
                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Next Step", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RulingBtn(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).testTag(tag),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.16f), contentColor = accent),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}
