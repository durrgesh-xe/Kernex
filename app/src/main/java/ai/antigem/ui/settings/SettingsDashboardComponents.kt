package ai.antigem.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import ai.antigem.design.AccentGradient
import ai.antigem.design.AccentPink
import ai.antigem.design.AccentSkyBlue
import ai.antigem.design.AccentSkyBlueStrong
import ai.antigem.design.AixenDesignState
import ai.antigem.design.AixenSlider
import ai.antigem.design.AixenSwitchRow
import ai.antigem.design.AppThemeVariant
import ai.antigem.design.BackgroundAnimationSettingsSection
import ai.antigem.design.DarkTextPrimary
import ai.antigem.design.DarkTextSecondary
import ai.antigem.design.LightTextPrimary
import ai.antigem.design.LightTextSecondary
import ai.antigem.design.LiquidGlassParams
import ai.antigem.design.LiquidGlassPreview
import ai.antigem.design.LocalLiquidGlass
import ai.antigem.design.Neutral
import ai.antigem.design.SettingsShineSpinIcon
import ai.antigem.design.SystemTonePanel
import ai.antigem.design.ThemeGradientEditorPanel
import ai.antigem.design.ThemeGradientPresets
import ai.antigem.design.ThemePresetPreview
import ai.antigem.design.bounceClick
import ai.antigem.design.liquidGlassEdge
import ai.antigem.design.liquidGlassOr
import ai.antigem.design.liquidGlassSheenBrush
import kotlin.math.roundToInt

internal data class DashboardTabSpec(
    val section: SettingsSection,
    val label: String,
    val iconRes: Int
)

internal fun topDashboardTabOf(section: SettingsSection): SettingsSection {
    if (section == SettingsSection.THEMES || section == SettingsSection.MAIN) return SettingsSection.APPEARANCE
    var cur = section
    var guard = 0
    while (cur.parent != SettingsSection.MAIN && guard++ < 8) {
        cur = cur.parent
    }
    return cur
}

internal fun iconForSection(section: SettingsSection): Int = when (topDashboardTabOf(section)) {
    SettingsSection.APPEARANCE -> R.drawable.sicon_palette
    SettingsSection.LANGUAGE -> R.drawable.sicon_translate
    SettingsSection.PETS -> R.drawable.sicon_paw
    SettingsSection.HOME_SCREEN -> R.drawable.sicon_widgets
    SettingsSection.FILE_PICKER -> R.drawable.sicon_folder_shared
    SettingsSection.STEM_RENDERING -> R.drawable.sicon_science
    SettingsSection.SERVERS -> R.drawable.sicon_server
    SettingsSection.CONNECT_PC -> R.drawable.sicon_computer
    SettingsSection.AGENTS -> R.drawable.sicon_robot
    SettingsSection.ANTIGRAVITY -> R.drawable.sicon_rocket
    SettingsSection.CLAUDE -> R.drawable.sicon_sparkles
    SettingsSection.OPENCODE -> R.drawable.sicon_code
    SettingsSection.CODEX -> R.drawable.sicon_terminal
    SettingsSection.DSH -> R.drawable.sicon_terminal
    SettingsSection.LOCAL -> R.drawable.sicon_cpu
    SettingsSection.TEAMS -> R.drawable.sicon_groups
    SettingsSection.JARVIS -> R.drawable.sicon_voice_over
    SettingsSection.WEBVIEW_EXTENSIONS -> R.drawable.sicon_extension
    SettingsSection.SLASH_COMMANDS -> R.drawable.sicon_bolt
    SettingsSection.PROJECT_CHECKPOINTS -> R.drawable.sicon_history
    SettingsSection.TERMINAL -> R.drawable.sicon_terminal
    SettingsSection.GITHUB -> R.drawable.sicon_account_tree
    SettingsSection.ADB_CONNECT -> R.drawable.sicon_smartphone
    SettingsSection.ANDROID_AUTOMATION -> R.drawable.sicon_smartphone
    SettingsSection.NETWORK_INTERCEPTOR -> R.drawable.sicon_network_check
    SettingsSection.REA -> R.drawable.sicon_bug
    SettingsSection.ANDROID_DEV -> R.drawable.sicon_android
    SettingsSection.TERMUX_SUPPORT -> R.drawable.sicon_cable
    SettingsSection.X11_DESKTOP -> R.drawable.sicon_desktop
    SettingsSection.UTILITIES -> R.drawable.sicon_handyman
    SettingsSection.DIAGNOSTICS -> R.drawable.sicon_speed
    SettingsSection.BACKUPS -> R.drawable.sicon_backup
    SettingsSection.DATA_PROTECTION -> R.drawable.sicon_shield
    SettingsSection.UPDATES -> R.drawable.sicon_system_update
    SettingsSection.TROUBLESHOOT -> R.drawable.sicon_health
    SettingsSection.ABOUT -> R.drawable.sicon_info
    else -> R.drawable.sicon_settings
}

internal fun buildDashboardTabs(
    enabledAgents: Set<ai.antigem.domain.model.AgentKind>,
    hasClaude: Boolean,
    hasOpenCode: Boolean,
    hasCodex: Boolean,
    hasDsh: Boolean,
    isLocalToolsInstalled: Boolean,
    pcConnectEnabled: Boolean,
    chrootRunsPhone: Boolean
): List<DashboardTabSpec> = buildList {
    fun addTab(section: SettingsSection, label: String = section.title) {
        add(DashboardTabSpec(section, label, iconForSection(section)))
    }
    addTab(SettingsSection.APPEARANCE, "Appearance")
    addTab(SettingsSection.LANGUAGE)
    addTab(SettingsSection.PETS)
    addTab(SettingsSection.HOME_SCREEN)
    addTab(SettingsSection.FILE_PICKER)
    addTab(SettingsSection.STEM_RENDERING)
    addTab(SettingsSection.SERVERS)
    if (pcConnectEnabled) addTab(SettingsSection.CONNECT_PC)
    addTab(SettingsSection.AGENTS)
    if (ai.antigem.domain.model.AgentKind.AGY in enabledAgents) addTab(SettingsSection.ANTIGRAVITY)
    if (hasClaude && ai.antigem.domain.model.AgentKind.CLAUDE in enabledAgents) addTab(SettingsSection.CLAUDE)
    if (hasOpenCode && ai.antigem.domain.model.AgentKind.OPENCODE in enabledAgents) addTab(SettingsSection.OPENCODE)
    if (hasCodex && ai.antigem.domain.model.AgentKind.CODEX in enabledAgents) addTab(SettingsSection.CODEX)
    if (hasDsh && ai.antigem.domain.model.AgentKind.DSH in enabledAgents) addTab(SettingsSection.DSH)
    if (ai.antigem.domain.model.AgentKind.LOCAL in enabledAgents) addTab(SettingsSection.LOCAL)
    addTab(SettingsSection.TEAMS)
    addTab(SettingsSection.JARVIS)
    addTab(SettingsSection.WEBVIEW_EXTENSIONS)
    addTab(SettingsSection.SLASH_COMMANDS)
    addTab(SettingsSection.PROJECT_CHECKPOINTS)
    addTab(SettingsSection.TERMINAL)
    addTab(SettingsSection.GITHUB)
    addTab(SettingsSection.ADB_CONNECT)
    addTab(SettingsSection.ANDROID_AUTOMATION)
    addTab(SettingsSection.NETWORK_INTERCEPTOR)
    addTab(SettingsSection.REA)
    if (ai.antigem.BuildConfig.TARGET_ABI != "x86_64") addTab(SettingsSection.ANDROID_DEV)
    if (chrootRunsPhone) addTab(SettingsSection.X11_DESKTOP) else addTab(SettingsSection.TERMUX_SUPPORT)
    addTab(SettingsSection.DIAGNOSTICS)
    if (isLocalToolsInstalled && !ai.antigem.data.preferences.AuthPreferences.currentRemoteMode) {
        addTab(SettingsSection.BACKUPS)
    }
    addTab(SettingsSection.DATA_PROTECTION)
    addTab(SettingsSection.UPDATES)
    addTab(SettingsSection.TROUBLESHOOT)
    addTab(SettingsSection.ABOUT)
}

@Composable
internal fun SettingsDashboardHandle(modifier: Modifier = Modifier, isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .then(modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isDark) Color(0x80FFFFFF) else Color(0x99475569))
        )
    }
}

@Composable
internal fun SettingsDashboardHeader(
    isDark: Boolean,
    primaryText: Color,
    borderColor: Color,
    doneLabel: String,
    onSearch: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var iconSpinKey by remember { mutableIntStateOf(0) }
        SettingsShineSpinIcon(
            spinKey = iconSpinKey,
            iconSize = 30.dp,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { iconSpinKey++ }
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Settings Dashboard",
            modifier = Modifier.weight(1f),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            letterSpacing = (-0.3).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        val searchShape = CircleShape
        Box(
            modifier = Modifier
                .size(32.dp)
                .liquidGlassOr(searchShape, isDark, backdropBlur = false) {
                    clip(searchShape)
                        .background(if (isDark) Color(0x26FFFFFF) else Color(0x14000000))
                        .border(1.dp, borderColor, searchShape)
                }
                .bounceClick(onClick = onSearch),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.sicon_search),
                contentDescription = "Search settings",
                tint = primaryText,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AccentGradient)
                .then(if (LocalLiquidGlass.current) Modifier.background(liquidGlassSheenBrush(isDark)) else Modifier)
                .bounceClick(onClick = onDone)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = doneLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun DashboardTabRow(
    tabs: List<DashboardTabSpec>,
    selectedSection: SettingsSection,
    isDark: Boolean,
    primaryText: Color,
    secondaryText: Color,
    borderColor: Color,
    onSelect: (SettingsSection) -> Unit
) {
    val activeTop = topDashboardTabOf(selectedSection)
    val listState = rememberLazyListState()
    LaunchedEffect(activeTop, tabs.size) {
        val index = tabs.indexOfFirst { it.section == activeTop }
        if (index >= 0) {
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
            val fullyVisible = item != null &&
                item.offset >= info.viewportStartOffset &&
                item.offset + item.size <= info.viewportEndOffset
            if (!fullyVisible) listState.animateScrollToItem((index - 1).coerceAtLeast(0))
        }
    }
    val idleBg = if (isDark) Color(0x26FFFFFF) else Color(0x14000000)
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(tabs, key = { it.section.name }) { tab ->
            val isSelected = tab.section == activeTop
            val shape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .then(
                        if (isSelected) {
                            Modifier
                                .clip(shape)
                                .background(AccentGradient)
                                .then(if (LocalLiquidGlass.current) Modifier.background(liquidGlassSheenBrush(isDark)) else Modifier)
                                .liquidGlassEdge(shape, isDark)
                        } else {
                            Modifier.liquidGlassOr(shape, isDark, backdropBlur = false) {
                                clip(shape).background(idleBg).border(1.dp, borderColor, shape)
                            }
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(tab.section) }
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(tab.iconRes),
                    contentDescription = null,
                    tint = if (isSelected) Color.White else secondaryText,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) Color.White else primaryText,
                    maxLines = 1
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(1.5.dp)
            .background(borderColor)
    )
}

@Composable
internal fun DashboardPageTitleBanner(
    section: SettingsSection,
    titleOverride: String? = null,
    canGoBack: Boolean,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val displayTitle = titleOverride ?: if (section == SettingsSection.APPEARANCE) "Appearance & Themes" else section.title
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .clip(shape)
            .background(AccentGradient)
            .then(if (LocalLiquidGlass.current) Modifier.background(liquidGlassSheenBrush(isDark)) else Modifier)
            .liquidGlassEdge(shape, isDark)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canGoBack) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .bounceClick(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.sicon_arrow_back),
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f))
                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconForSection(section)),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = displayTitle,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun AppearanceDesignControlsBlock(
    themeMode: String,
    isDark: Boolean,
    dashCardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onSetThemeMode: (String) -> Unit
) {
    val context = LocalContext.current
    val segmentedBg = if (isDark) Color(0x33FFFFFF) else Color(0x1A000000)

    Column(modifier = Modifier.fillMaxWidth()) {
        // SECTION 1: APP THEME PREVIEW CARDS (follow selected Light/Dark/System mode!)
        Text(
            text = "APP THEME",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = secondaryText,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        var editingThemeId by remember { mutableStateOf<String?>(null) }
        val presetTheme = AppThemeVariant.DYNAMIC
        val themePrefs = remember(context) { context.getSharedPreferences("aixen_theme_preview", android.content.Context.MODE_PRIVATE) }
        fun loadOwn(): List<Long> = themePrefs.getString("own_gradient", null)
            ?.split(",")?.mapNotNull { it.trim().toLongOrNull() }?.takeIf { it.size in 2..3 }
            ?: presetTheme.gradientHex
        var ownGradient by remember { mutableStateOf(loadOwn()) }
        val applied = AixenDesignState.activeGradientHex

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemePresetPreview(
                colors = ownGradient.map { Color(it) },
                isDark = isDark,
                isSelected = ownGradient == applied,
                borderColor = borderColor,
                onClick = {
                    AixenDesignState.updateAppTheme(presetTheme)
                    AixenDesignState.updateCustomThemeGradient(presetTheme.id, ownGradient)
                },
                onDoubleTap = {
                    AixenDesignState.updateAppTheme(presetTheme)
                    AixenDesignState.updateCustomThemeGradient(presetTheme.id, ownGradient)
                    editingThemeId = presetTheme.id
                },
                modifier = Modifier.width(104.dp)
            )
            ThemeGradientPresets.forEach { preset ->
                ThemePresetPreview(
                    colors = preset.map { Color(it) },
                    isDark = isDark,
                    isSelected = preset == applied && preset != ownGradient,
                    borderColor = borderColor,
                    onClick = {
                        AixenDesignState.updateAppTheme(presetTheme)
                        AixenDesignState.updateCustomThemeGradient(presetTheme.id, preset)
                    },
                    modifier = Modifier.width(104.dp)
                )
            }
        }

        AnimatedVisibility(visible = editingThemeId != null) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                ThemeGradientEditorPanel(
                    theme = presetTheme,
                    currentHex = ownGradient,
                    cardBg = dashCardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onCancel = { editingThemeId = null },
                    onDone = { colors ->
                        if (colors == null) {
                            ownGradient = presetTheme.gradientHex
                            themePrefs.edit().remove("own_gradient").apply()
                        } else {
                            ownGradient = colors
                            themePrefs.edit().putString("own_gradient", colors.joinToString(",")).apply()
                        }
                        AixenDesignState.updateAppTheme(presetTheme)
                        AixenDesignState.updateCustomThemeGradient(presetTheme.id, colors)
                        editingThemeId = null
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 2: INTERFACE APPEARANCE (Light Mode / Dark Mode / System + double-tap circle picker)
        Text(
            text = "INTERFACE APPEARANCE",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = secondaryText,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        var showSystemTonePicker by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(segmentedBg)
                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                .padding(4.dp)
        ) {
            val modes = listOf(
                Triple("LIGHT", "Light Mode", R.drawable.sicon_sun),
                Triple("DARK", "Dark Mode", R.drawable.sicon_moon),
                Triple("SYSTEM", "System", R.drawable.sicon_smartphone)
            )
            modes.forEach { (modeKey, label, iconRes) ->
                val isSelected = themeMode.equals(modeKey, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) AccentGradient else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                        .then(
                            if (modeKey == "SYSTEM") {
                                Modifier.pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { onSetThemeMode(modeKey) },
                                        onDoubleTap = {
                                            onSetThemeMode(modeKey)
                                            showSystemTonePicker = true
                                        }
                                    )
                                }
                            } else {
                                Modifier.clickable { onSetThemeMode(modeKey) }
                            }
                        )
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = if (isSelected) Color.White else secondaryText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else secondaryText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSystemTonePicker,
            enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                SystemTonePanel(
                    initial = AixenDesignState.systemTone,
                    cardBg = dashCardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onApply = { AixenDesignState.updateSystemTone(it) },
                    onUseWallpaper = { AixenDesignState.updateSystemTone(null) },
                    onClose = { showSystemTonePicker = false }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 3: DISPLAY & FEEL (AMOLED Black Mode, Use System Font, Haptic Feedback)
        Text(
            text = "DISPLAY & FEEL",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = secondaryText,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(dashCardBg)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column {
                val isAmoledAvailable = !themeMode.equals("LIGHT", ignoreCase = true)
                AixenSwitchRow(
                    title = "AMOLED Black Mode",
                    description = if (isAmoledAvailable) "Pure pitch-black (#000000) background for OLED power saving" else "Available in Dark or System mode",
                    checked = AixenDesignState.amoledBlackMode,
                    enabled = isAmoledAvailable,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { AixenDesignState.updateAmoledBlackMode(it) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = borderColor)
                Spacer(modifier = Modifier.height(10.dp))
                AixenSwitchRow(
                    title = "Use System Font",
                    description = "Use device native typography across the interface",
                    checked = AixenDesignState.useSystemFont,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { AixenDesignState.updateUseSystemFont(it) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = borderColor)
                Spacer(modifier = Modifier.height(10.dp))
                AixenSwitchRow(
                    title = "Haptic Feedback",
                    description = "Use subtle vibration feedback for key actions and interactions",
                    checked = AixenDesignState.hapticFeedback,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { AixenDesignState.updateHapticFeedback(it) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 4: DISPLAY ZOOM & SCALE
        Text(
            text = "DISPLAY ZOOM & SCALE",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = secondaryText,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(dashCardBg)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Application Scale / Zoom",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentGradient)
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${AixenDesignState.appScale.roundToInt()}%",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AixenSlider(
                    value = AixenDesignState.appScale.coerceIn(1f, 100f),
                    onValueChange = { AixenDesignState.updateAppScale(it) },
                    valueRange = 1f..100f,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                    Text("100%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 5: UI GLASS BLUR & OPACITY
        Text(
            text = "UI GLASS BLUR & OPACITY",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = secondaryText,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(dashCardBg)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("UI Glass Blur & Opacity", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        Text("Controls buttons, menus, popups & panels", fontSize = 11.5.sp, color = secondaryText)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentGradient)
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${AixenDesignState.glassBlurTransparency.roundToInt()}%",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AixenSlider(
                    value = AixenDesignState.glassBlurTransparency.coerceIn(10f, 100f),
                    onValueChange = { AixenDesignState.updateGlassBlurTransparency(it) },
                    valueRange = 10f..100f,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("10%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                    Text("100%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 6: MERGED CHAT WALLPAPER FROM ANTIGEM
        ChatWallpaperCard(cardBg = dashCardBg)
    }
}

@Composable
internal fun LiquidGlassTabContent(
    isDark: Boolean,
    dashCardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color
) {
    val gp = AixenDesignState.liquidGlassParams
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding()
    ) {
        Text("LIQUID GLASS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = secondaryText, letterSpacing = 0.5.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(dashCardBg)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Column {
                AixenSwitchRow(
                    title = "Liquid Glass",
                    description = "Frosted glassy effect: translucent blur, specular border, rounded surfaces",
                    checked = AixenDesignState.liquidGlassMode,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { AixenDesignState.updateLiquidGlassMode(it) }
                )

                AnimatedVisibility(
                    visible = AixenDesignState.liquidGlassMode,
                    enter = EnterTransition.None,
                    exit = ExitTransition.None
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = borderColor)
                        Spacer(modifier = Modifier.height(10.dp))
                        AixenSwitchRow(
                            title = "Liquid Glass Sliders & Switches",
                            description = "Sliders and ON / OFF switches use liquid glass and your theme gradient",
                            checked = AixenDesignState.liquidGlassControls,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onChange = { AixenDesignState.updateLiquidGlassControls(it) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidGlassPreview()

                        @Composable
                        fun GlassSliderItem(
                            title: String,
                            description: String,
                            value: Float,
                            range: ClosedFloatingPointRange<Float>,
                            signed: Boolean = false,
                            onChange: (Float) -> Unit
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = borderColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(text = title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = primaryText)
                                    Text(text = description, fontSize = 11.5.sp, color = secondaryText)
                                }
                                val shown = value.roundToInt()
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AccentGradient)
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (if (signed && shown > 0) "+" else "") + "$shown%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            AixenSlider(
                                value = value.coerceIn(range.start, range.endInclusive),
                                onValueChange = onChange,
                                valueRange = range,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentPink,
                                    activeTrackColor = AccentSkyBlue
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${range.start.roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                                Text("${range.endInclusive.roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                            }
                        }

                        @Composable
                        fun GlassSwitchItem(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = borderColor)
                            Spacer(modifier = Modifier.height(10.dp))
                            AixenSwitchRow(title, description, checked, primaryText = primaryText, secondaryText = secondaryText, onChange = onChange)
                        }

                        GlassSliderItem("Opacity", "Strength of the blurred backdrop behind the glass", gp.opacity, 0f..100f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(opacity = it))
                        }
                        GlassSliderItem("Blur", "How frosted the glass looks", gp.blur, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(blur = it))
                        }
                        GlassSliderItem("Tint Opacity", "Colour wash on top of the glass", gp.tint, 0f..100f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(tint = it))
                        }
                        GlassSliderItem("Refraction Height", "How far from the edge the glass bends", gp.refractionHeight, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(refractionHeight = it))
                        }
                        GlassSliderItem("Refraction Amount", "How strongly the edge bends", gp.refractionAmount, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(refractionAmount = it))
                        }
                        GlassSwitchItem("Depth Effect", "Adds depth shading to the bent edge", gp.depthEffect) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(depthEffect = it))
                        }
                        GlassSwitchItem("Chromatic Aberration", "Slight colour fringe at the glass edge", gp.chromaticAberration) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(chromaticAberration = it))
                        }
                        GlassSwitchItem("Vibrancy", "Boosts the colours seen through the glass", gp.vibrancy) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(vibrancy = it))
                        }
                        GlassSliderItem("Saturation", "Colour intensity behind the glass", gp.saturation, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(saturation = it))
                        }
                        GlassSliderItem("Brightness", "Lighter or darker glass", gp.brightness, -100f..100f, signed = true) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(brightness = it))
                        }
                        GlassSliderItem("Contrast", "Difference between light and dark behind the glass", gp.contrast, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(contrast = it))
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = borderColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Highlight Style", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        Text("Look of the specular glass border", fontSize = 11.5.sp, color = secondaryText)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Component", "Default", "Ambient", "Plain").forEachIndexed { index, label ->
                                val selected = gp.highlightStyle == index
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(if (selected) Modifier.background(AccentGradient) else Modifier.border(1.dp, borderColor, RoundedCornerShape(14.dp)))
                                        .clickable { AixenDesignState.updateLiquidGlassParams(gp.copy(highlightStyle = index)) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else secondaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        GlassSliderItem("Highlight Strength", "Brightness of the border light", gp.highlightStrength, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(highlightStrength = it))
                        }
                        GlassSliderItem("Highlight Width", "Thickness of the border", gp.highlightWidth, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(highlightWidth = it))
                        }
                        GlassSliderItem("Highlight Blur", "Softness / glow of the border", gp.highlightBlur, 0f..200f) {
                            AixenDesignState.updateLiquidGlassParams(gp.copy(highlightBlur = it))
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = borderColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                                .clickable { AixenDesignState.updateLiquidGlassParams(LiquidGlassParams()) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Reset Liquid Glass options", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
internal fun BackgroundTabContent(
    isDark: Boolean,
    dashCardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
    ) {
        BackgroundAnimationSettingsSection(
            isDark = isDark,
            cardBg = dashCardBg,
            borderColor = borderColor,
            primaryText = primaryText,
            secondaryText = secondaryText
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}
