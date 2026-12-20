package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.TelemetryFormat
import com.example.model.Track
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
internal fun TrackContractDialog(
    track: Track,
    onDismiss: () -> Unit,
    onSign: (Int, Double) -> Unit,
) {
    var years by remember { mutableIntStateOf(track.contractYears.coerceIn(1, 5)) }
    var fee by remember { mutableFloatStateOf(track.hostingFeeM.toFloat().coerceIn(8f, 95f)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HOSTING CONTRACT", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                Text(track.name, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                Text("Term: $years year(s)", style = MaterialTheme.typography.bodySmall, color = Slate300)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { y ->
                        FilterChip(
                            selected = years == y,
                            onClick = { years = y },
                            label = { Text("${y}Y") },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Annual Fee", style = MaterialTheme.typography.bodySmall, color = Slate300)
                    Text(TelemetryFormat.moneyM(fee.toDouble()), style = MaterialTheme.typography.labelLarge, color = CautionAmber)
                }
                Slider(value = fee, onValueChange = { fee = it }, valueRange = 8f..95f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel", color = Slate300) }
                    Button(
                        onClick = { onSign(years, fee.toDouble()) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_track_contract_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = Slate950),
                    ) { Text("Sign Deal", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
