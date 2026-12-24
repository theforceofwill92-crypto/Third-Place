package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.TelemetryAudio
import com.example.model.TeamOrderControversy
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950

@Composable
fun TeamOrderControversyModal(
    controversy: TeamOrderControversy,
    onResolve: (banCodedOrders: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("team_order_controversy_modal"),
            shape = RoundedCornerShape(18.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, ApexRed.copy(alpha = 0.75f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = "Radio defiance", tint = ApexRed, modifier = Modifier.size(20.dp))
                        Text("PADDOCK CONTROVERSY", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = ApexRed)
                    }
                    StatusBadge(label = "RD ${controversy.roundNumber}", accentColor = CautionAmber)
                }

                Text(controversy.headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Text(controversy.summary, style = MaterialTheme.typography.bodySmall, color = Slate300)

                Surface(
                    color = Slate950,
                    border = BorderStroke(1.dp, ApexRed.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TEAM RADIO • ${controversy.defiantName.uppercase()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CautionAmber)
                        Text("\"${controversy.radioQuote}\"", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = PureWhite)
                    }
                }

                HorizontalDivider(color = Slate800)

                Text("Commissioner Sporting Directive:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate400)

                Button(
                    onClick = { TelemetryAudio.playStewardGavel(); onResolve(true) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ban_team_orders_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SectorGreen, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ban Coded Team Orders (+3% Fan, -3% OEM)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { TelemetryAudio.playStewardGavel(); onResolve(false) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("allow_team_orders_btn"),
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CautionAmber),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Allow Full Team Autonomy (+5% OEM, -2% Fan)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
