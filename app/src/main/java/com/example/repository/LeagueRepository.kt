package com.example.repository

import android.content.Context
import com.example.data.StarterDatabase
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

    private val saveFile: File
        get() = File(context.filesDir, "apex_pitwall_save_v1.json")

    fun hasSaveFile(): Boolean = saveFile.exists()

    suspend fun loadExisting(): LeagueState? = withContext(Dispatchers.IO) {
        try {
            if (saveFile.exists()) {
                val raw = saveFile.readText(Charsets.UTF_8)
                val parsed = adapter.fromJson(raw)
                if (parsed != null && parsed.teams.isNotEmpty() && parsed.drivers.isNotEmpty() && parsed.calendar.isNotEmpty()) {
                    return@withContext parsed
                }
            }
        } catch (_: Exception) {
            // Corrupt save triggers fresh setup flow safely
        }
        null
    }

    suspend fun loadOrCreate(): LeagueState = withContext(Dispatchers.IO) {
        loadExisting() ?: StarterDatabase.createInitialLeague().also { save(it) }
    }

    suspend fun save(state: LeagueState) = withContext(Dispatchers.IO) {
        try {
            val payload = adapter.toJson(state.copy(lastSavedTimestamp = System.currentTimeMillis()))
            val temp = File(context.filesDir, "apex_pitwall_save_v1.tmp")
            temp.writeText(payload, Charsets.UTF_8)
            temp.renameTo(saveFile)
        } catch (_: Exception) {
            // Fail gracefully without crashing UI
        }
    }

    fun exportToJson(state: LeagueState): String {
        return adapter.toJson(state.copy(lastSavedTimestamp = System.currentTimeMillis()))
    }

    fun parseImportedJson(json: String): Result<LeagueState> {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Save JSON is empty."))
            val parsed = adapter.fromJson(trimmed)
                ?: return Result.failure(IllegalArgumentException("Could not decode championship JSON."))
            if (parsed.teams.size < 2 || parsed.drivers.isEmpty() || parsed.calendar.isEmpty()) {
                return Result.failure(IllegalArgumentException("Save file is missing required grid or calendar records."))
            }
            Result.success(parsed.copy(lastSavedTimestamp = System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid JSON save format: ${e.message ?: "decode error"}"))
        }
    }

    fun getSaveFileSizeBytes(): Long = if (saveFile.exists()) saveFile.length() else 0L
}
