package com.example.engine

import java.util.Locale

object TelemetryFormat {
    fun lapTime(seconds: Double): String {
        if (seconds <= 0.0 || seconds > 500.0) return "--:--.---"
        val mins = (seconds / 60).toInt()
        val secs = seconds - mins * 60
        return String.format(Locale.US, "%d:%06.3f", mins, secs)
    }

    fun gap(seconds: Double, position: Int): String {
        if (position == 1) return "LEADER"
        if (seconds <= 0.0) return "—"
        return String.format(Locale.US, "+%.2fs", seconds)
    }

    fun moneyM(millions: Double): String = String.format(Locale.US, "$%.1fM", millions)

    fun signedInt(value: Int): String = when {
        value > 0 -> "+$value"
        else -> value.toString()
    }
}
