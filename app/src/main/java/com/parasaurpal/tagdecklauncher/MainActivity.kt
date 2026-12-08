package com.parasaurpal.tagdecklauncher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                    onSettingsChanged = repository::saveSettings,
                    onAddWidget = { startActivity(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)) }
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
    onSettingsChanged: (LauncherSettings) -> Unit,
    onAddWidget: () -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
    var settings by remember { mutableStateOf(initialSettings) }
    var drawerOpen by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadApps() }
    }

    val visibleApps = apps.filter { it.label.contains(search, ignoreCase = true) }
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF10131B)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(settings.currentPage, settings.pageCount) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, amount -> total += amount },
                        onDragEnd = {
                            if (total < -55f && settings.currentPage < settings.pageCount - 1) {
                                settings = settings.copy(currentPage = settings.currentPage + 1)
                                onSettingsChanged(settings)
                            } else if (total > 55f && settings.currentPage > 0) {
                                settings = settings.copy(currentPage = settings.currentPage - 1)
                                onSettingsChanged(settings)
                            }
                            total = 0f
                        }
                    )
                }
                .padding(top = 28.dp, bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TAGDECK", color = Color.White, fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                        Text("Workspace  ${settings.currentPage + 1}", color = Color(0xFF9CA8BC), fontSize = 12.sp)
                    }
                    Row {
                        IconButton(onClick = { editorOpen = true }) {
                            Icon(Icons.Default.Edit, "Edit home screen", tint = Color.White)
                        }
                        IconButton(onClick = onAddWidget) {
                            Icon(Icons.Default.Add, "Add widget", tint = Color.White)
                        }
                        IconButton(onClick = { drawerOpen = true; search = "" }) {
                            Icon(Icons.Default.Apps, "Open app drawer", tint = Color.White)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your space.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                    Text("Long-press and customize everything.", color = Color(0xFF9CA8BC), fontSize = 13.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        repeat(settings.pageCount) { index ->
                            Box(
                                Modifier
                                    .size(if (index == settings.currentPage) 18.dp else 6.dp, 6.dp)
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
                Spacer(Modifier.weight(1f))

                if (settings.dockVisible) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFF202838))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        apps.take(4).forEach { app ->
                            AppTile(app = app, showLabel = false, onClick = { launchApp(app) })
                        }
                        Box(
                            Modifier.size(54.dp).clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF35445B))
                                .clickable { drawerOpen = true; search = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Apps, "All apps", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (drawerOpen) {
        AlertDialog(
            onDismissRequest = { drawerOpen = false },
            title = { Text("All apps") },
            text = {
                Column {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search apps") },
                        leadingIcon = { Icon(Icons.Default.Search, null) }
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.height(420.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleApps, key = { it.packageName + it.activityName }) { app ->
                            AppTile(app = app, showLabel = true) {
                                launchApp(app)
                                drawerOpen = false
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { drawerOpen = false }) { Text("Close") }
            }
        )
    }

    if (editorOpen) {
        AlertDialog(
            onDismissRequest = { editorOpen = false },
            title = { Text("Workspace settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pages: ${settings.pageCount}")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            settings = settings.copy(pageCount = (settings.pageCount - 1).coerceAtLeast(1), currentPage = settings.currentPage.coerceAtMost(settings.pageCount - 2))
                            onSettingsChanged(settings)
                        }) { Text("−") }
                        TextButton(onClick = {
                            settings = settings.copy(pageCount = (settings.pageCount + 1).coerceAtMost(12))
                            onSettingsChanged(settings)
                        }) { Text("＋ Add page") }
                    }
                    Text("Grid columns: ${settings.columns}")
                    Row {
                        TextButton(onClick = {
                            settings = settings.copy(columns = (settings.columns - 1).coerceAtLeast(3))
                            onSettingsChanged(settings)
                        }) { Text("−") }
                        TextButton(onClick = {
                            settings = settings.copy(columns = (settings.columns + 1).coerceAtMost(8))
                            onSettingsChanged(settings)
                        }) { Text("＋") }
                    }
                    TextButton(onClick = {
                        settings = settings.copy(labelsVisible = !settings.labelsVisible)
                        onSettingsChanged(settings)
                    }) { Text(if (settings.labelsVisible) "Hide icon labels" else "Show icon labels") }
                    TextButton(onClick = {
                        settings = settings.copy(dockVisible = !settings.dockVisible)
                        onSettingsChanged(settings)
                    }) { Text(if (settings.dockVisible) "Hide dock" else "Show dock") }
                }
            },
            confirmButton = {
                TextButton(onClick = { editorOpen = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun AppTile(app: LauncherApp, showLabel: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon = remember(app.packageName, app.activityName) {
        runCatching {
            context.packageManager.getActivityIcon(ComponentName(app.packageName, app.activityName))
        }.getOrNull()
    }
    Column(
        modifier = Modifier.width(64.dp).clickable(onClick = onClick).padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            AndroidView(
                factory = { android.widget.ImageView(it).apply { setImageDrawable(icon) } },
                modifier = Modifier.size(42.dp)
            )
        } else {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF35445B)), contentAlignment = Alignment.Center) {
                Text(app.label.take(1).uppercase(), color = Color.White)
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
