package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.model.TrackFlag

enum class HapticPattern {
    CAUTION,
    RED_FLAG,
    PENALTY,
}

/**
 * Zero-permission system haptic cues for flags, crashes/incidents, steward verdicts, and navigation.
 */
object RaceHaptics {

    fun triggerHapticFeedback(view: View, pattern: HapticPattern, enabled: Boolean = true) {
        if (!enabled) return
        val constant = when (pattern) {
            HapticPattern.CAUTION -> HapticFeedbackConstants.LONG_PRESS
            HapticPattern.RED_FLAG -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            HapticPattern.PENALTY -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun flagChanged(view: View, flag: TrackFlag, enabled: Boolean = true) {
        if (!enabled) return
        when (flag) {
            TrackFlag.RED -> triggerHapticFeedback(view, HapticPattern.RED_FLAG, true)
            TrackFlag.SC, TrackFlag.VSC -> triggerHapticFeedback(view, HapticPattern.CAUTION, true)
            TrackFlag.YELLOW -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            TrackFlag.GREEN -> {
                val c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
                view.performHapticFeedback(c)
            }
        }
    }

    fun incidentAlert(view: View, enabled: Boolean = true) {
        triggerHapticFeedback(view, HapticPattern.RED_FLAG, enabled)
    }

    fun verdictIssued(view: View, enabled: Boolean = true) {
        triggerHapticFeedback(view, HapticPattern.PENALTY, enabled)
    }

    fun lightTick(view: View, enabled: Boolean = true) {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}
