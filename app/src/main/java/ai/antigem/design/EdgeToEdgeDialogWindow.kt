package ai.antigem.design

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.ViewParent
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import java.util.WeakHashMap
import kotlin.math.abs

/**
 * Ensures any Compose Dialog window expands strictly edge-to-edge across 100% of the display,
 * including behind the status bar, camera notch, and navigation bar, with optional Android 12+ blur behind.
 */
fun configureEdgeToEdgeDialogWindow(
    view: View,
    isLightStatusBars: Boolean = false,
    isLightNavBars: Boolean = false
) {
    fun applyConfig() {
        val window = findDialogWindow(view) ?: return
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        pinDialogWindowToDisplay(window, view)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )
        window.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    fitInsetsTypes = 0
                }
            }
        }
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.decorView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        window.decorView.setPadding(0, 0, 0, 0)
        window.decorView.fitsSystemWindows = false
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.setDimAmount(0.0f)
        applyLiquidWindowBlur(window)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = isLightStatusBars
        insetsController.isAppearanceLightNavigationBars = isLightNavBars
    }

    applyConfig()
    view.post { applyConfig() }
    view.post { installDialogFrameSync(view) }
}

private fun findActivity(context: Context): Activity? {
    var c: Context? = context
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun findDialogWindow(view: View): Window? {
    (view as? DialogWindowProvider)?.window?.let { return it }
    var current: ViewParent? = view.parent
    while (current != null) {
        if (current is DialogWindowProvider) return current.window
        current = current.parent
    }
    return null
}

private fun realDisplaySizeOrNull(view: View): IntArray? {
    return try {
        val activity = findActivity(view.context)
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            (activity.isInMultiWindowMode || activity.isInPictureInPictureMode)
        ) return null
        val wm = view.context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
        val width: Int
        val height: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.maximumWindowMetrics.bounds
            width = b.width()
            height = b.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            width = dm.widthPixels
            height = dm.heightPixels
        }
        if (width <= 0 || height <= 0) null else intArrayOf(width, height)
    } catch (_: Throwable) {
        null
    }
}

private fun pinDialogWindowToDisplay(win: Window, view: View) {
    try {
        val size = realDisplaySizeOrNull(view) ?: return
        win.setGravity(Gravity.TOP or Gravity.START)
        val lp = win.attributes
        if (lp.x != 0 || lp.y != 0 || lp.width != size[0] || lp.height != size[1]) {
            lp.x = 0
            lp.y = 0
            lp.width = size[0]
            lp.height = size[1]
            win.attributes = lp
        }
    } catch (_: Throwable) {
    }
}

private val frameSyncedWindows = WeakHashMap<Window, Boolean>()

private fun installDialogFrameSync(view: View) {
    try {
        val win = findDialogWindow(view) ?: return
        if (frameSyncedWindows.put(win, true) != null) return
        val decor = win.decorView
        var fixes = 0
        var lastKey = 0L
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            try {
                val display = realDisplaySizeOrNull(decor) ?: return@OnGlobalLayoutListener
                if (decor.width <= 0 || decor.height <= 0) return@OnGlobalLayoutListener
                val key = display[0].toLong() * 100000L + display[1].toLong()
                if (key != lastKey) {
                    lastKey = key
                    fixes = 0
                }
                val loc = IntArray(2)
                decor.getLocationOnScreen(loc)
                val dx = 0 - loc[0]
                val dy = 0 - loc[1]
                val dw = display[0] - decor.width
                val dh = display[1] - decor.height
                if (abs(dx) <= 1 && abs(dy) <= 1 && abs(dw) <= 1 && abs(dh) <= 1) return@OnGlobalLayoutListener
                if (fixes >= 6) return@OnGlobalLayoutListener
                fixes++
                val lp = win.attributes
                lp.gravity = Gravity.TOP or Gravity.START
                lp.x += dx
                lp.y += dy
                val baseW = if (lp.width > 0) lp.width else decor.width
                val baseH = if (lp.height > 0) lp.height else decor.height
                lp.width = (baseW + dw).coerceIn(display[0] / 2, display[0] * 5 / 4)
                lp.height = (baseH + dh).coerceIn(display[1] / 2, display[1] * 5 / 4)
                win.attributes = lp
            } catch (_: Throwable) {
            }
        }
        decor.viewTreeObserver.addOnGlobalLayoutListener(listener)
        decor.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                try {
                    if (v.viewTreeObserver.isAlive) v.viewTreeObserver.removeOnGlobalLayoutListener(listener)
                } catch (_: Throwable) {
                }
                frameSyncedWindows.remove(win)
                v.removeOnAttachStateChangeListener(this)
            }
        })
        decor.requestLayout()
    } catch (_: Throwable) {
    }
}
