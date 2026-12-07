package ai.antigem.design

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

private const val CLICK_DEBOUNCE_MS = 280L

internal fun isTelevisionDevice(context: Context): Boolean {
    return try {
        val ui = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        ui?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            context.packageManager.hasSystemFeature("android.software.leanback_only")
    } catch (_: Throwable) {
        false
    }
}

@Composable
private fun rememberDebouncedClick(onClick: () -> Unit): () -> Unit {
    val lastClickTime = remember { mutableLongStateOf(0L) }
    val view = LocalView.current
    return {
        val now = System.currentTimeMillis()
        if (now - lastClickTime.longValue >= CLICK_DEBOUNCE_MS) {
            lastClickTime.longValue = now
            AppHaptics.performClick(view)
            onClick()
        }
    }
}

@Composable
private fun Modifier.tvFocusGlow(interactionSource: MutableInteractionSource, shape: Shape): Modifier {
    val context = LocalContext.current
    val tv = remember { isTelevisionDevice(context) }
    if (!tv) return this
    val focused by interactionSource.collectIsFocusedAsState()
    return if (focused) this.background(Color(0x33FFFFFF), shape).border(2.dp, Color(0xCCFFFFFF), shape) else this
}

@Composable
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.88f,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ButtonBounceScale"
    )
    val debouncedOnClick = rememberDebouncedClick(onClick)
    return this
        .tvFocusGlow(interactionSource, RoundedCornerShape(percent = 50))
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = if (enabled) ripple(bounded = false, radius = 24.dp) else null,
            onClick = debouncedOnClick
        )
}
