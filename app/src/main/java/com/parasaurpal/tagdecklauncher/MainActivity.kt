package com.parasaurpal.tagdecklauncher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
        repository = LauncherRepository(this)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, 0x5444)
        setContent {
            MaterialTheme {
                LauncherScreen(
                    loadApps = { queryLaunchableApps() },
                    launchApp = { app ->
                        val intent = Intent(Intent.ACTION_MAIN).apply {
                            component = ComponentName(app.packageName, app.activityName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { startActivity(intent) }
                    },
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
                    activityName = activity.name
                )
            }
            .distinctBy { it.packageName to it.activityName }
            .sortedBy { it.label.lowercase() }
    }
}

@Composable
private fun LauncherScreen(
    loadApps: () -> List<LauncherApp>,
    launchApp: (LauncherApp) -> Unit,
    initialSettings: LauncherSettings,
    initialItems: List<LauncherItem>,
    onSettingsChanged: (LauncherSettings) -> Unit,
    onItemsChanged: (List<LauncherItem>) -> Unit
) {
    var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
    var settings by remember { mutableStateOf(initialSettings) }
    var workspaceItems by remember { mutableStateOf(initialItems) }
    var drawerOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps() } }
    val currentItems = workspaceItems.filter { it.page == settings.currentPage }.sortedBy { it.zIndex }
    val visibleApps = apps.filter { it.label.contains(search, ignoreCase = true) }

    fun changeItems(transform: (List<LauncherItem>) -> List<LauncherItem>) {
        workspaceItems = transform(workspaceItems)
        onItemsChanged(workspaceItems)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF10131B)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 28.dp, bottom = 10.dp).padding(horizontal = 16.dp)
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
                    IconButton(onClick = { drawerOpen = true; search = "" }) {
                        Icon(Icons.Default.Apps, "App drawer", tint = Color.White)
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val canvasWidth = maxWidth
                val canvasHeight = maxHeight
                Box(Modifier.fillMaxSize()) {
                    currentItems.forEach { item ->
                        val app = apps.firstOrNull {
                            it.packageName == item.packageName && it.activityName == item.activityName
                        }
                        if (app != null) {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (item.x.coerceIn(0f, 1f) * (canvasWidth - 76.dp).toPx()).roundToInt(),
                                            (item.y.coerceIn(0f, 1f) * (canvasHeight - 90.dp).toPx()).roundToInt()
                                        )
                                    }
                                    .pointerInput(item.id, editing) {
                                        if (editing) detectDragGestures { change, drag ->
                                            change.consume()
                                            val dx = drag.x / size.width.coerceAtLeast(1)
                                            val dy = drag.y / size.height.coerceAtLeast(1)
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
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selectedId == item.id && editing) Color(0x664A83B8) else Color.Transparent)
                                    .clickable {
                                        if (editing) selectedId = item.id else launchApp(app)
                                    }
                                    .padding(5.dp)
                            ) {
                                AppTile(app = app, showLabel = settings.labelsVisible, scale = item.size, onClick = {
                                    if (editing) selectedId = item.id else launchApp(app)
                                })
                            }
                        }
                    }

                    if (currentItems.isEmpty() && !editing) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Your space.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                            Text("Tap Edit, then add apps to arrange your workspace.",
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
                            changeItems { list -> list.filterNot { it.id == selected.id } }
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
                    Text("Select an item to resize or layer", color = Color(0xFFB8C4D8), fontSize = 11.sp)
                    TextButton(onClick = { drawerOpen = true; search = "" }) { Text("+ Add apps") }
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

    if (drawerOpen) {
        AlertDialog(
            onDismissRequest = { drawerOpen = false },
            title = { Text(if (editing) "Add apps to workspace" else "All apps") },
            text = {
                Column {
                    OutlinedTextField(
                        value = search, onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Search apps") },
                        leadingIcon = { Icon(Icons.Default.Search, null) }
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4), modifier = Modifier.height(420.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleApps, key = { it.packageName + it.activityName }) { app ->
                            AppTile(app = app, showLabel = true, onClick = {
                                if (editing) {
                                    val alreadyAdded = workspaceItems.any {
                                        it.page == settings.currentPage && it.packageName == app.packageName && it.activityName == app.activityName
                                    }
                                    if (!alreadyAdded) {
                                        val newItem = LauncherItem(
                                            id = UUID.randomUUID().toString(),
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            page = settings.currentPage,
                                            x = .08f + (workspaceItems.count { it.page == settings.currentPage } % 4) * .22f,
                                            y = .12f + (workspaceItems.count { it.page == settings.currentPage } / 4) * .18f,
                                            label = app.label,
                                            zIndex = (workspaceItems.maxOfOrNull { it.zIndex } ?: 0) + 1
                                        )
                                        changeItems { it + newItem }
                                        selectedId = newItem.id
                                    }
                                } else {
                                    launchApp(app)
                                }
                                drawerOpen = false
                            })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { drawerOpen = false }) { Text("Close") } }
        )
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
