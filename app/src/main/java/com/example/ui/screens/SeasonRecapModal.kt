package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.TelemetryAudio
import com.example.engine.RetiringLegendCandidate
import com.example.engine.SeasonRecapEngine
import com.example.model.LeagueState
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.GoldMedal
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
fun SeasonRecapModal(
    league: LeagueState,
    onCompleteCeremony: (Set<String>, List<RetiringLegendCandidate>) -> Unit,
    onDismiss: () -> Unit,
) {
    val recap = remember(league.season, league.completedRaces.size) { SeasonRecapEngine.buildRecap(league) }
    var step by remember { mutableIntStateOf(0) } // 0=Awards, 1=Hall of Fame, 2=Review
    var inductedIds by remember { mutableStateOf(recap.retiringCandidates.map { it.driver.id }.toSet()) }

    LaunchedEffect(Unit) {
        TelemetryAudio.playPodiumFanfare()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("season_recap_modal"),
            shape = RoundedCornerShape(20.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, GoldMedal.copy(alpha = 0.75f)),
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = "Season gala", tint = GoldMedal, modifier = Modifier.size(22.dp))
                        Text("SEASON ${recap.season} GALA", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = GoldMedal)
                    }
                    StatusBadge(label = "STEP ${step + 1}/3", accentColor = TelemetryCyan)
                }

                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = GoldMedal,
                    trackColor = Slate800,
                )

                when (step) {
                    0 -> {
                        Text("Championship Podium & Awards", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        GalaAwardCard(
                            eyebrow = if (league.discipline.name == "MOTO_GP") "Riders' World Champion" else "Drivers' World Champion",
                            title = recap.awards.championDriver.fullName,
                            detail = "${recap.awards.championDriver.seasonPoints} pts • ${recap.awards.championDriver.seasonWins} win(s) • ${league.teams.find { it.id == recap.awards.championDriver.teamId }?.name ?: ""}",
                            accent = GoldMedal,
                        )
                        GalaAwardCard(
                            eyebrow = "Constructors' Champion",
                            title = recap.awards.championTeam.name,
                            detail = "${recap.awards.championTeam.points} pts • ${recap.awards.championTeam.wins} win(s) • ${recap.awards.championTeam.engineSupplier}",
                            accent = TelemetryCyan,
                        )
                        recap.awards.rookieOfYear?.let { r ->
                            GalaAwardCard(
                                eyebrow = "Rookie of the Year",
                                title = r.fullName,
                                detail = "Age ${r.age} • ${r.seasonPoints} pts • ${r.seasonPodiums} podium(s)",
                                accent = SectorGreen,
                            )
                        }
                        recap.awards.raceOfYear?.let { race ->
                            GalaAwardCard(
                                eyebrow = "Race of the Year (${recap.awards.raceOfYearScore}/100 Drama)",
                                title = "Rd ${race.roundNumber} • ${race.trackName}",
                                detail = "${race.weather.label} • ${race.safetyCarCount} SC • ${race.redFlagCount} Red Flag",
                                accent = CautionAmber,
                            )
                        }
                    }

                    1 -> {
                        Text("Retiring Legends & Hall of Fame", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        if (recap.retiringCandidates.isEmpty()) {
                            Surface(color = Slate950, border = BorderStroke(1.dp, Slate800), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No veterans announced retirement this year. All current drivers remain eligible for next season's grid.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate300,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            recap.retiringCandidates.forEach { candidate ->
                                val inducted = candidate.driver.id in inductedIds
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            TelemetryAudio.playStewardGavel()
                                            inductedIds = if (inducted) inductedIds - candidate.driver.id else inductedIds + candidate.driver.id
                                        }
                                        .testTag("hof_toggle_${candidate.driver.id}"),
                                    color = if (inducted) GoldMedal.copy(alpha = 0.12f) else Slate950,
                                    border = BorderStroke(1.2.dp, if (inducted) GoldMedal else Slate800),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Filled.Star, contentDescription = null, tint = if (inducted) GoldMedal else Slate400, modifier = Modifier.size(18.dp))
                                                Text(candidate.driver.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                            }
                                            StatusBadge(label = candidate.suggestedTier.label, accentColor = if (inducted) GoldMedal else Slate400)
                                        }
                                        Text(
                                            text = "${candidate.driver.nationality} • Age ${candidate.driver.age} • ${candidate.teamName} • ${com.example.engine.DriverEcosystem.estimatedCareerStarts(candidate.driver, league.completedRaces.size)} S • ${candidate.driver.careerChampionships} Titles • ${candidate.driver.careerWins} W • ${com.example.engine.DriverEcosystem.estimatedCareerPodiums(candidate.driver)} P",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate300,
                                        )
                                        Text(candidate.quote, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = Slate400)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (inducted) "INDUCT (+3% Fans, +2% Approval)" else "Standard Farewell Tribute",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (inducted) SectorGreen else Slate400,
                                            )
                                            Text(if (inducted) "INDUCTED" else "TAP TO INDUCT", style = MaterialTheme.typography.labelSmall, color = if (inducted) GoldMedal else TelemetryCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Text("Commissioner Annual Review", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Slate950,
                            border = BorderStroke(1.5.dp, when (recap.review.grade) { "S", "A" -> GoldMedal; "B" -> TelemetryCyan; "C" -> CautionAmber; else -> ApexRed }),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(GoldMedal.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = recap.review.grade,
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black),
                                        color = GoldMedal,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(recap.review.headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    Text("Overall Governance Score: ${recap.review.score}/100", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                                    Text(recap.review.summary, style = MaterialTheme.typography.bodySmall, color = Slate400)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile(label = "Inductees", value = "${inductedIds.size}", accentColor = GoldMedal, modifier = Modifier.weight(1f))
                            MetricTile(label = "Approval", value = "${league.commissionerReputation}%", accentColor = SectorGreen, modifier = Modifier.weight(1f))
                            MetricTile(label = "Fans", value = "${league.fanInterest}%", accentColor = TelemetryCyan, modifier = Modifier.weight(1f))
                        }
                        Text(
                            text = "Confirming saves Season ${recap.season} & new Hall of Fame legends into Legacy Archive, then launches ${recap.season + 1}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }

                HorizontalDivider(color = Slate800)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                        ) { Text("Back") }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, Slate800),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate400),
                        ) { Text("Later") }
                    }
                    Button(
                        onClick = {
                            if (step < 2) {
                                TelemetryAudio.playPitBoxBeep()
                                step++
                            } else {
                                TelemetryAudio.playPodiumFanfare()
                                onCompleteCeremony(inductedIds, recap.retiringCandidates)
                            }
                        },
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("season_recap_next_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldMedal, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        if (step == 2) {
                            Icon(Icons.Filled.MilitaryTech, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch ${recap.season + 1}", fontWeight = FontWeight.Black)
                        } else {
                            Text("Continue", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalaAwardCard(
    eyebrow: String,
    title: String,
    detail: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Slate950,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Slate400)
        }
    }
}
