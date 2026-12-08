package com.parasaurpal.tagdecklauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LauncherRepository(context: Context) {
    private val prefs = context.getSharedPreferences("tagdeck_launcher", Context.MODE_PRIVATE)

    fun loadSettings(): LauncherSettings {
        val pageCount = prefs.getInt("page_count", 3).coerceIn(1, 12)
        return LauncherSettings(
            pageCount = pageCount,
            currentPage = prefs.getInt("current_page", 1).coerceIn(0, pageCount - 1),
            columns = prefs.getInt("columns", 4).coerceIn(3, 8),
            iconScale = prefs.getFloat("icon_scale", 1f).coerceIn(0.6f, 1.5f),
            labelsVisible = prefs.getBoolean("labels_visible", true),
            dockVisible = prefs.getBoolean("dock_visible", true)
        )
    }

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

    fun loadFavorites(): Set<String> = prefs.getStringSet("favorite_apps", emptySet())?.toSet() ?: emptySet()

    fun saveFavorites(favorites: Set<String>) {
        prefs.edit().putStringSet("favorite_apps", favorites.toSet()).apply()
    }

    fun loadItems(): List<LauncherItem> = runCatching {
        val array = JSONArray(prefs.getString("workspace_items", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(LauncherItem(
                    id = item.getString("id"),
                    packageName = item.getString("package"),
                    activityName = item.getString("activity"),
                    page = item.getInt("page"),
                    x = item.getDouble("x").toFloat(),
                    y = item.getDouble("y").toFloat(),
                    label = item.getString("label"),
                    kind = item.optString("kind", "app"),
                    size = item.optDouble("size", 1.0).toFloat(),
                    zIndex = item.optInt("z", 0),
                    appWidgetId = item.optInt("widget_id", -1),
                    isDocked = item.optBoolean("docked", false),
                    parentFolderId = item.optString("folder_parent", "").takeIf { it.isNotBlank() }
                ))
            }
        }
    }.getOrDefault(emptyList())

    fun saveItems(items: List<LauncherItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("package", item.packageName)
                put("activity", item.activityName)
                put("page", item.page)
                put("x", item.x)
                put("y", item.y)
                put("label", item.label)
                put("kind", item.kind)
                put("size", item.size)
                put("z", item.zIndex)
                put("widget_id", item.appWidgetId)
                put("docked", item.isDocked)
                put("folder_parent", item.parentFolderId ?: "")
            })
        }
        prefs.edit().putString("workspace_items", array.toString()).apply()
    }
}
