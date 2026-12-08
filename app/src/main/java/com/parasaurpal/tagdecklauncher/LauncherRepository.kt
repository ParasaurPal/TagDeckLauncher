package com.parasaurpal.tagdecklauncher

import android.content.Context

class LauncherRepository(context: Context) {
    private val prefs = context.getSharedPreferences("tagdeck_launcher", Context.MODE_PRIVATE)

    fun loadSettings(): LauncherSettings = LauncherSettings(
        pageCount = prefs.getInt("page_count", 3).coerceIn(1, 12),
        currentPage = prefs.getInt("current_page", 1).coerceAtLeast(0),
        columns = prefs.getInt("columns", 4).coerceIn(3, 8),
        iconScale = prefs.getFloat("icon_scale", 1f).coerceIn(0.6f, 1.5f),
        labelsVisible = prefs.getBoolean("labels_visible", true),
        dockVisible = prefs.getBoolean("dock_visible", true)
    )

    fun saveSettings(settings: LauncherSettings) {
        prefs.edit()
            .putInt("page_count", settings.pageCount.coerceIn(1, 12))
            .putInt("current_page", settings.currentPage.coerceIn(0, settings.pageCount - 1))
            .putInt("columns", settings.columns.coerceIn(3, 8))
            .putFloat("icon_scale", settings.iconScale.coerceIn(0.6f, 1.5f))
            .putBoolean("labels_visible", settings.labelsVisible)
            .putBoolean("dock_visible", settings.dockVisible)
            .apply()
    }
}
