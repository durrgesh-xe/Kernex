package ai.antigem.design

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import ai.antigem.R
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val MUTED_MAX_SAT = 0.60f
private const val MUTED_MIN_LIGHT = 0.12f
private const val MUTED_MAX_LIGHT = 0.88f
private const val MUTED_HUE_SAT = 0.40f
private const val MUTED_HUE_LIGHT = 0.50f

private fun mutedHsl(h: Float, s: Float, l: Float): Color =
    Color(ColorUtils.HSLToColor(floatArrayOf(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

private enum class MutedArc { HUE, SATURATION, LIGHTNESS }
private enum class ArcPickerType { HUE, SATURATION, VALUE }

private val pickerCardBg: Color
    @Composable get() = if (LocalLiquidGlass.current) {
        Color.White.copy(alpha = if (isDesignDarkTheme()) 0.10f else 0.40f)
    } else if (isDesignDarkTheme()) Neutral.D1E293B else Neutral.F1F5F9

private val pickerCardBorder: Color
    @Composable get() = if (LocalLiquidGlass.current) Color.White.copy(alpha = 0.35f) else Neutral.CBD5E1

@Composable
fun MutedCircularColorPickerCard(
    title: String,
    selectedArgb: Long?,
    centerColor: Color,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onPickFinished: () -> Unit = {}
) {
    val onPickState by rememberUpdatedState(onPick)
    val onFinishedState by rememberUpdatedState(onPickFinished)

    val init = remember {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL((selectedArgb?.toInt() ?: centerColor.toArgb()) or (0xFF shl 24), hsl)
        floatArrayOf(hsl[0], hsl[1].coerceIn(0f, MUTED_MAX_SAT), hsl[2].coerceIn(MUTED_MIN_LIGHT, MUTED_MAX_LIGHT))
    }
    var hue by remember { mutableFloatStateOf(init[0]) }
    var sat by remember { mutableFloatStateOf(init[1]) }
    var light by remember { mutableFloatStateOf(init[2]) }

    fun emit() {
        val rgb = ColorUtils.HSLToColor(floatArrayOf(hue.mod(360f), sat, light)) and 0xFFFFFF
        onPickState(0xFF000000L or rgb.toLong())
    }

    val currentColor = mutedHsl(hue, sat, light)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(pickerCardBg)
            .border(1.dp, pickerCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val centerPx = Offset(size.width / 2f, size.height / 2f)
                            val arcRadiusPx = (size.width / 2f) * 0.78f
                            val slopPx = 14.dp.toPx()

                            fun angleOf(p: Offset): Float {
                                var a = Math.toDegrees(atan2((p.y - centerPx.y).toDouble(), (p.x - centerPx.x).toDouble())).toFloat()
                                if (a < 0) a += 360f
                                return a
                            }

                            fun applyAt(p: Offset, arc: MutedArc) {
                                val angle = angleOf(p)
                                when (arc) {
                                    MutedArc.HUE -> {
                                        hue = (((angle - 40f) / 100f).coerceIn(0f, 1f)) * 360f
                                        if (sat < 0.12f) sat = MUTED_HUE_SAT
                                        if (light < 0.2f || light > 0.8f) light = MUTED_HUE_LIGHT
                                    }
                                    MutedArc.SATURATION -> sat = (((angle - 160f) / 100f).coerceIn(0f, 1f)) * MUTED_MAX_SAT
                                    MutedArc.LIGHTNESS -> {
                                        val a = if (angle < 100f) angle + 360f else angle
                                        val t = ((a - 280f) / 100f).coerceIn(0f, 1f)
                                        light = MUTED_MIN_LIGHT + t * (MUTED_MAX_LIGHT - MUTED_MIN_LIGHT)
                                    }
                                }
                                emit()
                            }

                            val dist = (down.position - centerPx).getDistance()
                            if (abs(dist - arcRadiusPx) > slopPx) return@awaitEachGesture
                            val startAngle = angleOf(down.position)
                            val arc = when {
                                startAngle in 30f..150f -> MutedArc.HUE
                                startAngle in 150f..270f -> MutedArc.SATURATION
                                else -> MutedArc.LIGHTNESS
                            }
                            applyAt(down.position, arc)
                            down.consume()
                            drag(down.id) { change ->
                                applyAt(change.position, arc)
                                change.consume()
                            }
                            onFinishedState()
                        }
                    }
            ) {
                drawMutedArcPicker(hue = hue, sat = sat, light = light)
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Neutral.D0F172A)
                    .border(2.dp, Neutral.D1E293B, CircleShape)
            ) {
                Box(Modifier.fillMaxSize().background(currentColor))
            }
        }
    }
}

private fun DrawScope.drawMutedArcPicker(hue: Float, sat: Float, light: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val arcRadius = (size.width / 2f) * 0.78f
    val strokeWidth = 10.dp.toPx()
    val knobRadius = 11.dp.toPx()
    val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2, arcRadius * 2)

    fun arc(
        outlineStart: Float,
        start: Float,
        segments: Int,
        colorAt: (Float) -> Color,
        progress: Float,
        knobColor: Color
    ) {
        drawArc(
            color = Neutral.D1E293B,
            startAngle = outlineStart,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth + 3.dp.toPx(), cap = StrokeCap.Round)
        )
        val step = 100f / segments
        for (i in 0 until segments) {
            drawArc(
                color = colorAt(i.toFloat() / segments),
                startAngle = start + i * step,
                sweepAngle = step + 0.6f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    width = strokeWidth,
                    cap = if (i == 0 || i == segments - 1) StrokeCap.Round else StrokeCap.Butt
                )
            )
        }
        val rad = Math.toRadians((start + progress.coerceIn(0f, 1f) * 100f).toDouble())
        val knob = Offset((center.x + arcRadius * cos(rad)).toFloat(), (center.y + arcRadius * sin(rad)).toFloat())
        drawCircle(color = Neutral.D1E293B, radius = knobRadius + 2.dp.toPx(), center = knob, style = Fill)
        drawCircle(color = knobColor, radius = knobRadius, center = knob, style = Fill)
    }

    arc(38f, 40f, 120, { t -> mutedHsl(t * 360f, MUTED_HUE_SAT, MUTED_HUE_LIGHT) }, hue / 360f, mutedHsl(hue, MUTED_HUE_SAT, MUTED_HUE_LIGHT))
    arc(158f, 160f, 80, { t -> mutedHsl(hue, t * MUTED_MAX_SAT, light) }, sat / MUTED_MAX_SAT, mutedHsl(hue, sat, light))
    arc(
        278f, 280f, 80,
        { t -> mutedHsl(hue, sat, MUTED_MIN_LIGHT + t * (MUTED_MAX_LIGHT - MUTED_MIN_LIGHT)) },
        (light - MUTED_MIN_LIGHT) / (MUTED_MAX_LIGHT - MUTED_MIN_LIGHT),
        mutedHsl(hue, sat, light)
    )
}

@Composable
fun ThreeArcCircularColorPickerCard(
    title: String,
    colorLong: Long,
    onColorChange: (Long) -> Unit
) {
    val onColorChangeUpdated by rememberUpdatedState(onColorChange)
    val initialHsv = remember(colorLong) {
        val array = FloatArray(3)
        AndroidColor.colorToHSV(colorLong.toInt(), array)
        array
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    fun emitColor(h: Float, s: Float, v: Float) {
        val argb = AndroidColor.HSVToColor(255, floatArrayOf(h, s, v))
        onColorChangeUpdated(argb.toLong() and 0xFFFFFFFFL)
    }

    val centerPreviewColor = remember(hue, saturation, value) {
        Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, saturation, value)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(pickerCardBg)
            .border(1.dp, pickerCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val centerPx = Offset(size.width / 2f, size.height / 2f)
                            val arcRadiusPx = (size.width / 2f) * 0.78f
                            val slopPx = 14.dp.toPx()

                            fun angleOf(p: Offset): Float {
                                var a = Math.toDegrees(atan2((p.y - centerPx.y).toDouble(), (p.x - centerPx.x).toDouble())).toFloat()
                                if (a < 0) a += 360f
                                return a
                            }

                            fun applyAt(p: Offset, arc: ArcPickerType) {
                                val angle = angleOf(p)
                                when (arc) {
                                    ArcPickerType.HUE -> {
                                        hue = (((angle - 40f) / 100f).coerceIn(0f, 1f)) * 360f
                                        if (value < 0.15f) value = 1.0f
                                        if (saturation < 0.15f) saturation = 1.0f
                                    }
                                    ArcPickerType.SATURATION -> {
                                        saturation = ((angle - 160f) / 100f).coerceIn(0f, 1f)
                                        if (value < 0.15f) value = 1.0f
                                    }
                                    ArcPickerType.VALUE -> {
                                        val normalizedAngle = if (angle < 100f) angle + 360f else angle
                                        value = ((normalizedAngle - 280f) / 100f).coerceIn(0f, 1f)
                                    }
                                }
                                emitColor(hue, saturation, value)
                            }

                            val dist = (down.position - centerPx).getDistance()
                            if (abs(dist - arcRadiusPx) > slopPx) return@awaitEachGesture
                            val startAngle = angleOf(down.position)
                            val arc = when {
                                startAngle in 30f..150f -> ArcPickerType.HUE
                                startAngle in 150f..270f -> ArcPickerType.SATURATION
                                else -> ArcPickerType.VALUE
                            }
                            applyAt(down.position, arc)
                            down.consume()
                            drag(down.id) { change ->
                                applyAt(change.position, arc)
                                change.consume()
                            }
                        }
                    }
            ) {
                drawThreeArcColorPicker(hue = hue, saturation = saturation, value = value)
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Neutral.D0F172A)
                    .border(2.dp, Neutral.D1E293B, CircleShape)
            ) {
                Box(Modifier.fillMaxSize().background(centerPreviewColor))
            }
        }
    }
}

private fun DrawScope.drawThreeArcColorPicker(hue: Float, saturation: Float, value: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val arcRadius = (size.width / 2f) * 0.78f
    val strokeWidth = 10.dp.toPx()
    val knobRadius = 11.dp.toPx()
    val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2, arcRadius * 2)

    fun drawArcBand(outlineStart: Float, start: Float, segments: Int, colorAt: (Float) -> Color, progress: Float, knobColor: Color) {
        drawArc(
            color = Neutral.D1E293B,
            startAngle = outlineStart,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth + 3.dp.toPx(), cap = StrokeCap.Round)
        )
        val step = 100f / segments
        for (i in 0 until segments) {
            drawArc(
                color = colorAt(i.toFloat() / segments),
                startAngle = start + i * step,
                sweepAngle = step + 0.6f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    width = strokeWidth,
                    cap = if (i == 0 || i == segments - 1) StrokeCap.Round else StrokeCap.Butt
                )
            )
        }
        val rad = Math.toRadians((start + progress.coerceIn(0f, 1f) * 100f).toDouble())
        val knobPos = Offset((center.x + arcRadius * cos(rad)).toFloat(), (center.y + arcRadius * sin(rad)).toFloat())
        drawCircle(color = Neutral.D1E293B, radius = knobRadius + 2.dp.toPx(), center = knobPos, style = Fill)
        drawCircle(color = knobColor, radius = knobRadius, center = knobPos, style = Fill)
    }

    drawArcBand(38f, 40f, 120, { t -> Color(AndroidColor.HSVToColor(255, floatArrayOf(t * 360f, 1f, 1f))) }, hue / 360f, Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, 1f, 1f))))
    drawArcBand(158f, 160f, 80, { t -> Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, t, 1f))) }, saturation, Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, saturation, 1f))))
    drawArcBand(278f, 280f, 80, { t -> Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, saturation.coerceAtLeast(0.05f), t))) }, value, Color(AndroidColor.HSVToColor(255, floatArrayOf(hue, saturation, value))))
}

private fun toneOfSwatch(argb: Long): SystemTone {
    val out = FloatArray(3)
    ColorUtils.colorToHSL(Color(argb).toArgb(), out)
    return SystemTone(out[0], out[1].coerceIn(SystemTonePalette.MIN_SAT, SystemTonePalette.MAX_SAT), (1f - out[2]).coerceIn(0.35f, 0.65f))
}

@Composable
fun SystemTonePanel(
    initial: SystemTone?,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onApply: (SystemTone) -> Unit,
    onUseWallpaper: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var picked by remember {
        mutableStateOf(
            initial?.let { t ->
                (0xFF000000L or (ColorUtils.HSLToColor(floatArrayOf(t.hue.mod(360f), t.sat.coerceIn(0f, 1f), (1f - t.depth).coerceIn(0f, 1f))).toLong() and 0xFFFFFFL))
            }
        )
    }
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, borderColor, shape)
            .background(cardBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("System colour", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryText)
        MutedCircularColorPickerCard(
            title = if (picked == null) "Wallpaper colours" else "System Color",
            selectedArgb = picked,
            centerColor = picked?.let { Color(it.toInt()) } ?: secondaryText.copy(alpha = 0.35f),
            onPick = { argb -> picked = argb },
            onPickFinished = { picked?.let { onApply(toneOfSwatch(it)) } }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                    .clickable { picked = null; onUseWallpaper(); onClose() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) { Text("Wallpaper colours", fontSize = 12.5.sp, color = secondaryText, fontWeight = FontWeight.SemiBold) }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AccentGradient)
                    .clickable { onClose() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) { Text("Done", fontSize = 12.5.sp, color = Color.White, fontWeight = FontWeight.Bold) }
        }
    }
}

private fun themeEditorThreeColors(hex: List<Long>): List<Long> {
    if (hex.size >= 3) return hex.take(3)
    val a = hex.firstOrNull() ?: 0xFF38BDF8L
    val c = hex.lastOrNull() ?: 0xFFEC4899L
    val mid = ColorUtils.blendARGB(a.toInt(), c.toInt(), 0.5f)
    val hm = FloatArray(3)
    ColorUtils.colorToHSL(mid, hm)
    hm[1] = hm[1].coerceAtMost(0.40f)
    hm[2] = hm[2].coerceIn(0.45f, 0.65f)
    val muted = ColorUtils.HSLToColor(hm) and 0xFFFFFF
    return listOf(a, 0xFF000000L or muted.toLong(), c)
}

@Composable
fun ThemeGradientEditorPanel(
    theme: AppThemeVariant,
    currentHex: List<Long>,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onCancel: () -> Unit,
    onDone: (List<Long>?) -> Unit
) {
    val working = remember(theme.id) { mutableStateListOf(*themeEditorThreeColors(currentHex).toTypedArray()) }
    var selected by remember(theme.id) { mutableIntStateOf(0) }
    var resetNonce by remember(theme.id) { mutableIntStateOf(0) }
    val colors = working.map { Color(it.toInt()) }
    val shape = RoundedCornerShape(20.dp)
    val chipLabels = listOf("First", "Second", "Third")
    val titles = listOf("First Color", "Second Color", "Third Color")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, borderColor, shape)
            .background(cardBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onCancel() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.sicon_palette), contentDescription = null, tint = AccentSkyBlue, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Colors \u2022 ${theme.displayName}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                modifier = Modifier.weight(1f)
            )
            Icon(painterResource(R.drawable.sicon_chevron_up), contentDescription = "Close", tint = secondaryText, modifier = Modifier.size(20.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(colors))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            colors.forEachIndexed { i, c ->
                val on = i == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) AccentSkyBlue.copy(alpha = 0.20f) else Color.Transparent)
                        .border(1.dp, if (on) AccentSkyBlue else borderColor, RoundedCornerShape(10.dp))
                        .clickable { selected = i }
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        )
                        Text(
                            text = chipLabels[i],
                            fontSize = 11.5.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) AccentSkyBlue else secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .clickable {
                        themeEditorThreeColors(theme.gradientHex).forEachIndexed { i, v -> working[i] = v }
                        resetNonce++
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.sicon_refresh), contentDescription = "Reset Colors", tint = secondaryText, modifier = Modifier.size(16.dp))
            }
        }

        key(selected, resetNonce) {
            if (selected == 1) {
                MutedCircularColorPickerCard(
                    title = titles[selected],
                    selectedArgb = working[selected],
                    centerColor = colors[selected],
                    onPick = { argb -> working[selected] = 0xFF000000L or (argb and 0xFFFFFFL) }
                )
            } else {
                ThreeArcCircularColorPickerCard(
                    title = titles[selected],
                    colorLong = working[selected],
                    onColorChange = { argb -> working[selected] = 0xFF000000L or (argb and 0xFFFFFFL) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                    .clickable { onCancel() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) { Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = secondaryText) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(colors))
                    .clickable { onDone(working.toList().takeIf { it != themeEditorThreeColors(theme.gradientHex) }) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) { Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
    }
}
