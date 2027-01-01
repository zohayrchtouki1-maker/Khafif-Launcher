package com.mom.launcher

import android.content.Context

enum class IconSizeOption(val label: String, val dpValue: Int) {
    SMALL("صغير", 48),
    MEDIUM("متوسط", 56),
    LARGE("كبير", 64)
}

enum class DrawerThemeOption(val label: String) {
    DARK("داكن"),
    LIGHT("فاتح"),
    AMOLED("أسود AMOLED")
}

data class LauncherSettings(
    val gridColumns: Int = 4,
    val iconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val showClock: Boolean = true,
    val showLabels: Boolean = true,
    val drawerTheme: DrawerThemeOption = DrawerThemeOption.DARK
)

object LauncherPreferences {
    const val MAX_DOCK_APPS = 5
    private const val PREFS_NAME = "khafif_launcher_prefs"

    private const val KEY_GRID_COLUMNS = "grid_columns"
    private const val KEY_ICON_SIZE = "icon_size"
    private const val KEY_SHOW_CLOCK = "show_clock"
    private const val KEY_SHOW_LABELS = "show_labels"
    private const val KEY_DRAWER_THEME = "drawer_theme"

    private const val KEY_DOCK_INITIALIZED = "dock_initialized"
    private const val KEY_HOME_INITIALIZED = "home_initialized"
    private const val KEY_DOCK_PACKAGES = "dock_packages"
    private const val KEY_HOME_PACKAGES = "home_packages"

    private const val SEPARATOR = "|"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(context: Context): LauncherSettings {
        val p = prefs(context)
        val cols = p.getInt(KEY_GRID_COLUMNS, 4).coerceIn(3, 5)
        val iconSize = IconSizeOption.entries.firstOrNull {
            it.name == p.getString(KEY_ICON_SIZE, IconSizeOption.MEDIUM.name)
        } ?: IconSizeOption.MEDIUM
        val drawerTheme = DrawerThemeOption.entries.firstOrNull {
            it.name == p.getString(KEY_DRAWER_THEME, DrawerThemeOption.DARK.name)
        } ?: DrawerThemeOption.DARK
        return LauncherSettings(
            gridColumns = cols,
            iconSize = iconSize,
            showClock = p.getBoolean(KEY_SHOW_CLOCK, true),
            showLabels = p.getBoolean(KEY_SHOW_LABELS, true),
            drawerTheme = drawerTheme
        )
    }

    fun saveSettings(context: Context, settings: LauncherSettings) {
        prefs(context).edit()
            .putInt(KEY_GRID_COLUMNS, settings.gridColumns.coerceIn(3, 5))
            .putString(KEY_ICON_SIZE, settings.iconSize.name)
            .putBoolean(KEY_SHOW_CLOCK, settings.showClock)
            .putBoolean(KEY_SHOW_LABELS, settings.showLabels)
            .putString(KEY_DRAWER_THEME, settings.drawerTheme.name)
            .apply()
    }

    fun loadPinnedPackages(
        context: Context,
        allLaunchable: List<LauncherApp>
    ): Pair<List<String>, List<String>> {
        val p = prefs(context)
        val availableByLower = allLaunchable.associateBy { it.packageName.lowercase() }

        val dockPackages: List<String> = if (p.getBoolean(KEY_DOCK_INITIALIZED, false)) {
            decodeList(p.getString(KEY_DOCK_PACKAGES, "")).take(MAX_DOCK_APPS)
        } else {
            val defaults = pickDefaultDock(allLaunchable, availableByLower)
            p.edit()
                .putString(KEY_DOCK_PACKAGES, encodeList(defaults))
                .putBoolean(KEY_DOCK_INITIALIZED, true)
                .apply()
            defaults
        }

        val homePackages: List<String> = if (p.getBoolean(KEY_HOME_INITIALIZED, false)) {
            decodeList(p.getString(KEY_HOME_PACKAGES, ""))
        } else {
            val defaults = pickDefaultHome(allLaunchable, dockPackages.toSet())
            p.edit()
                .putString(KEY_HOME_PACKAGES, encodeList(defaults))
                .putBoolean(KEY_HOME_INITIALIZED, true)
                .apply()
            defaults
        }

        return homePackages to dockPackages
    }

    fun saveHomePackages(context: Context, packages: List<String>) {
        prefs(context).edit()
            .putString(KEY_HOME_PACKAGES, encodeList(packages.distinct()))
            .putBoolean(KEY_HOME_INITIALIZED, true)
            .apply()
    }

    fun saveDockPackages(context: Context, packages: List<String>) {
        prefs(context).edit()
            .putString(KEY_DOCK_PACKAGES, encodeList(packages.distinct().take(MAX_DOCK_APPS)))
            .putBoolean(KEY_DOCK_INITIALIZED, true)
            .apply()
    }

    private fun pickDefaultDock(
        allLaunchable: List<LauncherApp>,
        availableByLower: Map<String, LauncherApp>
    ): List<String> {
        val chosen = LinkedHashSet<String>()

        fun addMatch(exact: List<String>, keywords: List<String>) {
            if (chosen.size >= MAX_DOCK_APPS) return
            for (pkg in exact) {
                val match = availableByLower[pkg]
                if (match != null && chosen.add(match.packageName)) return
            }
            for (app in allLaunchable) {
                val lower = app.packageName.lowercase()
                if (keywords.any { lower.contains(it) } && chosen.add(app.packageName)) return
            }
        }

        // Phone / Dialer
        addMatch(
            exact = listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer"),
            keywords = listOf("dialer", "incallui", "contacts.dialer", ".phone")
        )
        // Messages / SMS
        addMatch(
            exact = listOf("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging"),
            keywords = listOf("messaging", "mms", "sms")
        )
        // Camera
        addMatch(
            exact = listOf("com.google.android.GoogleCamera", "com.android.camera2", "com.android.camera", "com.sec.android.app.camera"),
            keywords = listOf("camera")
        )
        // Browser / Chrome
        addMatch(
            exact = listOf("com.android.chrome", "org.mozilla.firefox", "com.sec.android.app.sbrowser"),
            keywords = listOf("chrome", "browser")
        )
        // WhatsApp
        addMatch(
            exact = listOf("com.whatsapp", "com.whatsapp.w4b"),
            keywords = listOf("whatsapp")
        )

        // Fallback if fewer than 4 apps matched
        if (chosen.size < 4) {
            for (app in allLaunchable) {
                if (chosen.size >= 4) break
                chosen.add(app.packageName)
            }
        }

        return chosen.take(MAX_DOCK_APPS).toList()
    }

    private fun pickDefaultHome(
        allLaunchable: List<LauncherApp>,
        dockSet: Set<String>
    ): List<String> {
        val chosen = LinkedHashSet<String>()
        val priorityKeywords = listOf(
            "whatsapp",
            "youtube",
            "settings",
            "photos",
            "gallery",
            "vending",
            "com.google.android.gm",
            "maps",
            "deskclock",
            "clock",
            "calculator"
        )

        for (keyword in priorityKeywords) {
            if (chosen.size >= 8) break
            val match = allLaunchable.firstOrNull { app ->
                app.packageName !in dockSet &&
                    app.packageName !in chosen &&
                    app.packageName.lowercase().contains(keyword)
            }
            if (match != null) {
                chosen.add(match.packageName)
            }
        }

        for (app in allLaunchable) {
            if (chosen.size >= 8) break
            if (app.packageName !in dockSet) {
                chosen.add(app.packageName)
            }
        }

        return chosen.toList()
    }

    private fun encodeList(list: List<String>): String = list.joinToString(SEPARATOR)

    private fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
}
