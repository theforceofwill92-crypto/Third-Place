package com.example.repository

import com.example.model.Discipline

/**
 * Lightweight summary metadata for one local JSON championship save slot.
 */
data class SaveSlotMeta(
    val slotId: String,
    val slotNumber: Int,
    val isOccupied: Boolean,
    val isActive: Boolean,
    val seriesName: String = "",
    val discipline: Discipline = Discipline.FORMULA,
    val season: Int = 2026,
    val completedRounds: Int = 0,
    val totalRounds: Int = 0,
    val sizeBytes: Long = 0L,
    val lastSavedTimestamp: Long = 0L,
    val eraBadge: String = "MOD",
    val eraLabel: String = "Modern Cost Cap",
    val commissionerApprovalPct: Int = 80,
)
