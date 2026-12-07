package ai.antigem.ui.settings.search

import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.SettingsIndexEntry.Kind
import android.content.Context

/** Builds what Settings search finds, in the app's language now. */
internal object SettingsSearchData {
    /** Not pages to open from search: the main page, notices, and pages that need a choice first (their sub-pages are in). */
    private val NOT_PAGES = setOf(
        SettingsSection.MAIN, SettingsSection.THEMES, SettingsSection.TERMUX_ONLY, SettingsSection.LANGUAGE_TEXTS, SettingsSection.PET_EDIT,
        SettingsSection.CLAUDE_PAGE, SettingsSection.OPENCODE_PAGE, SettingsSection.CODEX_PAGE, SettingsSection.DSH_PAGE,
    )

    /** The sub-page enums' titles and subtitles: (name, title, subtitle). */
    private fun subPages(section: SettingsSection): List<Triple<String, String, String>> = when (section) {
        SettingsSection.CLAUDE_PAGE -> ai.antigem.ui.claude.ClaudeSettingsPage.entries.map { Triple(it.name, it.title, it.subtitle) }
        SettingsSection.OPENCODE_PAGE -> ai.antigem.ui.opencode.OpenCodeSettingsPage.entries.map { Triple(it.name, it.title, it.subtitle) }
        SettingsSection.CODEX_PAGE -> ai.antigem.ui.codex.CodexSettingsPage.entries.map { Triple(it.name, it.title, it.subtitle) }
        SettingsSection.DSH_PAGE -> ai.antigem.ui.dsh.DshSettingsPage.entries.map { Triple(it.name, it.title, it.subtitle) }
        else -> emptyList()
    }

    /** A sub-page's title (a pet's name for a pet's page), null when [page] is none or unknown. */
    fun pageTitle(section: SettingsSection, page: String?): String? {
        if (page == null) return null
        if (section == SettingsSection.PET_EDIT) return runCatching { ai.antigem.ui.components.pet.PetKind.of(page).displayName }.getOrNull()
        return subPages(section).firstOrNull { it.first == page }?.second
    }

    /** The pages from the top down to [section] (the main page left out). */
    fun chain(section: SettingsSection): List<SettingsSection> {
        val out = ArrayList<SettingsSection>()
        var s = section
        var guard = 0
        while (s != SettingsSection.MAIN && guard++ < 8) {
            out.add(0, s)
            s = s.parent
        }
        return out
    }

    /** "Agents › Chat alerts": [section]'s place, its sub-page's title instead of the generic one. */
    fun path(section: SettingsSection, page: String?, includeSelf: Boolean = true): String {
        val c = chain(section).let { if (includeSelf) it else it.dropLast(1) }
        return c.mapIndexed { i, s -> if (i == c.lastIndex && s == section) pageTitle(s, page) ?: s.title else s.title }
            .joinToString(" › ")
    }

    /** The top page [section] is under (the group a result shows in). */
    fun top(section: SettingsSection): SettingsSection = chain(section).firstOrNull() ?: section

    /**
     * Everything searchable now: the rows the build found, every page and sub-page, and [dynamic] items. [available]
     * leaves out pages the user can't open now (an agent that is off).
     */
    fun build(available: (SettingsSection) -> Boolean, dynamic: List<SettingsIndexEntry>): SettingsSearchIndex {
        val out = ArrayList<SettingsIndexEntry>(GeneratedSettingsIndex.COUNT + 120 + dynamic.size)
        // pages
        for (s in SettingsSection.entries) {
            if (s in NOT_PAGES || !available(s)) continue
            out += SettingsIndexEntry("page:${s.name}", s, null, s.title, s.subtitle, "", null, Kind.PAGE, path(s, null, includeSelf = false))
        }
        for (s in listOf(SettingsSection.CLAUDE_PAGE, SettingsSection.OPENCODE_PAGE, SettingsSection.CODEX_PAGE, SettingsSection.DSH_PAGE)) {
            if (!available(s)) continue
            for ((name, title, subtitle) in subPages(s)) {
                out += SettingsIndexEntry("page:${s.name}:$name", s, name, title, subtitle, "", null, Kind.PAGE, path(s, null, includeSelf = false))
            }
        }
        // rows (written by the build from every searchableSetting(…) / SearchableSetting(…))
        val lines = GeneratedSettingsIndex.DATA.split('\n')
        for (i in 0 until GeneratedSettingsIndex.COUNT) {
            val f = lines.getOrNull(i)?.split('\t') ?: continue
            val section = GeneratedSettingsIndex.section(i)
            if (!available(section)) continue
            val page = f.getOrNull(1)?.takeIf { it.isNotEmpty() }
            out += SettingsIndexEntry(
                id = f[0], section = section, page = page,
                title = GeneratedSettingsIndex.title(i), hint = GeneratedSettingsIndex.hint(i),
                keywords = f.getOrNull(2).orEmpty(), jarvis = f.getOrNull(3)?.takeIf { it.isNotEmpty() },
                kind = Kind.SETTING, path = path(section, page)
            )
        }
        out += dynamic.filter { available(it.section) }
        return SettingsSearchIndex(out)
    }

    /** Things the app has now: Aixen appearance/glass/background items, languages, pets and the Antigravity MCP servers ([mcpNames]). */
    fun dynamic(context: Context, mcpNames: List<String>): List<SettingsIndexEntry> {
        val out = ArrayList<SettingsIndexEntry>()
        val apPath = path(SettingsSection.APPEARANCE, null)
        fun addApp(id: String, subTab: String, title: String, hint: String?, keywords: String) {
            out += SettingsIndexEntry(id, SettingsSection.APPEARANCE, subTab, title, hint, keywords, null, Kind.SETTING, apPath)
        }
        addApp("aixen:theme_presets", "sub:0", "App Theme", "Gradient theme presets & custom editor", "theme gradient sky pink dark light")
        addApp("aixen:interface_appearance", "sub:0", "Interface Appearance", "Light Mode, Dark Mode, System", "light dark system mode wallpaper tone")
        addApp("aixen:amoled", "sub:0", "AMOLED Black Mode", "Pure pitch-black (#000000) background for OLED power saving", "amoled oled dark black")
        addApp("aixen:system_font", "sub:0", "Use System Font", "Use device native typography across the interface", "font typography devanagari viaura")
        addApp("aixen:haptics", "sub:0", "Haptic Feedback", "Use subtle vibration feedback for key actions and interactions", "haptic vibration tactile feedback")
        addApp("aixen:app_scale", "sub:0", "Application Scale / Zoom", "Display zoom & UI scaling", "scale zoom size ui")
        addApp("aixen:glass_blur_opacity", "sub:0", "UI Glass Blur & Opacity", "Controls buttons, menus, popups & panels", "glass blur opacity transparency")
        addApp("aixen:wallpaper", "sub:0", "Chat Wallpaper", "Custom chat wallpaper & art background", "wallpaper background image fade")
        addApp("aixen:liquid_glass", "sub:1", "Liquid Glass", "Frosted glassy effect: translucent blur, specular border, rounded surfaces", "liquid glass frosted blur optics")
        addApp("aixen:liquid_controls", "sub:1", "Liquid Glass Sliders & Switches", "Sliders and ON / OFF switches use liquid glass and theme gradient", "sliders switches liquid glass")
        addApp("aixen:liquid_opacity", "sub:1", "Opacity", "Strength of the blurred backdrop behind the glass", "liquid glass opacity")
        addApp("aixen:liquid_blur", "sub:1", "Blur", "How frosted the glass looks", "liquid glass blur")
        addApp("aixen:liquid_tint", "sub:1", "Tint Opacity", "Colour wash on top of the glass", "liquid glass tint")
        addApp("aixen:liquid_refraction_h", "sub:1", "Refraction Height", "How far from the edge the glass bends", "liquid glass refraction")
        addApp("aixen:liquid_refraction_a", "sub:1", "Refraction Amount", "How strongly the edge bends", "liquid glass refraction")
        addApp("aixen:liquid_depth", "sub:1", "Depth Effect", "Adds depth shading to the bent edge", "liquid glass depth")
        addApp("aixen:liquid_ca", "sub:1", "Chromatic Aberration", "Slight colour fringe at the glass edge", "liquid glass chromatic aberration")
        addApp("aixen:liquid_vibrancy", "sub:1", "Vibrancy", "Boosts the colours seen through the glass", "liquid glass vibrancy")
        addApp("aixen:liquid_highlight", "sub:1", "Highlight Style", "Look of the specular glass border", "liquid glass border highlight strength width blur")
        addApp("aixen:bg_animation", "sub:2", "Background Animation", "Animated backdrop behind screens, click effects, nature & sky", "background animation aurora stars snow rain")
        addApp("aixen:bg_parallax", "sub:2", "Parallax effect", "Smooth background shifting when tilting the device", "parallax tilt sensor background")
        addApp("aixen:bg_over_wallpaper", "sub:2", "Show over wallpaper", "Also play animation while Appearance is System", "background wallpaper system")
        addApp("aixen:bg_seasonal", "sub:2", "Seasonal themes", "Festive backgrounds during holidays", "seasonal festival diwali holi background")
        runCatching {
            for (l in ai.antigem.i18n.LanguageManager.languages) {
                out += SettingsIndexEntry("lang:${l.id}", SettingsSection.LANGUAGE, null, l.name,
                    l.nativeName.takeIf { it.isNotBlank() && it != l.name }, "language ${l.code}", null, Kind.ITEM,
                    path(SettingsSection.LANGUAGE, null))
            }
        }
        runCatching {
            for (p in ai.antigem.ui.components.pet.PetKind.entries) {
                if (p == ai.antigem.ui.components.pet.PetKind.PACK) continue
                out += SettingsIndexEntry("pet:${p.id}", SettingsSection.PET_EDIT, p.id, p.displayName, null, "pet",
                    null, Kind.ITEM, path(SettingsSection.PETS, null))
            }
        }
        for (name in mcpNames.distinct()) {
            out += SettingsIndexEntry("mcp:$name", SettingsSection.MCP, null, name, null, "mcp server", null, Kind.ITEM,
                path(SettingsSection.MCP, null))
        }
        return out
    }
}
