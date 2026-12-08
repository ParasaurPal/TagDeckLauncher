package com.parasaurpal.tagdecklauncher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.util.UUID

class MainActivity : ComponentActivity() {
    private lateinit var widgetHost: AppWidgetHost
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var repository: LauncherRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        repository = LauncherRepository(this)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, 0x5444)
        setContent {
            MaterialTheme {
                LauncherScreen(
                    loadApps = { queryLaunchableApps() },
                    initialFavorites = repository.loadFavorites(),
                    onFavoritesChanged = repository::saveFavorites,
                    launchApp = { app ->
                        val intent = Intent(Intent.ACTION_MAIN).apply {
                            component = ComponentName(app.packageName, app.activityName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { startActivity(intent) }
                    },
                    widgetHost = widgetHost,
                    widgetManager = widgetManager,
                    initialSettings = repository.loadSettings(),
                    initialItems = repository.loadItems(),
                    onSettingsChanged = repository::saveSettings,
                    onItemsChanged = repository::saveItems
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    override fun onStop() {
        runCatching { widgetHost.stopListening() }
        super.onStop()
    }

    @Suppress("DEPRECATION")
    private fun queryLaunchableApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                LauncherApp(
                    label = info.loadLabel(packageManager).toString(),
                    packageName = activity.packageName,
                    activityName = activity.name,
                    category = when (activity.applicationInfo.category) {
                        android.content.pm.ApplicationInfo.CATEGORY_GAME -> "Games"
                        android.content.pm.ApplicationInfo.CATEGORY_AUDIO -> "Audio"
                        android.content.pm.ApplicationInfo.CATEGORY_VIDEO -> "Video"
                        android.content.pm.ApplicationInfo.CATEGORY_IMAGE -> "Photos"
                        android.content.pm.ApplicationInfo.CATEGORY_SOCIAL -> "Social"
                        android.content.pm.ApplicationInfo.CATEGORY_NEWS -> "News"
                        android.content.pm.ApplicationInfo.CATEGORY_MAPS -> "Maps"
                        android.content.pm.ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
                        else -> "Other"
                    }
                )
            }
            .distinctBy { it.packageName to it.activityName }
            .sortedBy { it.label.lowercase() }
    }
}

@Composable
private fun LauncherScreen(
    loadApps: () -> List<LauncherApp>,
    initialFavorites: Set<String>,
    onFavoritesChanged: (Set<String>) -> Unit,
    launchApp: (LauncherApp) -> Unit,
    widgetHost: AppWidgetHost,
    widgetManager: AppWidgetManager,
    initialSettings: LauncherSettings,
    initialItems: List<LauncherItem>,
    onSettingsChanged: (LauncherSettings) -> Unit,
    onItemsChanged: (List<LauncherItem>) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
    var settings by remember { mutableStateOf(initialSettings) }
    var workspaceItems by remember { mutableStateOf(initialItems) }
    var sidebarOpen by remember { mutableStateOf<String?>(null) }
    var favoriteKeys by remember { mutableStateOf(initialFavorites) }
    var widgetPickerOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var folderOpenId by remember { mutableStateOf<String?>(null) }
    var folderPickerOpen by remember { mutableStateOf(false) }
    var pendingWidgetId by remember { mutableStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var pendingProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps() } }
    val currentItems = workspaceItems.filter { it.page == settings.currentPage && !it.isDocked && it.parentFolderId == null }.sortedBy { it.zIndex }
    val dockItems = workspaceItems.filter { it.isDocked && it.kind == "app" }.sortedBy { it.zIndex }.take(5)
    val visibleApps = apps.filter { it.label.contains(search, ignoreCase = true) }
    val availableWidgets = remember(widgetPickerOpen) {
        if (widgetPickerOpen) widgetManager.installedProviders.sortedBy {
            runCatching { it.loadLabel(context.packageManager).toString().lowercase() }.getOrDefault("")
        } else emptyList()
    }

    fun changeItems(transform: (List<LauncherItem>) -> List<LauncherItem>) {
        workspaceItems = transform(workspaceItems)
        onItemsChanged(workspaceItems)
    }

    fun placeWidget(widgetId: Int, provider: AppWidgetProviderInfo) {
        val label = runCatching { provider.loadLabel(context.packageManager).toString() }
            .getOrDefault(provider.provider.className.substringAfterLast('.'))
        val newItem = LauncherItem(
            id = UUID.randomUUID().toString(),
            packageName = provider.provider.packageName,
            activityName = provider.provider.className,
            page = settings.currentPage,
            x = .04f + (workspaceItems.count { it.page == settings.currentPage } % 2) * .48f,
            y = .08f + (workspaceItems.count { it.page == settings.currentPage } / 2) * .25f,
            label = label,
            kind = "widget",
            size = 1f,
            zIndex = (workspaceItems.maxOfOrNull { it.zIndex } ?: 0) + 1,
            appWidgetId = widgetId
        )
        changeItems { it + newItem }
        selectedId = newItem.id
        editing = true
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val provider = pendingProvider
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
            placeWidget(id, provider)
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingProvider = null
        }
    }

    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val provider = pendingProvider
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
            val boundInfo = widgetManager.getAppWidgetInfo(id) ?: provider
            if (boundInfo.configure != null) {
                val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = boundInfo.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                configureLauncher.launch(configureIntent)
            } else {
                placeWidget(id, boundInfo)
            }
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingProvider = null
        }
    }

    fun requestWidget(provider: AppWidgetProviderInfo) {
        val id = widgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        pendingProvider = provider
        if (widgetManager.bindAppWidgetIdIfAllowed(id, provider.provider)) {
            if (provider.configure != null) {
                val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                configureLauncher.launch(configureIntent)
            } else {
                placeWidget(id, provider)
            }
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            bindLauncher.launch(bindIntent)
        }
        widgetPickerOpen = false
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF10131B)) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TAGDECK", color = Color.White, fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                    Text("Workspace  ${settings.currentPage + 1}", color = Color(0xFF9CA8BC), fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        editing = !editing
                        selectedId = null
                    }) {
                        Icon(if (editing) Icons.Default.Check else Icons.Default.Edit,
                            if (editing) "Finish editing" else "Edit workspace",
                            tint = if (editing) Color(0xFF9DCAFF) else Color.White)
                    }
                    IconButton(onClick = { sidebarOpen = "right"; search = "" }) {
                        Icon(Icons.Default.Apps, "App drawer", tint = Color.White)
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val canvasWidth = maxWidth
                val canvasHeight = maxHeight
                Box(Modifier.fillMaxSize()) {
                    currentItems.forEach { item ->
                        val isFolder = item.kind == "folder"
                        val widgetInfo = if (item.kind == "widget" && item.appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            widgetManager.getAppWidgetInfo(item.appWidgetId)
                        } else null
                        val app = if (item.kind == "app") apps.firstOrNull {
                            it.packageName == item.packageName && it.activityName == item.activityName
                        } else null
                        if (app != null || widgetInfo != null || isFolder) {
                            val itemWidth = if (widgetInfo != null) 220.dp * item.size else 76.dp
                            val itemHeight = if (widgetInfo != null) 150.dp * item.size else 90.dp
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (item.x.coerceIn(0f, 1f) * (canvasWidth - itemWidth).coerceAtLeast(0.dp).toPx()).roundToInt(),
                                            (item.y.coerceIn(0f, 1f) * (canvasHeight - itemHeight).coerceAtLeast(0.dp).toPx()).roundToInt()
                                        )
                                    }
                                    .pointerInput(item.id, editing, canvasWidth, canvasHeight) {
                                        if (editing) detectDragGestures { change, drag ->
                                            change.consume()
                                            val maxX = (canvasWidth - itemWidth).toPx().coerceAtLeast(1f)
                                            val maxY = (canvasHeight - itemHeight).toPx().coerceAtLeast(1f)
                                            val dx = drag.x / maxX
                                            val dy = drag.y / maxY
                                            changeItems { list ->
                                                list.map {
                                                    if (it.id == item.id) it.copy(
                                                        x = (it.x + dx).coerceIn(0f, 1f),
                                                        y = (it.y + dy).coerceIn(0f, 1f)
                                                    ) else it
                                                }
                                            }
                                        }
                                    }
                                    .then(if (editing) Modifier.clickable { selectedId = item.id } else Modifier)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selectedId == item.id && editing) Color(0x664A83B8) else Color.Transparent)
                                    .padding(4.dp)
                            ) {
                                if (widgetInfo != null) {
                                    AndroidView(
                                        factory = { viewContext ->
                                            widgetHost.createView(viewContext, item.appWidgetId, widgetInfo)
                                        },
                                        modifier = Modifier.width(itemWidth).height(itemHeight)
                                    )
                                } else if (isFolder) {
                                    FolderTile(label = item.label, scale = item.size, onClick = {
                                        if (editing) selectedId = item.id else folderOpenId = item.id
                                    })
                                } else if (app != null) {
                                    AppTile(app = app, showLabel = settings.labelsVisible, scale = item.size, onClick = {
                                        if (editing) selectedId = item.id else launchApp(app)
                                    })
                                }
                            }
                        }
                    }

                    if (currentItems.isEmpty() && !editing) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Your space.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                            Text("Tap Edit, then add apps or widgets.",
                                color = Color(0xFF9CA8BC), fontSize = 13.sp)
                        }
                    }
                    if (editing) {
                        Text(
                            "FREEFORM EDITOR  •  Drag items to position",
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                            color = Color(0xFF9DCAFF), fontSize = 10.sp, letterSpacing = 1.sp
                        )
                    }
                }
            }

            if (settings.dockVisible) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(22.dp)).background(Color(0xFF202838)).padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockItems.forEach { dockItem ->
                        val dockApp = apps.firstOrNull { it.packageName == dockItem.packageName && it.activityName == dockItem.activityName }
                        if (dockApp != null) AppTile(app = dockApp, showLabel = false, scale = .82f, onClick = {
                            if (editing) selectedId = dockItem.id else launchApp(dockApp)
                        })
                    }
                    if (dockItems.isEmpty()) Text("Dock · pin apps while editing", color = Color(0xFF8290A7), fontSize = 10.sp)
                }
            }

            if (editing && selectedId != null) {
                val selected = workspaceItems.firstOrNull { it.id == selectedId }
                if (selected != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF202838)).padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            changeItems { list -> list.map { if (it.id == selected.id) it.copy(size = (it.size - .1f).coerceAtLeast(.65f)) else it } }
                        }) { Icon(Icons.Default.Remove, "Shrink", tint = Color.White) }
                        Text("SIZE ${(selected.size * 100).roundToInt()}%", color = Color.White, fontSize = 11.sp)
                        if (selected.kind == "app") {
                            TextButton(
                                enabled = selected.isDocked || dockItems.size < 5,
                                onClick = {
                                    changeItems { list -> list.map { if (it.id == selected.id) it.copy(isDocked = !it.isDocked) else it } }
                                    selectedId = null
                                }
                            ) { Text(if (selected.isDocked) "Unpin" else "Dock") }
                            if (!selected.isDocked) TextButton(onClick = { folderPickerOpen = true }) { Text("Folder") }
                        }
                        IconButton(onClick = {
                            changeItems { list -> list.map { if (it.id == selected.id) it.copy(size = (it.size + .1f).coerceAtMost(1.8f)) else it } }
                        }) { Icon(Icons.Default.Add, "Enlarge", tint = Color.White) }
                        IconButton(onClick = {
                            changeItems { list -> list.map { if (it.id == selected.id) it.copy(zIndex = (list.maxOfOrNull { x -> x.zIndex } ?: 0) + 1) else it } }
                        }) { Icon(Icons.Default.ArrowUpward, "Bring forward", tint = Color.White) }
                        IconButton(onClick = {
                            changeItems { list -> list.map { if (it.id == selected.id) it.copy(zIndex = (list.minOfOrNull { x -> x.zIndex } ?: 0) - 1) else it } }
                        }) { Icon(Icons.Default.ArrowDownward, "Send backward", tint = Color.White) }
                        IconButton(onClick = {
                            if (selected.kind == "widget" && selected.appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                widgetHost.deleteAppWidgetId(selected.appWidgetId)
                            }
                            changeItems { list ->
                                if (selected.kind == "folder") list.filterNot { it.id == selected.id }.map { if (it.parentFolderId == selected.id) it.copy(parentFolderId = null) else it }
                                else list.filterNot { it.id == selected.id }
                            }
                            selectedId = null
                        }) { Icon(Icons.Default.Delete, "Remove from workspace", tint = Color(0xFFFF9A9A)) }
                    }
                }
            } else if (editing) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF202838)).padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add items to your canvas", color = Color(0xFFB8C4D8), fontSize = 11.sp)
                    Row {
                        TextButton(onClick = { sidebarOpen = "right"; search = "" }) { Text("+ Apps") }
                        TextButton(onClick = { widgetPickerOpen = true }) { Text("+ Widgets") }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(settings.pageCount) { index ->
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(if (index == settings.currentPage) 18.dp else 6.dp, 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (index == settings.currentPage) Color(0xFF9DCAFF) else Color(0xFF465064))
                                .clickable {
                                    settings = settings.copy(currentPage = index)
                                    onSettingsChanged(settings)
                                }
                        )
                    }
                }
            }
        }
    }


    Box(Modifier.fillMaxSize()) {
        // Swipe inward from either edge to open its matching sidebar.
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(24.dp)
            .pointerInput(Unit) {
                var distance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, amount -> change.consume(); distance += amount },
                    onDragEnd = { if (distance > 42f) { sidebarOpen = "left"; search = "" }; distance = 0f }
                )
            })
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(24.dp)
            .pointerInput(Unit) {
                var distance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, amount -> change.consume(); distance += amount },
                    onDragEnd = { if (distance < -42f) { sidebarOpen = "right"; search = "" }; distance = 0f }
                )
            })
    
        if (sidebarOpen != null) {
            AppSidebar(
                side = sidebarOpen!!, apps = apps, favorites = favoriteKeys, search = search,
                onSearchChange = { search = it },
                onToggleFavorite = { app ->
                    val key = app.packageName + "/" + app.activityName
                    favoriteKeys = if (key in favoriteKeys) favoriteKeys - key else favoriteKeys + key
                    onFavoritesChanged(favoriteKeys)
                },
                onClose = { sidebarOpen = null },
                onSelectApp = { app ->
                    if (editing) {
                        val exists = workspaceItems.any { it.page == settings.currentPage && it.kind == "app" &&
                            it.packageName == app.packageName && it.activityName == app.activityName }
                        if (!exists) {
                            val count = workspaceItems.count { it.page == settings.currentPage }
                            val item = LauncherItem(
                                id = UUID.randomUUID().toString(), packageName = app.packageName,
                                activityName = app.activityName, page = settings.currentPage,
                                x = .08f + (count % 4) * .22f, y = .12f + (count / 4) * .18f,
                                label = app.label, zIndex = (workspaceItems.maxOfOrNull { it.zIndex } ?: 0) + 1
                            )
                            changeItems { it + item }
                            selectedId = item.id
                        }
                    } else launchApp(app)
                    sidebarOpen = null
                }
            )
        }
    
    }
    if (folderPickerOpen) {
        val source = workspaceItems.firstOrNull { it.id == selectedId }
        val candidates = workspaceItems.filter { it.page == settings.currentPage && it.kind == "app" && !it.isDocked && it.parentFolderId == null && it.id != selectedId }
        AlertDialog(
            onDismissRequest = { folderPickerOpen = false },
            title = { Text("Create folder") },
            text = {
                Column {
                    Text("Choose another app to group with ${source?.label ?: "this app"}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(candidates, key = { it.id }) { candidate ->
                            TextButton(onClick = {
                                if (source != null) {
                                    val folderId = UUID.randomUUID().toString()
                                    val folder = LauncherItem(
                                        id = folderId, packageName = "", activityName = "", page = settings.currentPage,
                                        x = ((source.x + candidate.x) / 2f).coerceIn(0f, 1f),
                                        y = ((source.y + candidate.y) / 2f).coerceIn(0f, 1f),
                                        label = "Folder", kind = "folder", zIndex = maxOf(source.zIndex, candidate.zIndex) + 1
                                    )
                                    changeItems { list -> list.map { if (it.id == source.id || it.id == candidate.id) it.copy(parentFolderId = folderId) else it } + folder }
                                    selectedId = folderId
                                }
                                folderPickerOpen = false
                            }, modifier = Modifier.fillMaxWidth()) { Text(candidate.label, color = MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { folderPickerOpen = false }) { Text("Cancel") } }
        )
    }

    if (folderOpenId != null) {
        val folderItems = workspaceItems.filter { it.parentFolderId == folderOpenId && it.kind == "app" }
        AlertDialog(
            onDismissRequest = { folderOpenId = null },
            title = { Text(workspaceItems.firstOrNull { it.id == folderOpenId }?.label ?: "Folder") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(folderItems, key = { it.id }) { child ->
                        val childApp = apps.firstOrNull { it.packageName == child.packageName && it.activityName == child.activityName }
                        if (childApp != null) TextButton(onClick = { folderOpenId = null; launchApp(childApp) }, modifier = Modifier.fillMaxWidth()) {
                            Text(childApp.label, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { folderOpenId = null }) { Text("Close") } }
        )
    }

    if (widgetPickerOpen) {
        AlertDialog(
            onDismissRequest = { widgetPickerOpen = false },
            title = { Text("Choose a widget") },
            text = {
                if (availableWidgets.isEmpty()) {
                    Text("No installed apps currently provide home-screen widgets.")
                } else {
                    LazyColumn(modifier = Modifier.height(440.dp)) {
                        items(availableWidgets, key = { it.provider.flattenToString() }) { info ->
                            val label = runCatching { info.loadLabel(context.packageManager).toString() }
                                .getOrDefault(info.provider.className.substringAfterLast('.'))
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { requestWidget(info) }.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val icon = runCatching { info.loadIcon(context, context.resources.displayMetrics.densityDpi) }.getOrNull()
                                if (icon != null) {
                                    AndroidView(
                                        factory = { android.widget.ImageView(it).apply { setImageDrawable(icon) } },
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(start = 12.dp)) {
                                    Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                                    Text(info.provider.packageName, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { widgetPickerOpen = false }) { Text("Close") } }
        )
    }
}


@Composable
private fun AppSidebar(
    side: String,
    apps: List<LauncherApp>,
    favorites: Set<String>,
    search: String,
    onSearchChange: (String) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onClose: () -> Unit,
    onSelectApp: (LauncherApp) -> Unit
) {
    var category by remember { mutableStateOf("All categories") }
    var menuOpen by remember { mutableStateOf(false) }
    val left = side == "left"
    val categories = listOf("All categories") + apps.map { it.category }.distinct().sorted()
    val source = if (left) apps.filter { it.packageName + "/" + it.activityName in favorites } else apps
    val shown = source.filter { it.label.contains(search, ignoreCase = true) &&
        (left || category == "All categories" || it.category == category) }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { onClose() }) {
        Column(
            Modifier.align(if (left) Alignment.CenterStart else Alignment.CenterEnd)
                .fillMaxHeight().width(300.dp).background(Color(0xFF171E2B))
                .clickable(enabled = false) {}.padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (left) "FAVORITES" else "ALL APPS", color = Color.White,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close sidebar", tint = Color.White) }
            }
            OutlinedTextField(value = search, onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Search apps") }, leadingIcon = { Icon(Icons.Default.Search, null) })
            Spacer(Modifier.height(12.dp))
            if (shown.isEmpty()) {
                Text(if (left) "No favorites yet. Open All Apps and tap a star to add one." else "No apps found.",
                    color = Color(0xFF9CA8BC), fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(shown, key = { it.packageName + it.activityName }) { app ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectApp(app) }.padding(vertical = 5.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            AppTile(app = app, showLabel = false, onClick = { onSelectApp(app) })
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(app.category, color = Color(0xFF9CA8BC), fontSize = 10.sp)
                            }
                            if (!left) {
                                IconButton(onClick = { onToggleFavorite(app) }) {
                                    Icon(if (app.packageName + "/" + app.activityName in favorites)
                                        Icons.Default.Star else Icons.Default.StarBorder,
                                        "Toggle favorite", tint = Color(0xFFFFD36A))
                                }
                            }
                        }
                    }
                }
            }
            if (!left) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    TextButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Category: $category", color = Color(0xFFBBD8FF))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        categories.forEach { name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                category = name
                                menuOpen = false
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    showLabel: Boolean,
    scale: Float = 1f,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val icon = remember(app.packageName, app.activityName) {
        runCatching {
            context.packageManager.getActivityIcon(ComponentName(app.packageName, app.activityName))
        }.getOrNull()
    }
    Column(
        modifier = Modifier.width(68.dp).clickable(onClick = onClick).padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            AndroidView(
                factory = { android.widget.ImageView(it).apply { setImageDrawable(icon); scaleType = android.widget.ImageView.ScaleType.FIT_CENTER } },
                modifier = Modifier.size((42f * scale).dp)
            )
        } else {
            Box(Modifier.size((42f * scale).dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF35445B)), contentAlignment = Alignment.Center) {
                Text(app.label.take(1).uppercase(), color = Color.White)
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FolderTile(label: String, scale: Float, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(76.dp).clickable(onClick = onClick).padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size((48f * scale).dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF35445B)),
            contentAlignment = Alignment.Center
        ) {
            Text("▦", color = Color(0xFFBBD8FF), fontSize = (27f * scale).sp)
        }
        Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
