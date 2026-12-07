package ai.antigem.theme

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.database.ContentObserver
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import ai.antigem.design.AccentMid
import ai.antigem.design.AccentPink
import ai.antigem.design.AccentSkyBlue
import ai.antigem.design.AccentSkyBlueStrong
import ai.antigem.design.AixenDesignState
import ai.antigem.design.AixenSurfaceStyle
import ai.antigem.design.AmoledBlackBackground
import ai.antigem.design.AmoledBlackBorder
import ai.antigem.design.AmoledBlackSurface
import ai.antigem.design.AppThemeVariant
import ai.antigem.design.DarkBackgroundEnd
import ai.antigem.design.DarkBackgroundStart
import ai.antigem.design.DarkGlassBorder
import ai.antigem.design.DarkGlassSurface
import ai.antigem.design.DarkTextPrimary
import ai.antigem.design.DesignThemeMode
import ai.antigem.design.LightBackgroundEnd
import ai.antigem.design.LightBackgroundStart
import ai.antigem.design.LightGlassBorder
import ai.antigem.design.LightGlassSurface
import ai.antigem.design.LightTextPrimary
import ai.antigem.design.LocalAmoledBlack
import ai.antigem.design.LocalAppFontFamily
import ai.antigem.design.LocalAppScale
import ai.antigem.design.LocalIsDesignDarkTheme
import ai.antigem.design.LocalIsSystemFontEnabled
import ai.antigem.design.LocalLiquidGlass
import ai.antigem.design.LocalLiquidGlassControls
import ai.antigem.design.LocalLiquidGlassParams
import ai.antigem.design.LocalPanelTransparency
import ai.antigem.design.LocalSeekbarStyle
import ai.antigem.design.SystemDynamic
import ai.antigem.design.SystemTone
import ai.antigem.design.SystemTonePalette
import ai.antigem.design.updateAccentGradient

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun isAppInDarkTheme(): Boolean = LocalIsDarkTheme.current

@Composable
fun isSystemInDarkThemeRobust(): Boolean {
    val context = LocalContext.current
    val composeIsDark = isSystemInDarkTheme()

    var secureNightMode by remember {
        mutableIntStateOf(
            try {
                Settings.Secure.getInt(context.contentResolver, "ui_night_mode", -1)
            } catch (e: Exception) {
                -1
            }
        )
    }

    DisposableEffect(context) {
        val uri = Settings.Secure.getUriFor("ui_night_mode")
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                try {
                    secureNightMode = Settings.Secure.getInt(context.contentResolver, "ui_night_mode", -1)
                } catch (_: Exception) {
                }
            }
        }
        try {
            context.contentResolver.registerContentObserver(uri, false, observer)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {
            }
        }
    }

    val uiModeManager = remember(context) {
        context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    }
    val isMgrDark = uiModeManager?.nightMode == UiModeManager.MODE_NIGHT_YES

    return when {
        secureNightMode == 2 -> true
        secureNightMode == 1 -> false
        isMgrDark -> true
        else -> composeIsDark
    }
}

private fun mixToneHex(base: Long, tone: Long, amount: Float): Long {
    fun ch(shift: Int): Long {
        val b = ((base shr shift) and 0xFF).toFloat()
        val t = ((tone shr shift) and 0xFF).toFloat()
        return (b + (t - b) * amount).toInt().coerceIn(0, 255).toLong()
    }
    return 0xFF000000L or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

@Composable
fun GeminiTheme(
    darkTheme: Boolean = isSystemInDarkThemeRobust(),
    themeMode: String? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val modeEnum = remember(themeMode, darkTheme) {
        val raw = themeMode ?: runCatching { ThemeManager.mode() }.getOrNull()
        when (raw?.uppercase()) {
            "LIGHT" -> DesignThemeMode.LIGHT
            "DARK" -> DesignThemeMode.DARK
            "SYSTEM" -> DesignThemeMode.SYSTEM
            else -> if (darkTheme) DesignThemeMode.DARK else DesignThemeMode.LIGHT
        }
    }
    val systemTone = AixenDesignState.systemTone
    val amoledBlackMode = AixenDesignState.amoledBlackMode
    val liquidGlassMode = AixenDesignState.liquidGlassMode
    val liquidGlassParams = AixenDesignState.liquidGlassParams
    val liquidGlassControls = AixenDesignState.liquidGlassControls
    val seekbarStyle = AixenDesignState.seekbarStyle
    val useSystemFont = AixenDesignState.useSystemFont
    val appScale = AixenDesignState.appScale
    val glassBlurTransparency = AixenDesignState.glassBlurTransparency
    val appTheme = AixenDesignState.appTheme
    val gradientHex = AixenDesignState.activeGradientHex

    val effectiveAmoled = amoledBlackMode && darkTheme
    val systemMode = modeEnum == DesignThemeMode.SYSTEM

    val dynamicSchemes = remember(modeEnum, configuration, systemTone) {
        if (modeEnum != DesignThemeMode.SYSTEM) {
            null
        } else if (systemTone != null) {
            SystemTonePalette.scheme(null, systemTone, false) to SystemTonePalette.scheme(null, systemTone, true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val l = dynamicLightColorScheme(context)
                val d = dynamicDarkColorScheme(context)
                val tone = SystemTonePalette.toneOf(l.primary)
                SystemTonePalette.scheme(l, tone, false) to SystemTonePalette.scheme(d, tone, true)
            } catch (_: Throwable) {
                null
            }
        } else {
            val t = SystemTone.Mustard
            SystemTonePalette.scheme(null, t, false) to SystemTonePalette.scheme(null, t, true)
        }
    }

    SystemDynamic.light = dynamicSchemes?.first
    SystemDynamic.dark = if (effectiveAmoled) null else dynamicSchemes?.second

    val gradientColorList = gradientHex.map { Color(it) }
    val primaryColor = gradientColorList.first()
    val secondaryColor = gradientColorList.last()
    val midColor = if (gradientColorList.size >= 3) gradientColorList[gradientColorList.size / 2]
        else if (gradientHex == AppThemeVariant.DYNAMIC.gradientHex) Color(0xFF6366F1)
        else lerp(primaryColor, secondaryColor, 0.5f)

    AccentSkyBlue = primaryColor
    AccentPink = secondaryColor
    AccentSkyBlueStrong = if (gradientHex == AppThemeVariant.DYNAMIC.gradientHex) Color(0xFF0284C7)
        else lerp(primaryColor, Color.Black, 0.30f)
    AccentMid = midColor
    updateAccentGradient(gradientColorList)

    val isCustomGradient = gradientHex != appTheme.gradientHex
    val toneHex = if (gradientHex.size >= 3) gradientHex[1] else mixToneHex(gradientHex.first(), gradientHex.last(), 0.5f)
    val lightBg = if (isCustomGradient) Color(mixToneHex(0xFFF8FAFC, toneHex, 0.08f)) else Color(0xFFF1F5F9)
    val lightCard = if (isCustomGradient) Color(mixToneHex(0xFFFFFFFF, toneHex, 0.12f)) else Color(0xFFFFFFFF)
    val lightBorder = if (isCustomGradient) Color(mixToneHex(0xFFE2E8F0, toneHex, 0.25f)) else Color(0xFFE2E8F0)
    val darkBg = if (isCustomGradient) Color(mixToneHex(0xFF090D16, toneHex, 0.12f)) else Color(0xFF090D16)
    val darkCard = if (isCustomGradient) Color(mixToneHex(0xFF111827, toneHex, 0.16f)) else Color(0xFF111827)
    val darkBorder = if (isCustomGradient) Color(mixToneHex(0xFF1F2937, toneHex, 0.30f)) else Color(0xFF1F2937)

    LightBackgroundStart = lightBg
    LightBackgroundEnd = lightBg
    LightGlassSurface = if (systemMode) Color.White else Color(0xFFDAE3E9)
    LightGlassBorder = if (systemMode) Color(0xFFDAE3E9) else Color.White

    if (AixenSurfaceStyle.systemMode != systemMode) AixenSurfaceStyle.systemMode = systemMode
    if (AixenSurfaceStyle.liquidGlass != liquidGlassMode) AixenSurfaceStyle.liquidGlass = liquidGlassMode
    AixenSurfaceStyle.let { st ->
        if (st.glassBlur != liquidGlassParams.blur) st.glassBlur = liquidGlassParams.blur
        if (st.highlightStyle != liquidGlassParams.highlightStyle) st.highlightStyle = liquidGlassParams.highlightStyle
        if (st.highlightStrength != liquidGlassParams.highlightStrength) st.highlightStrength = liquidGlassParams.highlightStrength
        if (st.highlightWidth != liquidGlassParams.highlightWidth) st.highlightWidth = liquidGlassParams.highlightWidth
        if (st.highlightBlur != liquidGlassParams.highlightBlur) st.highlightBlur = liquidGlassParams.highlightBlur
    }
    if (AixenSurfaceStyle.glassTransparency != glassBlurTransparency) AixenSurfaceStyle.glassTransparency = glassBlurTransparency
    if (AixenSurfaceStyle.amoled != effectiveAmoled) AixenSurfaceStyle.amoled = effectiveAmoled

    if (effectiveAmoled) {
        DarkBackgroundStart = AmoledBlackBackground
        DarkBackgroundEnd = AmoledBlackBackground
        DarkGlassSurface = AmoledBlackSurface
        DarkGlassBorder = AmoledBlackBorder
    } else {
        DarkBackgroundStart = darkBg
        DarkBackgroundEnd = darkBg
        DarkGlassSurface = if (!systemMode) Color(0xFF22303B) else darkCard
        DarkGlassBorder = darkBorder
    }

    dynamicSchemes?.let { (dl, dd) ->
        LightBackgroundStart = dl.surface
        LightBackgroundEnd = dl.surface
        LightGlassSurface = dl.surfaceContainerLow
        LightGlassBorder = dl.outlineVariant
        if (!effectiveAmoled) {
            DarkBackgroundStart = dd.surface
            DarkBackgroundEnd = dd.surface
            DarkGlassSurface = dd.surfaceContainerHigh
            DarkGlassBorder = dd.outlineVariant
        }
    }

    val activeDynamicScheme = when {
        dynamicSchemes == null -> null
        darkTheme -> if (effectiveAmoled) null else dynamicSchemes.second
        else -> dynamicSchemes.first
    }

    val colorScheme: ColorScheme = if (activeDynamicScheme != null) {
        activeDynamicScheme.copy(
            primary = primaryColor,
            secondary = secondaryColor,
            tertiary = midColor,
            onPrimary = Color.White,
            onSecondary = Color.White,
            surfaceTint = Color.Transparent
        )
    } else if (darkTheme) {
        if (effectiveAmoled) {
            darkColorScheme(
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = midColor,
                background = AmoledBlackBackground,
                surface = AmoledBlackSurface,
                surfaceVariant = Color(0xFF141820),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF080A0F),
                surfaceContainer = Color(0xFF0F131A),
                surfaceContainerHigh = Color(0xFF171C26),
                surfaceContainerHighest = Color(0xFF1F2633),
                outline = Color(0xFF334155),
                outlineVariant = AmoledBlackBorder,
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White,
                onSurfaceVariant = Color(0xFF94A3B8),
                surfaceTint = Color.Transparent
            )
        } else {
            darkColorScheme(
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = midColor,
                background = darkBg,
                surface = darkCard,
                surfaceVariant = Color(0xFF1B2630),
                surfaceContainerLowest = Color(0xFF090D16),
                surfaceContainerLow = darkCard,
                surfaceContainer = Color(0xFF16202C),
                surfaceContainerHigh = Color(0xFF1E293B),
                surfaceContainerHighest = Color(0xFF273548),
                outline = Color(0xFF475569),
                outlineVariant = darkBorder,
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = DarkTextPrimary,
                onSurface = DarkTextPrimary,
                onSurfaceVariant = Color(0xFF94A3B8),
                surfaceTint = Color.Transparent
            )
        }
    } else {
        lightColorScheme(
            primary = primaryColor,
            secondary = secondaryColor,
            tertiary = midColor,
            background = lightBg,
            surface = lightCard,
            surfaceVariant = Color(0xFFE2E8F0),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFEAEFF5),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            outline = Color(0xFF94A3B8),
            outlineVariant = lightBorder,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = LightTextPrimary,
            onSurface = LightTextPrimary,
            onSurfaceVariant = Color(0xFF64748B),
            surfaceTint = Color.Transparent
        )
    }

    ThemeManager.setEffectiveDark(darkTheme)
    val baseMap = remember(darkTheme) { ThemeManager.baseTokenMap(darkTheme) }
    val tokenMap = remember(darkTheme, colorScheme, primaryColor, secondaryColor, midColor, effectiveAmoled) {
        val m = LinkedHashMap<String, Long>(baseMap)
        fun put(k: String, c: Color) { m[k] = c.toArgb().toLong() and 0xFFFFFFFFL }
        put("primary", primaryColor)
        put("secondary", secondaryColor)
        put("tertiary", midColor)
        put("background", colorScheme.background)
        put("surface", colorScheme.surface)
        put("on_background", colorScheme.onBackground)
        put("on_surface", colorScheme.onSurface)
        put("card", if (effectiveAmoled) Color(0xFF0E1117) else colorScheme.surfaceContainerLow)
        put("text_secondary", colorScheme.onSurfaceVariant)
        put("border", colorScheme.outlineVariant)
        put("fill", if (darkTheme) Color(0xFF1A2332) else Color(0xFFEDF2F7))
        put("user_bubble", if (darkTheme) Color(0xFF1A2536) else Color(0xFFE5EDF5))
        put("thinking_bg", if (darkTheme) Color(0xFF131B26) else Color(0xFFF2F6FA))
        // Keep code blocks, editor, and terminal crisp & highly readable
        put("code_bg", if (effectiveAmoled) Color(0xFF0A0D12) else Color(0xFF131922))
        put("code_text", Color(0xFFF1F5F9))
        put("accent_alt", midColor)
        put("accent_pink", secondaryColor)
        put("info", primaryColor)
        m
    }
    val themeColors = remember(colorScheme, tokenMap) { ThemeColors(colorScheme, tokenMap) }
    ThemeManager.setDesignOverride(themeColors)
    SideEffect { ThemeTerminal.apply(themeColors) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        if (activity != null && activity !is ai.antigem.ui.bubble.FloatingChatActivity) {
            SideEffect {
                val window = activity.window
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                window.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val currentDensity = LocalDensity.current
    val scaleFactor = (0.85f + 0.15f * ((appScale.coerceIn(1f, 100f) - 1f) / 99f)).coerceIn(0.85f, 1.00f)
    val scaledDensity = remember(currentDensity.density, currentDensity.fontScale, scaleFactor) {
        Density(
            density = currentDensity.density * scaleFactor,
            fontScale = currentDensity.fontScale * scaleFactor
        )
    }

    val languageVersion = ai.antigem.i18n.LanguageManager.version
    val rtl = ai.antigem.i18n.LanguageManager.isRtl
    val platformClipboard = androidx.compose.ui.platform.LocalClipboard.current
    val safeClipboard = remember(context, platformClipboard) {
        if (platformClipboard is ai.antigem.data.clipboard.SafeComposeClipboard) platformClipboard
        else ai.antigem.data.clipboard.SafeComposeClipboard(context, platformClipboard)
    }

    val typography = remember(useSystemFont) { createAixenTypography(useSystemFont) }
    val appFontFamily = remember(useSystemFont) { getAppFontFamily(useSystemFont) }
    val defaultTextStyle = LocalTextStyle.current.copy(fontFamily = appFontFamily)

    val provided = buildList {
        add(LocalDensity provides scaledDensity)
        add(LocalAppScale provides appScale)
        add(LocalPanelTransparency provides glassBlurTransparency)
        add(LocalLiquidGlass provides liquidGlassMode)
        add(LocalLiquidGlassParams provides liquidGlassParams)
        add(LocalLiquidGlassControls provides (liquidGlassMode && liquidGlassControls))
        add(LocalSeekbarStyle provides seekbarStyle)
        add(LocalAmoledBlack provides effectiveAmoled)
        add(LocalIsDesignDarkTheme provides darkTheme)
        add(LocalIsDarkTheme provides darkTheme)
        add(LocalIsSystemFontEnabled provides useSystemFont)
        add(LocalAppFontFamily provides appFontFamily)
        add(LocalTextStyle provides defaultTextStyle)
        add(ai.antigem.i18n.LocalLanguageVersion provides languageVersion)
        add(androidx.compose.ui.platform.LocalClipboard provides safeClipboard)
        if (rtl) add(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl)
    }.toTypedArray()

    CompositionLocalProvider(*provided) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
