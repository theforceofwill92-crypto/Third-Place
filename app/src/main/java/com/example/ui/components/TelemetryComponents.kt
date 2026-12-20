package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TireCompound
import com.example.model.TrackFlag
import com.example.model.WeatherCondition
import com.example.ui.theme.ApexRed
import com.example.ui.theme.ApexRedDim
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CautionAmberDim
import com.example.ui.theme.FastestPurple
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.SectorGreenDim
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryCyanDim
import com.example.ui.theme.TireHard
import com.example.ui.theme.TireInter
import com.example.ui.theme.TireMedium
import com.example.ui.theme.TireSoft
import com.example.ui.theme.TireWet

fun parseTeamColor(hex: String, fallback: Color = TelemetryCyan): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

fun compoundColor(compound: TireCompound): Color = when (compound) {
    TireCompound.SOFT -> TireSoft
    TireCompound.MEDIUM -> TireMedium
    TireCompound.HARD -> TireHard
    TireCompound.INTER -> TireInter
    TireCompound.WET -> TireWet
}

fun weatherColor(weather: WeatherCondition): Color = when (weather) {
    WeatherCondition.CLEAR -> CautionAmber
    WeatherCondition.CLOUDY -> Slate400
    WeatherCondition.DAMP -> TelemetryCyan
    WeatherCondition.RAIN -> TireWet
    WeatherCondition.STORM -> FastestPurple
}

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Slate800,
    backgroundColor: Color = Slate900,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content,
        )
    }
}

@Composable
fun StatusBadge(
    label: String,
    accentColor: Color,
    containerColor: Color = accentColor.copy(alpha = 0.16f),
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TireCompoundPill(
    compound: TireCompound,
    lifePct: Int? = null,
    modifier: Modifier = Modifier,
) {
    val color = compoundColor(compound)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Slate950)
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = compound.shortCode,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = color,
            )
        }
        if (lifePct != null) {
            Text(
                text = "$lifePct%",
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    lifePct < 30 -> ApexRed
                    lifePct < 55 -> CautionAmber
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
fun FlagBannerChip(flag: TrackFlag, modifier: Modifier = Modifier) {
    val (bg, fg) = when (flag) {
        TrackFlag.GREEN -> SectorGreenDim to SectorGreen
        TrackFlag.YELLOW -> CautionAmberDim to CautionAmber
        TrackFlag.VSC -> CautionAmberDim to CautionAmber
        TrackFlag.SC -> CautionAmberDim to CautionAmber
        TrackFlag.RED -> ApexRedDim to ApexRed
    }
    StatusBadge(
        label = flag.label,
        accentColor = fg,
        containerColor = bg,
        showDot = true,
        modifier = modifier,
    )
}

@Composable
fun WeatherChip(weather: WeatherCondition, modifier: Modifier = Modifier) {
    val tint = weatherColor(weather)
    val icon = when (weather) {
        WeatherCondition.CLEAR -> Icons.Outlined.WbSunny
        WeatherCondition.CLOUDY -> Icons.Outlined.Cloud
        WeatherCondition.DAMP, WeatherCondition.RAIN -> Icons.Outlined.WaterDrop
        WeatherCondition.STORM -> Icons.Outlined.Thunderstorm
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Slate850)
            .border(1.dp, Slate800, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = weather.label,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = weather.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtext: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate800),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtext != null) {
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun RatingBar(
    label: String,
    value: Int,
    barColor: Color = TelemetryCyan,
    modifier: Modifier = Modifier,
) {
    val fraction = ((value - 50).coerceAtLeast(5) / 50f).coerceIn(0.08f, 1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
            modifier = Modifier.width(66.dp),
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Slate800),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(24.dp),
        )
    }
}

@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryCyan,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun PillCounter(
    count: Int,
    color: Color = ApexRed,
    bg: Color = TelemetryCyanDim,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}
