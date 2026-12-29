package dev.projectwindow

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private data class InstalledApp(val label: String, val packageName: String)
private enum class DesktopPanel { NONE, START, SEARCH, EXPLORER, SETTINGS }
private enum class IconKind { WINDOWS, FOLDER, SETTINGS, SEARCH, TASK_VIEW, FILE, APP }

class MainActivity : ComponentActivity() {
    private var selectedFolder by mutableStateOf<Uri?>(null)

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // A document provider may grant a reduced set of access flags.
            }
            selectedFolder = uri
            getSharedPreferences("project_window", MODE_PRIVATE)
                .edit().putString("root_folder_uri", uri.toString()).apply()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedFolder = getSharedPreferences("project_window", MODE_PRIVATE)
            .getString("root_folder_uri", null)?.let(Uri::parse)

        setContent {
            MaterialTheme {
                ProjectWindowApp(
                    apps = installedApps(),
                    selectedFolder = selectedFolder,
                    onChooseFolder = { folderPicker.launch(null) },
                    onLaunchApp = ::launchApp,
                    onOpenFile = ::openFile
                )
            }
        }
    }

    private fun installedApps(): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                InstalledApp(info.loadLabel(packageManager).toString(), activity.packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(this, "App unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "App unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openFile(uri: Uri) {
        val mime = contentResolver.getType(uri) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(Intent.createChooser(intent, "Open file"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No installed app can open this file", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun ProjectWindowApp(
    apps: List<InstalledApp>,
    selectedFolder: Uri?,
    onChooseFolder: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenFile: (Uri) -> Unit
) {
    var panel by remember { mutableStateOf(DesktopPanel.NONE) }
    var darkMode by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            clock = LocalDateTime.now()
            delay(1_000)
        }
    }

    val top = if (darkMode) Color(0xFF071322) else Color(0xFF061A3B)
    val bottom = if (darkMode) Color(0xFF102A48) else Color(0xFF07518A)

    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(top, bottom, Color(0xFF07152D))))
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    panel = DesktopPanel.NONE
                    true
                } else false
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xAA2E9BFF), Color(0x332E9BFF), Color.Transparent),
                    center = Offset(size.width * .63f, size.height * .43f),
                    radius = size.minDimension * .68f
                ),
                radius = size.minDimension * .68f,
                center = Offset(size.width * .63f, size.height * .43f)
            )
            drawCircle(Color(0x2226B9FF), size.minDimension * .34f, Offset(size.width * .22f, size.height * .76f))
        }

        Column(
            Modifier.align(Alignment.TopStart).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            DesktopShortcut("File Explorer", IconKind.FOLDER) { panel = DesktopPanel.EXPLORER }
            DesktopShortcut("Settings", IconKind.SETTINGS) { panel = DesktopPanel.SETTINGS }
        }

        AnimatedVisibility(
            visible = panel != DesktopPanel.NONE,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = .16f))
                        .clickable { panel = DesktopPanel.NONE }
                )
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val width = maxWidth.coerceAtMost(620.dp)
                    when (panel) {
                        DesktopPanel.START -> WindowCard(
                            "Start", { panel = DesktopPanel.NONE },
                            Modifier.width(width).align(Alignment.BottomCenter).padding(bottom = 78.dp)
                        ) {
                            StartContent(
                                apps,
                                { panel = DesktopPanel.EXPLORER },
                                { panel = DesktopPanel.SETTINGS },
                                { pkg -> panel = DesktopPanel.NONE; onLaunchApp(pkg) }
                            )
                        }
                        DesktopPanel.SEARCH -> WindowCard(
                            "Search", { panel = DesktopPanel.NONE },
                            Modifier.width(width).align(Alignment.BottomCenter).padding(bottom = 78.dp)
                        ) {
                            SearchContent(search, { search = it }, apps) { pkg ->
                                panel = DesktopPanel.NONE
                                onLaunchApp(pkg)
                            }
                        }
                        DesktopPanel.EXPLORER -> WindowCard(
                            "File Explorer", { panel = DesktopPanel.NONE },
                            Modifier.fillMaxWidth().widthIn(max = 900.dp)
                                .align(Alignment.Center).padding(horizontal = 12.dp, vertical = 18.dp)
                        ) {
                            FileExplorerContent(selectedFolder, onChooseFolder, onOpenFile)
                        }
                        DesktopPanel.SETTINGS -> WindowCard(
                            "Settings", { panel = DesktopPanel.NONE },
                            Modifier.width(width).align(Alignment.Center).padding(horizontal = 12.dp)
                        ) {
                            SettingsContent(darkMode, { darkMode = it }, selectedFolder != null, onChooseFolder)
                        }
                        DesktopPanel.NONE -> Unit
                    }
                }
            }
        }

        Taskbar(
            clock.format(DateTimeFormatter.ofPattern("HH:mm")),
            clock.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            { panel = if (panel == DesktopPanel.START) DesktopPanel.NONE else DesktopPanel.START },
            { search = ""; panel = DesktopPanel.SEARCH },
            { panel = DesktopPanel.EXPLORER },
            { panel = DesktopPanel.SETTINGS },
            Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ProjectIcon(kind: IconKind, modifier: Modifier = Modifier, tint: Color = Color(0xFF1769C2)) {
    Canvas(modifier.size(25.dp)) {
        val line = size.minDimension * .09f
        val stroke = Stroke(width = line, cap = StrokeCap.Round)
        when (kind) {
            IconKind.WINDOWS -> {
                val gap = size.width * .09f
                val pane = (size.width - gap) / 2f
                drawRect(tint, Offset(0f, 0f), Size(pane, pane), style = stroke)
                drawRect(tint, Offset(pane + gap, 0f), Size(pane, pane), style = stroke)
                drawRect(tint, Offset(0f, pane + gap), Size(pane, pane), style = stroke)
                drawRect(tint, Offset(pane + gap, pane + gap), Size(pane, pane), style = stroke)
            }
            IconKind.FOLDER -> {
                drawRoundRect(tint, Offset(size.width * .08f, size.height * .22f),
                    Size(size.width * .84f, size.height * .64f), CornerRadius(5f), style = stroke)
                drawLine(tint, Offset(size.width * .1f, size.height * .36f),
                    Offset(size.width * .9f, size.height * .36f), line)
            }
            IconKind.SETTINGS -> {
                drawCircle(tint, size.minDimension * .34f, style = stroke)
                drawCircle(tint, size.minDimension * .10f)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val x = kotlin.math.cos(angle).toFloat()
                    val y = kotlin.math.sin(angle).toFloat()
                    drawLine(tint,
                        Offset(center.x + x * size.minDimension * .38f, center.y + y * size.minDimension * .38f),
                        Offset(center.x + x * size.minDimension * .49f, center.y + y * size.minDimension * .49f), line)
                }
            }
            IconKind.SEARCH -> {
                drawCircle(tint, size.minDimension * .30f, Offset(size.width * .4f, size.height * .4f), style = stroke)
                drawLine(tint, Offset(size.width * .62f, size.height * .62f),
                    Offset(size.width * .9f, size.height * .9f), line * 1.4f)
            }
            IconKind.TASK_VIEW -> {
                drawRoundRect(tint, Offset(size.width * .08f, size.height * .15f),
                    Size(size.width * .84f, size.height * .70f), CornerRadius(4f), style = stroke)
                drawLine(tint, Offset(size.width * .5f, size.height * .16f),
                    Offset(size.width * .5f, size.height * .84f), line)
            }
            IconKind.FILE -> {
                drawRoundRect(tint, Offset(size.width * .2f, size.height * .08f),
                    Size(size.width * .6f, size.height * .84f), CornerRadius(3f), style = stroke)
                for (i in 0..2) drawLine(tint,
                    Offset(size.width * .32f, size.height * (.38f + i * .16f)),
                    Offset(size.width * .68f, size.height * (.38f + i * .16f)), line)
            }
            IconKind.APP -> {
                drawRoundRect(tint, Offset(size.width * .1f, size.height * .1f),
                    Size(size.width * .8f, size.height * .8f), CornerRadius(6f), style = stroke)
                drawCircle(tint, size.minDimension * .11f)
            }
        }
    }
}

@Composable
private fun DesktopShortcut(label: String, icon: IconKind, onClick: () -> Unit) {
    Column(
        Modifier.width(86.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProjectIcon(icon, Modifier.size(34.dp), Color.White)
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Taskbar(
    time: String,
    date: String,
    onStart: () -> Unit,
    onSearch: () -> Unit,
    onTaskView: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            .height(56.dp).shadow(16.dp, RoundedCornerShape(17.dp))
            .clip(RoundedCornerShape(17.dp)).background(Color(0xEAF0F4FA)).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.weight(1f))
        TaskbarButton(IconKind.WINDOWS, "Start", onStart)
        TaskbarButton(IconKind.SEARCH, "Search", onSearch)
        TaskbarButton(IconKind.TASK_VIEW, "Task view", onTaskView)
        TaskbarButton(IconKind.FOLDER, "Files", onTaskView)
        TaskbarButton(IconKind.SETTINGS, "Settings", onSettings)
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSettings).padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(time, color = Color(0xFF1C2B3D), fontSize = 11.sp)
            Text(date, color = Color(0xFF40536A), fontSize = 9.sp)
        }
    }
}

@Composable
private fun TaskbarButton(icon: IconKind, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProjectIcon(icon)
        Text(label, color = Color(0xFF26394F), fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun WindowCard(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(modifier.shadow(28.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp), color = Color(0xF5F5F7FA)) {
        Column {
            Row(
                Modifier.fillMaxWidth().height(46.dp).background(Color(0xFFE8EDF4)).padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Color(0xFF1A293B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("—", Modifier.clickable(onClick = onClose).padding(horizontal = 12.dp, vertical = 8.dp),
                    color = Color(0xFF33465C), fontSize = 15.sp)
                Text("×", Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClose)
                    .padding(horizontal = 12.dp, vertical = 7.dp), color = Color(0xFF33465C), fontSize = 18.sp)
            }
            content()
        }
    }
}

@Composable
private fun StartContent(
    apps: List<InstalledApp>,
    onExplorer: () -> Unit,
    onSettings: () -> Unit,
    onLaunch: (String) -> Unit
) {
    Column(Modifier.padding(18.dp).heightIn(max = 560.dp)) {
        Text("Pinned", color = Color(0xFF1A293B), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PinnedTile("File Explorer", IconKind.FOLDER, onExplorer)
            PinnedTile("Settings", IconKind.SETTINGS, onSettings)
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("All apps", color = Color(0xFF1A293B), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(apps.size.toString() + " apps", color = Color(0xFF65758A), fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(apps, key = { it.packageName }) { app ->
                AppRow(app) { onLaunch(app.packageName) }
            }
        }
    }
}

@Composable
private fun PinnedTile(label: String, icon: IconKind, onClick: () -> Unit) {
    Column(
        Modifier.width(110.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFE3ECF8)),
            contentAlignment = Alignment.Center) { ProjectIcon(icon) }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color(0xFF2A3A4E), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun AppRow(app: InstalledApp, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFE1EAF6)),
            contentAlignment = Alignment.Center) {
            Text(app.label.take(1).uppercase(), color = Color(0xFF245F9F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.width(11.dp))
        Text(app.label, color = Color(0xFF24364B), fontSize = 13.sp)
    }
}

@Composable
private fun SearchContent(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<InstalledApp>,
    onLaunch: (String) -> Unit
) {
    val results = remember(query, apps) {
        if (query.isBlank()) apps.take(8)
        else apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }
    }
    Column(Modifier.padding(18.dp).heightIn(max = 500.dp)) {
        SearchField(query, onQueryChange, "Search apps on this device")
        Spacer(Modifier.height(12.dp))
        Text(if (query.isBlank()) "Suggested apps" else "Apps", color = Color(0xFF26384D),
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LazyColumn {
            items(results, key = { it.packageName }) { app -> AppRow(app) { onLaunch(app.packageName) } }
        }
        if (results.isEmpty()) Text("No matching apps found.", Modifier.padding(12.dp),
            color = Color(0xFF65758A), fontSize = 12.sp)
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, hint: String) {
    Row(
        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProjectIcon(IconKind.SEARCH, tint = Color(0xFF52667D))
        Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = Color(0xFF8290A0), fontSize = 12.sp)
            BasicTextField(value, onChange, singleLine = true,
                textStyle = TextStyle(color = Color(0xFF1E2D40), fontSize = 13.sp))
        }
    }
}

@Composable
private fun FileExplorerContent(rootUri: Uri?, onChooseFolder: () -> Unit, onOpenFile: (Uri) -> Unit) {
    val context = LocalContext.current
    val stack = remember(rootUri) {
        mutableStateListOf<DocumentFile>().apply {
            rootUri?.let { DocumentFile.fromTreeUri(context, it) }?.let { add(it) }
        }
    }
    var filter by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("New folder") }
    var refresh by remember { mutableIntStateOf(0) }
    val current = stack.lastOrNull()
    val entries = remember(current?.uri, filter, refresh) {
        current?.listFiles()
            ?.sortedWith(compareBy<DocumentFile>({ !it.isDirectory }, { it.name.orEmpty().lowercase() }))
            ?.filter { it.name.orEmpty().contains(filter, true) }.orEmpty()
    }

    Column(Modifier.padding(14.dp).heightIn(max = 590.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (stack.size > 1) "‹" else "⌂",
                Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                    if (stack.size > 1) stack.removeAt(stack.lastIndex) else onChooseFolder()
                }.padding(horizontal = 12.dp, vertical = 7.dp),
                color = Color(0xFF285D91), fontSize = 22.sp)
            Spacer(Modifier.width(6.dp))
            SearchField(filter, { filter = it }, "Search in this folder")
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ExplorerAction("Open folder", onChooseFolder)
            ExplorerAction("New folder") { if (current != null) showCreate = true }
            Text(current?.name ?: "Choose a folder", color = Color(0xFF52647A), fontSize = 10.sp)
        }
        Spacer(Modifier.height(9.dp))
        if (current == null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                ProjectIcon(IconKind.FOLDER, Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Choose a folder to browse", color = Color(0xFF26384D), fontWeight = FontWeight.SemiBold)
                Text("You choose which Android folder Project Window can access.",
                    color = Color(0xFF68798D), fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                ExplorerAction("Choose folder", onChooseFolder)
            }
        } else {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(entries, key = { it.uri.toString() }) { file ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                            if (file.isDirectory) stack.add(file) else onOpenFile(file.uri)
                        }.padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProjectIcon(if (file.isDirectory) IconKind.FOLDER else IconKind.FILE,
                            tint = Color(0xFF4B78A8))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(file.name ?: "Unnamed", color = Color(0xFF24364B), fontSize = 12.sp)
                            Text(if (file.isDirectory) "Folder" else readableSize(file.length()),
                                color = Color(0xFF758397), fontSize = 10.sp)
                        }
                        Text(if (file.isDirectory) "›" else "", color = Color(0xFF758397), fontSize = 18.sp)
                    }
                }
            }
            if (entries.isEmpty()) Text("This folder is empty or has no matching items.",
                Modifier.padding(14.dp), color = Color(0xFF68798D), fontSize = 11.sp)
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create folder") },
            text = {
                BasicTextField(newFolderName, { newFolderName = it }, singleLine = true,
                    textStyle = TextStyle(color = Color(0xFF1E2D40), fontSize = 14.sp))
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newFolderName.trim()
                    if (name.isNotEmpty()) {
                        current?.createDirectory(name)
                        refresh++
                    }
                    showCreate = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

private fun readableSize(bytes: Long): String = when {
    bytes < 1024 -> bytes.toString() + " B"
    bytes < 1024 * 1024 -> (bytes / 1024).toString() + " KB"
    else -> (bytes / (1024 * 1024)).toString() + " MB"
}

@Composable
private fun ExplorerAction(label: String, onClick: () -> Unit) {
    Text(label, Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4ECF6))
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        color = Color(0xFF285D91), fontSize = 10.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun SettingsContent(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    hasFolder: Boolean,
    onChooseFolder: () -> Unit
) {
    Column(Modifier.padding(18.dp).heightIn(max = 520.dp)) {
        Text("System", color = Color(0xFF1B2B3F), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        SettingsRow("Personalization", "Switch the desktop appearance") {
            ExplorerAction(if (darkMode) "Dark: On" else "Dark: Off") { onDarkModeChange(!darkMode) }
        }
        SettingsRow("File Explorer access", if (hasFolder) "A folder has been selected" else "No folder selected") {
            ExplorerAction("Choose folder", onChooseFolder)
        }
        SettingsRow("Mouse and keyboard", "Input is handled by Android and Compose") {
            Text("Native input", color = Color(0xFF68798D), fontSize = 10.sp)
        }
        SettingsRow("Shizuku", "Optional integration is not enabled in this build") {
            Text("Not connected", color = Color(0xFF68798D), fontSize = 10.sp)
        }
        SettingsRow("About", "Project Window · Early development") {
            Text("Version 0.2.0", color = Color(0xFF68798D), fontSize = 10.sp)
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFF26384D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xFF718095), fontSize = 10.sp)
        }
        trailing()
    }
}
