package ai.antigem.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

private val accentSkyBlueState = mutableStateOf(Color(0xFF38BDF8))
private val accentPinkState = mutableStateOf(Color(0xFFEC4899))
private val accentStrongState = mutableStateOf(Color(0xFF0284C7))
private val accentMidState = mutableStateOf(Color(0xFF6366F1))
private val accentGradientColorsState = mutableStateOf(listOf(Color(0xFF38BDF8), Color(0xFFEC4899)))
private val accentGradientState = mutableStateOf<Brush>(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFEC4899))))

var AccentSkyBlue: Color
    get() = accentSkyBlueState.value
    set(v) { if (accentSkyBlueState.value != v) accentSkyBlueState.value = v }

var AccentPink: Color
    get() = accentPinkState.value
    set(v) { if (accentPinkState.value != v) accentPinkState.value = v }

var AccentMid: Color
    get() = accentMidState.value
    set(v) { if (accentMidState.value != v) accentMidState.value = v }

var AccentSkyBlueStrong: Color
    get() = accentStrongState.value
    set(v) { if (accentStrongState.value != v) accentStrongState.value = v }

val AccentGradient: Brush get() = accentGradientState.value
val AccentGradientColors: List<Color> get() = accentGradientColorsState.value

fun updateAccentGradient(colors: List<Color>) {
    if (accentGradientColorsState.value == colors) return
    accentGradientColorsState.value = colors
    accentGradientState.value = Brush.linearGradient(colors)
}

object SystemDynamic {
    private val lightState = mutableStateOf<ColorScheme?>(null)
    private val darkState = mutableStateOf<ColorScheme?>(null)

    var light: ColorScheme?
        get() = lightState.value
        set(v) { if (lightState.value != v) lightState.value = v }

    var dark: ColorScheme?
        get() = darkState.value
        set(v) { if (darkState.value != v) darkState.value = v }
}

object Neutral {
    val FFFFFF: Color get() = SystemDynamic.light?.surface ?: Color(0xFFFFFFFF)
    val F8FAFC: Color get() = SystemDynamic.light?.surfaceContainerLow ?: Color(0xFFF8FAFC)
    val F1F5F9: Color get() = SystemDynamic.light?.surfaceContainer ?: Color(0xFFF1F5F9)
    val E2E8F0: Color get() = SystemDynamic.light?.surfaceContainerHigh ?: Color(0xFFE2E8F0)
    val DAE3E9: Color get() = SystemDynamic.light?.surfaceContainerHighest ?: Color(0xFFDAE3E9)
    val CBD5E1: Color get() = SystemDynamic.light?.outlineVariant ?: Color(0xFFCBD5E1)
    val S64748B: Color get() = SystemDynamic.light?.onSurfaceVariant ?: Color(0xFF64748B)
    val S475569: Color get() = SystemDynamic.light?.onSurfaceVariant ?: Color(0xFF475569)
    val S94A3B8: Color get() = SystemDynamic.dark?.onSurfaceVariant ?: Color(0xFF94A3B8)

    val D0F172A: Color get() = SystemDynamic.dark?.surfaceContainerLowest ?: Color(0xFF0F172A)
    val D090D16: Color get() = SystemDynamic.dark?.surface ?: Color(0xFF090D16)
    val D111827: Color get() = SystemDynamic.dark?.surfaceContainerLow ?: Color(0xFF111827)
    val D1B2630: Color get() = SystemDynamic.dark?.surfaceContainer ?: Color(0xFF1B2630)
    val D1E293B: Color get() = SystemDynamic.dark?.surfaceContainerHigh ?: Color(0xFF1E293B)
    val D334155: Color get() = SystemDynamic.dark?.outlineVariant ?: Color(0xFF334155)
    val D243350: Color get() = SystemDynamic.dark?.outlineVariant ?: Color(0xFF243350)
}

private val lightBgStartState = mutableStateOf(Color(0xFFF8FAFC))
private val lightBgEndState = mutableStateOf(Color(0xFFF8FAFC))
private val lightGlassSurfaceState = mutableStateOf(Color(0xFFF8FAFC))
private val lightGlassBorderState = mutableStateOf(Color(0xFFE2E8F0))

var LightBackgroundStart: Color
    get() = lightBgStartState.value
    set(v) { if (lightBgStartState.value != v) lightBgStartState.value = v }

var LightBackgroundEnd: Color
    get() = lightBgEndState.value
    set(v) { if (lightBgEndState.value != v) lightBgEndState.value = v }

var LightGlassSurface: Color
    get() = lightGlassSurfaceState.value
    set(v) { if (lightGlassSurfaceState.value != v) lightGlassSurfaceState.value = v }

var LightGlassBorder: Color
    get() = lightGlassBorderState.value
    set(v) { if (lightGlassBorderState.value != v) lightGlassBorderState.value = v }

val LightTextPrimary: Color get() = SystemDynamic.light?.onSurface ?: Color(0xFF0F172A)
val LightTextSecondary: Color get() = SystemDynamic.light?.onSurfaceVariant ?: Color(0xFF64748B)

private val darkBgStartState = mutableStateOf(Color(0xFF090D16))
private val darkBgEndState = mutableStateOf(Color(0xFF090D16))
private val darkGlassSurfaceState = mutableStateOf(Color(0xFF090D16))
private val darkGlassBorderState = mutableStateOf(Color(0xFF243350))

var DarkBackgroundStart: Color
    get() = darkBgStartState.value
    set(v) { if (darkBgStartState.value != v) darkBgStartState.value = v }

var DarkBackgroundEnd: Color
    get() = darkBgEndState.value
    set(v) { if (darkBgEndState.value != v) darkBgEndState.value = v }

var DarkGlassSurface: Color
    get() = darkGlassSurfaceState.value
    set(v) { if (darkGlassSurfaceState.value != v) darkGlassSurfaceState.value = v }

var DarkGlassBorder: Color
    get() = darkGlassBorderState.value
    set(v) { if (darkGlassBorderState.value != v) darkGlassBorderState.value = v }

val DarkTextPrimary: Color get() = SystemDynamic.dark?.onSurface ?: Color(0xFFF1F5F9)
val DarkTextSecondary: Color get() = SystemDynamic.dark?.onSurfaceVariant ?: Color(0xFF94A3B8)

val AmoledBlackBackground = Color(0xFF000000)
val AmoledBlackSurface = Color(0xFF0A0A0A)
val AmoledBlackBorder = Color(0xFF1F1F1F)

object SystemTonePalette {
    const val MIN_SAT = 0.0f
    const val MAX_SAT = 0.60f
    private const val WALLPAPER_MIN_SAT = 0.18f

    private fun hsl(h: Float, s: Float, l: Float): Color =
        Color(ColorUtils.HSLToColor(floatArrayOf(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

    fun toneOf(color: Color): SystemTone {
        val out = FloatArray(3)
        ColorUtils.colorToHSL(color.toArgb(), out)
        return SystemTone(out[0], out[1].coerceIn(WALLPAPER_MIN_SAT, MAX_SAT), 0.5f)
    }

    fun scheme(base: ColorScheme?, tone: SystemTone, dark: Boolean): ColorScheme {
        val h = tone.hue
        val s = tone.sat.coerceIn(MIN_SAT, MAX_SAT)
        val shift = (0.5f - tone.depth.coerceIn(0f, 1f)) * 0.08f
        val b = base ?: if (dark) darkColorScheme() else lightColorScheme()
        return if (!dark) {
            val sat = s
            b.copy(
                background = hsl(h, sat, 0.925f + shift),
                surface = hsl(h, sat, 0.925f + shift),
                surfaceVariant = hsl(h, sat * 0.9f, 0.86f + shift),
                surfaceContainerLowest = hsl(h, sat, 0.965f + shift),
                surfaceContainerLow = hsl(h, sat, 0.905f + shift),
                surfaceContainer = hsl(h, sat, 0.885f + shift),
                surfaceContainerHigh = hsl(h, sat, 0.855f + shift),
                surfaceContainerHighest = hsl(h, sat, 0.825f + shift),
                primaryContainer = hsl(h, sat, 0.80f + shift),
                secondaryContainer = hsl(h, sat * 0.8f, 0.84f + shift),
                outline = hsl(h, sat * 0.5f, 0.40f),
                outlineVariant = hsl(h, sat * 0.8f, 0.72f + shift),
                onSurface = hsl(h, 0.30f, 0.14f),
                onBackground = hsl(h, 0.30f, 0.14f),
                onSurfaceVariant = hsl(h, 0.22f, 0.34f)
            )
        } else {
            val sat = s * 0.55f
            val d = -shift
            b.copy(
                background = hsl(h, sat, 0.10f + d),
                surface = hsl(h, sat, 0.10f + d),
                surfaceVariant = hsl(h, sat, 0.24f + d),
                surfaceContainerLowest = hsl(h, sat, 0.07f + d),
                surfaceContainerLow = hsl(h, sat, 0.13f + d),
                surfaceContainer = hsl(h, sat, 0.16f + d),
                surfaceContainerHigh = hsl(h, sat, 0.20f + d),
                surfaceContainerHighest = hsl(h, sat, 0.24f + d),
                primaryContainer = hsl(h, sat, 0.28f + d),
                secondaryContainer = hsl(h, sat, 0.26f + d),
                outline = hsl(h, sat * 0.6f, 0.58f),
                outlineVariant = hsl(h, sat, 0.30f + d),
                onSurface = hsl(h, 0.20f, 0.90f),
                onBackground = hsl(h, 0.20f, 0.90f),
                onSurfaceVariant = hsl(h, 0.16f, 0.72f)
            )
        }
    }
}
