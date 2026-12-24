package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.DriverEcosystem
import com.example.model.Driver
import com.example.model.DriverTrait
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.TelemetryCyan

fun DriverTrait.accentColor(): Color = when (accentKey) {
    "CYAN" -> TelemetryCyan
    "GREEN" -> SectorGreen
    "PURPLE" -> FastestPurple
    "RED" -> ApexRed
    "AMBER" -> CautionAmber
    "GOLD" -> GoldMedal
    else -> TelemetryCyan
}

@Composable
fun DriverTraitChip(trait: DriverTrait, modifier: Modifier = Modifier) {
    val accent = trait.accentColor()
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = trait.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverTraitRow(
    driver: Driver,
    showNumberOne: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val traits = DriverEcosystem.resolveTraits(driver)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showNumberOne && driver.isTeamNumberOne) {
            Surface(
                color = GoldMedal.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, GoldMedal.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = "#1 LEAD",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = GoldMedal,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        traits.forEach { trait ->
            DriverTraitChip(trait)
        }
    }
}
