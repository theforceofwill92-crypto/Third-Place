package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TrackFlag
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950

@Composable
fun RaceDirectorBar(
    currentFlag: TrackFlag,
    onDeployFlag: (TrackFlag) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "RACE DIRECTOR • LIVE INTERVENTION",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Slate400,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple(TrackFlag.VSC, "VSC", CautionAmber),
                Triple(TrackFlag.SC, "SC", CautionAmber),
                Triple(TrackFlag.RED, "RED", ApexRed),
                Triple(TrackFlag.GREEN, "GREEN", SectorGreen),
            ).forEach { (flag, label, accent) ->
                val active = currentFlag == flag
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            RaceHaptics.flagChanged(view, flag)
                            onDeployFlag(flag)
                        }
                        .testTag("rd_deploy_${flag.name.lowercase()}"),
                    color = if (active) accent.copy(alpha = 0.24f) else Slate950,
                    border = BorderStroke(1.dp, if (active) accent else Slate800),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = if (active) accent else Slate300,
                        )
                    }
                }
            }
        }
    }
}
