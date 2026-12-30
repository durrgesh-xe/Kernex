package ai.antigem.ui.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.util.Log
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import ai.antigem.ui.components.hiddenWhileOffscreen
import androidx.compose.ui.graphics.toArgb

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ai.antigem.theme.ClaudeTerracotta
import java.net.URLEncoder
import kotlinx.coroutines.launch
import ai.antigem.i18n.L
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.res.painterResource
import ai.antigem.R

/**
 * Tab model representing a live web session with its own state and WebView.
 */
typealias BrowserTab = BrowserTabSession

private fun formatBrowserUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("about:", ignoreCase = true)) {
        return trimmed
    }
    // Check if it's localhost or an IP/host with optional port
    if (trimmed.startsWith("localhost", ignoreCase = true) ||
        trimmed.startsWith("127.0.0.1") ||
        trimmed.startsWith("192.168.") ||
        trimmed.startsWith("10.0.") ||
        trimmed.matches(Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/.*)?$")) ||
        (trimmed.contains(":") && trimmed.substringBefore(":").all { it.isLetterOrDigit() || it == '.' })) {
        return "http://$trimmed"
    }
    val encoded = try { URLEncoder.encode(trimmed, "UTF-8") } catch (_: Exception) { trimmed }
    return "https://www.google.com/search?q=$encoded"
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BrowserScreen(
    isVisible: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sessionManager = BrowserSessionManager.instance
    val tabs = sessionManager.tabs
    val isDarkTheme = ai.antigem.theme.isAppInDarkTheme()
    var activeTabId by remember { mutableStateOf(sessionManager.activeTabId) }
    
    // Use TextFieldValue to support select-all on click / focus
    var textFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var shouldSelectAllOnNextValueChange by remember { mutableStateOf(false) }
    var showTabOverview by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showCreateBrowserSheet by remember { mutableStateOf(false) }
    var showBrowserSwitcher by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var showCdpEndpoint by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    var isControlsVisible by remember { mutableStateOf(true) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    var footerHeightPx by remember { mutableFloatStateOf(0f) }
    // The bottom bar is fixed like the top bar: the page area always ends right above it, so it never covers the page
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)
    val footerOverlapDp = with(density) { (footerHeightPx - navBarBottomPx).coerceAtLeast(0f).toDp() }

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Initialize browser profiles, speed dial shortcuts and typed history from storage
    LaunchedEffect(Unit) {
        sessionManager.loadProfilesIfNeeded(context)
        sessionManager.loadShortcutsIfNeeded(context)
        sessionManager.loadHistoryIfNeeded(context)
    }

    // Ensure at least one tab exists when opening browser
    LaunchedEffect(isVisible) {
        if (isVisible && sessionManager.tabs.isEmpty()) {
            val newTab = sessionManager.addNewTab(url = "", title = "New Tab", activate = true)
            activeTabId = newTab.id
        }
    }

    LaunchedEffect(sessionManager.activeTabId) {
        if (sessionManager.activeTabId != null) {
            activeTabId = sessionManager.activeTabId
        }
    }

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.firstOrNull()
    val isHomePage = activeTab == null || activeTab.url.isBlank() || activeTab.url == "about:blank"

    // When on home page or tab overview or address focused, always show controls
    LaunchedEffect(isHomePage, showTabOverview, isAddressFocused) {
        if (isHomePage || showTabOverview || isAddressFocused) {
            isControlsVisible = true
        }
    }

    // Sync status bar color with header
    val view = LocalView.current
    val barBackgroundColor = MaterialTheme.colorScheme.background
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        if (activity != null && activity !is ai.antigem.ui.bubble.FloatingChatActivity && isVisible) {
            DisposableEffect(isDarkTheme, isVisible, barBackgroundColor) {
                val window = activity.window
                val insetsController = WindowCompat.getInsetsController(window, view)
                val originalStatusBarColor = window.statusBarColor
                val originalIsLightStatusBars = insetsController.isAppearanceLightStatusBars

                window.statusBarColor = barBackgroundColor.toArgb()
                insetsController.isAppearanceLightStatusBars = !isDarkTheme

                onDispose {
                    window.statusBarColor = originalStatusBarColor
                    insetsController.isAppearanceLightStatusBars = originalIsLightStatusBars
                }
            }
        }
    }

    // Sync address input when active tab changes and address bar is not focused
    LaunchedEffect(activeTab?.url, isAddressFocused) {
        if (!isAddressFocused && activeTab != null) {
            val displayUrl = if (activeTab.url == "about:blank") "" else activeTab.url
            textFieldValue = TextFieldValue(text = displayUrl)
        }
    }

    // Manage WebViews pause/resume: only the active visible tab (or tabs with active AI/background tasks) stays resumed
    LaunchedEffect(isVisible, activeTabId, isHomePage, tabs.size) {
        var keepTimers = false
        tabs.forEach { tab ->
            val wv = tab.webView ?: return@forEach
            val keepActive = (tab.id == activeTabId && isVisible && !isHomePage) ||
                tab.isBackgroundActive || tab.aiBusy || tab.agentLocked
            if (keepActive) {
                keepTimers = true
                wv.onResume()
            } else {
                wv.onPause()
            }
        }
        val anyWebView = tabs.firstNotNullOfOrNull { it.webView }
        if (keepTimers) anyWebView?.resumeTimers() else anyWebView?.pauseTimers()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isVisible, activeTabId, isHomePage) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    var keepTimers = false
                    tabs.forEach { tab ->
                        val wv = tab.webView ?: return@forEach
                        val keepActive = (tab.id == activeTabId && isVisible && !isHomePage) ||
                            tab.isBackgroundActive || tab.aiBusy || tab.agentLocked
                        if (keepActive) {
                            keepTimers = true
                            wv.onResume()
                        } else {
                            wv.onPause()
                        }
                    }
                    if (keepTimers) tabs.firstNotNullOfOrNull { it.webView }?.resumeTimers()
                }
                Lifecycle.Event.ON_STOP -> {
                    // A temporary unlock of an AI-locked tab ends when the app goes to the background
                    var keepTimers = false
                    tabs.forEach { tab ->
                        tab.userUnlocked = false
                        val keepActive = tab.isBackgroundActive || tab.aiBusy || tab.agentLocked
                        if (keepActive) {
                            keepTimers = true
                        } else {
                            tab.webView?.onPause()
                        }
                    }
                    if (!keepTimers) tabs.firstNotNullOfOrNull { it.webView }?.pauseTimers()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Back button behavior:
    // If address bar is focused -> clear focus.
    // If tab overview is shown -> dismiss overview.
    // If active tab WebView has history -> navigate back in history.
    BackHandler(enabled = isVisible) {
        if (isAddressFocused) {
            isAddressFocused = false
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        } else if (showTabOverview) {
            showTabOverview = false
        } else if (activeTab?.webView?.canGoBack() == true) {
            activeTab.webView?.goBack()
        } else {
            onClose()
        }
    }

    fun navigateToUrl(rawUrl: String) {
        val targetUrl = formatBrowserUrl(rawUrl)
        if (targetUrl.isBlank()) return
        // Save to typed history
        sessionManager.addHistory(context, rawUrl, targetUrl)
        textFieldValue = TextFieldValue(text = targetUrl)
        isAddressFocused = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        isControlsVisible = true
        sessionManager.openUrl(targetUrl, tabId = activeTabId, newTab = false)
    }

    fun addNewTab(url: String = "", title: String = "New Tab") {
        activeTab?.capturePreview()
        val newTab = sessionManager.addNewTab(url = url, title = title, activate = true)
        activeTabId = newTab.id
        textFieldValue = TextFieldValue(text = url)
        showTabOverview = false
        isControlsVisible = true
    }

    fun closeTab(tabId: String) {
        sessionManager.closeTab(tabId)
        activeTabId = sessionManager.activeTabId
        if (sessionManager.tabs.isEmpty()) {
            showTabOverview = false
            onClose()
        }
    }



    if (showTabOverview) {
        // Tab Overview Grid Screen (Screenshot 2)
        TabOverviewScreen(
            tabs = tabs,
            activeTabId = activeTabId,
            isDarkTheme = isDarkTheme,
            onSelectTab = { tabId ->
                activeTabId = tabId
                sessionManager.switchTab(tabId)
                showTabOverview = false
            },
            onCloseTab = { tabId ->
                closeTab(tabId)
            },
            onNewTab = {
                addNewTab()
            },
            onDeleteAllTabs = {
                sessionManager.closeAllTabs()
                showTabOverview = false
                onClose()
            },
            onCloseOverview = {
                showTabOverview = false
            }
        )
        return
    }

    val hasActivePage = activeTab != null && activeTab.url.isNotBlank() && activeTab.url != "about:blank"
    val subtleDivider = ai.antigem.theme.AppColors.border.copy(alpha = if (isDarkTheme) 0.35f else 0.7f)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = barBackgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = barBackgroundColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    val isHttps = activeTab?.url?.startsWith("https://", ignoreCase = true) == true
                    val isLocal = activeTab?.url?.contains("localhost") == true || activeTab?.url?.contains("127.0.0.1") == true
                    val pillBorderColor by animateColorAsState(
                        targetValue = if (isAddressFocused) ClaudeTerracotta.copy(alpha = 0.85f) else Color.Transparent,
                        label = "pillBorder"
                    )
                    val showHostOnly = !isAddressFocused && hasActivePage

                    // Address pill: security badge, host (full URL while editing), reload / clear
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .height(44.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = L.browser.screen.searchOrTypeUrl
                            ) {
                                if (!isAddressFocused) {
                                    shouldSelectAllOnNextValueChange = true
                                    focusRequester.requestFocus()
                                }
                            },
                        shape = RoundedCornerShape(22.dp),
                        color = ai.antigem.theme.AppColors.fill,
                        border = BorderStroke(1.5.dp, pillBorderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val badgeTint = when {
                                isAddressFocused || !hasActivePage -> MaterialTheme.colorScheme.onSurfaceVariant
                                isHttps -> ai.antigem.theme.AppColors.success
                                isLocal -> ClaudeTerracotta
                                else -> ai.antigem.theme.AppColors.warning
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isAddressFocused || !hasActivePage) Color.Transparent
                                        else badgeTint.copy(alpha = 0.13f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(when {
                                        isAddressFocused || !hasActivePage -> R.drawable.sicon_search
                                        isHttps -> R.drawable.sicon_lock
                                        isLocal -> R.drawable.sicon_computer
                                        else -> R.drawable.sicon_globe
                                    }),
                                    contentDescription = when {
                                        !hasActivePage -> null
                                        isHttps -> L.browser.screen.secureConnection
                                        isLocal -> L.browser.screen.localServer
                                        else -> L.browser.screen.notSecure
                                    },
                                    modifier = Modifier.size(if (isAddressFocused || !hasActivePage) 19.dp else 15.dp),
                                    tint = badgeTint
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { newVal ->
                                    if (shouldSelectAllOnNextValueChange) {
                                        shouldSelectAllOnNextValueChange = false
                                        if (newVal.text == textFieldValue.text && newVal.text.isNotEmpty()) {
                                            textFieldValue = newVal.copy(selection = TextRange(0, newVal.text.length))
                                        } else {
                                            textFieldValue = newVal
                                        }
                                    } else {
                                        textFieldValue = newVal
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { focusState ->
                                        val wasFocused = isAddressFocused
                                        isAddressFocused = focusState.isFocused
                                        if (focusState.isFocused && !wasFocused) {
                                            shouldSelectAllOnNextValueChange = true
                                            if (textFieldValue.text.isNotEmpty()) {
                                                textFieldValue = textFieldValue.copy(
                                                    selection = TextRange(0, textFieldValue.text.length)
                                                )
                                            }
                                        } else if (!focusState.isFocused) {
                                            shouldSelectAllOnNextValueChange = false
                                        }
                                    },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(ClaudeTerracotta),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = { navigateToUrl(textFieldValue.text) }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (textFieldValue.text.isEmpty() && !isAddressFocused) {
                                            Text(
                                                text = L.browser.screen.searchOrTypeUrl,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                fontSize = 14.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                        if (showHostOnly) {
                                            // Resting state shows just the site, like a modern browser; the full URL appears on tap
                                            Text(
                                                text = browserDisplayHost(activeTab?.url.orEmpty()),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clearAndSetSemantics { }
                                            )
                                        }
                                        Box(modifier = Modifier.graphicsLayer { alpha = if (showHostOnly) 0f else 1f }) {
                                            innerTextField()
                                        }
                                    }
                                }
                            )

                            if (isAddressFocused) {
                                if (textFieldValue.text.isNotEmpty()) {
                                    BrowserBarIconButton(
                                        icon = R.drawable.sicon_cancel,
                                        contentDescription = L.common.clear,
                                        onClick = {
                                            textFieldValue = TextFieldValue("")
                                            focusRequester.requestFocus()
                                        },
                                        size = 36.dp,
                                        iconSize = 18.dp,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            } else if (hasActivePage) {
                                val loading = activeTab?.isLoading == true
                                BrowserBarIconButton(
                                    icon = if (loading) R.drawable.sicon_close else R.drawable.sicon_refresh,
                                    contentDescription = if (loading) L.common.stop else L.common.reload,
                                    onClick = {
                                        if (activeTab?.isLoading == true) {
                                            activeTab.stopLoading(sessionManager.getMainHandler())
                                        } else if (activeTab != null) {
                                            sessionManager.reloadTab(activeTab.id)
                                        }
                                    },
                                    size = 36.dp,
                                    iconSize = 20.dp,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = subtleDivider)
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.size.height > 0) {
                            footerHeightPx = coords.size.height.toFloat()
                        }
                    },
                color = barBackgroundColor
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.5.dp, color = subtleDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(56.dp)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canGoBack = activeTab?.canGoBack == true || activeTab?.webView?.canGoBack() == true
                        val canGoForward = activeTab?.canGoForward == true || activeTab?.webView?.canGoForward() == true

                        BrowserBarIconButton(
                            icon = R.drawable.sicon_chevron_left,
                            contentDescription = L.common.back,
                            enabled = canGoBack,
                            iconSize = 30.dp,
                            onClick = {
                                if (activeTab?.webView?.canGoBack() == true) {
                                    activeTab.webView?.goBack()
                                }
                            }
                        )

                        BrowserBarIconButton(
                            icon = R.drawable.sicon_chevron_right,
                            contentDescription = L.browser.screen.forward,
                            enabled = canGoForward,
                            iconSize = 30.dp,
                            onClick = {
                                if (activeTab?.webView?.canGoForward() == true) {
                                    activeTab.webView?.goForward()
                                }
                            }
                        )

                        BrowserBarIconButton(
                            icon = if (isHomePage) R.drawable.sicon_home else R.drawable.sicon_home,
                            contentDescription = L.common.home,
                            tint = if (isHomePage) ClaudeTerracotta else null,
                            onClick = {
                                sessionManager.openUrl("about:blank", tabId = activeTabId, newTab = false)
                                textFieldValue = TextFieldValue("")
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showBrowserSwitcher = true
                            }
                        )

                        // Tab switcher: rounded counter square
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = L.browser.screen.openTabSwitcher
                                ) {
                                    activeTab?.capturePreview()
                                    showTabOverview = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val tabCount = tabs.size.coerceAtLeast(1)
                            Box(
                                modifier = Modifier
                                    .size(23.dp)
                                    .border(
                                        BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                                        RoundedCornerShape(7.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (tabCount > 99) ":)" else "$tabCount",
                                    fontSize = if (tabCount > 9) 10.sp else 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    modifier = Modifier.clearAndSetSemantics {
                                        contentDescription = L.browser.screen.tabsCount(tabCount)
                                    }
                                )
                            }
                        }

                        BrowserBarIconButton(
                            icon = R.drawable.sicon_more_horiz,
                            contentDescription = L.browser.screen.moreOptions,
                            tint = if (showMoreMenu) ClaudeTerracotta else null,
                            onClick = { showMoreMenu = true }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Persistent WebViews in fixed full-screen overlay architecture
            val coveredForTalkBack = ai.antigem.ui.components.LocalCoveredForTalkBack.current
            tabs.forEach { tab ->
                key(tab.id) {
                    val isActive = tab.id == activeTabId
                    val tabOnScreen = isActive && isVisible && !isHomePage
                    SideEffect {
                        tab.isOnScreen = tabOnScreen
                    }
                    // A temporary unlock ends as soon as the user leaves this tab or the browser screen
                    LaunchedEffect(tabOnScreen) {
                        if (!tabOnScreen) tab.userUnlocked = false
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = footerOverlapDp)
                            .graphicsLayer {
                                alpha = if (isActive && !isHomePage) 1f else 0f
                                translationX = if (isActive && !isHomePage) 0f else -20000f
                            }
                            // a background tab: out of TalkBack's and the keyboard's reach (draws the same)
                            .hiddenWhileOffscreen(isActive && !isHomePage && !isAddressFocused)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val wv = sessionManager.ensureWebViewAttached(ctx, tab, isDarkTheme)
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                wv.layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                // a plain container (no swipe-to-refresh) the tab's WebView is moved into
                                android.widget.FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    addView(wv)
                                }
                            },
                            update = { container ->
                                val wv = sessionManager.ensureWebViewAttached(container.context, tab, isDarkTheme)
                                if (wv.parent != container) {
                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                    container.removeAllViews()
                                    container.addView(wv)
                                }
                                tab.webView = wv
                                // the page inside a WebView isn't in Compose's tree: hide a background tab's (or one under
                                // the page overview) from TalkBack here
                                container.importantForAccessibility =
                                    if (tabOnScreen && !isAddressFocused && !coveredForTalkBack) android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                                    else android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                                wv.setBackgroundColor(android.graphics.Color.WHITE)
                                @Suppress("DEPRECATION")
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    wv.settings.isAlgorithmicDarkeningAllowed = false
                                } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                    wv.settings.forceDark = WebSettings.FORCE_DARK_OFF
                                }

                                wv.setOnScrollChangeListener { _, _, scrollY, _, _ ->
                                    tab.scrollY = scrollY
                                }

                                if (isActive && isVisible && !isHomePage) {
                                    wv.onResume()
                                } else if (!tab.isBackgroundActive && !tab.aiBusy && !tab.agentLocked) {
                                    wv.onPause()
                                }
                            },
                            onRelease = { container ->
                                container.removeAllViews()
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Browser MCP agent: cursor, clicks and a glowing frame drawn over the page
                        ai.antigem.ui.browser.mcp.BrowserAgentOverlay(tab.id, topInset = if (tab.agentLocked) 62.dp else 10.dp)

                        if (tab.blocksUserInput) {
                            BrowserAiLockOverlay(
                                busy = tab.aiBusy,
                                onScreen = isActive && isVisible,
                                onUnlock = { tab.userUnlocked = true }
                            )
                        }

                        // Browser MCP explicit lock (browser_lock): touches blocked, draggable Unlock pill
                        if (tab.agentLocked) {
                            ai.antigem.ui.browser.mcp.BrowserAgentLockOverlay(
                                onUnlock = { ai.antigem.ui.browser.mcp.BrowserAgentLock.unlockByUser(tab) }
                            )
                        }
                        // A page alert/confirm/prompt the tab is waiting on
                        ai.antigem.ui.browser.mcp.BrowserJsDialogCard(tab)
                    }
                }
            }

            // Progress Bar (Pinned right below header)
            val animatedProgress by animateFloatAsState(
                targetValue = if (activeTab?.isLoading == true) (activeTab.progress / 100f).coerceIn(0.06f, 1f) else 0f,
                label = "progress"
            )

            if (activeTab?.isLoading == true && animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .height(2.5.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = ClaudeTerracotta,
                        trackColor = Color.Transparent
                    )
                }
            }

            // Speed Dial Home View
            if (isHomePage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = paddingValues.calculateBottomPadding())
                        .hiddenWhileOffscreen(!isAddressFocused)
                ) {
                    SpeedDialHomeView(
                        shortcuts = sessionManager.shortcuts,
                        isDark = isDarkTheme,
                        onOpenShortcut = { shortcut ->
                            navigateToUrl(shortcut.url)
                        },
                        onAddShortcut = { title, url ->
                            sessionManager.addShortcut(context, title, url)
                        },
                        onRemoveShortcut = { id ->
                            sessionManager.removeShortcut(context, id)
                        }
                    )
                }
            }

            // Search & Typed History Dropdown Overlay (Shown on search bar focus)
            if (isAddressFocused) {
                SearchHistoryOverlay(
                    currentInput = textFieldValue.text,
                    historyItems = sessionManager.typedHistory,
                    isDark = isDarkTheme,
                    onSelectHistory = { targetUrl ->
                        navigateToUrl(targetUrl)
                    },
                    onInsertHistory = { queryOrUrl ->
                        textFieldValue = TextFieldValue(
                            text = queryOrUrl,
                            selection = TextRange(queryOrUrl.length)
                        )
                    },
                    onRemoveHistory = { id ->
                        sessionManager.removeHistory(context, id)
                    },
                    onClearAllHistory = {
                        sessionManager.clearHistory(context)
                    },
                    onDismiss = {
                        isAddressFocused = false
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    }
                )
            }
        }
    }

    if (showMoreMenu) {
        BrowserMenuSheet(
            activeTab = activeTab,
            hasActivePage = hasActivePage,
            activeProfile = sessionManager.activeProfile,
            profileCount = sessionManager.profiles.size,
            maxProfiles = BrowserSessionManager.MAX_BROWSER_PROFILES,
            onDismiss = { showMoreMenu = false },
            onNewTab = { addNewTab() },
            onReload = {
                if (activeTab != null && hasActivePage) sessionManager.reloadTab(activeTab.id)
            },
            onToggleDesktop = { sessionManager.toggleDesktopMode(activeTab, context) },
            onToggleDevTools = {
                if (activeTab != null) {
                    val wv = activeTab.webView ?: sessionManager.ensureWebViewAttached(context, activeTab, isDarkTheme)
                    if (activeTab.isDevToolsEnabled) {
                        ErudaHelper.toggle(wv)
                    } else {
                        activeTab.isDevToolsEnabled = true
                        ErudaHelper.inject(wv, showImmediately = true)
                    }
                }
            },
            onClearTabCache = {
                activeTab?.webView?.clearCache(true)
                android.widget.Toast.makeText(context, L.browser.screen.tabCacheCleared, android.widget.Toast.LENGTH_SHORT).show()
            },
            onClearBrowsingData = { showClearDataConfirm = true },
            onAutomationEndpoint = { showCdpEndpoint = true },
            onCloseBrowser = { onClose() },
            onNewBrowser = { showCreateBrowserSheet = true }
        )
    }

    if (showCreateBrowserSheet) {
        CreateBrowserProfileSheet(
            currentCount = sessionManager.profiles.size,
            maxCount = BrowserSessionManager.MAX_BROWSER_PROFILES,
            isMultiProfileSupported = sessionManager.isMultiProfileSupported,
            onDismiss = { showCreateBrowserSheet = false },
            onCreate = { name ->
                val created = sessionManager.createProfile(context, name, switchToIt = true)
                created.onSuccess { profile ->
                    activeTabId = sessionManager.activeTabId
                    val url = sessionManager.getActiveTab()?.url.orEmpty()
                    textFieldValue = TextFieldValue(if (url == "about:blank") "" else url)
                    showCreateBrowserSheet = false
                    android.widget.Toast.makeText(context, "Switched to ${profile.name}", android.widget.Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    android.widget.Toast.makeText(context, err.message ?: "Could not create browser", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showBrowserSwitcher) {
        BrowserSwitcherSheet(
            profiles = sessionManager.profiles,
            activeProfileId = sessionManager.activeProfileId,
            maxCount = BrowserSessionManager.MAX_BROWSER_PROFILES,
            tabCountForProfile = { sessionManager.tabCountForProfile(it) },
            onDismiss = { showBrowserSwitcher = false },
            onSelectProfile = { profile ->
                if (sessionManager.switchProfile(context, profile.id)) {
                    activeTabId = sessionManager.activeTabId
                    val url = sessionManager.getActiveTab()?.url.orEmpty()
                    textFieldValue = TextFieldValue(if (url == "about:blank") "" else url)
                }
                showBrowserSwitcher = false
            },
            onRenameProfile = { profile, newName ->
                sessionManager.renameProfile(context, profile.id, newName)
            },
            onDeleteProfile = { profile ->
                sessionManager.deleteProfile(context, profile.id)
                activeTabId = sessionManager.activeTabId
                val url = sessionManager.getActiveTab()?.url.orEmpty()
                textFieldValue = TextFieldValue(if (url == "about:blank") "" else url)
            },
            onNewBrowser = {
                showBrowserSwitcher = false
                showCreateBrowserSheet = true
            }
        )
    }

    if (showCdpEndpoint) {
        ai.antigem.ui.browser.mcp.CdpEndpointSheet(onDismiss = { showCdpEndpoint = false })
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.background,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_delete_forever),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = { Text(L.browser.screen.clearBrowsingData, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    L.browser.screen.thisDeletesAllCookiesSiteData,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataConfirm = false
                        sessionManager.clearAllBrowsingData(context) {
                            activeTabId = sessionManager.activeTabId
                            textFieldValue = TextFieldValue("")
                            android.widget.Toast.makeText(context, L.browser.screen.browsingDataCleared, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(L.browser.screen.clearAll)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) {
                    Text(L.common.cancel)
                }
            }
        )
    }
}

/** Host shown in the resting address pill ("github.com", "localhost:8080"); falls back to the raw URL. */
private fun browserDisplayHost(url: String): String {
    val uri = try { android.net.Uri.parse(url) } catch (_: Exception) { null }
    val host = uri?.host
    if (host.isNullOrBlank()) return url
    val port = uri.port
    return host.removePrefix("www.") + if (port > 0) ":$port" else ""
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowserBarIconButton(
    icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    tint: Color? = null
) {
    val baseTint = tint ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = if (enabled) baseTint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserMenuSheet(
    activeTab: BrowserTab?,
    hasActivePage: Boolean,
    activeProfile: BrowserSessionManager.BrowserProfile,
    profileCount: Int,
    maxProfiles: Int,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onReload: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleDevTools: () -> Unit,
    onClearTabCache: () -> Unit,
    onClearBrowsingData: () -> Unit,
    onAutomationEndpoint: () -> Unit,
    onCloseBrowser: () -> Unit,
    onNewBrowser: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Slide the sheet away first, then run the action
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    val groupColor = ai.antigem.theme.AppColors.fill
    val dividerColor = ai.antigem.theme.AppColors.border.copy(alpha = 0.5f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ai.antigem.design.glassPanelColor(ai.antigem.design.isDesignDarkTheme(), ai.antigem.design.LocalPanelTransparency.current),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            // Current page header
            val url = activeTab?.url.orEmpty()
            val isHttps = url.startsWith("https://", ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(ClaudeTerracotta.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(when {
                            !hasActivePage -> R.drawable.sicon_home
                            isHttps -> R.drawable.sicon_lock
                            else -> R.drawable.sicon_globe
                        }),
                        contentDescription = null,
                        tint = ClaudeTerracotta,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasActivePage) activeTab?.title?.takeIf { it.isNotBlank() } ?: browserDisplayHost(url) else L.browser.screen.newTab,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(if (hasActivePage) browserDisplayHost(url) else L.browser.screen.startPage)
                            if (profileCount > 1 || !activeProfile.isDefault) {
                                append(" · ")
                                append(activeProfile.name)
                            }
                        },
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick action tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrowserMenuTile(
                    icon = R.drawable.sicon_add,
                    label = L.common.newTab,
                    modifier = Modifier.weight(1f),
                    onClick = { closeThen(onNewTab) }
                )
                BrowserMenuTile(
                    icon = R.drawable.sicon_refresh,
                    label = L.common.reload,
                    enabled = hasActivePage,
                    modifier = Modifier.weight(1f),
                    onClick = { closeThen(onReload) }
                )
                BrowserMenuTile(
                    icon = R.drawable.sicon_desktop,
                    label = L.browser.screen.desktop,
                    active = activeTab?.isDesktopMode == true,
                    isSwitch = true,
                    modifier = Modifier.weight(1f),
                    onClick = { closeThen(onToggleDesktop) }
                )
                BrowserMenuTile(
                    icon = R.drawable.sicon_code,
                    label = "DevTools",
                    active = activeTab?.isDevToolsEnabled == true,
                    isSwitch = true,
                    modifier = Modifier.weight(1f),
                    onClick = { closeThen(onToggleDevTools) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = groupColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (hasActivePage) {
                        // an icon on the home screen that opens this page in AntiGem's browser
                        val homeContext = androidx.compose.ui.platform.LocalContext.current
                        BrowserMenuRow(
                            icon = R.drawable.sicon_add_homescreen,
                            title = L.common.addToHomeScreen,
                            subtitle = L.browser.screen.anIconThatOpensThisPage,
                            onClick = {
                                val pageTitle = activeTab?.title?.takeIf { it.isNotBlank() } ?: browserDisplayHost(url)
                                closeThen { ai.antigem.data.homescreen.HomeShortcuts.pinWeb(homeContext, pageTitle, url) }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp),
                            thickness = 0.5.dp,
                            color = dividerColor
                        )
                    }
                    val endpoint by ai.antigem.ui.browser.mcp.CdpEndpoint.state.collectAsState()
                    BrowserMenuRow(
                        icon = R.drawable.sicon_hub,
                        title = L.browser.cdp.menuTitle,
                        subtitle = if (endpoint.enabled) L.browser.cdp.menuOn else L.browser.cdp.menuOff,
                        onClick = { closeThen(onAutomationEndpoint) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        thickness = 0.5.dp,
                        color = dividerColor
                    )
                    BrowserMenuRow(
                        icon = R.drawable.sicon_broom,
                        title = L.browser.screen.clearTabCache,
                        subtitle = L.browser.screen.reloadThisSitesFilesFresh,
                        onClick = { closeThen(onClearTabCache) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        thickness = 0.5.dp,
                        color = dividerColor
                    )
                    BrowserMenuRow(
                        icon = R.drawable.sicon_delete_forever,
                        title = L.browser.screen.clearBrowsingData2,
                        subtitle = L.browser.screen.cookiesLoginsHistoryAndAllTabs,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { closeThen(onClearBrowsingData) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = groupColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    BrowserMenuRow(
                        icon = R.drawable.sicon_power,
                        title = L.browser.screen.closeBrowser,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { closeThen(onCloseBrowser) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        thickness = 0.5.dp,
                        color = dividerColor
                    )
                    BrowserMenuRow(
                        icon = R.drawable.sicon_add,
                        title = "New browser",
                        subtitle = if (profileCount >= maxProfiles) "Limit reached ($profileCount/$maxProfiles)" else "Isolated logins & tabs ($profileCount/$maxProfiles) · Hold Home to switch",
                        tint = if (profileCount < maxProfiles) ClaudeTerracotta else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        enabled = profileCount < maxProfiles,
                        onClick = { closeThen(onNewBrowser) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowserMenuTile(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    // an on/off tile (Desktop, DevTools): TalkBack says "Switch, On / Off" instead of "Button"
    isSwitch: Boolean = false
) {
    val container by animateColorAsState(
        targetValue = if (active) ClaudeTerracotta.copy(alpha = 0.14f) else ai.antigem.theme.AppColors.fill,
        label = "tileBg"
    )
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        active -> ClaudeTerracotta
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(container)
            .border(
                BorderStroke(1.dp, if (active) ClaudeTerracotta.copy(alpha = 0.35f) else Color.Transparent),
                RoundedCornerShape(18.dp)
            )
            .then(
                if (isSwitch) Modifier.toggleable(value = active, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
                else Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            )
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BrowserMenuRow(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    tint: Color? = null,
    enabled: Boolean = true
) {
    val color = (tint ?: MaterialTheme.colorScheme.onSurface).let {
        if (enabled) it else it.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (tint != null) color else color.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = color
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBrowserProfileSheet(
    currentCount: Int,
    maxCount: Int,
    isMultiProfileSupported: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ai.antigem.design.glassPanelColor(ai.antigem.design.isDesignDarkTheme(), ai.antigem.design.LocalPanelTransparency.current),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(ClaudeTerracotta.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_add),
                        contentDescription = null,
                        tint = ClaudeTerracotta,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Create New Browser",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$currentCount of $maxCount browsers used · Hold Home button anytime to switch",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isMultiProfileSupported) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "System WebView on this device does not support isolated cookie profiles; tabs and history will still be separate.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 32) name = it },
                label = { Text("Browser name") },
                placeholder = { Text("e.g. GitHub Work, Personal, Testing") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Each browser keeps its own signed-in accounts, cookies, site storage, and tabs.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(L.common.cancel)
                }
                Button(
                    onClick = { onCreate(name.trim()) },
                    enabled = name.trim().isNotEmpty() && currentCount < maxCount,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                ) {
                    Text("Create & Open")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserSwitcherSheet(
    profiles: List<BrowserSessionManager.BrowserProfile>,
    activeProfileId: String,
    maxCount: Int,
    tabCountForProfile: (String) -> Int,
    onDismiss: () -> Unit,
    onSelectProfile: (BrowserSessionManager.BrowserProfile) -> Unit,
    onRenameProfile: (BrowserSessionManager.BrowserProfile, String) -> Unit,
    onDeleteProfile: (BrowserSessionManager.BrowserProfile) -> Unit,
    onNewBrowser: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var renamingProfile by remember { mutableStateOf<BrowserSessionManager.BrowserProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<BrowserSessionManager.BrowserProfile?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ai.antigem.design.glassPanelColor(ai.antigem.design.isDesignDarkTheme(), ai.antigem.design.LocalPanelTransparency.current),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Browsers",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${profiles.size}/$maxCount profiles · Separate logins & tabs",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (profiles.size < maxCount) {
                    FilledTonalButton(
                        onClick = onNewBrowser,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(painterResource(R.drawable.sicon_add), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { profile ->
                    val isActive = profile.id == activeProfileId
                    val tabCount = tabCountForProfile(profile.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) ClaudeTerracotta.copy(alpha = 0.14f) else ai.antigem.theme.AppColors.fill,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) ClaudeTerracotta.copy(alpha = 0.45f) else ai.antigem.theme.AppColors.border.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { onSelectProfile(profile) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) ClaudeTerracotta.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.name.take(1).uppercase(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) ClaudeTerracotta else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = profile.name,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ClaudeTerracotta.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ClaudeTerracotta,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "$tabCount ${if (tabCount == 1) "tab" else "tabs"}" + if (profile.isDefault) " · Default" else "",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { renamingProfile = profile },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.sicon_edit),
                                    contentDescription = "Rename",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            if (!profile.isDefault) {
                                IconButton(
                                    onClick = { deletingProfile = profile },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sicon_delete),
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingProfile?.let { target ->
        var editedName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingProfile = null },
            title = { Text("Rename Browser") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { if (it.length <= 32) editedName = it },
                    label = { Text("Browser name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = editedName.trim().isNotEmpty(),
                    onClick = {
                        onRenameProfile(target, editedName.trim())
                        renamingProfile = null
                    }
                ) { Text(L.common.save) }
            },
            dismissButton = {
                TextButton(onClick = { renamingProfile = null }) { Text(L.common.cancel) }
            }
        )
    }

    deletingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This closes all tabs and removes cookies, logins, and storage saved in this browser profile.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target)
                        deletingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(L.common.remove) }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) { Text(L.common.cancel) }
            }
        )
    }
}

@Composable
private fun SearchHistoryOverlay(
    currentInput: String,
    historyItems: List<BrowserSessionManager.TypedHistoryItem>,
    isDark: Boolean,
    onSelectHistory: (String) -> Unit,
    onInsertHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = currentInput.trim()
    val filteredHistory = remember(trimmed, historyItems.size) {
        if (trimmed.isBlank()) {
            historyItems.take(15)
        } else {
            historyItems.filter {
                it.query.contains(trimmed, ignoreCase = true) || it.url.contains(trimmed, ignoreCase = true)
            }.take(15)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // The dim backdrop: a tap outside the card closes it. It is a sibling BEHIND the card, not its parent: a
        // clickable parent would swallow the card's texts ("Recent searches") into one screen-wide "Dismiss" item for
        // TalkBack. The card (a Surface) keeps taps from reaching it; TalkBack reaches it after the card.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(role = Role.Button) { onDismiss() }
                .semantics {
                    contentDescription = L.common.dismiss
                    traversalIndex = 1f
                }
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = ai.antigem.theme.AppColors.card,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, ai.antigem.theme.AppColors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                // Header if typing something
                if (trimmed.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onSelectHistory(trimmed) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.sicon_search),
                            contentDescription = null,
                            tint = ClaudeTerracotta,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L.browser.screen.searchGoogleForTrimmed(trimmed),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.sicon_arrow_back),
                            contentDescription = L.browser.screen.go,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = 135f } // North-East Arrow
                        )
                    }
                    HorizontalDivider(color = ai.antigem.theme.AppColors.border)
                }

                if (filteredHistory.isEmpty()) {
                    if (trimmed.isBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = L.browser.screen.noRecentSearchHistory,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (trimmed.isBlank()) L.browser.screen.recentSearches else L.browser.screen.historySuggestions,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.semantics { heading() }
                        )
                        if (trimmed.isBlank() && historyItems.isNotEmpty()) {
                            Text(
                                text = L.browser.screen.clearAll2,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable(role = Role.Button) { onClearAllHistory() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(filteredHistory, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onSelectHistory(item.url) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.sicon_history),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.query,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.url != item.query) {
                                        Text(
                                            text = item.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Copy into input button
                                IconButton(
                                    onClick = { onInsertHistory(item.query) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sicon_arrow_back),
                                        contentDescription = L.browser.screen.insert,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer { rotationZ = 45f } // North-West Arrow
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                // Remove individual item
                                IconButton(
                                    onClick = { onRemoveHistory(item.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sicon_close),
                                        contentDescription = L.common.delete,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Speed Dial Home View (Clean circular layout matching home page design)
 * 5-column circular shortcut items with padding, clean iconography, and add shortcut button.
 */
@Composable
private fun SpeedDialHomeView(
    shortcuts: List<BrowserSessionManager.SpeedDialShortcut>,
    isDark: Boolean,
    onOpenShortcut: (BrowserSessionManager.SpeedDialShortcut) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var shortcutToDelete by remember { mutableStateOf<BrowserSessionManager.SpeedDialShortcut?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val itemsList = shortcuts
        val totalCount = itemsList.size + 1 // shortcuts + 1 add button
        val columns = 5
        val rows = (totalCount + columns - 1) / columns

        for (rowIndex in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (colIndex in 0 until columns) {
                    val itemIndex = rowIndex * columns + colIndex
                    if (itemIndex < itemsList.size) {
                        val shortcut = itemsList[itemIndex]
                        ShortcutItemView(
                            shortcut = shortcut,
                            isDark = isDark,
                            onClick = { onOpenShortcut(shortcut) },
                            onLongClick = { shortcutToDelete = shortcut }
                        )
                    } else if (itemIndex == itemsList.size) {
                        AddShortcutItemView(
                            isDark = isDark,
                            onClick = { showAddDialog = true }
                        )
                    } else {
                        Spacer(modifier = Modifier.width(62.dp))
                    }
                }
            }
        }
    }

    // Add Shortcut Dialog
    if (showAddDialog) {
        var newTitle by remember { mutableStateOf("") }
        var newUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(L.browser.screen.addShortcut, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(L.common.name) },
                        placeholder = { Text("e.g. GitHub") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text(L.common.url) },
                        placeholder = { Text("https://github.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank() && newUrl.isNotBlank()) {
                            onAddShortcut(newTitle.trim(), newUrl.trim())
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta)
                ) {
                    Text(L.common.add)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(L.common.cancel)
                }
            }
        )
    }

    // Delete Shortcut Confirmation Dialog
    shortcutToDelete?.let { sc ->
        AlertDialog(
            onDismissRequest = { shortcutToDelete = null },
            title = { Text(L.browser.screen.removeShortcut) },
            text = { Text(L.browser.screen.removeTitleFromYourHomeShortcuts(sc.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveShortcut(sc.id)
                        shortcutToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(L.common.remove)
                }
            },
            dismissButton = {
                TextButton(onClick = { shortcutToDelete = null }) {
                    Text(L.common.cancel)
                }
            }
        )
    }
}

private fun shortcutFaviconUrl(shortcut: BrowserSessionManager.SpeedDialShortcut): String? {
    shortcut.iconUrl?.takeIf { it.isNotBlank() }?.let { return it }
    val host = runCatching { android.net.Uri.parse(shortcut.url).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return "https://www.google.com/s2/favicons?domain=${URLEncoder.encode(host, "UTF-8")}&sz=128"
}

@Composable
private fun ShortcutFallbackIcon(shortcut: BrowserSessionManager.SpeedDialShortcut) {
    val isGoogle = shortcut.title.equals("google", ignoreCase = true) || shortcut.url.contains("google.com", ignoreCase = true)
    val isYouTube = shortcut.title.equals("youtube", ignoreCase = true) || shortcut.url.contains("youtube.com", ignoreCase = true)
    when {
        isGoogle -> {
            Text(
                text = "G",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4285F4),
                fontFamily = FontFamily.SansSerif
            )
        }
        isYouTube -> {
            Text(
                text = "▶",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF0000)
            )
        }
        else -> {
            Text(
                text = shortcut.title.take(1).uppercase(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Individual Speed Dial Circular Shortcut Item (with padded circle and website favicon)
 */
@Composable
private fun ShortcutItemView(
    shortcut: BrowserSessionManager.SpeedDialShortcut,
    isDark: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val circleBg = ai.antigem.theme.AppColors.fill
    val circleBorder = ai.antigem.theme.AppColors.border
    val faviconUrl = remember(shortcut.id, shortcut.url, shortcut.iconUrl) { shortcutFaviconUrl(shortcut) }

    Column(
        modifier = Modifier
            .width(62.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(label = L.common.open) { onClick(); true }
                onLongClick(label = L.browser.screen.removeShortcut) { onLongClick(); true }
            }
            .pointerInput(shortcut.id) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(BorderStroke(1.dp, circleBorder), CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center
        ) {
            if (faviconUrl != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(faviconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = { ShortcutFallbackIcon(shortcut) },
                    error = { ShortcutFallbackIcon(shortcut) },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
            } else {
                ShortcutFallbackIcon(shortcut)
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * "+" Button for Adding Speed Dial Shortcut
 */
@Composable
private fun AddShortcutItemView(
    isDark: Boolean,
    onClick: () -> Unit
) {
    val circleBg = ai.antigem.theme.AppColors.fill
    val circleBorder = ai.antigem.theme.AppColors.border

    Column(
        modifier = Modifier
            .width(62.dp)
            .clickable(role = Role.Button) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(BorderStroke(1.dp, circleBorder), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.sicon_add),
                contentDescription = L.browser.screen.addShortcut2,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = L.common.add,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { }
        )
    }
}

/**
 * Tab Overview Screen (Matches Screenshot 2)
 * Features a 2-column card grid with preview thumbnails, active outline, and bottom "Delete all" / "New tab".
 */
@Composable
private fun TabOverviewScreen(
    tabs: List<BrowserTabSession>,
    activeTabId: String?,
    isDarkTheme: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onDeleteAllTabs: () -> Unit,
    onCloseOverview: () -> Unit
) {
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var recentlyClosedTab by remember { mutableStateOf<BrowserTabSession?>(null) }
    var showUndoSnackbar by remember { mutableStateOf(false) }

    fun handleCloseTab(tabId: String) {
        val tab = tabs.find { it.id == tabId }
        if (tab != null) {
            recentlyClosedTab = tab
            showUndoSnackbar = true
        }
        onCloseTab(tabId)
    }

    LaunchedEffect(showUndoSnackbar) {
        if (showUndoSnackbar) {
            kotlinx.coroutines.delay(4000)
            showUndoSnackbar = false
            recentlyClosedTab = null
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ai.antigem.theme.AppColors.background,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ai.antigem.theme.AppColors.card,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onCloseOverview) {
                        Icon(
                            painter = painterResource(R.drawable.sicon_arrow_back),
                            contentDescription = L.common.back,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(26.dp).clearAndSetSemantics { },
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${tabs.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = L.browser.screen.tabsTitle(tabs.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                    }

                    TextButton(onClick = onCloseOverview) {
                        Text(L.common.done, fontWeight = FontWeight.Bold, color = ClaudeTerracotta)
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ai.antigem.theme.AppColors.card,
                shadowElevation = 8.dp,
                border = if (!isDarkTheme) BorderStroke(0.5.dp, ai.antigem.theme.AppColors.border) else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(54.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // "Delete all" on bottom left
                    TextButton(
                        onClick = { showDeleteAllConfirm = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(painterResource(R.drawable.sicon_delete), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L.browser.screen.deleteAll, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // "+" New Tab on bottom right
                    Button(
                        onClick = onNewTab,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClaudeTerracotta,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(painterResource(R.drawable.sicon_add), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L.common.newTab, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isSelected = tab.id == activeTabId
                    TabCardView(
                        tab = tab,
                        isSelected = isSelected,
                        isDark = isDarkTheme,
                        onClick = { onSelectTab(tab.id) },
                        onClose = { handleCloseTab(tab.id) }
                    )
                }
            }

            // Floating Undo Banner for closed tab
            AnimatedVisibility(
                visible = showUndoSnackbar && recentlyClosedTab != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ai.antigem.theme.AppColors.inverseSurface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, ai.antigem.theme.AppColors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = L.browser.screen.tabClosed,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        Text(
                            text = L.common.undo,
                            color = ClaudeTerracotta,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button) {
                                    val toRestore = recentlyClosedTab
                                    if (toRestore != null) {
                                        BrowserSessionManager.instance.addNewTab(
                                            url = toRestore.url,
                                            title = toRestore.title,
                                            activate = true,
                                            desktopMode = toRestore.isDesktopMode
                                        )
                                    }
                                    showUndoSnackbar = false
                                    recentlyClosedTab = null
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text(L.browser.screen.closeAllTabs) },
            text = { Text(L.browser.screen.areYouSureYouWantTo) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllConfirm = false
                        onDeleteAllTabs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(L.browser.screen.closeAll)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) {
                    Text(L.common.cancel)
                }
            }
        )
    }
}

/**
 * Individual Tab Card in 2-Column Overview Grid (Screenshot 2)
 */
@Composable
private fun TabCardView(
    tab: BrowserTabSession,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit
) {
    var offsetX by remember { mutableStateOf(0f) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .graphicsLayer {
                translationX = offsetX
                alpha = (1f - (kotlin.math.abs(offsetX) / 280f)).coerceIn(0f, 1f)
            }
            .pointerInput(tab.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(offsetX) > 90f) {
                            onClose()
                        } else {
                            offsetX = 0f
                        }
                    },
                    onDragCancel = {
                        offsetX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX += dragAmount
                    }
                )
            }
            .semantics {
                if (isSelected) stateDescription = L.browser.screen.selectedTab
                customActions = listOf(
                    CustomAccessibilityAction(L.browser.screen.closeTab) { onClose(); true }
                )
            }
            .clickable(role = Role.Button) { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = ai.antigem.theme.AppColors.card,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) ClaudeTerracotta else ai.antigem.theme.AppColors.border
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card Header: Favicon/Icon + Title + Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(ai.antigem.theme.AppColors.fill)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(if (tab.url.startsWith("https://")) R.drawable.sicon_lock else R.drawable.sicon_globe),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (tab.url.startsWith("https://")) ai.antigem.theme.AppColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        // "New Tab" is the stored placeholder title (compared elsewhere): shown in the app's language
                        text = (if (tab.title == "New Tab") L.common.newTab else tab.title).ifBlank { if (tab.url.isBlank()) L.common.home else tab.url },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // The browser MCP agent holds this tab (browser_lock); unlock it from the pill inside the tab
                if (tab.agentLocked) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .background(ClaudeTerracotta.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.sicon_robot),
                            contentDescription = L.browser.screen.lockedByAi,
                            tint = ClaudeTerracotta,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = L.browser.screen.ai,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ClaudeTerracotta,
                            modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_close),
                        contentDescription = L.browser.screen.closeTab,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Card Body: Live Preview Screenshot or Placeholder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ai.antigem.theme.AppColors.background),
                contentAlignment = Alignment.TopCenter
            ) {
                val preview = tab.previewBitmap
                if (preview != null && !preview.isRecycled) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(if (tab.url.isBlank() || tab.url == "about:blank") R.drawable.sicon_home else R.drawable.sicon_globe),
                            contentDescription = null,
                            tint = ClaudeTerracotta.copy(alpha = 0.5f),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (tab.url.isBlank() || tab.url == "about:blank") L.common.home else tab.url.substringAfter("://").substringBefore("/"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diagnostic Error & Stall Overlay shown when a web page fails to load or hangs.
 */
@Composable
fun BrowserDiagnosticOverlay(
    tab: BrowserTabSession,
    isDark: Boolean,
    onReload: () -> Unit,
    onSearchGoogle: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }
    val lastErr = tab.lastError
    val isStalled = tab.isStalled
    val targetUrl = lastErr?.url ?: tab.url

    val title = when {
        isStalled -> L.browser.screen.pageLoadingStalled
        lastErr?.description?.contains("SSL", ignoreCase = true) == true -> L.browser.screen.sslSecurityWarning
        lastErr?.errorCode == -1 -> L.browser.screen.rendererProcessCrashed
        else -> L.browser.screen.unableToLoadPage
    }

    val description = when {
        isStalled -> L.browser.screen.thePageIsTakingUnusuallyLong
        !lastErr?.description.isNullOrBlank() -> lastErr?.description ?: L.browser.screen.anUnexpectedNetworkOrConnectionError
        else -> L.browser.screen.couldNotConnectToTheServer
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDark) ai.antigem.theme.AppColors.background.copy(alpha = 0.94f)
                else ai.antigem.theme.AppColors.background.copy(alpha = 0.96f)
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = ai.antigem.theme.AppColors.card
            ),
            border = BorderStroke(1.dp, ai.antigem.theme.AppColors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Icon
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(ClaudeTerracotta.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(if (isStalled) R.drawable.sicon_hourglass else R.drawable.sicon_warning),
                        contentDescription = null,
                        tint = ClaudeTerracotta,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ai.antigem.theme.AppColors.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Failing URL Pill
                if (targetUrl.isNotBlank() && targetUrl != "about:blank") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ai.antigem.theme.AppColors.fill,
                        border = BorderStroke(0.8.dp, ai.antigem.theme.AppColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = targetUrl,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = ai.antigem.theme.AppColors.onBackground
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Error Description
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ai.antigem.theme.AppColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Expandable Telemetry / Console Logs
                val logCount = tab.consoleLogs.size
                val netCount = tab.networkErrors.size
                val recentLogs = remember(logCount, netCount) {
                    tab.consoleLogs.toList().takeLast(5)
                }
                if (recentLogs.isNotEmpty()) {
                    Surface(
                        onClick = { showDetails = !showDetails },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                stateDescription = if (showDetails) L.components.a11y.expanded else L.components.a11y.collapsed
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (showDetails) L.browser.screen.hideDiagnosticLogs else L.browser.screen.showDiagnosticLogsCount(recentLogs.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ClaudeTerracotta
                            )
                            Icon(
                                painter = painterResource(if (showDetails) R.drawable.sicon_chevron_up else R.drawable.sicon_chevron_down),
                                contentDescription = null,
                                tint = ClaudeTerracotta,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showDetails) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ai.antigem.theme.AppColors.fill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                for (log in recentLogs) {
                                    val errColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    Text(
                                        text = "[${log.level}] ${log.message}",
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = if (log.level == "ERROR") ai.antigem.theme.AppColors.danger else errColor
                                        ),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onReload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClaudeTerracotta,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Icon(painterResource(R.drawable.sicon_refresh), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L.common.reload, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onSearchGoogle,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(painterResource(R.drawable.sicon_search), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L.common.search, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(L.common.dismiss, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Covers an AI-controlled Flow tab with an invisible touch blocker and a small see-through status pill near the
 * top, so the user can still watch the page. While the AI is working it only shows that; when the tab is locked
 * it offers a temporary unlock.
 */
@Composable
private fun BrowserAiLockOverlay(busy: Boolean, onScreen: Boolean, onUnlock: () -> Unit) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    // Only while this tab is on screen: the browser stays composed behind chat/Jarvis, and hide()/clearFocus act on
    // the whole app, so a plugin starting in the background would close the keyboard the user is typing with
    androidx.compose.runtime.LaunchedEffect(onScreen) {
        if (onScreen) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.40f),
            modifier = Modifier.padding(top = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, end = if (busy) 14.dp else 4.dp, top = 6.dp, bottom = 6.dp)
            ) {
                if (!busy) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_lock),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (busy) L.browser.screen.aiIsWorking else L.browser.screen.controlledByAi,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                if (!busy) {
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(
                        onClick = onUnlock,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(L.browser.screen.unlock, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ai.antigem.theme.AppColors.warning)
                    }
                }
            }
        }
    }
}
