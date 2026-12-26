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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.TelemetryAudio
import com.example.model.CrisisChoice
import com.example.model.IncidentSeverity
import com.example.model.RichCrisisScenario
import com.example.ui.components.StatusBadge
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrisisModal(
    scenario: RichCrisisScenario,
    onSelectChoice: (String) -> Unit,
    onDefer: () -> Unit,
) {
    val accent = when (scenario.severity) {
        IncidentSeverity.MAJOR -> ApexRed
        IncidentSeverity.MODERATE -> CautionAmber
        IncidentSeverity.MINOR -> TelemetryCyan
    }

    Dialog(
        onDismissRequest = onDefer,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("crisis_modal"),
            shape = RoundedCornerShape(18.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = "Crisis alert", tint = accent, modifier = Modifier.size(18.dp))
                        StatusBadge(label = "PADDOCK CRISIS", accentColor = accent, showDot = true)
                    }
                    StatusBadge(label = scenario.category, accentColor = Slate300)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                    )
                    Text(
                        text = scenario.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                    )
                }

                HorizontalDivider(color = Slate800)

                Text(
                    text = "CHOOSE COMMISSIONER RESPONSE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )

                scenario.choices.forEachIndexed { idx, choice ->
                    CrisisChoiceCard(
                        choice = choice,
                        testTag = "crisis_choice_$idx",
                        onClick = {
                            TelemetryAudio.playStewardGavel()
                            onSelectChoice(choice.id)
                        },
                    )
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(
                        onClick = onDefer,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crisis_defer_btn"),
                    ) {
                        Text("Defer Decision", color = Slate400)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrisisChoiceCard(
    choice: CrisisChoice,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Slate950,
        border = BorderStroke(1.dp, Slate800),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = choice.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                StatusBadge(label = choice.riskTag, accentColor = TelemetryCyan)
            }
            Text(
                text = choice.outcomeNote,
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DeltaChip("APP", choice.approvalDelta.toDouble(), isMoney = false)
                DeltaChip("FAN", choice.fanDelta.toDouble(), isMoney = false)
                DeltaChip("OEM", choice.oemDelta.toDouble(), isMoney = false)
                DeltaChip("TV", choice.tvDeltaM, isMoney = true)
            }
        }
    }
}

@Composable
private fun DeltaChip(
    label: String,
    delta: Double,
    isMoney: Boolean,
) {
    val color = when {
        delta > 0.01 -> SectorGreen
        delta < -0.01 -> ApexRed
        else -> Slate400
    }
    val text = when {
        isMoney -> "$label ${if (delta > 0) "+" else if (delta < 0) "-" else ""}$${String.format("%.1f", kotlin.math.abs(delta))}M"
        else -> "$label ${if (delta > 0) "+" else ""}${delta.toInt()}"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold,
            ),
            color = color,
        )
    }
}
