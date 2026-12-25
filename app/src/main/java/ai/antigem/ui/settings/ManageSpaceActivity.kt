package ai.antigem.ui.settings

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.storage.StorageManager
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.ClaudeTerracotta
import ai.antigem.theme.GeminiBlue
import ai.antigem.theme.GeminiTheme
import ai.antigem.theme.QuotaGreen
import ai.antigem.theme.isSystemInDarkThemeRobust
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files

class ManageSpaceActivity : ComponentActivity() {

    private val authPreferences: AuthPreferences by lazy { AuthPreferences(applicationContext) }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, ManageSpaceActivity::class.java)
        }

        fun isShieldEnabled(context: Context): Boolean {
            return try {
                val state = context.packageManager.getComponentEnabledSetting(getComponentName(context))
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                        state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            } catch (_: Exception) {
                true
            }
        }

        fun setShieldEnabled(context: Context, enabled: Boolean) {
            try {
                val newState = if (enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                context.packageManager.setComponentEnabledSetting(
                    getComponentName(context),
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            } catch (e: Exception) {
                android.util.Log.e("ManageSpaceActivity", "Failed to update ManageSpaceActivity enabled state: ${e.message}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val initialThemeMode = remember { authPreferences.getThemeModeSync() }
            val themeMode by authPreferences.themeMode.collectAsState(initial = initialThemeMode)
            val isSystemDark = isSystemInDarkThemeRobust()
            val useDarkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemDark
            }

            GeminiTheme(darkTheme = useDarkTheme) {
                ManageSpaceScreen(
                    onBack = { finish() },
                    onFactoryReset = {
                        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                        am?.clearApplicationUserData()
                    }
                )
            }
        }
    }
}

private data class StorageItemEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val path: File,
    val bytes: Long,
    val iconRes: Int,
    val safeToDelete: Boolean = true,
    val warningNote: String? = null
)

private data class StorageCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val accent: Color,
    val totalBytes: Long,
    val items: List<StorageItemEntry>
)

private fun safeDirSize(target: File?): Long {
    if (target == null || !target.exists()) return 0L
    try {
        if (Files.isSymbolicLink(target.toPath())) return 0L
        if (target.isFile) return target.length()
    } catch (_: Exception) {
        return 0L
    }
    var sum = 0L
    try {
        target.walkTopDown()
            .onEnter { dir ->
                try {
                    !Files.isSymbolicLink(dir.toPath())
                } catch (_: Exception) {
                    false
                }
            }
            .forEach { file ->
                try {
                    if (file.isFile && !Files.isSymbolicLink(file.toPath())) {
                        sum += file.length()
                    }
                } catch (_: Exception) {}
            }
    } catch (_: Exception) {}
    return sum
}

private fun deleteWithoutFollowingSymlinks(target: File): Boolean {
    if (!target.exists()) return true
    try {
        if (Files.isSymbolicLink(target.toPath())) {
            return target.delete()
        }
        if (target.isDirectory) {
            target.listFiles()?.forEach { child ->
                deleteWithoutFollowingSymlinks(child)
            }
        }
        return target.delete()
    } catch (_: Exception) {
        return false
    }
}

private fun scanStorageCategories(context: Context): Pair<List<StorageCategory>, Long> {
    val filesDir = context.filesDir
    val homeDir = File(filesDir, "home")
    val dataRoot = context.dataDir ?: filesDir.parentFile ?: filesDir

    fun entry(
        id: String,
        title: String,
        subtitle: String,
        file: File,
        iconRes: Int,
        safeToDelete: Boolean = true,
        warningNote: String? = null,
        knownBytes: Long? = null
    ): StorageItemEntry? {
        if (!file.exists()) return null
        val size = knownBytes ?: safeDirSize(file)
        if (size <= 0L && !file.isDirectory) return null
        if (size == 0L && (file.listFiles()?.isEmpty() != false)) return null
        return StorageItemEntry(
            id = id,
            title = title,
            subtitle = subtitle,
            path = file,
            bytes = size,
            iconRes = iconRes,
            safeToDelete = safeToDelete,
            warningNote = warningNote
        )
    }

    // 1. Agent Skills, Extensions & Agent Data
    val skillEntries = mutableListOf<StorageItemEntry>()
    val skillContainers = listOf(
        Triple("Antigravity (~/.gemini)", File(homeDir, ".gemini"), R.drawable.sicon_agent_agy),
        Triple("Claude Code (~/.claude)", File(homeDir, ".claude"), R.drawable.sicon_agent_claude),
        Triple("OpenCode (~/.opencode)", File(homeDir, ".opencode"), R.drawable.sicon_agent_opencode),
        Triple("Codex (~/.codex)", File(homeDir, ".codex"), R.drawable.sicon_agent_codex),
        Triple("Shared Agent Skills (~/.agents)", File(homeDir, ".agents"), R.drawable.sicon_robot)
    )
    for ((agentLabel, rootDir, iconRes) in skillContainers) {
        if (!rootDir.exists()) continue
        val total = safeDirSize(rootDir)
        if (total > 0L) {
            skillEntries += StorageItemEntry(
                id = "agent_root_${rootDir.name}",
                title = agentLabel,
                subtitle = rootDir.absolutePath,
                path = rootDir,
                bytes = total,
                iconRes = iconRes,
                safeToDelete = true,
                warningNote = "Deletes installed skills, extensions, and local state for ${agentLabel.substringBefore(" (")}. You may need to re-sign in or reinstall skills."
            )
        }
        val skillSubdirs = listOf(
            File(rootDir, "skills"),
            File(rootDir, "antigravity/skills"),
            File(rootDir, "plugins"),
            File(rootDir, "extensions")
        )
        for (sub in skillSubdirs) {
            if (!sub.isDirectory) continue
            sub.listFiles()?.sortedByDescending { safeDirSize(it) }?.forEach { skillFolder ->
                val sz = safeDirSize(skillFolder)
                if (sz > 0L) {
                    skillEntries += StorageItemEntry(
                        id = "skill_${rootDir.name}_${sub.name}_${skillFolder.name}",
                        title = "${skillFolder.name} (${agentLabel.substringBefore(" (")})",
                        subtitle = "${sub.name}/${skillFolder.name}",
                        path = skillFolder,
                        bytes = sz,
                        iconRes = R.drawable.sicon_extension,
                        safeToDelete = true,
                        warningNote = "Removes only the '${skillFolder.name}' skill/plugin."
                    )
                }
            }
        }
    }
    listOf(
        Triple("AI Memories", File(homeDir, ".antigem/memory"), R.drawable.sicon_brain),
        Triple("Teams Data", File(homeDir, ".antigem/teams"), R.drawable.sicon_groups),
        Triple("Bridge State (~/.antigem_bridge)", File(homeDir, ".antigem_bridge"), R.drawable.sicon_server)
    ).forEach { (title, dir, icon) ->
        entry("agent_${dir.name}", title, dir.absolutePath, dir, icon, warningNote = "Clears saved $title.")?.let {
            skillEntries += it
        }
    }

    // 2. Package & Build Caches (safe to clean)
    val cacheEntries = listOfNotNull(
        entry("app_cache", "App Temporary Cache", "cache/", context.cacheDir, R.drawable.sicon_broom),
        entry("app_code_cache", "App Code Cache", "code_cache/", context.codeCacheDir, R.drawable.sicon_broom),
        entry("cache_uv", "Python uv Package Cache", "~/.cache/uv", File(homeDir, ".cache/uv"), R.drawable.sicon_broom),
        entry("cache_pip", "Python pip Cache", "~/.cache/pip", File(homeDir, ".cache/pip"), R.drawable.sicon_broom),
        entry("cache_npm", "Node npm Cache", "~/.npm", File(homeDir, ".npm"), R.drawable.sicon_broom),
        entry("cache_cargo", "Rust Cargo Cache", "~/.cargo", File(homeDir, ".cargo"), R.drawable.sicon_broom, warningNote = "Removes downloaded crates and cargo binaries; they will be re-downloaded if needed."),
        entry("cache_opencode", "OpenCode Cache", "~/.cache/opencode", File(homeDir, ".cache/opencode"), R.drawable.sicon_broom),
        entry("cache_gh", "GitHub CLI Cache", "~/.cache/gh", File(homeDir, ".cache/gh"), R.drawable.sicon_broom),
        entry("logs_dir", "Agent & Runtime Logs", "~/logs", File(homeDir, "logs"), R.drawable.sicon_file_text),
        entry("ext_host_log", "Extension Host Log", "~/extension-host.log", File(homeDir, "extension-host.log"), R.drawable.sicon_file_text)
    ).sortedByDescending { it.bytes }

    // 3. On-Device Models, Termux & Chroots
    val envEntries = mutableListOf<StorageItemEntry>()
    val chrootBase = File(homeDir, ".antigem/chroots")
    if (chrootBase.isDirectory) {
        chrootBase.listFiles()?.forEach { chrootDir ->
            val sz = safeDirSize(chrootDir)
            if (sz > 0L) {
                envEntries += StorageItemEntry(
                    id = "chroot_${chrootDir.name}",
                    title = "Ubuntu Chroot: ${chrootDir.name}",
                    subtitle = chrootDir.absolutePath,
                    path = chrootDir,
                    bytes = sz,
                    iconRes = R.drawable.sicon_desktop,
                    safeToDelete = true,
                    warningNote = "Deletes this Ubuntu chroot filesystem and all packages inside it."
                )
            }
        }
    }
    listOf(
        Triple("On-Device Data (~/.local/share)", File(homeDir, ".local/share"), R.drawable.sicon_cpu),
        Triple("Installed CLI Binaries (~/.local/bin)", File(homeDir, ".local/bin"), R.drawable.sicon_terminal),
        Triple("No-Backup Data (Models / Internal)", context.noBackupFilesDir, R.drawable.sicon_sd_storage)
    ).forEach { (title, dir, icon) ->
        entry("env_${dir.name}", title, dir.absolutePath, dir, icon, warningNote = "Removing this may require re-downloading on-device AI models or CLI binaries.")?.let {
            envEntries += it
        }
    }
    entry(
        id = "termux_usr",
        title = "Termux Linux Environment (usr/)",
        subtitle = "Core shell, Python, Node, Git, OpenSSH & agent CLIs",
        file = File(filesDir, "usr"),
        iconRes = R.drawable.sicon_terminal,
        safeToDelete = false,
        warningNote = "Core Termux system! Only delete if you plan to reinstall the built-in environment from scratch."
    )?.let { envEntries += it }

    // 4. Browser, Uploads & App Media
    val appDataEntries = listOfNotNull(
        entry("uploads", "Chat Uploads & Attachments", "~/.antigem/uploads", File(homeDir, ".antigem/uploads"), R.drawable.sicon_image),
        entry("claude_attach", "Claude Attachments", "~/.antigem/claude-attachments", File(homeDir, ".antigem/claude-attachments"), R.drawable.sicon_attach_file),
        entry("webview", "Browser Cookies, Cache & Storage", "app_webview/", File(dataRoot, "app_webview"), R.drawable.sicon_globe, warningNote = "Clears in-app browser cookies and signed-in sessions across browser tabs."),
        entry("browser_ext", "Browser Extensions", "browser-extensions/", File(filesDir, "browser-extensions"), R.drawable.sicon_extension),
        entry("miniapps_data", "Mini-Apps", "miniapps/ & ~/mini-apps", File(filesDir, "miniapps"), R.drawable.sicon_apps),
        entry("home_miniapps", "Generated Mini-Apps", "~/mini-apps", File(homeDir, "mini-apps"), R.drawable.sicon_apps),
        entry("local_chats", "On-Device Chat History", "local_chats/", File(filesDir, "local_chats"), R.drawable.sicon_chat),
        entry("notes_dir", "Saved Notes", "notes/", File(filesDir, "notes"), R.drawable.sicon_notes)
    ).sortedByDescending { it.bytes }

    // 5. Projects Workspace (explicit per-project visibility)
    val projectEntries = mutableListOf<StorageItemEntry>()
    val projectsRoot = File(homeDir, "projects")
    if (projectsRoot.isDirectory) {
        projectsRoot.listFiles()?.sortedByDescending { safeDirSize(it) }?.forEach { proj ->
            val sz = safeDirSize(proj)
            if (sz > 0L) {
                projectEntries += StorageItemEntry(
                    id = "proj_${proj.name}",
                    title = proj.name,
                    subtitle = proj.absolutePath,
                    path = proj,
                    bytes = sz,
                    iconRes = R.drawable.sicon_folder,
                    safeToDelete = true,
                    warningNote = "Permanently deletes the '${proj.name}' project folder and its source files from phone storage!"
                )
            }
        }
    }

    val categories = listOf(
        StorageCategory(
            id = "caches",
            title = "Safe Caches & Logs",
            subtitle = "uv, pip, npm, cargo, app cache & logs — safe to clean",
            iconRes = R.drawable.sicon_broom,
            accent = QuotaGreen,
            totalBytes = cacheEntries.sumOf { it.bytes },
            items = cacheEntries
        ),
        StorageCategory(
            id = "skills",
            title = "Agent Skills, Extensions & Memory",
            subtitle = "Antigravity, Claude Code, OpenCode, Codex & shared skills",
            iconRes = R.drawable.sicon_extension,
            accent = GeminiBlue,
            totalBytes = skillContainers.mapNotNull { (_, d, _) -> if (d.exists()) safeDirSize(d) else null }.sum() +
                listOf(File(homeDir, ".antigem/memory"), File(homeDir, ".antigem/teams"), File(homeDir, ".antigem_bridge")).sumOf { safeDirSize(it) },
            items = skillEntries
        ),
        StorageCategory(
            id = "env",
            title = "Environments, Runtimes & Local AI",
            subtitle = "Termux packages, CLI binaries, Ubuntu chroots & models",
            iconRes = R.drawable.sicon_cpu,
            accent = Color(0xFF9C7CF4),
            totalBytes = envEntries.sumOf { it.bytes },
            items = envEntries.sortedByDescending { it.bytes }
        ),
        StorageCategory(
            id = "appdata",
            title = "Browser, Uploads & App Media",
            subtitle = "Attachments, WebView data, extensions, notes & mini-apps",
            iconRes = R.drawable.sicon_globe,
            accent = Color(0xFF28B5D8),
            totalBytes = appDataEntries.sumOf { it.bytes },
            items = appDataEntries
        ),
        StorageCategory(
            id = "projects",
            title = "Projects Workspace",
            subtitle = "~/projects — inspect per-project disk footprint",
            iconRes = R.drawable.sicon_folder,
            accent = ClaudeTerracotta,
            totalBytes = projectEntries.sumOf { it.bytes },
            items = projectEntries
        )
    )

    val safeCacheTotal = cacheEntries.filter { it.id != "cache_cargo" }.sumOf { it.bytes }
    return categories to safeCacheTotal
}

@Composable
private fun ManageSpaceScreen(
    onBack: () -> Unit,
    onFactoryReset: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var cacheBytes by remember { mutableLongStateOf(0L) }
    var safeCacheTotalBytes by remember { mutableLongStateOf(0L) }
    var totalDataBytes by remember { mutableLongStateOf(0L) }
    var isCalculating by remember { mutableStateOf(true) }
    var categories by remember { mutableStateOf<List<StorageCategory>>(emptyList()) }
    val expandedCategories = remember {
        mutableStateMapOf("caches" to true, "skills" to true)
    }

    var pendingDeleteItem by remember { mutableStateOf<StorageItemEntry?>(null) }
    var showCleanAllSafeDialog by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }
    var showResetPasswordDialog by remember { mutableStateOf(false) }
    var resetPasswordInput by remember { mutableStateOf("") }

    fun refreshSizes() {
        scope.launch(Dispatchers.IO) {
            isCalculating = true
            var cache = 0L
            var total = 0L
            var calculatedViaStats = false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
                    if (storageStatsManager != null) {
                        val stats = storageStatsManager.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            context.packageName,
                            Process.myUserHandle()
                        )
                        cache = stats.cacheBytes
                        total = stats.dataBytes + stats.appBytes
                        calculatedViaStats = true
                    }
                } catch (e: Exception) {
                    android.util.Log.w("ManageSpaceActivity", "StorageStatsManager query failed: ${e.message}")
                }
            }

            if (!calculatedViaStats) {
                try {
                    cache = safeDirSize(context.cacheDir) + safeDirSize(context.codeCacheDir)
                    val dataDir = context.dataDir
                    total = if (dataDir != null && dataDir.exists()) {
                        safeDirSize(dataDir)
                    } else {
                        safeDirSize(context.filesDir) + cache
                    }
                } catch (_: Exception) {}
            }

            val (scannedCategories, safeCacheSum) = scanStorageCategories(context)

            withContext(Dispatchers.Main) {
                cacheBytes = cache
                safeCacheTotalBytes = maxOf(cache, safeCacheSum)
                totalDataBytes = maxOf(total, scannedCategories.sumOf { it.totalBytes })
                categories = scannedCategories
                isCalculating = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshSizes()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.sicon_arrow_back), contentDescription = L.common.back)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kernex Space Manager",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = L.settings.manageSpaceActivity.safeStorageAndDataLossProtection,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = { if (!isCalculating) refreshSizes() }) {
                    Icon(painterResource(R.drawable.sicon_refresh), contentDescription = "Refresh")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Total Footprint Card + Category Proportions Bar
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ClaudeTerracotta.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painterResource(R.drawable.sicon_storage), contentDescription = null, tint = ClaudeTerracotta, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L.settings.manageSpaceActivity.totalAppFootprint, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isCalculating) L.settings.manageSpaceActivity.calculatingStorage else Formatter.formatFileSize(context, totalDataBytes),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = ClaudeTerracotta
                            )
                        }
                    }

                    if (isCalculating) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = ClaudeTerracotta
                        )
                    } else if (categories.isNotEmpty()) {
                        val denom = categories.sumOf { it.totalBytes }.coerceAtLeast(1L).toFloat()
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        ) {
                            categories.forEach { cat ->
                                val weight = (cat.totalBytes / denom).coerceAtLeast(0f)
                                if (weight > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(weight)
                                            .height(8.dp)
                                            .background(cat.accent)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = L.settings.manageSpaceActivity.thisIncludesYourTermuxLinuxPackages,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Safe Cache Cleanup Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(R.drawable.sicon_broom), contentDescription = null, tint = QuotaGreen, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(L.settings.manageSpaceActivity.temporaryCache, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isCalculating) L.settings.manageSpaceActivity.calculatingStorage
                            else "Reclaimable caches: ${Formatter.formatFileSize(context, safeCacheTotalBytes)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showCleanAllSafeDialog = true },
                        enabled = !isCalculating && safeCacheTotalBytes > 0L,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clean Caches", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "DETAILED STORAGE BREAKDOWN",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Detailed Category Accordions
            categories.forEach { category ->
                val isExpanded = expandedCategories[category.id] == true
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedCategories[category.id] = !isExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(category.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(category.iconRes),
                                    contentDescription = null,
                                    tint = category.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(category.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    category.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = Formatter.formatFileSize(context, category.totalBytes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = category.accent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                painter = painterResource(
                                    if (isExpanded) R.drawable.sicon_chevron_up else R.drawable.sicon_chevron_down
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (category.items.isEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    Text(
                                        text = "Nothing stored in this category.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    )
                                } else {
                                    category.items.forEach { item ->
                                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                painter = painterResource(item.iconRes),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.subtitle,
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = Formatter.formatFileSize(context, item.bytes),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                            )
                                            IconButton(
                                                onClick = { pendingDeleteItem = item },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.sicon_delete),
                                                    contentDescription = "Delete ${item.title}",
                                                    tint = if (item.safeToDelete) MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Full Reset (Danger Zone with Confirmation)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.sicon_warning), contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = L.settings.manageSpaceActivity.dangerZoneFactoryReset,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = L.settings.manageSpaceActivity.performsACompleteWipeOfAll,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showResetConfirmation = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painterResource(R.drawable.sicon_delete_forever), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L.settings.manageSpaceActivity.wipeAllAppData)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Confirm clean all safe caches
    if (showCleanAllSafeDialog) {
        AlertDialog(
            onDismissRequest = { showCleanAllSafeDialog = false },
            icon = { Icon(painterResource(R.drawable.sicon_broom), contentDescription = null, tint = QuotaGreen) },
            title = { Text("Clean Safe Caches?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Deletes app temporary cache, code cache, Python uv/pip caches, npm cache, OpenCode/gh caches, and log files (${Formatter.formatFileSize(context, safeCacheTotalBytes)}). Projects, skills, and settings stay intact."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCleanAllSafeDialog = false
                    scope.launch(Dispatchers.IO) {
                        val home = File(context.filesDir, "home")
                        listOf(
                            context.cacheDir,
                            context.codeCacheDir,
                            File(home, ".cache/uv"),
                            File(home, ".cache/pip"),
                            File(home, ".npm"),
                            File(home, ".cache/opencode"),
                            File(home, ".cache/gh"),
                            File(home, "logs"),
                            File(home, "extension-host.log")
                        ).forEach { runCatching { deleteWithoutFollowingSymlinks(it) } }
                        refreshSizes()
                    }
                }) { Text("Clean") }
            },
            dismissButton = {
                TextButton(onClick = { showCleanAllSafeDialog = false }) { Text(L.common.cancel) }
            }
        )
    }

    // Confirm single-item delete
    pendingDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            icon = {
                Icon(
                    painterResource(if (target.safeToDelete) R.drawable.sicon_delete else R.drawable.sicon_warning),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete ${target.title}?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Frees ${Formatter.formatFileSize(context, target.bytes)}",
                        fontWeight = FontWeight.SemiBold,
                        color = ClaudeTerracotta
                    )
                    Text(
                        target.warningNote ?: "This removes '${target.subtitle}' permanently.",
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteItem = null
                        scope.launch(Dispatchers.IO) {
                            deleteWithoutFollowingSymlinks(target.path)
                            refreshSizes()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(L.common.delete) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) { Text(L.common.cancel) }
            }
        )
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            icon = { Icon(painterResource(R.drawable.sicon_warning), contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(L.settings.manageSpaceActivity.confirmFullReset, fontWeight = FontWeight.Bold) },
            text = { Text(L.settings.manageSpaceActivity.areYouSureYouWantTo) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmation = false
                        resetPasswordInput = ""
                        showResetPasswordDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(L.settings.manageSpaceActivity.proceedToConfirmation)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text(L.common.cancel)
                }
            }
        )
    }

    if (showResetPasswordDialog) {
        val isMatch = resetPasswordInput.trim() == "iknowwhatiamdoing"  // i18n: keep (compared with what the user types)
        AlertDialog(
            onDismissRequest = {
                showResetPasswordDialog = false
                resetPasswordInput = ""
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.sicon_lock),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = L.settings.manageSpaceActivity.confirmDestruction,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = L.settings.manageSpaceActivity.toConfirmAndPermanentlyWipeAll,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "iknowwhatiamdoing", // typed back and compared: never translated  // i18n: keep (compared with what the user types)
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = ClaudeTerracotta,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    OutlinedTextField(
                        value = resetPasswordInput,
                        onValueChange = { resetPasswordInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        isError = resetPasswordInput.isNotEmpty() && !isMatch
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isMatch) {
                            showResetPasswordDialog = false
                            resetPasswordInput = ""
                            onFactoryReset()
                        }
                    },
                    enabled = isMatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(L.settings.manageSpaceActivity.deleteEverything, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showResetPasswordDialog = false
                        resetPasswordInput = ""
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(L.common.cancel)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
