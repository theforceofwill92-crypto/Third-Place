package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.model.TrackFlag

/**
 * Zero-permission system haptic cues for flags, crashes/incidents, steward verdicts, and navigation.
 */
object RaceHaptics {

    fun flagChanged(view: View, flag: TrackFlag) {
        val constant = when (flag) {
            TrackFlag.RED -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            TrackFlag.SC, TrackFlag.VSC -> HapticFeedbackConstants.LONG_PRESS
            TrackFlag.YELLOW -> HapticFeedbackConstants.CLOCK_TICK
            TrackFlag.GREEN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun incidentAlert(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun verdictIssued(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun lightTick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}
