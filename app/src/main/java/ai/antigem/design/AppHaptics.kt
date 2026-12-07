package ai.antigem.design

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Centralized haptic feedback controller controlled by Aixen's "Haptic Feedback" appearance setting. */
object AppHaptics {
    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    var silenced: Boolean = false

    private val blocked: Boolean get() = !isEnabled || silenced

    fun performTick(view: View? = null, haptic: HapticFeedback? = null) {
        if (blocked) return
        try {
            if (view != null) {
                val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                val performed = view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
                if (!performed) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
                }
            } else if (haptic != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (_: Throwable) {}
    }

    fun perform(haptic: HapticFeedback?, type: HapticFeedbackType = HapticFeedbackType.LongPress) {
        if (blocked || haptic == null) return
        try {
            haptic.performHapticFeedback(type)
        } catch (_: Throwable) {}
    }

    fun perform(view: View?, feedbackConstant: Int = HapticFeedbackConstants.LONG_PRESS) {
        if (blocked || view == null) return
        try {
            view.performHapticFeedback(feedbackConstant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
        } catch (_: Throwable) {}
    }

    fun performClick(view: View?) {
        if (blocked || view == null) return
        try {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            val performed = view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            if (!performed) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            }
        } catch (_: Throwable) {}
    }

    fun performToggle(view: View?, on: Boolean) {
        if (blocked || view == null) return
        try {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (on) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            val performed = view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            if (!performed) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            }
        } catch (_: Throwable) {}
    }
}
