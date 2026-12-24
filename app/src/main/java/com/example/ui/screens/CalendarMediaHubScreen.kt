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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaAndTracksCatalog
import com.example.engine.TelemetryFormat
import com.example.model.Driver
import com.example.model.LeagueState
import com.example.model.RookieProspect
import com.example.model.Track
import com.example.model.TrackLayoutType
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.WeatherChip
import com.example.ui.theme.ApexRed
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SectorGreen
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TelemetryCyan

@Composable
fun CalendarMediaHubScreen(
    league: LeagueState,
    driverMap: Map<String, Driver>,
    onMoveTrack: (String, Boolean) -> Unit,
    onToggleTrackCancelled: (String) -> Unit,
    onSignTrackContract: (String, Int, Double) -> Unit,
    onReplaceTrackVenue: (String, Track) -> Unit,
    onSignBroadcastDeal: (String) -> Unit,
    onSignTitleSponsor: (String) -> Unit,
    onPromoteRookie: (RookieProspect, String) -> Unit,
    onAcceptContractOffer: (String) -> Unit,
    onFastTrackBuyout: (String, String) -> Unit,
    onOpenTeamOrderControversy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hubTab by remember { mutableIntStateOf(0) } // 0=Calendar & Bids, 1=Broadcast, 2=Silly Season

    Column(modifier = modifier.fillMaxSize().background(Slate950)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Calendar Bids", "Broadcast", "Silly Season").forEachIndexed { idx, label ->
                val selected = hubTab == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { hubTab = idx }
                        .testTag("media_hub_tab_$idx"),
                    color = if (selected) TelemetryCyan.copy(alpha = 0.16f) else Slate900,
                    border = BorderStroke(1.dp, if (selected) TelemetryCyan else Slate800),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) TelemetryCyan else Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (hubTab) {
            0 -> CalendarBiddingTab(
                league = league,
                driverMap = driverMap,
                onMoveTrack = onMoveTrack,
                onToggleTrackCancelled = onToggleTrackCancelled,
                onSignTrackContract = onSignTrackContract,
                onReplaceTrackVenue = onReplaceTrackVenue,
            )
            1 -> MediaBroadcastTab(
                league = league,
                onSignBroadcastDeal = onSignBroadcastDeal,
                onSignTitleSponsor = onSignTitleSponsor,
            )
            else -> SillySeasonTab(
                league = league,
                onPromoteRookie = onPromoteRookie,
                onAcceptContractOffer = onAcceptContractOffer,
                onFastTrackBuyout = onFastTrackBuyout,
                onOpenTeamOrderControversy = onOpenTeamOrderControversy,
            )
        }
    }
}

@Composable
private fun CalendarBiddingTab(
    league: LeagueState,
    driverMap: Map<String, Driver>,
    onMoveTrack: (String, Boolean) -> Unit,
    onToggleTrackCancelled: (String) -> Unit,
    onSignTrackContract: (String, Int, Double) -> Unit,
    onReplaceTrackVenue: (String, Track) -> Unit,
) {
    var negotiatingTrack by remember { mutableStateOf<Track?>(null) }
    var replacingTrack by remember { mutableStateOf<Track?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(league.calendar.size, key = { league.calendar[it].id }) { idx ->
            val track = league.calendar[idx]
            val completed = league.completedRaces.find { it.trackId == track.id }
            val isPast = idx < league.currentRoundIndex
            val isCurrent = idx == league.currentRoundIndex && !league.seasonComplete
            val safety = MediaAndTracksCatalog.trackSafetyRating(track)
            val excitement = MediaAndTracksCatalog.trackExcitementRating(track)
            val expiring = track.contractYears <= 1 && !isPast

            TelemetryCard(
                borderColor = when {
                    isCurrent -> ApexRed
                    expiring -> CautionAmber.copy(alpha = 0.65f)
                    track.isCancelled -> Slate800.copy(alpha = 0.4f)
                    completed != null -> SectorGreen.copy(alpha = 0.45f)
                    else -> Slate800
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("RD ${idx + 1}", style = MaterialTheme.typography.labelSmall, color = if (isCurrent) ApexRed else TelemetryCyan)
                            when {
                                track.isCancelled -> StatusBadge(label = "CANCELLED", accentColor = Slate400)
                                completed != null -> StatusBadge(label = "DONE", accentColor = SectorGreen)
                                isCurrent -> StatusBadge(label = "NEXT GP", accentColor = ApexRed, showDot = true)
                                expiring -> StatusBadge(label = "EXPIRING", accentColor = CautionAmber)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(track.name, style = MaterialTheme.typography.titleSmall, color = if (track.isCancelled) Slate400 else PureWhite)
                        Text(
                            "${track.city} • ${TelemetryFormat.moneyM(track.hostingFeeM)}/yr • ${track.contractYears}yr deal",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(label = track.layoutType.label, accentColor = TelemetryCyan)
                            StatusBadge(label = "SAF $safety", accentColor = if (safety >= 80) SectorGreen else CautionAmber)
                            StatusBadge(label = "EXC $excitement", accentColor = if (excitement >= 65) SectorGreen else ApexRed)
                        }
                        if (completed != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WeatherChip(weather = completed.weather)
                                val w = driverMap[completed.results.firstOrNull()?.driverId]
                                Text("Winner: ${w?.code ?: "—"}", style = MaterialTheme.typography.labelSmall, color = SectorGreen)
                            }
                        }
                    }
                    if (!isPast) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row {
                                IconButton(
                                    onClick = { onMoveTrack(track.id, true) },
                                    enabled = idx > league.currentRoundIndex,
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move race earlier", tint = if (idx > league.currentRoundIndex) Slate300 else Slate800)
                                }
                                IconButton(
                                    onClick = { onMoveTrack(track.id, false) },
                                    enabled = idx < league.calendar.lastIndex,
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move race later", tint = if (idx < league.calendar.lastIndex) Slate300 else Slate800)
                                }
                            }
                        }
                    }
                }
                if (!isPast) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        VenueActionPill("Renew", TelemetryCyan, Modifier.weight(1f).testTag("contract_${track.id}")) {
                            negotiatingTrack = track
                        }
                        VenueActionPill("Replace", CautionAmber, Modifier.weight(1f).testTag("replace_${track.id}")) {
                            replacingTrack = track
                        }
                        VenueActionPill(if (track.isCancelled) "Restore" else "Cancel", if (track.isCancelled) SectorGreen else ApexRed, Modifier.weight(1f).testTag("cancel_${track.id}")) {
                            onToggleTrackCancelled(track.id)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    negotiatingTrack?.let { track ->
        TrackContractDialog(
            track = track,
            onDismiss = { negotiatingTrack = null },
            onSign = { years, fee -> onSignTrackContract(track.id, years, fee); negotiatingTrack = null },
        )
    }

    replacingTrack?.let { oldTrack ->
        ReplaceVenueDialog(
            oldTrack = oldTrack,
            onDismiss = { replacingTrack = null },
            onSelectCandidate = { cand -> onReplaceTrackVenue(oldTrack.id, cand); replacingTrack = null },
        )
    }
}

@Composable
private fun VenueActionPill(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = Slate850,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun ReplaceVenueDialog(
    oldTrack: Track,
    onDismiss: () -> Unit,
    onSelectCandidate: (Track) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(16.dp),
            color = Slate900,
            border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Global Venue Bids", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("Replacing ${oldTrack.name} (${TelemetryFormat.moneyM(oldTrack.hostingFeeM)}/yr)", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                }
                HorizontalDivider(color = Slate800)
                MediaAndTracksCatalog.candidateCircuits.forEach { cand ->
                    val streetRisk = cand.layoutType == TrackLayoutType.STREET && cand.overtakingDifficultyScore >= 65
                    val safety = MediaAndTracksCatalog.trackSafetyRating(cand)
                    val excite = MediaAndTracksCatalog.trackExcitementRating(cand)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCandidate(cand) }
                            .testTag("bid_${cand.id}"),
                        color = Slate950,
                        border = BorderStroke(1.dp, if (streetRisk) CautionAmber.copy(alpha = 0.55f) else Slate800),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(cand.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text(TelemetryFormat.moneyM(cand.hostingFeeM), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SectorGreen)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(label = cand.layoutType.label, accentColor = TelemetryCyan)
                                StatusBadge(label = "SAF $safety", accentColor = Slate300)
                                StatusBadge(label = "EXC $excite", accentColor = if (excite >= 65) SectorGreen else ApexRed)
                            }
                            if (streetRisk) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = CautionAmber, modifier = Modifier.size(14.dp))
                                    Text("High fee, low overtaking — risk of Fan Interest -4%", style = MaterialTheme.typography.labelSmall, color = CautionAmber)
                                }
                            } else {
                                Text("Fan favorite passing layout (+3% Fan Interest)", style = MaterialTheme.typography.labelSmall, color = SectorGreen)
                            }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close", color = Slate400)
                    }
                }
            }
        }
    }
}
