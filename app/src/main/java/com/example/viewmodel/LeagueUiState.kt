package com.example.viewmodel

import com.example.data.StarterDatabase
import com.example.model.IncidentTicket
import com.example.model.LeagueState
import com.example.model.RaceResult
import com.example.model.RaceSnapshot
import com.example.model.Track
import com.example.repository.SaveSlotMeta

enum class PitwallTab(val label: String) {
    HOME("Pitwall"),
    RACE("Race"),
    GRID("Standings"),
    ACADEMY("Academy"),
    MEDIA("Media"),
    EXPANSION("Expansion"),
    ANALYTICS("Analytics"),
    TREASURY("Treasury"),
    OFFICE("Office"),
    SAVE("Archive"),
}

sealed interface LiveRacePhase {
    data object Idle : LiveRacePhase
    data object QualifyingReady : LiveRacePhase
    data class Running(
        val track: Track,
        val roundNumber: Int,
        val snapshots: List<RaceSnapshot>,
        val currentIndex: Int,
        val isPaused: Boolean,
        val speedMultiplier: Int, // 1, 4, or 10
        val activeLiveIncident: IncidentTicket? = null,
        val resolvedIncidentIds: Set<String> = emptySet(),
        val autoStewardEnabled: Boolean = false,
        val pauseReason: String? = null,
        val handledAlertKeys: Set<String> = emptySet(),
    ) : LiveRacePhase {
        val currentSnapshot: RaceSnapshot
            get() = snapshots[currentIndex.coerceIn(0, snapshots.lastIndex)]
    }

    data class RallyRunning(
        val track: Track,
        val weekend: com.example.model.RallyWeekendState,
    ) : LiveRacePhase

    data class EnduranceRunning(
        val track: Track,
        val weekend: com.example.model.EnduranceWeekendState,
    ) : LiveRacePhase

    data class StockCarRunning(
        val track: Track,
        val weekend: com.example.model.StockCarWeekendState,
    ) : LiveRacePhase

    data class MotoGpRunning(
        val track: Track,
        val weekend: com.example.model.MotoGpWeekendState,
    ) : LiveRacePhase

    data class FormulaRunning(
        val track: Track,
        val weekend: com.example.model.FormulaWeekendState,
    ) : LiveRacePhase

    data class Finished(
        val track: Track,
        val result: RaceResult,
        val finalSnapshot: RaceSnapshot?,
        val incidentCount: Int,
    ) : LiveRacePhase
}

data class LeagueUiState(
    val isLoading: Boolean = true,
    val hasActiveSave: Boolean = false,
    val showSetupModal: Boolean = false,
    val pendingNewSlotId: String? = null,
    val league: LeagueState = StarterDatabase.createInitialLeague(),
    val selectedTab: PitwallTab = PitwallTab.HOME,
    val liveRacePhase: LiveRacePhase = LiveRacePhase.Idle,
    val statusBannerMessage: String? = null,
    val saveSizeBytes: Long = 0L,
    val saveSlots: List<SaveSlotMeta> = emptyList(),
    val showRichCrisisModal: Boolean = false,
    val showDebugDrawer: Boolean = false,
    val showPaddockMenu: Boolean = false,
    val showSeasonRecapModal: Boolean = false,
    val showBreakawayWarRoom: Boolean = false,
    val showPressConferenceModal: Boolean = false,
    val showPreSeasonTestingModal: Boolean = false,
    val showTeamOrderControversyModal: Boolean = false,
    val showFieldManualModal: Boolean = false,
    val showSaveManagerModal: Boolean = false,
)
