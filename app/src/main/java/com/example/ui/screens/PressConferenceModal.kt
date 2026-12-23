package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.engine.TelemetryFormat
import com.example.model.PressConferenceOption
import com.example.model.PressConferenceSession
import com.example.model.PressConferenceStance
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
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
fun PressConferenceModal(
    session: PressConferenceSession,
    onSelectOption: (PressConferenceOption, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var questionIdx by remember(session.id) { mutableIntStateOf(0) }
    val question = session.questions.getOrNull(questionIdx) ?: return
    val isLast = questionIdx >= session.questions.lastIndex

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate925,
            border = BorderStroke(1.5.dp, FastestPurple.copy(alpha = 0.65f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(label = "POST-RACE SCRUM", accentColor = FastestPurple, showDot = true)
                            StatusBadge(label = "Q${questionIdx + 1}/${session.questions.size}", accentColor = TelemetryCyan)
                        }
                        Text(
                            text = "${session.trackName} Media Briefing",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                        Text(text = session.headlineReason, style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("press_conf_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss press conference", tint = Slate300)
                    }
                }

                // Speaker Quote Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Slate950)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = question.speakerName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TelemetryCyan,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "• ${question.speakerRole}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    Text(
                        text = question.quote,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = PureWhite,
                    )
                }

                Text(
                    text = "CHOOSE COMMISSIONER STANCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CautionAmber,
                )

                question.options.forEach { option ->
                    val accent = when (option.stance) {
                        PressConferenceStance.PR_DIPLOMAT -> SectorGreen
                        PressConferenceStance.BOX_OFFICE -> FastestPurple
                        PressConferenceStance.IRON_FIST -> ApexRed
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                TelemetryAudio.playStewardGavel()
                                onSelectOption(option, isLast)
                                if (!isLast) questionIdx++
                            }
                            .testTag("press_conf_${option.stance.name.lowercase()}"),
                        color = Slate950,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text(text = option.quoteResponse, style = MaterialTheme.typography.bodySmall, color = Slate300)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (option.fanDelta != 0) StatusBadge("FAN ${TelemetryFormat.signedInt(option.fanDelta)}%", if (option.fanDelta > 0) SectorGreen else ApexRed)
                                if (option.oemDelta != 0) StatusBadge("OEM ${TelemetryFormat.signedInt(option.oemDelta)}%", if (option.oemDelta > 0) TelemetryCyan else CautionAmber)
                                if (option.approvalDelta != 0) StatusBadge("APP ${TelemetryFormat.signedInt(option.approvalDelta)}%", if (option.approvalDelta > 0) SectorGreen else ApexRed)
                                if (option.tvDeltaM > 0.0) StatusBadge("TV +$${option.tvDeltaM}M", FastestPurple)
                                if (option.moralePenaltyDriverIds.isNotEmpty()) StatusBadge("MORALE -6", ApexRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
