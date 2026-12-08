package com.parasaurpal.tagdecklauncher

data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val category: String = "Other"
)

data class LauncherItem(
    val id: String,
    val packageName: String,
    val activityName: String,
    val page: Int,
    val x: Float,
    val y: Float,
    val label: String,
    val kind: String = "app",
    val size: Float = 1f,
    val zIndex: Int = 0,
    val appWidgetId: Int = -1,
    val isDocked: Boolean = false,
    val parentFolderId: String? = null
)

data class LauncherSettings(
    val pageCount: Int = 3,
    val currentPage: Int = 1,
    val columns: Int = 4,
    val iconScale: Float = 1f,
    val labelsVisible: Boolean = true,
    val dockVisible: Boolean = true,
    val editMode: Boolean = false
)
