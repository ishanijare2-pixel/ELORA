package com.elora.studio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B100E)
private val Panel = Color(0xFF141D19)
private val PanelRaised = Color(0xFF1B2922)
private val Emerald = Color(0xFF72D6A0)
private val Muted = Color(0xFF9BAFA3)
private val Cream = Color(0xFFEAF2EC)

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
    Destination("Projects", Icons.Outlined.Folder),
    Destination("Studio", Icons.Outlined.Image)
)

@Composable
private fun EloraApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("elora_projects", Context.MODE_PRIVATE) }
    val projects = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("names", setOf("Welcome Project"))?.toList()?.sorted() ?: listOf("Welcome Project"))
        }
    }
    var selected by rememberSaveable { mutableStateOf("Home") }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Emerald, Color(0xFF2C7652)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("E", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text("ELORA", color = Cream, fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text("THE ART OF CREATION", color = Muted, fontSize = 8.sp, letterSpacing = 1.7.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Panel),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(Icons.Outlined.Settings, null, tint = Muted)
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selected) {
                        "Home" -> HomeScreen(projects, onCreate = { showCreate = true }, onOpenProjects = { selected = "Projects" })
                        "Create" -> CreateScreen(onCreate = { showCreate = true }, onOpenStudio = { context.startActivity(Intent(context, EditorActivity::class.java)) })
                        "Assets" -> PlaceholderScreen("Asset Library", "Your objects, materials, textures and reusable design presets will live here.", Icons.Outlined.Layers)
                        "Projects" -> ProjectsScreen(projects, onCreate = { showCreate = true })
                        else -> StudioScreen(onOpenStudio = { context.startActivity(Intent(context, EditorActivity::class.java)) })
                    }
                }

                NavigationBar(containerColor = Panel) {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = selected == destination.label,
                            onClick = { selected = destination.label },
                            icon = { androidx.compose.material3.Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label, fontSize = 10.sp) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Emerald,
                                selectedTextColor = Emerald,
                                indicatorColor = PanelRaised,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = PanelRaised,
            title = { Text("New project", color = Cream) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Project name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newName.trim()
                        if (name.isNotEmpty()) {
                            projects.add(name)
                            prefs.edit().putStringSet("names", projects.toSet()).apply()
                            newName = ""
                            showCreate = false
                            selected = "Projects"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)
                ) { Text("Create") }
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
private fun HomeScreen(projects: List<String>, onCreate: () -> Unit, onOpenProjects: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("YOUR CREATIVE SPACE", color = Emerald, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
                Text("Make something\nextraordinary.", color = Cream, fontSize = 31.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
                Text("A new dimension for your ideas.", color = Muted, fontSize = 14.sp)
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = PanelRaised)) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF203C2E), Color(0xFF111A15))))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(27.dp))
                            Spacer(Modifier.width(9.dp))
                            Text("ELORA STUDIO", color = Emerald, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Your next idea\nstarts in 3D.", color = Cream, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
                        Text("Create a project and begin shaping your first scene.", color = Muted, fontSize = 13.sp)
                        Button(
                            onClick = onCreate,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            androidx.compose.material3.Icon(Icons.Outlined.Add, null)
                            Spacer(Modifier.width(7.dp))
                            Text("Create project", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("START CREATING", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text("STUDIO 1.1", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile("3D Objects", "Primitive library", Icons.Outlined.ViewInAr, Modifier.weight(1f))
                QuickTile("Materials", "Surface presets", Icons.Outlined.AutoAwesome, Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("RECENT PROJECTS", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenProjects) { Text("See all", color = Emerald) }
            }
        }
        if (projects.isEmpty()) item { Text("Your projects will appear here.", color = Muted) }
        else items(projects.take(3)) { project -> ProjectRow(project) }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun QuickTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Icon(icon, null, tint = Emerald, modifier = Modifier.size(22.dp))
            Text(title, color = Cream, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ProjectsScreen(projects: List<String>, onCreate: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your projects", color = Cream, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("A home for every idea you shape.", color = Muted, fontSize = 14.sp)
        Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
            androidx.compose.material3.Icon(Icons.Outlined.Add, null)
            Spacer(Modifier.width(7.dp))
            Text("New project")
        }
        if (projects.isEmpty()) Text("No projects yet.", color = Muted)
        projects.forEach { ProjectRow(it) }
    }
}

@Composable
private fun ProjectRow(name: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(PanelRaised), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Icons.Outlined.ViewInAr, null, tint = Emerald)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = Cream, fontWeight = FontWeight.SemiBold)
                Text("3D project • Local", color = Muted, fontSize = 11.sp)
            }
            androidx.compose.material3.Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun CreateScreen(onCreate: () -> Unit, onOpenStudio: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Create", color = Cream, fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
        Text("Start with a blank canvas. Your tools will grow as your project evolves.", color = Muted, fontSize = 14.sp)
        Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(34.dp))
                Text("New 3D scene", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Create a project, then open the Filament workspace to build a scene with multiple primitive objects.", color = Muted, fontSize = 13.sp)
                Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
                    Text("Start a project")
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Icon(Icons.Outlined.ArrowForward, null)
                }
            }
        }
        Button(onClick = onOpenStudio, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.Icon(Icons.Outlined.ViewInAr, null)
            Spacer(Modifier.width(8.dp))
            Text("Open 3D workspace", fontWeight = FontWeight.Bold)
        }
        FeatureLine("Object tools", "Primitive shapes and transforms", Icons.Outlined.ViewInAr)
        FeatureLine("Materials", "Colours, surfaces and textures", Icons.Outlined.AutoAwesome)
        FeatureLine("Studio", "Lighting, cameras and renders", Icons.Outlined.LightMode)
        FeatureLine("Animation", "Keyframes and motion tools", Icons.Outlined.Animation)
    }
}

@Composable
private fun FeatureLine(title: String, subtitle: String, icon: ImageVector) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Panel), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = Emerald)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Cream, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        androidx.compose.material3.Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String, icon: ImageVector) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(74.dp).clip(RoundedCornerShape(22.dp)).background(PanelRaised), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = Emerald, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, color = Cream, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(18.dp))
        Text("COMING IN A FUTURE BUILD", color = Emerald, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
private fun StudioScreen(onOpenStudio: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("ELORA Studio", color = Cream, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("A real-time 3D viewport powered by Filament.", color = Muted, fontSize = 14.sp)
        Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.Icon(Icons.Outlined.ViewInAr, null, tint = Emerald, modifier = Modifier.size(36.dp))
                Text("3D Workspace", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Open the interactive viewport to orbit around a rendered 3D object.", color = Muted, fontSize = 13.sp)
                Button(onClick = onOpenStudio, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
                    Text("Launch workspace")
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Icon(Icons.Outlined.ArrowForward, null)
                }
            }
        }
    }
}
