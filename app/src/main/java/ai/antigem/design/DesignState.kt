package ai.antigem.design

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density

enum class DesignThemeMode {
    LIGHT, DARK, SYSTEM;

    companion object {
        fun fromString(raw: String?): DesignThemeMode = when (raw?.uppercase()) {
            "LIGHT" -> LIGHT
            "DARK" -> DARK
            else -> SYSTEM
        }
    }
}

fun encodeCustomThemeGradients(map: Map<String, List<Long>>): String =
    map.entries.joinToString(";") { (id, cols) ->
        id + "=" + cols.joinToString(",") { java.lang.Long.toHexString(it and 0xFFFFFFFFL) }
    }

fun decodeCustomThemeGradients(raw: String?): Map<String, List<Long>> {
    if (raw.isNullOrBlank()) return emptyMap()
    val out = LinkedHashMap<String, List<Long>>()
    raw.split(";").forEach { entry ->
        val idx = entry.indexOf('=')
        if (idx <= 0) return@forEach
        val cols = entry.substring(idx + 1).split(",")
            .mapNotNull { it.trim().toLongOrNull(16)?.let { v -> 0xFF000000L or (v and 0xFFFFFFL) } }
        if (cols.size in 2..3) out[entry.substring(0, idx)] = cols
    }
    return out
}

enum class AppThemeVariant(
    val id: String,
    val displayName: String,
    val description: String,
    val gradientHex: List<Long>,
    val lightBgHex: Long = 0xFFF1F5F9,
    val darkBgHex: Long = 0xFF090D16,
    val lightCardHex: Long = 0xFFFFFFFF,
    val darkCardHex: Long = 0xFF111827,
    val lightBorderHex: Long = 0xFFE2E8F0,
    val darkBorderHex: Long = 0xFF1F2937
) {
    DYNAMIC(
        id = "dynamic",
        displayName = "Dynamic",
        description = "Material You Sky Blue to Pink gradient",
        gradientHex = listOf(0xFF38BDF8, 0xFFEC4899)
    );

    val gradientColors: List<Color> get() = gradientHex.map { Color(it) }
    val lightBgColor: Color get() = Color(lightBgHex)
    val darkBgColor: Color get() = Color(darkBgHex)
    val lightCardColor: Color get() = Color(lightCardHex)
    val darkCardColor: Color get() = Color(darkCardHex)
    val lightBorderColor: Color get() = Color(lightBorderHex)
    val darkBorderColor: Color get() = Color(darkBorderHex)
    val gradient: Brush get() = Brush.linearGradient(gradientColors)
}

enum class SeekbarStyle(val displayName: String, val description: String) {
    NORMAL("Normal", "Classic sleek line with circular thumb knob"),
    STANDARD("Standard", "Medium rounded bar with vertical dividing pill"),
    WAVY("Wavy", "Dynamic wavy sine curve with dividing pin"),
    THICK("Thick", "Bold thick rounded pill bar with vertical dividing pin"),
    SLIM("Slim", "Clean continuous flat pill track without thumb")
}

data class SystemTone(val hue: Float, val sat: Float, val depth: Float = 0.5f) {
    fun encode(): String = "$hue,$sat,$depth"

    companion object {
        val Mustard = SystemTone(hue = 45f, sat = 0.45f, depth = 0.5f)

        fun decode(raw: String?): SystemTone? {
            if (raw.isNullOrBlank()) return null
            val p = raw.split(",")
            if (p.size !in 2..3) return null
            val h = p[0].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            val s = p[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            val d = if (p.size == 3) p[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0.5f else 0.5f
            return SystemTone(h.mod(360f), s.coerceIn(0.0f, 0.60f), d.coerceIn(0f, 1f))
        }
    }
}

@Immutable
data class LiquidGlassParams(
    val opacity: Float = 100f,
    val blur: Float = 100f,
    val tint: Float = 50f,
    val refractionHeight: Float = 100f,
    val refractionAmount: Float = 100f,
    val depthEffect: Boolean = false,
    val chromaticAberration: Boolean = true,
    val vibrancy: Boolean = true,
    val saturation: Float = 100f,
    val brightness: Float = 0f,
    val contrast: Float = 100f,
    val highlightStyle: Int = 0,
    val highlightStrength: Float = 100f,
    val highlightWidth: Float = 100f,
    val highlightBlur: Float = 100f
) {
    fun encode(): String = listOf(
        opacity, blur, tint, refractionHeight, refractionAmount,
        if (depthEffect) 1f else 0f, if (chromaticAberration) 1f else 0f, if (vibrancy) 1f else 0f,
        saturation, brightness, contrast, highlightStyle.toFloat(), highlightStrength, highlightWidth, highlightBlur
    ).joinToString(",")

    companion object {
        fun decode(raw: String?): LiquidGlassParams {
            val d = LiquidGlassParams()
            val v = raw?.split(",")?.mapNotNull { it.trim().toFloatOrNull() } ?: return d
            if (v.size != 15 || v.any { !it.isFinite() }) return d
            return LiquidGlassParams(
                opacity = v[0].coerceIn(0f, 100f),
                blur = v[1].coerceIn(0f, 200f),
                tint = v[2].coerceIn(0f, 100f),
                refractionHeight = v[3].coerceIn(0f, 200f),
                refractionAmount = v[4].coerceIn(0f, 200f),
                depthEffect = v[5] >= 0.5f,
                chromaticAberration = v[6] >= 0.5f,
                vibrancy = v[7] >= 0.5f,
                saturation = v[8].coerceIn(0f, 200f),
                brightness = v[9].coerceIn(-100f, 100f),
                contrast = v[10].coerceIn(0f, 200f),
                highlightStyle = v[11].toInt().coerceIn(0, 3),
                highlightStrength = v[12].coerceIn(0f, 200f),
                highlightWidth = v[13].coerceIn(0f, 200f),
                highlightBlur = v[14].coerceIn(0f, 200f)
            )
        }
    }
}

val LocalAppScale = compositionLocalOf { 75f }
val LocalPanelTransparency = compositionLocalOf { 85f }
val LocalLiquidGlass = compositionLocalOf { true }
val LocalLiquidGlassParams = compositionLocalOf { LiquidGlassParams() }
val LocalLiquidGlassControls = compositionLocalOf { true }
val LocalSeekbarStyle = compositionLocalOf { SeekbarStyle.THICK }
val LocalAmoledBlack = compositionLocalOf { false }
val LocalIsDesignDarkTheme = compositionLocalOf { false }
val LocalIsSystemFontEnabled = compositionLocalOf { false }
val LocalAppFontFamily = compositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
fun isDesignDarkTheme(): Boolean = LocalIsDesignDarkTheme.current

object AixenSurfaceStyle {
    var systemMode: Boolean by mutableStateOf(false)
    var liquidGlass: Boolean by mutableStateOf(true)
    var amoled: Boolean by mutableStateOf(false)
    var glassTransparency: Float by mutableStateOf(85f)
    var glassBlur: Float by mutableStateOf(100f)
    var highlightStyle: Int by mutableStateOf(0)
    var highlightStrength: Float by mutableStateOf(100f)
    var highlightWidth: Float by mutableStateOf(100f)
    var highlightBlur: Float by mutableStateOf(100f)
}

fun glassPanelColor(isDark: Boolean, glassBlurTransparency: Float = AixenSurfaceStyle.glassTransparency): Color {
    if (AixenSurfaceStyle.liquidGlass) return liquidGlassPanelFill(isDark, glassBlurTransparency)
    val factor = (glassBlurTransparency / 100f).coerceIn(0.10f, 1.0f)
    val alpha = (0.70f + 0.28f * factor).coerceIn(0.70f, 0.98f)
    if (AixenSurfaceStyle.systemMode && !isDark) return Neutral.F8FAFC.copy(alpha = alpha)
    return (if (isDark) Neutral.D1B2630 else Neutral.DAE3E9).copy(alpha = alpha)
}

@Composable
fun PanelScaled(content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val appScale = LocalAppScale.current
    val factor = (0.85f + 0.15f * ((appScale.coerceIn(1f, 100f) - 1f) / 99f)).coerceIn(0.85f, 1.00f)
    val scaled = remember(base.density, base.fontScale, factor) {
        Density(density = base.density * factor, fontScale = base.fontScale * factor)
    }
    CompositionLocalProvider(LocalDensity provides scaled, content = content)
}

val ThemeGradientPresets: List<List<Long>> = listOf(
    listOf(0xFF38BDF8, 0xFF8B5CF6, 0xFFEC4899),
    listOf(0xFFFF9A3C, 0xFFFF5E62, 0xFFC026D3),
    listOf(0xFF34D399, 0xFF06B6D4, 0xFF6366F1),
    listOf(0xFFF472B6, 0xFFA78BFA, 0xFF60A5FA),
    listOf(0xFFFACC15, 0xFFFB923C, 0xFFEF4444),
    listOf(0xFF22D3EE, 0xFF3B82F6, 0xFF8B5CF6),
    listOf(0xFF84CC16, 0xFF22C55E, 0xFF14B8A6),
    listOf(0xFFFB7185, 0xFFE879F9, 0xFF818CF8),
    listOf(0xFFFDE047, 0xFFF97316, 0xFFDC2626),
    listOf(0xFF2DD4BF, 0xFF38BDF8, 0xFFA78BFA)
)

/** Persistent Compose snapshot store for Aixen's Liquid Glass design system, theme, font, haptics and scale. */
object AixenDesignState {
    private const val PREF_NAME = "aixen_design_prefs"
    private var appContext: Context? = null

    var appScale by mutableFloatStateOf(75f)
        private set
    var glassBlurTransparency by mutableFloatStateOf(85f)
        private set
    var systemTone by mutableStateOf<SystemTone?>(null)
        private set
    var appTheme by mutableStateOf(AppThemeVariant.DYNAMIC)
        private set
    var customThemeGradients by mutableStateOf<Map<String, List<Long>>>(emptyMap())
        private set
    var amoledBlackMode by mutableStateOf(false)
        private set
    var liquidGlassMode by mutableStateOf(true)
        private set
    var liquidGlassParams by mutableStateOf(LiquidGlassParams())
        private set
    var liquidGlassControls by mutableStateOf(true)
        private set
    var seekbarStyle by mutableStateOf(SeekbarStyle.THICK)
        private set
    var useSystemFont by mutableStateOf(false)
        private set
    var hapticFeedback by mutableStateOf(true)
        private set

    private fun prefs(): SharedPreferences? =
        appContext?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val p = app.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        appScale = p.getFloat("app_scale", 75f).coerceIn(1f, 100f)
        glassBlurTransparency = p.getFloat("glass_transparency", 85f).coerceIn(10f, 100f)
        systemTone = SystemTone.decode(p.getString("system_tone", null))
        appTheme = try {
            AppThemeVariant.valueOf(p.getString("app_theme", AppThemeVariant.DYNAMIC.name) ?: AppThemeVariant.DYNAMIC.name)
        } catch (_: Throwable) {
            AppThemeVariant.DYNAMIC
        }
        customThemeGradients = decodeCustomThemeGradients(p.getString("custom_gradients", null))
        amoledBlackMode = p.getBoolean("amoled_black", false)
        liquidGlassMode = p.getBoolean("liquid_glass", true)
        liquidGlassParams = LiquidGlassParams.decode(p.getString("liquid_glass_params", null))
        liquidGlassControls = p.getBoolean("liquid_glass_controls", true)
        seekbarStyle = try {
            SeekbarStyle.valueOf(p.getString("seekbar_style", SeekbarStyle.THICK.name) ?: SeekbarStyle.THICK.name)
        } catch (_: Throwable) {
            SeekbarStyle.THICK
        }
        useSystemFont = p.getBoolean("use_system_font", false)
        hapticFeedback = p.getBoolean("haptic_feedback", true)
        AppHaptics.isEnabled = hapticFeedback
    }

    val activeGradientHex: List<Long>
        get() = customThemeGradients[appTheme.id]?.takeIf { it.size in 2..3 } ?: appTheme.gradientHex

    fun updateAppScale(value: Float) {
        val v = value.coerceIn(1f, 100f)
        appScale = v
        prefs()?.edit()?.putFloat("app_scale", v)?.apply()
    }

    fun updateGlassBlurTransparency(value: Float) {
        val v = value.coerceIn(10f, 100f)
        glassBlurTransparency = v
        prefs()?.edit()?.putFloat("glass_transparency", v)?.apply()
    }

    fun updateSystemTone(tone: SystemTone?) {
        systemTone = tone
        prefs()?.edit()?.putString("system_tone", tone?.encode() ?: "")?.apply()
    }

    fun updateAppTheme(variant: AppThemeVariant) {
        appTheme = variant
        prefs()?.edit()?.putString("app_theme", variant.name)?.apply()
    }

    fun updateCustomThemeGradient(themeId: String, colors: List<Long>?) {
        val next = customThemeGradients.toMutableMap()
        if (colors == null) next.remove(themeId) else next[themeId] = colors
        customThemeGradients = next
        prefs()?.edit()?.putString("custom_gradients", encodeCustomThemeGradients(next))?.apply()
    }

    fun updateAmoledBlackMode(enabled: Boolean) {
        amoledBlackMode = enabled
        prefs()?.edit()?.putBoolean("amoled_black", enabled)?.apply()
    }

    fun updateLiquidGlassMode(enabled: Boolean) {
        liquidGlassMode = enabled
        prefs()?.edit()?.putBoolean("liquid_glass", enabled)?.apply()
    }

    fun updateLiquidGlassParams(params: LiquidGlassParams) {
        liquidGlassParams = params
        prefs()?.edit()?.putString("liquid_glass_params", params.encode())?.apply()
    }

    fun updateLiquidGlassControls(enabled: Boolean) {
        liquidGlassControls = enabled
        prefs()?.edit()?.putBoolean("liquid_glass_controls", enabled)?.apply()
    }

    fun updateSeekbarStyle(style: SeekbarStyle) {
        seekbarStyle = style
        prefs()?.edit()?.putString("seekbar_style", style.name)?.apply()
    }

    fun updateUseSystemFont(enabled: Boolean) {
        useSystemFont = enabled
        prefs()?.edit()?.putBoolean("use_system_font", enabled)?.apply()
    }

    fun updateHapticFeedback(enabled: Boolean) {
        hapticFeedback = enabled
        AppHaptics.isEnabled = enabled
        prefs()?.edit()?.putBoolean("haptic_feedback", enabled)?.apply()
    }
}
