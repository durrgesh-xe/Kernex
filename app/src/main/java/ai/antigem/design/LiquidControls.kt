package ai.antigem.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun glassGradientColors(): List<Color> {
    val c = AccentGradientColors
    return if (c.size >= 2) c else listOf(AccentSkyBlue, AccentPink)
}

private fun sampleGradient(colors: List<Color>, t: Float): Color {
    if (colors.size == 1) return colors[0]
    val pos = t.coerceIn(0f, 1f) * (colors.size - 1)
    val i = pos.toInt().coerceAtMost(colors.size - 2)
    return lerp(colors[i], colors[i + 1], pos - i)
}

private fun seekbarStyleHasThumb(style: SeekbarStyle): Boolean =
    style == SeekbarStyle.NORMAL || style == SeekbarStyle.STANDARD

private fun seekbarFillAlpha(style: SeekbarStyle): Float = if (seekbarStyleHasThumb(style)) 1f else 0.72f

private fun liquidSeekTrackHeightDp(style: SeekbarStyle): Float = when (style) {
    SeekbarStyle.NORMAL -> 8f
    SeekbarStyle.STANDARD -> 8f
    SeekbarStyle.WAVY -> 7f
    SeekbarStyle.THICK -> 18f
    SeekbarStyle.SLIM -> 8f
}

private fun liquidThumbPillDp(style: SeekbarStyle): Pair<Float, Float> = when (style) {
    SeekbarStyle.NORMAL -> 18f to 18f
    SeekbarStyle.STANDARD -> 9f to 24f
    SeekbarStyle.WAVY -> 9f to 24f
    SeekbarStyle.THICK -> 12f to 26f
    SeekbarStyle.SLIM -> 6f to 18f
}

internal fun DrawScope.drawGlassPillThumb(
    cx: Float,
    cy: Float,
    tw: Float,
    th: Float,
    tint: Color,
    onDarkBackdrop: Boolean,
    pressed: Float
) {
    val w = tw * (1f + 0.12f * pressed)
    val h = th * (1f + 0.10f * pressed)
    val left = cx - w / 2f
    val top = cy - h / 2f
    val r = min(w, h) / 2f
    val step = 1.2.dp.toPx()

    for (i in 1..3) {
        drawRoundRect(
            color = Color.Black.copy(alpha = if (onDarkBackdrop) 0.10f else 0.06f),
            topLeft = Offset(left - i * step, top - i * step + 1.5.dp.toPx()),
            size = Size(w + 2 * i * step, h + 2 * i * step),
            cornerRadius = CornerRadius(r + i * step, r + i * step)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (onDarkBackdrop) 0.46f else 0.92f),
                tint.copy(alpha = if (onDarkBackdrop) 0.24f else 0.40f),
                Color.White.copy(alpha = if (onDarkBackdrop) 0.14f else 0.45f)
            ),
            startY = top,
            endY = top + h
        ),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(r, r)
    )
    if (!onDarkBackdrop) {
        drawRoundRect(
            color = Neutral.S475569.copy(alpha = 0.35f),
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.70f)),
            start = Offset(left, top),
            end = Offset(left + w, top + h)
        ),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.2.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.62f),
        topLeft = Offset(cx - w * 0.20f, top + h * 0.10f),
        size = Size(w * 0.40f, max(h * 0.18f, 1.dp.toPx())),
        cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
    )
}

internal fun DrawScope.drawGlassBeadThumb(
    cx: Float,
    cy: Float,
    radius: Float,
    tint: Color,
    onDarkBackdrop: Boolean,
    pressed: Float
) {
    val r = radius * (1f + 0.20f * pressed)
    val center = Offset(cx, cy)
    val step = 1.2.dp.toPx()

    for (i in 1..3) {
        drawCircle(
            color = Color.Black.copy(alpha = if (onDarkBackdrop) 0.10f else 0.06f),
            radius = r + i * step,
            center = Offset(cx, cy + 1.5.dp.toPx())
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = if (onDarkBackdrop) 0.34f else 0.90f),
                tint.copy(alpha = if (onDarkBackdrop) 0.30f else 0.40f),
                tint.copy(alpha = if (onDarkBackdrop) 0.52f else 0.55f)
            ),
            center = Offset(cx - r * 0.30f, cy - r * 0.35f),
            radius = r * 1.5f
        ),
        radius = r,
        center = center
    )
    if (!onDarkBackdrop) {
        drawCircle(
            color = Neutral.S475569.copy(alpha = 0.35f),
            radius = r,
            center = center,
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.70f)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r - 0.6.dp.toPx(),
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
    )
    drawCircle(color = tint.copy(alpha = 0.35f), radius = r * 0.42f, center = Offset(cx + r * 0.08f, cy + r * 0.34f))
    drawCircle(color = Color.White.copy(alpha = 0.72f), radius = r * 0.20f, center = Offset(cx - r * 0.32f, cy - r * 0.40f))
}

internal fun DrawScope.drawLiquidGlassSeekbar(
    style: SeekbarStyle,
    fraction: Float,
    onDarkBackdrop: Boolean,
    pressed: Float = 0f,
    enabled: Boolean = true
) {
    val w = size.width
    val cy = size.height / 2f
    val f = fraction.coerceIn(0f, 1f)
    val trackH = liquidSeekTrackHeightDp(style).dp.toPx()
    val corner = CornerRadius(trackH / 2f, trackH / 2f)
    val activeW = w * f
    val mul = if (enabled) 1f else 0.45f
    val fillMul = mul * seekbarFillAlpha(style)
    val ink = if (onDarkBackdrop) Color.White else Neutral.D0F172A
    val colors = glassGradientColors()
    val brush = Brush.horizontalGradient(colors = colors, startX = 0f, endX = w.coerceAtLeast(1f))
    val grooveTop = cy - trackH / 2f
    val grooveLeft = if (style == SeekbarStyle.WAVY) activeW else 0f
    val grooveW = (w - grooveLeft).coerceAtLeast(0f)

    if (grooveW > 0f) {
        drawRoundRect(
            color = ink.copy(alpha = (if (onDarkBackdrop) 0.16f else 0.10f) * mul),
            topLeft = Offset(grooveLeft, grooveTop),
            size = Size(grooveW, trackH),
            cornerRadius = corner
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = (if (onDarkBackdrop) 0.22f else 0.55f) * mul), Color.Transparent),
                startY = grooveTop,
                endY = grooveTop + trackH
            ),
            topLeft = Offset(grooveLeft, grooveTop),
            size = Size(grooveW, trackH),
            cornerRadius = corner
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f * mul), Color.White.copy(alpha = 0.08f * mul), Color.White.copy(alpha = 0.35f * mul)),
                start = Offset(grooveLeft, grooveTop),
                end = Offset(grooveLeft + grooveW, grooveTop + trackH)
            ),
            topLeft = Offset(grooveLeft, grooveTop),
            size = Size(grooveW, trackH),
            cornerRadius = corner,
            style = Stroke(width = 1.dp.toPx())
        )
    }

    if (style == SeekbarStyle.WAVY) {
        if (activeW > 0f) {
            val amp = 4.dp.toPx()
            val waveLen = 26.dp.toPx()
            val path = Path()
            path.moveTo(0f, cy)
            var x = 0f
            val stepPx = 2.dp.toPx()
            while (x <= activeW) {
                val y = cy + (sin((x / waveLen) * 2.0 * PI) * amp).toFloat()
                path.lineTo(x, y)
                x += stepPx
            }
            val strokeW = 4.dp.toPx()
            drawPath(path, brush, alpha = 0.28f * fillMul, style = Stroke(width = strokeW + 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, brush, alpha = fillMul, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color.White.copy(alpha = 0.35f * mul), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    } else if (activeW > 0f) {
        val aw = max(activeW, trackH)
        val glowPad = 3.dp.toPx()
        drawRoundRect(
            brush = brush,
            topLeft = Offset(-2.dp.toPx(), grooveTop - glowPad),
            size = Size(aw + 4.dp.toPx(), trackH + glowPad * 2f),
            cornerRadius = CornerRadius((trackH + glowPad * 2f) / 2f, (trackH + glowPad * 2f) / 2f),
            alpha = 0.26f * fillMul
        )
        drawRoundRect(brush = brush, topLeft = Offset(0f, grooveTop), size = Size(aw, trackH), cornerRadius = corner, alpha = fillMul)
        val glossW = (aw - trackH * 0.7f).coerceAtLeast(0f)
        if (glossW > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f * mul), Color.White.copy(alpha = 0f)),
                    startY = grooveTop,
                    endY = cy
                ),
                topLeft = Offset(trackH * 0.35f, grooveTop + trackH * 0.12f),
                size = Size(glossW, trackH * 0.32f),
                cornerRadius = CornerRadius(trackH * 0.16f, trackH * 0.16f)
            )
        }
    }

    if (seekbarStyleHasThumb(style)) {
        val tint = sampleGradient(colors, f)
        val (twDp, thDp) = liquidThumbPillDp(style)
        val tw = twDp.dp.toPx()
        val th = thDp.dp.toPx()
        val half = max(tw, if (style == SeekbarStyle.NORMAL) th else tw) / 2f
        val cx = (w * f).coerceIn(half, (w - half).coerceAtLeast(half))
        if (style == SeekbarStyle.NORMAL) {
            drawGlassBeadThumb(cx, cy, th / 2f, tint, onDarkBackdrop, pressed)
        } else {
            drawGlassPillThumb(cx, cy, tw, th, tint, onDarkBackdrop, pressed)
        }
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    style: SeekbarStyle = SeekbarStyle.NORMAL,
    onDarkBackdrop: Boolean = isDesignDarkTheme()
) {
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var pressedState by remember { mutableStateOf(false) }
    val press by animateFloatAsState(
        targetValue = if (pressedState) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "glassSliderPress"
    )
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    Canvas(
        modifier = modifier
            .height(36.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange.start, valueRange.endInclusive), valueRange, steps)
                setProgress { target ->
                    currentOnChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    true
                }
            }
            .pointerInput(enabled, valueRange.start, valueRange.endInclusive, steps) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressedState = true
                    fun emit(x: Float) {
                        var f = (x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        if (steps > 0) f = (f * (steps + 1)).roundToInt() / (steps + 1).toFloat()
                        currentOnChange(valueRange.start + f * span)
                    }
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    if (slop != null) {
                        emit(slop.position.x)
                        horizontalDrag(slop.id) { change ->
                            change.consume()
                            emit(change.position.x)
                        }
                    } else {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) emit(up.position.x)
                    }
                    pressedState = false
                    currentOnFinished?.invoke()
                }
            }
    ) {
        drawLiquidGlassSeekbar(style, fraction, onDarkBackdrop, press, enabled)
    }
}

@Composable
fun AixenSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors()
) {
    val hapticView = LocalView.current
    val rangeSpan = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val notches = if (steps > 0) steps + 1 else 20
    fun notchOf(v: Float): Int = (((v - valueRange.start) / rangeSpan) * notches).roundToInt()
    var lastNotch by remember { mutableIntStateOf(notchOf(value)) }
    val tickingOnChange: (Float) -> Unit = { v ->
        val n = notchOf(v)
        if (n != lastNotch) {
            lastNotch = n
            AppHaptics.performTick(hapticView)
        }
        onValueChange(v)
    }
    if (LocalLiquidGlassControls.current) {
        LiquidGlassSlider(
            value = value,
            onValueChange = tickingOnChange,
            modifier = modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            style = SeekbarStyle.NORMAL
        )
    } else {
        Slider(
            value = value,
            onValueChange = tickingOnChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors
        )
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDarkBackdrop: Boolean = isDesignDarkTheme()
) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "glassSwitchProgress"
    )
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(120),
        label = "glassSwitchPress"
    )
    val ink = if (onDarkBackdrop) Color.White else Neutral.D0F172A

    Box(
        modifier = modifier
            .size(width = 66.dp, height = 34.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
                onValueChange = { onCheckedChange?.invoke(it) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = h / 2f
            val colors = glassGradientColors()
            val bodyCorner = CornerRadius(r, r)

            drawRoundRect(color = ink.copy(alpha = if (onDarkBackdrop) 0.14f else 0.08f), cornerRadius = bodyCorner)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = if (onDarkBackdrop) 0.20f else 0.50f), Color.Transparent),
                    startY = 0f,
                    endY = h
                ),
                cornerRadius = bodyCorner
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.38f)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                cornerRadius = bodyCorner,
                alpha = 1f - progress,
                style = Stroke(width = 1.2.dp.toPx())
            )
            if (progress > 0.01f) {
                val rim = Brush.horizontalGradient(colors = colors, startX = 0f, endX = w)
                drawRoundRect(brush = rim, cornerRadius = bodyCorner, alpha = 0.30f * progress, style = Stroke(width = 5.dp.toPx()))
                drawRoundRect(brush = rim, cornerRadius = bodyCorner, alpha = progress, style = Stroke(width = 1.8.dp.toPx()))
            }

            val inset = 3.dp.toPx()
            val d = h - 2f * inset
            val knobR = d / 2f * (1f + 0.08f * press)
            val travel = (w - 2f * inset - d).coerceAtLeast(0f)
            val cx = inset + d / 2f + travel * progress
            val cy = h / 2f
            val knobCenter = Offset(cx, cy)

            for (i in 1..3) {
                drawCircle(
                    color = Color.Black.copy(alpha = if (onDarkBackdrop) 0.12f else 0.07f),
                    radius = knobR + i * 1.2.dp.toPx(),
                    center = Offset(cx, cy + 1.2.dp.toPx())
                )
            }
            if (progress < 0.99f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF).copy(alpha = 0.96f), Color(0xFFB8BDC7).copy(alpha = 0.88f), Color(0xFF6B7280).copy(alpha = 0.92f)),
                        center = Offset(cx - knobR * 0.25f, cy - knobR * 0.30f),
                        radius = knobR * 1.5f
                    ),
                    radius = knobR,
                    center = knobCenter,
                    alpha = 1f - progress
                )
            }
            if (progress > 0.01f) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(cx - knobR, cy - knobR),
                        end = Offset(cx + knobR, cy + knobR)
                    ),
                    radius = knobR,
                    center = knobCenter,
                    alpha = progress
                )
            }
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0f)),
                    startY = cy - knobR,
                    endY = cy
                ),
                topLeft = Offset(cx - knobR * 0.62f, cy - knobR * 0.90f),
                size = Size(knobR * 1.24f, knobR * 0.85f)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.55f)),
                    start = Offset(cx - knobR, cy - knobR),
                    end = Offset(cx + knobR, cy + knobR)
                ),
                radius = knobR - 0.6.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        val onColor = lerp(glassGradientColors().first(), if (onDarkBackdrop) Color.White else Color.Black, if (onDarkBackdrop) 0.40f else 0.25f)
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp), contentAlignment = Alignment.CenterStart) {
            Text(text = "ON", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = onColor, modifier = Modifier.alpha(progress))
        }
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp), contentAlignment = Alignment.CenterEnd) {
            Text(text = "OFF", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = ink.copy(alpha = 0.75f), modifier = Modifier.alpha(1f - progress))
        }
    }
}

@Composable
fun AixenSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors()
) {
    val hapticView = LocalView.current
    val tickingOnCheckedChange: ((Boolean) -> Unit)? = onCheckedChange?.let { callback ->
        { on: Boolean ->
            AppHaptics.performToggle(hapticView, on)
            callback(on)
        }
    }
    if (LocalLiquidGlassControls.current) {
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = tickingOnCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    } else {
        Switch(
            checked = checked,
            onCheckedChange = tickingOnCheckedChange,
            modifier = modifier,
            enabled = enabled,
            colors = colors
        )
    }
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
    val selectedColor = if (isDark) Color.White else Neutral.D0F172A
    val mutedColor = if (isDark) Neutral.S94A3B8 else Neutral.S64748B
    val lineColor = if (isDark) Neutral.D334155 else Neutral.E2E8F0
    val density = LocalDensity.current

    val tabBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val sel = tabBounds[selectedIndex]
    val targetLeft = sel?.first ?: 0f
    val targetRight = (sel?.first ?: 0f) + (sel?.second ?: 0f)

    val lastIndex = remember { intArrayOf(selectedIndex) }
    val movingRight = selectedIndex >= lastIndex[0]
    SideEffect { lastIndex[0] = selectedIndex }

    val fastSpec = tween<Float>(durationMillis = (230 * animationScale).toInt().coerceAtLeast(60), easing = FastOutSlowInEasing)
    val slowSpec = tween<Float>(durationMillis = (420 * animationScale).toInt().coerceAtLeast(100), easing = FastOutSlowInEasing)
    val leftEdge by animateFloatAsState(
        targetValue = targetLeft,
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "AixenTabLeft"
    )
    val rightEdge by animateFloatAsState(
        targetValue = targetRight,
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "AixenTabRight"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(lineColor)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            tabs.forEachIndexed { i, label ->
                val selected = i == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) selectedColor else mutedColor,
                    animationSpec = tween((260 * animationScale).toInt().coerceAtLeast(80)),
                    label = "AixenTabText"
                )
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .onGloballyPositioned { coords ->
                            tabBounds[i] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) },
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = label,
                        fontSize = 16.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                    )
                    Box(modifier = Modifier.height(3.dp).fillMaxWidth())
                }
            }
        }
        if (sel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(leftEdge.roundToInt(), 0) }
                    .width(with(density) { (rightEdge - leftEdge).coerceAtLeast(0f).toDp() })
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentGradient)
            )
        }
    }
}
