package com.elora.studio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF171819)
private val SurfaceOne = Color(0xFF222326)
private val SurfaceTwo = Color(0xFF2B2C2F)
private val SurfaceThree = Color(0xFF38393C)
private val Emerald = Color(0xFFC1B49E)
private val EmeraldDeep = Color(0xFF9B907E)
private val Cream = Color(0xFFF2EFE8)
private val Muted = Color(0xFFAAA69E)
private val Hairline = Color(0xFF45464A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EloraApp(applicationContext) }
    }
}

private data class Destination(val label: String, val icon: ImageVector)
private val destinations = listOf(
    Destination("Home", Icons.Outlined.Home),
    Destination("Create", Icons.Outlined.Add),
    Destination("Assets", Icons.Outlined.Layers),
    Destination("Projects", Icons.Outlined.FolderOpen),
    Destination("Studio", Icons.Outlined.ViewInAr)
)

@Composable
private fun EloraApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("elora_projects", Context.MODE_PRIVATE) }
    val projects = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("names", setOf("Welcome Project"))?.toList()?.sorted()
                ?: listOf("Welcome Project"))
        }
    }
    var selected by rememberSaveable { mutableStateOf("Home") }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameValue by rememberSaveable { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var detailsTarget by remember { mutableStateOf<String?>(null) }
    val launchEditor: (String) -> Unit = { projectName ->
        context.startActivity(Intent(context, EditorActivity::class.java).putExtra("project_name", projectName))
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = SurfaceOne, primary = Emerald,
        onPrimary = Ink, onBackground = Cream, onSurface = Cream
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(Modifier.fillMaxSize()) {
                TopBrandBar()
                Box(Modifier.weight(1f)) {
                    when (selected) {
                        "Home" -> HomeScreen(projects, { showCreate = true }, { selected = "Projects" }, { launchEditor("Untitled Project") }, { launchEditor(it) },
                            { renameTarget = it; renameValue = it },
                            { deleteTarget = it },
                            { detailsTarget = it })
                        "Create" -> CreateScreen({ showCreate = true }, { launchEditor("Untitled Project") })
                        "Assets" -> AssetsScreen()
                        "Projects" -> ProjectsScreen(
                            projects, { showCreate = true }, { launchEditor(it) },
                            { renameTarget = it; renameValue = it },
                            { deleteTarget = it },
                            { detailsTarget = it }
                        )
                        else -> StudioScreen { launchEditor("Untitled Project") }
                    }
                }
                FloatingNavigation(selected) { selected = it }
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = SurfaceTwo,
            title = { Text("Rename project", color = Cream, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameValue, onValueChange = { renameValue = it.take(60) },
                    label = { Text("New project name") }, singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Emerald, focusedLabelColor = Emerald,
                        unfocusedBorderColor = Hairline, focusedTextColor = Cream,
                        unfocusedTextColor = Cream
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val oldName = renameTarget!!
                    val newProjectName = renameValue.trim()
                    if (newProjectName.isNotEmpty() &&
                        projects.none { it.equals(newProjectName, ignoreCase = true) && !it.equals(oldName, ignoreCase = true) }) {
                        val scenePrefs = context.getSharedPreferences("elora_scene_storage", Context.MODE_PRIVATE)
                        val oldKey = "project_scene_$oldName"
                        val newKey = "project_scene_$newProjectName"
                        val savedScene = scenePrefs.getString(oldKey, null)
                        if (savedScene != null) {
                            scenePrefs.edit().putString(newKey, savedScene).remove(oldKey).apply()
                        }
                        val index = projects.indexOf(oldName)
                        if (index >= 0) projects[index] = newProjectName
                        prefs.edit().putStringSet("names", projects.toSet()).apply()
                        renameTarget = null
                    }
                }) { Text("Save name", color = Emerald, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = Muted) }
            }
        )
    }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = SurfaceTwo,
            title = { Text("Delete project?", color = Cream, fontWeight = FontWeight.SemiBold) },
            text = { Text("“$target” and its locally saved scene will be permanently removed from this device.", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    projects.remove(target)
                    prefs.edit().putStringSet("names", projects.toSet()).apply()
                    context.getSharedPreferences("elora_scene_storage", Context.MODE_PRIVATE)
                        .edit().remove("project_scene_$target").apply()
                    deleteTarget = null
                }) { Text("Delete", color = Color(0xFFE59A91), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = Muted) }
            }
        )
    }

    if (detailsTarget != null) {
        val target = detailsTarget!!
        val scenePrefs = context.getSharedPreferences("elora_scene_storage", Context.MODE_PRIVATE)
        val saved = scenePrefs.getString("project_scene_$target", null)
        val objectCount = try {
            org.json.JSONObject(saved ?: "").getJSONArray("objects").length()
        } catch (_: Exception) { 0 }
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            containerColor = SurfaceTwo,
            title = { Text(target, color = Cream, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Project type     3D scene", color = Muted)
                    Text("Storage             This device", color = Muted)
                    Text("Saved scene      ${if (saved != null) "Available" else "Not saved yet"}", color = Muted)
                    Text("Scene objects   $objectCount", color = Muted)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTarget = null }) { Text("Close", color = Emerald) }
            }
        )
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = SurfaceTwo,
            title = { Text("New project", color = Cream, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    label = { Text("Project name") }, singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Emerald, focusedLabelColor = Emerald,
                        unfocusedBorderColor = Hairline, focusedTextColor = Cream,
                        unfocusedTextColor = Cream
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newName.trim()
                    if (name.isNotEmpty()) {
                        projects.add(name)
                        prefs.edit().putStringSet("names", projects.toSet()).apply()
                        newName = ""
                        showCreate = false
                        launchEditor(name)
                    }
                }) { Text("Create project", color = Emerald, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false; newName = "" }) {
                    Text("Cancel", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun TopBrandBar() {
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, top = 18.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFE0D6C7), EmeraldDeep))),
            contentAlignment = Alignment.Center
        ) {
            Text("E", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("ELORA", color = Cream, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("THE ART OF CREATION", color = Muted, fontSize = 8.sp, letterSpacing = 1.65.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(SurfaceOne)
                .border(1.dp, Hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Settings, null, tint = Muted, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun FloatingNavigation(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 7.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF202124))
            .border(1.dp, Hairline, RoundedCornerShape(24.dp))
            .padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        destinations.forEach { item ->
            val active = selected == item.label
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(17.dp))
                    .background(if (active) SurfaceThree else Color.Transparent)
                    .clickable { onSelect(item.label) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(item.icon, null, tint = if (active) Emerald else Muted, modifier = Modifier.size(19.dp))
                Text(item.label, color = if (active) Emerald else Muted, fontSize = 9.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 21.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(19.dp),
        content = content
    )
}

@Composable
private fun Eyebrow(text: String) {
    Text(text.uppercase(), color = Emerald, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun SectionHeading(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp)
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onAction() }.padding(5.dp))
        }
    }
}

@Composable
private fun HomeScreen(
    projects: List<String>, onCreate: () -> Unit, onOpenProjects: () -> Unit,
    onOpenStudio: () -> Unit, onOpenProject: (String) -> Unit,
    onRename: (String) -> Unit, onDelete: (String) -> Unit, onDetails: (String) -> Unit
) {
    PageColumn {
        Spacer(Modifier.height(3.dp))
        Eyebrow("Your creative universe")
        Text("Ideas, meet\na new dimension.", color = Cream, fontSize = 34.sp,
            lineHeight = 39.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.1).sp)
        Text("Shape what you imagine.", color = Muted, fontSize = 14.sp)

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF45413A), Color(0xFF292A2D), Color(0xFF222326))))
                .border(1.dp, Color(0xFF625B50), RoundedCornerShape(28.dp))
                .padding(21.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x33C1B49E)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Eyebrow("ELORA / 3D STUDIO")
                    Spacer(Modifier.weight(1f))
                    Text("01", color = Color(0xFFB9AA91), fontSize = 11.sp, letterSpacing = 1.sp)
                }
                Text("Bring your vision\nto life in 3D.", color = Cream, fontSize = 27.sp,
                    lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
                Text("Build scenes, arrange objects and explore form in an interactive workspace.",
                    color = Color(0xFFC4BEB3), fontSize = 12.sp, lineHeight = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onOpenStudio,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink),
                        contentPadding = PaddingValues(horizontal = 17.dp, vertical = 11.dp)
                    ) {
                        Text("Open studio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(Modifier.width(7.dp))
                        Icon(Icons.Outlined.ArrowOutward, null, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("or start a project", color = Color(0xFFD1C9BC), fontSize = 11.sp,
                        modifier = Modifier.clickable { onCreate() })
                }
            }
        }

        SectionHeading("Create something new")
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            ActionTile("3D scene", "Start from zero", Icons.Outlined.ViewInAr,
                Modifier.weight(1f), onOpenStudio)
            ActionTile("New project", "Organise an idea", Icons.Outlined.Add,
                Modifier.weight(1f), onCreate)
        }

        SectionHeading("Recent projects", "View all", onOpenProjects)
        if (projects.isEmpty()) {
            EmptyState("No projects yet", "Your next creation can start here.", Icons.Outlined.FolderOpen)
        } else {
            projects.take(3).forEachIndexed { index, project ->
                ProjectRow(project, index, { onOpenProject(project) }, { onRename(project) },
                    { onDelete(project) }, { onDetails(project) })
            }
        }
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun ActionTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(21.dp)).background(SurfaceOne)
            .border(1.dp, Hairline, RoundedCornerShape(21.dp))
            .clickable { onClick() }.padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceThree),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(19.dp))
        }
        Text(title, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ProjectRow(
    name: String, index: Int, onClick: () -> Unit = {},
    onRename: () -> Unit = {}, onDelete: () -> Unit = {}, onDetails: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SurfaceOne)
            .border(1.dp, Hairline, RoundedCornerShape(18.dp)).clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(SurfaceThree, Color(0xFF303134)))),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("Local project  ·  0${index + 1}", color = Muted, fontSize = 10.sp)
        }
        Box {
            Icon(Icons.Outlined.MoreVert, null, tint = Muted,
                modifier = Modifier.clip(CircleShape).clickable { menuExpanded = true }.padding(5.dp))
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(SurfaceTwo)) {
                DropdownMenuItem(text = { Text("Project details", color = Cream) },
                    onClick = { menuExpanded = false; onDetails() })
                DropdownMenuItem(text = { Text("Rename", color = Cream) },
                    onClick = { menuExpanded = false; onRename() })
                DropdownMenuItem(text = { Text("Delete", color = Color(0xFFE59A91)) },
                    onClick = { menuExpanded = false; onDelete() })
            }
        }
    }
}

@Composable
private fun CreateScreen(onCreate: () -> Unit, onOpenStudio: () -> Unit) {
    PageColumn {
        Eyebrow("Creation suite")
        Text("Make it real.", color = Cream, fontSize = 32.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.8).sp)
        Text("Choose a starting point for your next 3D idea.", color = Muted, fontSize = 13.sp)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF343538), SurfaceOne)))
                .border(1.dp, Color(0xFF5B554B), RoundedCornerShape(25.dp)).padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Eyebrow("01 / Workspace")
                Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(31.dp))
                Text("3D creation workspace", color = Cream, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text("Add and arrange objects, adjust transforms and explore material presets in the live viewport.",
                    color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(onClick = onOpenStudio, shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
                    Text("Enter workspace", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.width(7.dp))
                    Icon(Icons.Outlined.ArrowOutward, null, modifier = Modifier.size(15.dp))
                }
            }
        }
        SectionHeading("Build your workflow")
        FeatureRow("Start a project", "Create a named space for your work", Icons.Outlined.Add, onCreate)
        FeatureRow("Object library", "Explore the current primitive toolkit", Icons.Outlined.GridView, onOpenStudio)
        FeatureRow("Surface presets", "Apply a look to selected objects", Icons.Outlined.AutoAwesome, onOpenStudio)
        FeatureRow("Scene workspace", "Arrange and refine your composition", Icons.Outlined.Layers, onOpenStudio)
    }
}

@Composable
private fun AssetsScreen() {
    PageColumn {
        Eyebrow("Your creative resources")
        Text("Asset library", color = Cream, fontSize = 31.sp, fontWeight = FontWeight.SemiBold)
        Text("A home for reusable elements as the library grows.", color = Muted, fontSize = 13.sp)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(SurfaceOne)
                .border(1.dp, Hairline, RoundedCornerShape(15.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Search assets", color = Muted, fontSize = 12.sp)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All assets", "Objects", "Materials", "Textures").forEachIndexed { i, label ->
                Box(Modifier.clip(CircleShape)
                    .background(if (i == 0) SurfaceThree else SurfaceOne)
                    .border(1.dp, if (i == 0) EmeraldDeep else Hairline, CircleShape)
                    .padding(horizontal = 15.dp, vertical = 9.dp)) {
                    Text(label, color = if (i == 0) Emerald else Muted, fontSize = 11.sp)
                }
            }
        }
        EmptyState("Your library starts here", "Saved objects, materials and reusable assets will appear in this space. The asset browser is being built next.",
            Icons.Outlined.Layers)
    }
}

@Composable
private fun ProjectsScreen(
    projects: List<String>, onCreate: () -> Unit, onOpenProject: (String) -> Unit,
    onRename: (String) -> Unit, onDelete: (String) -> Unit, onDetails: (String) -> Unit
) {
    PageColumn {
        Eyebrow("Your workspace")
        Text("Projects", color = Cream, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Text("Every idea, gathered in one place.", color = Muted, fontSize = 13.sp)
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink),
            contentPadding = PaddingValues(vertical = 13.dp)) {
            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create project", fontWeight = FontWeight.Bold)
        }
        SectionHeading("All projects")
        if (projects.isEmpty()) {
            EmptyState("Nothing here yet", "Create your first project to get started.", Icons.Outlined.FolderOpen)
        } else {
            projects.forEachIndexed { index, name ->
                ProjectRow(name, index, { onOpenProject(name) }, { onRename(name) },
                    { onDelete(name) }, { onDetails(name) })
            }
        }
    }
}

@Composable
private fun StudioScreen(onOpenStudio: () -> Unit) {
    PageColumn {
        Eyebrow("Real-time 3D")
        Text("Studio", color = Cream, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Text("Your space to shape, arrange and refine.", color = Muted, fontSize = 13.sp)
        Box(
            Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(25.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF5B554B), Color(0xFF292A2D), Ink)))
                .border(1.dp, Hairline, RoundedCornerShape(25.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(74.dp).clip(CircleShape).background(Color(0x33C1B49E))
                    .border(1.dp, Color(0x66C1B49E), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(37.dp))
                }
                Eyebrow("Filament powered viewport")
                Text("A new dimension awaits.", color = Cream, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Button(onClick = onOpenStudio, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink),
            contentPadding = PaddingValues(vertical = 14.dp)) {
            Text("Launch 3D workspace", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.ArrowOutward, null, modifier = Modifier.size(16.dp))
        }
        SectionHeading("Workspace capabilities")
        FeatureRow("Scene hierarchy", "Select and manage scene objects", Icons.Outlined.Layers, onOpenStudio)
        FeatureRow("Transform controls", "Move, rotate and scale on each axis", Icons.Outlined.GridView, onOpenStudio)
        FeatureRow("Material presets", "Apply a finish to your selection", Icons.Outlined.AutoAwesome, onOpenStudio)
    }
}

@Composable
private fun FeatureRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(SurfaceOne)
            .border(1.dp, Hairline, RoundedCornerShape(17.dp))
            .clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(SurfaceThree),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Cream, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EmptyState(title: String, description: String, icon: ImageVector) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
            .background(SurfaceOne).border(1.dp, Hairline, RoundedCornerShape(23.dp))
            .padding(horizontal = 22.dp, vertical = 27.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(SurfaceThree),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(25.dp))
        }
        Text(title, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(description, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}
