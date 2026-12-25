package ai.antigem.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ai.antigem.design.AixenDesignState
import ai.antigem.design.AixenSlider
import ai.antigem.design.AixenSwitchRow
import ai.antigem.design.AppThemeVariant
import ai.antigem.design.BackgroundAnimationSettingsSection
import ai.antigem.design.M3ConnectedScrollableTabRow
import ai.antigem.design.M3ConnectedTabBar
import ai.antigem.design.M3GroupedColumn
import ai.antigem.design.M3IconBadge
import ai.antigem.design.M3SectionHeader
import ai.antigem.design.M3Segment
import ai.antigem.design.SettingsShineSpinIcon
import ai.antigem.design.SystemTonePanel
import ai.antigem.design.ThemeGradientEditorPanel
import ai.antigem.design.ThemeGradientPresets
import ai.antigem.design.ThemePresetPreview
import ai.antigem.design.bounceClick
import ai.antigem.design.expressiveIconShape
import ai.antigem.design.panelCardColor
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
    SettingsSection.ANTIGRAVITY -> R.drawable.sicon_agent_agy
    SettingsSection.CLAUDE -> R.drawable.sicon_agent_claude
    SettingsSection.OPENCODE -> R.drawable.sicon_agent_opencode
    SettingsSection.CODEX -> R.drawable.sicon_agent_codex
    SettingsSection.DSH -> R.drawable.sicon_agent_dsh
    SettingsSection.LOCAL -> R.drawable.sicon_cpu
    SettingsSection.TEAMS -> R.drawable.sicon_groups
    SettingsSection.JARVIS -> R.drawable.sicon_voice_over
    SettingsSection.WEBVIEW_EXTENSIONS -> R.drawable.sicon_extension
    SettingsSection.SLASH_COMMANDS -> R.drawable.sicon_bolt
    SettingsSection.PROJECT_CHECKPOINTS -> R.drawable.sicon_history
    SettingsSection.TERMINAL -> R.drawable.sicon_terminal
    SettingsSection.GITHUB -> R.drawable.sicon_github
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

/**
 * Full-screen Material 3 Expressive Settings top bar with rotating badge icon, search button, and close pill.
 */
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
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var iconSpinKey by remember { mutableIntStateOf(0) }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(expressiveIconShape("header"))
                .background(panelCardColor(isDark))
                .border(1.dp, borderColor, expressiveIconShape("header"))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { iconSpinKey++ }
                ),
            contentAlignment = Alignment.Center
        ) {
            SettingsShineSpinIcon(spinKey = iconSpinKey, iconSize = 24.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Settings",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Material 3 Expressive · Kernex",
                fontSize = 11.5.sp,
                color = primaryText.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        val searchShape = expressiveIconShape("search")
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(searchShape)
                .background(panelCardColor(isDark))
                .border(1.dp, borderColor, searchShape)
                .bounceClick(onClick = onSearch),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.sicon_search),
                contentDescription = "Search settings",
                tint = primaryText,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AccentGradient)
                .bounceClick(onClick = onDone)
                .padding(horizontal = 16.dp, vertical = 9.dp),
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

/**
 * Connected Material 3 Expressive horizontal scrollable category strip.
 */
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
    val selectedTab = tabs.firstOrNull { it.section == activeTop } ?: tabs.first()
    M3ConnectedScrollableTabRow(
        items = tabs,
        selectedItem = selectedTab,
        itemKey = { it.section.name },
        label = { it.label },
        isDark = isDark,
        borderColor = borderColor,
        icon = { tab, isSelected ->
            Icon(
                painter = painterResource(tab.iconRes),
                contentDescription = null,
                tint = if (isSelected) Color.White else secondaryText,
                modifier = Modifier.size(17.dp)
            )
        },
        onSelect = { onSelect(it.section) }
    )
    Spacer(modifier = Modifier.height(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(1.dp)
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
    val shape = RoundedCornerShape(24.dp)
    val displayTitle = titleOverride ?: if (section == SettingsSection.APPEARANCE) "Appearance & Themes" else section.title
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .clip(shape)
            .background(AccentGradient)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canGoBack) {
            Box(
                modifier = Modifier
                    .size(32.dp)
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
            Spacer(modifier = Modifier.width(10.dp))
        }
        M3IconBadge(
            iconRes = iconForSection(section),
            isDark = isDark,
            size = 34.dp,
            iconSize = 18.dp,
            tint = Color.White,
            containerColor = Color.White.copy(alpha = 0.22f)
        )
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
    val segmentedBg = if (isDark) Color(0x28FFFFFF) else Color(0x12000000)

    Column(modifier = Modifier.fillMaxWidth()) {
        M3SectionHeader(title = "App theme", isDark = isDark, titleColor = primaryText)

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

        M3SectionHeader(title = "Interface appearance", isDark = isDark, titleColor = primaryText)

        var showSystemTonePicker by remember { mutableStateOf(false) }
        val modes = listOf(
            Triple("LIGHT", "Light Mode", R.drawable.sicon_sun),
            Triple("DARK", "Dark Mode", R.drawable.sicon_moon),
            Triple("SYSTEM", "System", R.drawable.sicon_smartphone)
        )
        val selectedMode = modes.firstOrNull { themeMode.equals(it.first, ignoreCase = true) } ?: modes.last()
        M3ConnectedTabBar(
            items = modes,
            selectedItem = selectedMode,
            label = { it.second },
            isDark = isDark,
            borderColor = borderColor,
            idleBg = segmentedBg,
            icon = { (_, _, iconRes), isSelected ->
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (isSelected) Color.White else secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            },
            onSelect = { (modeKey, _, _) ->
                if (modeKey == "SYSTEM" && themeMode.equals("SYSTEM", ignoreCase = true)) {
                    showSystemTonePicker = !showSystemTonePicker
                } else {
                    onSetThemeMode(modeKey)
                }
            }
        )
        if (themeMode.equals("SYSTEM", ignoreCase = true)) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap System again to customize wallpaper color tone",
                fontSize = 11.sp,
                color = secondaryText,
                modifier = Modifier.clickable { showSystemTonePicker = !showSystemTonePicker }.padding(start = 4.dp)
            )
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

        // Display & Feel (Material 3 Expressive segmented group)
        val isAmoledAvailable = !themeMode.equals("LIGHT", ignoreCase = true)
        M3GroupedColumn(title = "Display & feel", isDark = isDark, titleColor = primaryText) {
            segment { pos ->
                M3Segment(position = pos, isDark = isDark, offFill = dashCardBg, offBorderColor = borderColor) {
                    AixenSwitchRow(
                        title = "AMOLED Black Mode",
                        description = if (isAmoledAvailable) "Pure pitch-black (#000000) background for OLED power saving" else "Available in Dark or System mode",
                        checked = AixenDesignState.amoledBlackMode,
                        enabled = isAmoledAvailable,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onChange = { AixenDesignState.updateAmoledBlackMode(it) }
                    )
                }
            }
            segment { pos ->
                M3Segment(position = pos, isDark = isDark, offFill = dashCardBg, offBorderColor = borderColor) {
                    AixenSwitchRow(
                        title = "Use System Font",
                        description = "Use device native typography across the interface",
                        checked = AixenDesignState.useSystemFont,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onChange = { AixenDesignState.updateUseSystemFont(it) }
                    )
                }
            }
            segment { pos ->
                M3Segment(position = pos, isDark = isDark, offFill = dashCardBg, offBorderColor = borderColor) {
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
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Display Zoom & Scale + Sheet & Panel Transparency grouped as Material 3 Expressive segments
        M3GroupedColumn(title = "Scale & transparency", isDark = isDark, titleColor = primaryText) {
            segment { pos ->
                M3Segment(position = pos, isDark = isDark, offFill = dashCardBg, offBorderColor = borderColor, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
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
                    Spacer(modifier = Modifier.height(12.dp))
                    AixenSlider(
                        value = AixenDesignState.appScale.coerceIn(1f, 100f),
                        onValueChange = { AixenDesignState.updateAppScale(it) },
                        valueRange = 1f..100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                        Text("100%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                    }
                }
            }
            segment { pos ->
                M3Segment(position = pos, isDark = isDark, offFill = dashCardBg, offBorderColor = borderColor, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Sheet & Panel Transparency", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryText)
                            Text("Controls transparency of sheets, drawer, menus & panels", fontSize = 11.5.sp, color = secondaryText)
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
                    Spacer(modifier = Modifier.height(12.dp))
                    AixenSlider(
                        value = AixenDesignState.glassBlurTransparency.coerceIn(10f, 100f),
                        onValueChange = { AixenDesignState.updateGlassBlurTransparency(it) },
                        valueRange = 10f..100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("10%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                        Text("100%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = secondaryText)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        ChatWallpaperCard(cardBg = dashCardBg)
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
