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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.FeederProspectsCatalog
import com.example.engine.TelemetryFormat
import com.example.model.FeederTier
import com.example.model.LeagueState
import com.example.model.ProspectDriver
import com.example.ui.components.SectionHeader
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
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.TelemetryCyan

@Composable
fun FeederAcademyHub(
    league: LeagueState,
    onUpdateSlThreshold: (Int) -> Unit,
    onToggleMandatoryFp1: (Boolean) -> Unit,
    onUpdateScholarshipAmount: (Double) -> Unit,
    onAwardScholarship: (Double) -> Unit,
    onPromoteProspect: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Standings, 1=Academies, 2=Directives
    var selectedTier by remember { mutableStateOf(FeederTier.TIER_2) }
    var promoteTarget by remember { mutableStateOf<ProspectDriver?>(null) }

    val prospects = remember(league.commercial.feederProspects, league.teams) {
        FeederProspectsCatalog.ensureSeeded(league)
    }
    val teamMap = remember(league.teams) { league.teams.associateBy { it.id } }
    val threshold = league.commercial.superLicenseThreshold
    val t2Name = FeederProspectsCatalog.tierName(league.discipline, FeederTier.TIER_2)
    val t3Name = FeederProspectsCatalog.tierName(league.discipline, FeederTier.TIER_3)

    promoteTarget?.let { candidate ->
        AlertDialog(
            onDismissRequest = { promoteTarget = null },
            containerColor = Slate900,
            titleContentColor = PureWhite,
            title = { Text("Promote ${candidate.name}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${candidate.superLicensePoints} SL pts • Grade ${candidate.scoutGrade} • Backing ${TelemetryFormat.moneyM(candidate.fundingBackingM)}. Choose a main-series seat:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate300,
                    )
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(league.teams, key = { it.id }) { team ->
                            val isAcademy = candidate.academyTeamId == team.id
                            val teamDrivers = league.drivers.count { it.teamId == team.id }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onPromoteProspect(candidate.id, team.id)
                                        promoteTarget = null
                                    }
                                    .testTag("promote_to_${team.id}"),
                                color = if (isAcademy) TelemetryCyan.copy(alpha = 0.14f) else Slate800.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (isAcademy) TelemetryCyan else Slate800),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(10.dp).background(parseTeamColor(team.primaryColorHex), RoundedCornerShape(3.dp)),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(team.name, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                    }
                                    Text(
                                        text = if (isAcademy) "ACADEMY" else "$teamDrivers/2",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAcademy) TelemetryCyan else Slate400,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { promoteTarget = null }) { Text("Cancel", color = Slate400) }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (league.seasonComplete || league.commercial.graduationHighlights.isNotEmpty()) {
            item {
                val eligibleCount = prospects.count { it.superLicensePoints >= threshold }
                TelemetryCard(borderColor = SectorGreen.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.School, contentDescription = "Graduation window", tint = SectorGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Off-Season Graduation Flow", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SectorGreen)
                        Spacer(modifier = Modifier.weight(1f))
                        StatusBadge(label = "$eligibleCount ELIGIBLE", accentColor = SectorGreen)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (league.commercial.graduationHighlights.isNotEmpty()) {
                        league.commercial.graduationHighlights.forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodySmall, color = Slate300)
                        }
                    } else {
                        Text(
                            text = "Season finale complete. Promote any Super-License eligible junior into vacant main-grid seats before rolling to S${league.season + 1}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate300,
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Standings", "Academies", "Directives").forEachIndexed { idx, label ->
                    val active = subTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { subTab = idx }
                            .testTag("feeder_subtab_$idx"),
                        color = if (active) TelemetryCyan.copy(alpha = 0.16f) else Slate900,
                        border = BorderStroke(1.dp, if (active) TelemetryCyan else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (active) TelemetryCyan else Slate400,
                            )
                        }
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(FeederTier.TIER_2 to t2Name, FeederTier.TIER_3 to t3Name).forEach { (tier, title) ->
                            val active = selectedTier == tier
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTier = tier }
                                    .testTag("feeder_tier_${tier.name.lowercase()}"),
                                color = if (active) ApexRed.copy(alpha = 0.16f) else Slate900,
                                border = BorderStroke(1.dp, if (active) ApexRed else Slate800),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = if (active) ApexRed else Slate400, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) ApexRed else Slate400,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                val tierField = prospects
                    .filter { it.feederTier == selectedTier }
                    .sortedWith(compareByDescending<ProspectDriver> { it.feederPoints }.thenByDescending { it.feederWins }.thenByDescending { it.potential })

                itemsIndexed(tierField, key = { _, p -> p.id }) { idx, p ->
                    val academy = teamMap[p.academyTeamId]
                    val eligible = p.superLicensePoints >= threshold
                    val gradeColor = when (p.scoutGrade) {
                        "A+" -> FastestPurple
                        "A" -> SectorGreen
                        "B+" -> TelemetryCyan
                        "B" -> CautionAmber
                        else -> Slate400
                    }
                    TelemetryCard(borderColor = if (eligible) SectorGreen.copy(alpha = 0.4f) else Slate800) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "P${idx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = if (idx < 3) TelemetryCyan else Slate400,
                                modifier = Modifier.width(34.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(38.dp)
                                    .background(parseTeamColor(academy?.primaryColorHex ?: "#64748B"), RoundedCornerShape(2.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    StatusBadge(label = p.scoutGrade, accentColor = gradeColor)
                                }
                                Text(
                                    text = "${p.nationality} • Age ${p.age} • ${academy?.shortName ?: "Independent"} • ${TelemetryFormat.moneyM(p.fundingBackingM)} back",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${p.feederPoints} PTS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text("${p.feederWins}W • SPD ${p.speed}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (eligible) {
                                    Icon(Icons.Filled.Verified, contentDescription = "Super-License eligible", tint = SectorGreen, modifier = Modifier.size(16.dp))
                                }
                                StatusBadge(
                                    label = if (eligible) "SL ELIGIBLE (${p.superLicensePoints}/$threshold)" else "${p.superLicensePoints}/$threshold SL PTS",
                                    accentColor = if (eligible) SectorGreen else CautionAmber,
                                )
                            }
                            if (eligible) {
                                Button(
                                    onClick = { promoteTarget = p },
                                    modifier = Modifier.height(48.dp).testTag("promote_btn_${p.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate900),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                ) {
                                    Text("Promote", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    SectionHeader(eyebrow = "Pipeline Ownership", title = "Factory Driver Academies")
                }
                items(league.teams, key = { "acad_${it.id}" }) { team ->
                    val juniors = prospects.filter { it.academyTeamId == team.id }
                    if (juniors.isNotEmpty()) {
                        val avgFund = juniors.map { it.fundingBackingM }.average()
                        val avgPot = juniors.map { it.potential }.average()
                        val pressureLabel = when {
                            avgFund >= 4.5 && avgPot < 87.0 -> "PAY-DRIVER PRESSURE"
                            avgPot >= 89.0 && avgFund < 3.0 -> "PURE TALENT PIPELINE"
                            else -> "BALANCED ACADEMY"
                        }
                        val pressureColor = when {
                            avgFund >= 4.5 && avgPot < 87.0 -> CautionAmber
                            avgPot >= 89.0 && avgFund < 3.0 -> SectorGreen
                            else -> TelemetryCyan
                        }
                        TelemetryCard(borderColor = parseTeamColor(team.primaryColorHex).copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(team.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                    Text("Principal: ${team.principalName} • ${juniors.size} juniors", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                StatusBadge(label = pressureLabel, accentColor = pressureColor)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = Slate800)
                            Spacer(modifier = Modifier.height(6.dp))
                            juniors.forEach { j ->
                                val loanTeam = teamMap[j.loanTargetTeamId]
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${j.name} (${j.feederTier.label})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PureWhite)
                                        Text("POT ${j.potential} (${j.scoutGrade}) • SL ${j.superLicensePoints}/$threshold • ${TelemetryFormat.moneyM(j.fundingBackingM)}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                    if (loanTeam != null) {
                                        StatusBadge(label = "LOAN → ${loanTeam.shortName}", accentColor = FastestPurple)
                                    }
                                }
                            }
                        }
                    }
                }
                val independents = prospects.filter { it.academyTeamId == null }
                if (independents.isNotEmpty()) {
                    item {
                        TelemetryCard {
                            Text("Independent / Privateer Backers (${independents.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            Spacer(modifier = Modifier.height(6.dp))
                            independents.forEach { j ->
                                Text(
                                    text = "• ${j.name} (${j.feederTier.label}) — ${TelemetryFormat.moneyM(j.fundingBackingM)} funding • Grade ${j.scoutGrade}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate300,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    FeederDirectivesTab(
                        league = league,
                        prospects = prospects,
                        onUpdateSlThreshold = onUpdateSlThreshold,
                        onToggleMandatoryFp1 = onToggleMandatoryFp1,
                        onUpdateScholarshipAmount = onUpdateScholarshipAmount,
                        onAwardScholarship = onAwardScholarship,
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
