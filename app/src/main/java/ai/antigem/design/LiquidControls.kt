package ai.antigem.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import kotlin.math.roundToInt

/**
 * Material 3 Expressive slider with theme-matched track colors and haptic notch ticks.
 */
@Composable
fun AixenSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors? = null
) {
    val hapticView = LocalView.current
    val rangeSpan = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val notches = if (steps > 0) steps + 1 else 20
    fun notchOf(v: Float): Int = (((v - valueRange.start) / rangeSpan) * notches).roundToInt()
    val lastNotch = remember { intArrayOf(notchOf(value)) }
    val tickingOnChange: (Float) -> Unit = { v ->
        val n = notchOf(v)
        if (n != lastNotch[0]) {
            lastNotch[0] = n
            AppHaptics.performTick(hapticView)
        }
        onValueChange(v)
    }
    val resolvedColors = colors ?: SliderDefaults.colors(
        thumbColor = AccentSkyBlue,
        activeTrackColor = AccentSkyBlue,
        inactiveTrackColor = if (isDesignDarkTheme()) AccentSkyBlue.copy(alpha = 0.22f) else AccentSkyBlue.copy(alpha = 0.16f)
    )
    Slider(
        value = value,
        onValueChange = tickingOnChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = resolvedColors
    )
}

/**
 * Material 3 Expressive switch with checkmark thumb icon when checked and haptic feedback.
 */
@Composable
fun AixenSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors? = null
) {
    val hapticView = LocalView.current
    val tickingOnCheckedChange: ((Boolean) -> Unit)? = onCheckedChange?.let { callback ->
        { on: Boolean ->
            AppHaptics.performToggle(hapticView, on)
            callback(on)
        }
    }
    val isDark = isDesignDarkTheme()
    val resolvedColors = colors ?: SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = AccentSkyBlueStrong.let { if (isDark) AccentSkyBlue else it },
        checkedIconColor = AccentSkyBlueStrong,
        uncheckedThumbColor = if (isDark) Neutral.S94A3B8 else Neutral.S64748B,
        uncheckedTrackColor = if (isDark) Neutral.D1E293B else Neutral.E2E8F0,
        uncheckedBorderColor = if (isDark) Neutral.D334155 else Neutral.CBD5E1
    )
    Switch(
        checked = checked,
        onCheckedChange = tickingOnCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = resolvedColors,
        thumbContent = if (checked) {
            {
                Icon(
                    painter = painterResource(R.drawable.sicon_check),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else null
    )
}

@Composable
fun AixenSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    primaryText: Color = DarkTextPrimary,
    secondaryText: Color = DarkTextSecondary,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!enabled) Modifier.alpha(0.45f) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = description, fontSize = 12.sp, color = secondaryText, lineHeight = 16.sp)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        AixenSwitch(
            checked = checked && enabled,
            onCheckedChange = if (enabled) onChange else { _ -> },
            enabled = enabled
        )
    }
}

@Composable
fun AixenFilterTabs(
    tabs: List<String>,
    selectedIndex: Int,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    animationScale: Float = 0.5f
) {
    val border = panelBorderColor(isDark)
    M3ConnectedTabBar(
        items = tabs.indices.toList(),
        selectedItem = selectedIndex,
        label = { tabs[it] },
        isDark = isDark,
        borderColor = border,
        modifier = modifier,
        onSelect = onSelect
    )
}
