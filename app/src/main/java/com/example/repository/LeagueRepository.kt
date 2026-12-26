package com.example.repository

import android.content.Context
import com.example.data.StarterDatabase
import com.example.engine.TreasuryEconomyEngine
import com.example.model.LeagueState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LeagueRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(LeagueState::class.java).indent("  ")
    private val prefs = context.getSharedPreferences("apex_pitwall_prefs", Context.MODE_PRIVATE)

    val slotIds: List<String> = (1..MAX_SLOTS).map { "slot_$it" }

    private val legacySaveFile: File
        get() = File(context.filesDir, "apex_pitwall_save_v1.json")

    private fun slotFile(slotId: String): File =
        File(context.filesDir, "apex_pitwall_${slotId}.json")

    fun getActiveSlotId(): String =
        prefs.getString(KEY_ACTIVE_SLOT, slotIds.first())
            ?.takeIf { it in slotIds }
            ?: slotIds.first()

    fun setActiveSlotId(slotId: String) {
        if (slotId in slotIds) {
            prefs.edit().putString(KEY_ACTIVE_SLOT, slotId).apply()
        }
    }

    private fun migrateLegacyIfNeeded() {
        val slot1 = slotFile("slot_1")
        if (legacySaveFile.exists() && slotIds.none { slotFile(it).exists() }) {
            try {
                legacySaveFile.copyTo(slot1, overwrite = false)
                setActiveSlotId("slot_1")
            } catch (_: Exception) {
                // Keep legacy file untouched on copy error
            }
        }
    }

    fun hasSaveFile(): Boolean {
        migrateLegacyIfNeeded()
        return slotIds.any { slotFile(it).exists() }
    }

    suspend fun loadExisting(slotId: String = getActiveSlotId()): LeagueState? = withContext(Dispatchers.IO) {
        migrateLegacyIfNeeded()
        loadFromFile(slotFile(slotId)) ?: if (slotId == "slot_1") loadFromFile(legacySaveFile) else null
    }

    private fun loadFromFile(file: File): LeagueState? {
        return try {
            if (!file.exists()) return null
            val raw = file.readText(Charsets.UTF_8)
            val parsed = adapter.fromJson(raw)
            if (parsed != null && parsed.teams.isNotEmpty() && parsed.drivers.isNotEmpty() && parsed.calendar.isNotEmpty()) {
                normalizeLegacySave(parsed)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeLegacySave(state: LeagueState): LeagueState {
        val upgraded = if (state.schemaVersion < 2) state.copy(schemaVersion = 2) else state
        return if (upgraded.commercial.treasury.regionalMarkets.isEmpty() || upgraded.commercial.treasury.financialLedger.isEmpty()) {
            TreasuryEconomyEngine.ensureSeeded(upgraded)
        } else {
            upgraded
        }
    }

    suspend fun loadOrCreate(): LeagueState = withContext(Dispatchers.IO) {
        loadExisting() ?: StarterDatabase.createInitialLeague().also { save(it) }
    }

    suspend fun save(state: LeagueState, slotId: String = getActiveSlotId()) = withContext(Dispatchers.IO) {
        try {
            val target = slotFile(slotId)
            val payload = adapter.toJson(state.copy(lastSavedTimestamp = System.currentTimeMillis()))
            val temp = File(context.filesDir, "apex_pitwall_${slotId}.tmp")
            temp.writeText(payload, Charsets.UTF_8)
            temp.renameTo(target)
            setActiveSlotId(slotId)
        } catch (_: Exception) {
            // Fail gracefully without crashing UI
        }
    }

    suspend fun listSlots(): List<SaveSlotMeta> = withContext(Dispatchers.IO) {
        migrateLegacyIfNeeded()
        val activeId = getActiveSlotId()
        slotIds.mapIndexed { idx, id ->
            val file = slotFile(id)
            val state = loadFromFile(file)
            if (state != null) {
                SaveSlotMeta(
                    slotId = id,
                    slotNumber = idx + 1,
                    isOccupied = true,
                    isActive = id == activeId,
                    seriesName = state.settings.leagueName,
                    discipline = state.discipline,
                    season = state.season,
                    completedRounds = state.completedRaces.size,
                    totalRounds = state.totalActiveRounds,
                    sizeBytes = file.length(),
                    lastSavedTimestamp = state.lastSavedTimestamp,
                    eraBadge = state.startingEra.badgeCode,
                    eraLabel = state.startingEra.shortLabel,
                    commissionerApprovalPct = state.commissionerReputation,
                )
            } else {
                SaveSlotMeta(
                    slotId = id,
                    slotNumber = idx + 1,
                    isOccupied = false,
                    isActive = id == activeId,
                )
            }
        }
    }

    suspend fun deleteSlot(slotId: String): Boolean = withContext(Dispatchers.IO) {
        if (slotId !in slotIds) return@withContext false
        val file = slotFile(slotId)
        if (file.exists()) file.delete() else false
    }

    fun exportToJson(state: LeagueState): String =
        adapter.toJson(state.copy(lastSavedTimestamp = System.currentTimeMillis()))

    fun parseImportedJson(json: String): Result<LeagueState> {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Save JSON is empty."))
            val parsed = adapter.fromJson(trimmed)
                ?: return Result.failure(IllegalArgumentException("Could not decode championship JSON."))
            if (parsed.teams.size < 2 || parsed.drivers.isEmpty() || parsed.calendar.isEmpty()) {
                return Result.failure(IllegalArgumentException("Save file is missing required grid or calendar records."))
            }
            Result.success(normalizeLegacySave(parsed).copy(lastSavedTimestamp = System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid JSON save format: ${e.message ?: "decode error"}"))
        }
    }

    fun getSaveFileSizeBytes(slotId: String = getActiveSlotId()): Long {
        val file = slotFile(slotId)
        return if (file.exists()) file.length() else 0L
    }

    companion object {
        const val MAX_SLOTS = 5
        private const val KEY_ACTIVE_SLOT = "active_slot_id"
    }
}
