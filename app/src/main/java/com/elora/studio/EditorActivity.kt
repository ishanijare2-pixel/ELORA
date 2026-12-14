package com.elora.studio

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Choreographer
import android.view.Gravity
import android.view.SurfaceView
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class SceneObject(
    val id: Int,
    var name: String,
    var shape: String,
    var color: String,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var rotationX: Float = 0f,
    var rotationY: Float = 0f,
    var rotationZ: Float = 0f,
    var scaleX: Float = 1f,
    var scaleY: Float = 1f,
    var scaleZ: Float = 1f,
    var metallic: Float = 0.22f,
    var roughness: Float = 0.32f,
    var opacity: Float = 1f,
    var textureUri: String? = null,
    var visible: Boolean = true,
    var locked: Boolean = false,
    var groupName: String? = null,
    var meshDetail: Int = 1,
    var mirrorX: Boolean = false,
    var mirrorY: Boolean = false,
    var mirrorZ: Boolean = false,
    var bevelAmount: Float = 0f
)

class EditorActivity : Activity() {
    companion object { init { Utils.init() } }

    private lateinit var surfaceView: SurfaceView
    private lateinit var modelViewer: ModelViewer
    private lateinit var status: TextView
    private lateinit var statsPanel: TextView
    private lateinit var objectStrip: LinearLayout
    private lateinit var objectSearch: EditText
    private lateinit var hierarchyEmpty: TextView
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var nextId = 1
    private val sceneObjects = mutableListOf<SceneObject>()
    private var selectedId = -1
    private val undoHistory = mutableListOf<String>()
    private val redoHistory = mutableListOf<String>()
    private var importedPreviewBytes: ByteArray? = null
    private var projectName: String = "Welcome Project"
    private val sceneStorageKey: String get() = "project_scene_$projectName"

    private val colors = linkedMapOf(
        "Emerald" to floatArrayOf(0.20f, 0.78f, 0.48f, 1f),
        "Ivory" to floatArrayOf(0.88f, 0.85f, 0.75f, 1f),
        "Ocean" to floatArrayOf(0.12f, 0.42f, 0.82f, 1f),
        "Rose" to floatArrayOf(0.78f, 0.25f, 0.38f, 1f),
        "Gold" to floatArrayOf(0.88f, 0.62f, 0.18f, 1f)
    )

    private val selectedObject: SceneObject?
        get() = sceneObjects.firstOrNull { it.id == selectedId }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            modelViewer.render(frameTimeNanos)
            choreographer.postFrameCallback(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectName = intent.getStringExtra("project_name")?.take(80)?.ifBlank { "Welcome Project" } ?: "Welcome Project"
        if (!restoreScene()) {
            sceneObjects.add(SceneObject(nextId++, "Cube 1", "Cube", "Ivory"))
            selectedId = sceneObjects.first().id
        }

        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(23, 24, 25))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(24))
            setBackgroundColor(Color.rgb(23, 24, 25))
        }
        scroll.addView(root)

        root.addView(TextView(this).apply {
            text = "ELORA  /  ${projectName.uppercase()}"
            setTextColor(Color.rgb(242, 239, 232))
            textSize = 19f
            letterSpacing = 0.08f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, dp(42)))

        root.addView(TextView(this).apply {
            text = "Shape your ideas in three dimensions"
            setTextColor(Color.rgb(170, 166, 158))
            textSize = 11f
            setPadding(0, 0, 0, dp(10))
        })

        status = TextView(this).apply {
            setTextColor(Color.rgb(193, 180, 158))
            textSize = 10f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = pillBackground(0xFF2B2C2F.toInt(), 14)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        root.addView(sectionLabel("SCENE INSPECTOR  /  LIVE STATISTICS"))
        statsPanel = TextView(this).apply {
            setTextColor(Color.rgb(225, 220, 210))
            textSize = 11f
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = pillBackground(0xFF2B2C2F.toInt(), 14)
        }
        root.addView(statsPanel, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        surfaceView = SurfaceView(this).apply { setBackgroundColor(Color.rgb(34, 35, 38)) }
        root.addView(surfaceView, LinearLayout.LayoutParams(-1, dp(290)).apply {
            bottomMargin = dp(14)
        })

        root.addView(sectionLabel("SCENE  /  SELECT AN OBJECT"))
        objectSearch = EditText(this).apply {
            hint = "Search objects by name or shape"
            setSingleLine(true)
            textSize = 12f
            setTextColor(Color.rgb(242, 239, 232))
            setHintTextColor(Color.rgb(145, 143, 138))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = pillBackground(0xFF2B2C2F.toInt(), 12)
        }
        root.addView(objectSearch, LinearLayout.LayoutParams(-1, dp(44)).apply {
            bottomMargin = dp(4)
        })
        hierarchyEmpty = TextView(this).apply {
            text = "No matching objects"
            setTextColor(Color.rgb(170, 166, 158))
            textSize = 11f
            setPadding(dp(4), dp(8), dp(4), dp(8))
            visibility = android.view.View.GONE
        }
        root.addView(hierarchyEmpty)
        objectStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(2), dp(7), dp(2), dp(8))
        }
        objectSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshHierarchy()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(objectStrip)
        })

        root.addView(sectionLabel("SCENE TEMPLATES  /  STARTING POINTS"))
        root.addView(buttonStrip(listOf("Product", "Interior", "Architecture", "Character", "Abstract")) {
            applyTemplate(it)
        })
        root.addView(sectionLabel("ADD TO SCENE"))
        root.addView(buttonStrip(listOf("＋ Cube", "＋ Sphere", "＋ Cylinder", "＋ Cone", "＋ Plane", "＋ Torus", "＋ Capsule")) {
            addObject(it.removePrefix("＋ "))
        })

        root.addView(sectionLabel("MESH EDITOR  /  GEOMETRY DENSITY"))
        root.addView(TextView(this).apply {
            text = "Subdivide the selected mesh to add geometric detail. Higher levels increase polygon count."
            setTextColor(Color.rgb(170, 166, 158))
            textSize = 10f
            setPadding(dp(3), 0, dp(3), dp(7))
        })
        root.addView(buttonStrip(listOf("Density 1", "Density 2", "Density 3")) { option ->
            setSelectedMeshDetail(option.substringAfter("Density ").toInt())
        })
        root.addView(actionButton("Reset mesh density") { setSelectedMeshDetail(1) },
            LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(3); bottomMargin = dp(5) })
        root.addView(sectionLabel("MESH EDITOR  /  BEVEL"))
        root.addView(TextView(this).apply {
            text = "Round cube edges with a controlled bevel. Bevel is available for cube geometry; higher mesh density gives smoother corners."
            setTextColor(Color.rgb(170, 166, 158))
            textSize = 10f
            setPadding(dp(3), 0, dp(3), dp(7))
        })
        root.addView(buttonStrip(listOf("Bevel 0", "Bevel 0.08", "Bevel 0.16", "Bevel 0.24")) { option ->
            setSelectedBevel(option.substringAfter("Bevel ").toFloat())
        })
        root.addView(actionButton("Reset bevel") { setSelectedBevel(0f) },
            LinearLayout.LayoutParams(-1, dp(38)).apply { topMargin = dp(3); bottomMargin = dp(5) })
        root.addView(sectionLabel("MESH TRANSFORM  /  MIRROR AXES"))
        root.addView(buttonStrip(listOf("Mirror X", "Mirror Y", "Mirror Z")) { axis ->
            toggleMeshMirror(axis)
        })

        root.addView(sectionLabel("OBJECT ACTIONS"))
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        actions.addView(actionButton("Duplicate", { duplicateSelected() }), weightedParams())
        actions.addView(actionButton("Rename", { renameSelected() }), weightedParams())
        actions.addView(actionButton("Delete", { deleteSelected() }), weightedParams())
        root.addView(actions)
        root.addView(actionButton("Show / hide selected object") { toggleSelectedVisibility() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
        root.addView(actionButton("Lock / unlock selected object") { toggleSelectedLock() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
        root.addView(actionButton("Assign selected object to group") { assignSelectedGroup() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
        root.addView(actionButton("Remove selected object from group") { clearSelectedGroup() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })

        root.addView(sectionLabel("QUICK PLACEMENT  /  ALIGNMENT"))
        root.addView(buttonStrip(listOf("Center X", "Center Y", "Center Z", "Ground", "Origin")) {
            applyPlacementAction(it)
        })

        root.addView(sectionLabel("POSITION  /  X · Y · Z"))
        root.addView(axisControlRow("X") { item, delta -> item.x = (item.x + delta).coerceIn(-5f, 5f) })
        root.addView(axisControlRow("Y") { item, delta -> item.y = (item.y + delta).coerceIn(-5f, 5f) })
        root.addView(axisControlRow("Z") { item, delta -> item.z = (item.z + delta).coerceIn(-5f, 5f) })

        root.addView(sectionLabel("ROTATION  /  X · Y · Z"))
        root.addView(axisControlRow("X°", 15f) { item, delta -> item.rotationX = wrapDegrees(item.rotationX + delta) })
        root.addView(axisControlRow("Y°", 15f) { item, delta -> item.rotationY = wrapDegrees(item.rotationY + delta) })
        root.addView(axisControlRow("Z°", 15f) { item, delta -> item.rotationZ = wrapDegrees(item.rotationZ + delta) })

        root.addView(sectionLabel("SCALE  /  X · Y · Z"))
        root.addView(axisControlRow("X", 0.25f) { item, delta -> item.scaleX = (item.scaleX + delta * 0.1f).coerceIn(0.1f, 4f) })
        root.addView(axisControlRow("Y", 0.25f) { item, delta -> item.scaleY = (item.scaleY + delta * 0.1f).coerceIn(0.1f, 4f) })
        root.addView(axisControlRow("Z", 0.25f) { item, delta -> item.scaleZ = (item.scaleZ + delta * 0.1f).coerceIn(0.1f, 4f) })
        root.addView(actionButton("Reset transforms") { resetSelectedTransforms() },
            LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(6); bottomMargin = dp(10) })

        root.addView(sectionLabel("SURFACE  /  MATERIAL PRESETS"))
        root.addView(buttonStrip(colors.keys.toList()) { color ->
            selectedObject?.let { it.color = color; refreshScene() }
        })
        root.addView(actionButton("Custom colour  /  HEX") { chooseCustomColor() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
        root.addView(sectionLabel("IMAGE TEXTURE"))
        root.addView(actionButton("Import image texture") { importTexture() },
            LinearLayout.LayoutParams(-1, dp(42)).apply { bottomMargin = dp(5) })
        root.addView(actionButton("Remove object texture") {
            selectedObject?.let { it.textureUri = null; refreshScene(); status.text = "IMAGE TEXTURE REMOVED" }
        }, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(sectionLabel("SURFACE FINISH"))
        root.addView(buttonStrip(listOf("Matte", "Satin", "Polished", "Chrome", "Glass")) { finish ->
            selectedObject?.let { item ->
                when (finish) {
                    "Matte" -> { item.metallic = 0f; item.roughness = 0.92f; item.opacity = 1f }
                    "Satin" -> { item.metallic = 0.18f; item.roughness = 0.48f; item.opacity = 1f }
                    "Polished" -> { item.metallic = 0.35f; item.roughness = 0.16f; item.opacity = 1f }
                    "Chrome" -> { item.metallic = 1f; item.roughness = 0.08f; item.opacity = 1f }
                    "Glass" -> { item.metallic = 0f; item.roughness = 0.08f; item.opacity = 0.35f }
                }
                refreshScene()
                status.text = "$finish FINISH APPLIED • ${item.name.uppercase()}"
            }
        })
        root.addView(sectionLabel("MATERIAL PROPERTIES"))
        root.addView(axisControlRow("METAL", 0.1f) { item, delta ->
            item.metallic = (item.metallic + delta).coerceIn(0f, 1f)
        })
        root.addView(axisControlRow("ROUGH", 0.1f) { item, delta ->
            item.roughness = (item.roughness + delta).coerceIn(0.05f, 1f)
        })
        root.addView(axisControlRow("ALPHA", 0.1f) { item, delta ->
            item.opacity = (item.opacity + delta).coerceIn(0.1f, 1f)
        })

        val persistenceActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        persistenceActions.addView(actionButton("Save scene", { saveScene(true) }), weightedParams())
        persistenceActions.addView(actionButton("Load saved", { loadSavedScene() }), weightedParams())
        root.addView(sectionLabel("PROJECT  /  LOCAL STORAGE"))
        root.addView(persistenceActions)
        root.addView(sectionLabel("EDITABLE PROJECT BACKUP  /  ELORA"))
        val projectFileActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        projectFileActions.addView(actionButton("Export project", { exportProject() }), weightedParams())
        projectFileActions.addView(actionButton("Import project", { importProject() }), weightedParams())
        root.addView(projectFileActions)
        root.addView(sectionLabel("3D MODEL FILES  /  GLB"))
        val modelFileActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        modelFileActions.addView(actionButton("Import GLB", { importGlb() }), weightedParams())
        modelFileActions.addView(actionButton("Export GLB", { exportGlb() }), weightedParams())
        root.addView(modelFileActions)
        root.addView(actionButton("Return to editable scene") {
            importedPreviewBytes = null
            refreshScene()
            status.text = "EDITABLE SCENE RESTORED"
        }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })

        val historyActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        historyActions.addView(actionButton("↶ Undo", { undoEdit() }), weightedParams())
        historyActions.addView(actionButton("Redo ↷", { redoEdit() }), weightedParams())
        root.addView(sectionLabel("EDIT HISTORY"))
        root.addView(historyActions)

        root.addView(actionButton("Reset entire scene") {
            sceneObjects.clear()
            sceneObjects.add(SceneObject(nextId++, "Cube 1", "Cube", "Ivory"))
            selectedId = sceneObjects.first().id
            refreshScene()
        }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(12) })

        setContentView(scroll)
        modelViewer = ModelViewer(surfaceView)
        surfaceView.setOnTouchListener(modelViewer)
        refreshScene()
    }

    private val textureRequestCode = 7412
    private val importGlbRequestCode = 7413
    private val exportGlbRequestCode = 7414
    private val importProjectRequestCode = 7415
    private val exportProjectRequestCode = 7416
    private val maxGlbBytes = 50L * 1024L * 1024L
    private val maxProjectBytes = 10L * 1024L * 1024L

    private fun exportProject() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, projectName.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".elora.json")
        }
        startActivityForResult(intent, exportProjectRequestCode)
    }

    private fun importProject() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, importProjectRequestCode)
    }

    private fun writeProjectExport(uri: Uri) {
        try {
            val backup = org.json.JSONObject(serializeScene())
                .put("format", "ELORA_PROJECT").put("version", 1).put("projectName", projectName).toString(2)
            contentResolver.openOutputStream(uri, "w")?.use { it.write(backup.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("Unable to open destination")
            status.text = "EDITABLE PROJECT EXPORTED • ${sceneObjects.size} OBJECT(S)"
        } catch (_: Exception) {
            status.text = "PROJECT EXPORT FAILED"
        }
    }

    private fun readProjectImport(uri: Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(chunk)
                    if (count < 0) break
                    total += count
                    if (total > maxProjectBytes) throw IllegalArgumentException("Project file too large")
                    output.write(chunk, 0, count)
                }
                output.toString("UTF-8")
            } ?: throw IllegalStateException("Unable to read project")
            val imported = org.json.JSONObject(raw)
            if (imported.optString("format") != "ELORA_PROJECT" || imported.optInt("version", -1) != 1 ||
                !imported.has("objects") || imported.getJSONArray("objects").length() == 0) {
                status.text = "NOT A VALID ELORA PROJECT FILE"
                return
            }
            val previous = serializeScene()
            scenePreferences().edit().putString(sceneStorageKey, imported.toString()).commit()
            if (!restoreScene()) {
                scenePreferences().edit().putString(sceneStorageKey, previous).commit()
                restoreScene()
                status.text = "PROJECT IMPORT FAILED • CURRENT SCENE KEPT"
                return
            }
            importedPreviewBytes = null
            undoHistory.clear()
            redoHistory.clear()
            refreshScene()
            status.text = "EDITABLE PROJECT IMPORTED • ${sceneObjects.size} OBJECT(S)"
        } catch (_: Exception) {
            status.text = "COULD NOT IMPORT THIS PROJECT FILE"
        }
    }

    private fun importGlb() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "model/gltf-binary"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, importGlbRequestCode)
    }

    private fun exportGlb() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "model/gltf-binary"
            putExtra(Intent.EXTRA_TITLE, "ELORA-Scene.glb")
        }
        startActivityForResult(intent, exportGlbRequestCode)
    }

    private fun writeExport(uri: Uri) {
        try {
            val buffer = createSceneGlb(sceneObjects).duplicate()
            buffer.position(0)
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            contentResolver.openOutputStream(uri, "w")?.use { it.write(bytes) }
                ?: throw IllegalStateException("Unable to open destination")
            status.text = "GLB EXPORTED • ${bytes.size / 1024} KB"
        } catch (_: Exception) {
            status.text = "GLB EXPORT FAILED"
        }
    }

    private fun readGlb(uri: Uri) {
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(chunk)
                    if (count < 0) break
                    total += count
                    if (total > maxGlbBytes) throw IllegalArgumentException("File too large")
                    output.write(chunk, 0, count)
                }
                output.toByteArray()
            } ?: throw IllegalStateException("Unable to read file")
            if (bytes.size < 20 || ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int != 0x46546C67) {
                status.text = "INVALID GLB FILE"
                return
            }
            val declaredLength = ByteBuffer.wrap(bytes, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (declaredLength != bytes.size) {
                status.text = "GLB FILE HEADER IS INVALID"
                return
            }
            importedPreviewBytes = bytes
            val modelBuffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN)
            modelBuffer.put(bytes)
            modelBuffer.flip()
            modelViewer.loadModelGlb(modelBuffer)
            modelViewer.transformToUnitCube()
            status.text = "IMPORTED GLB PREVIEW • ${bytes.size / 1024} KB"
        } catch (_: Exception) {
            status.text = "COULD NOT IMPORT THIS GLB FILE"
        }
    }

    private fun importTexture() {
        if (selectedObject == null) return
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, textureRequestCode)
    }

    @Deprecated("Deprecated in Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == importGlbRequestCode) {
            readGlb(uri)
            return
        }
        if (requestCode == exportGlbRequestCode) {
            writeExport(uri)
            return
        }
        if (requestCode == importProjectRequestCode) {
            readProjectImport(uri)
            return
        }
        if (requestCode == exportProjectRequestCode) {
            writeProjectExport(uri)
            return
        }
        if (requestCode != textureRequestCode) return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val mime = contentResolver.getType(uri)
            if (mime !in listOf("image/png", "image/jpeg")) {
                status.text = "PLEASE CHOOSE A PNG OR JPEG IMAGE"
                return
            }
            val size = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (size > 12L * 1024L * 1024L) {
                status.text = "IMAGE TOO LARGE • MAXIMUM 12 MB"
                return
            }
            selectedObject?.let {
                it.textureUri = uri.toString()
                refreshScene()
                status.text = "IMAGE TEXTURE ADDED • ${it.name.uppercase()}"
            }
        } catch (_: Exception) {
            status.text = "COULD NOT ACCESS THAT IMAGE"
        }
    }

    private fun scenePreferences() = getSharedPreferences("elora_scene_storage", MODE_PRIVATE)

    private fun serializeScene(): String {
        val array = org.json.JSONArray()
        sceneObjects.forEach { item ->
            val obj = org.json.JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("shape", item.shape)
            obj.put("color", item.color)
            obj.put("x", item.x.toDouble())
            obj.put("y", item.y.toDouble())
            obj.put("z", item.z.toDouble())
            obj.put("rotationX", item.rotationX.toDouble())
            obj.put("rotationY", item.rotationY.toDouble())
            obj.put("rotationZ", item.rotationZ.toDouble())
            obj.put("scaleX", item.scaleX.toDouble())
            obj.put("scaleY", item.scaleY.toDouble())
            obj.put("scaleZ", item.scaleZ.toDouble())
            obj.put("metallic", item.metallic.toDouble())
            obj.put("roughness", item.roughness.toDouble())
            obj.put("opacity", item.opacity.toDouble())
            obj.put("textureUri", item.textureUri)
            obj.put("visible", item.visible)
            obj.put("locked", item.locked)
            obj.put("groupName", item.groupName)
            obj.put("meshDetail", item.meshDetail)
            obj.put("mirrorX", item.mirrorX)
            obj.put("mirrorY", item.mirrorY)
            obj.put("mirrorZ", item.mirrorZ)
            obj.put("bevelAmount", item.bevelAmount.toDouble())
            array.put(obj)
        }
        return org.json.JSONObject().put("objects", array)
            .put("selectedId", selectedId).put("nextId", nextId).toString()
    }

    private fun saveScene(showMessage: Boolean) {
        scenePreferences().edit().putString(sceneStorageKey, serializeScene()).apply()
        if (showMessage && ::status.isInitialized) status.text = "SAVED • $projectName • ${sceneObjects.size} OBJECT(S)"
    }

    private fun recordHistoryIfChanged() {
        val current = serializeScene()
        val previous = scenePreferences().getString(sceneStorageKey, null)
        if (previous != null && previous != current) {
            undoHistory.add(previous)
            if (undoHistory.size > 50) undoHistory.removeAt(0)
            redoHistory.clear()
        }
    }

    private fun undoEdit() {
        if (undoHistory.isEmpty()) {
            status.text = "NOTHING TO UNDO"
            return
        }
        redoHistory.add(serializeScene())
        val previous = undoHistory.removeAt(undoHistory.lastIndex)
        scenePreferences().edit().putString(sceneStorageKey, previous).commit()
        if (restoreScene()) refreshScene()
        status.text = "UNDO • ${undoHistory.size} HISTORY STEP(S) LEFT"
    }

    private fun redoEdit() {
        if (redoHistory.isEmpty()) {
            status.text = "NOTHING TO REDO"
            return
        }
        undoHistory.add(serializeScene())
        val next = redoHistory.removeAt(redoHistory.lastIndex)
        scenePreferences().edit().putString(sceneStorageKey, next).commit()
        if (restoreScene()) refreshScene()
        status.text = "REDO • ${redoHistory.size} HISTORY STEP(S) LEFT"
    }

    private fun restoreScene(): Boolean {
        val raw = scenePreferences().getString(sceneStorageKey, null) ?: return false
        return try {
            val root = org.json.JSONObject(raw)
            val array = root.getJSONArray("objects")
            if (array.length() == 0) return false
            sceneObjects.clear()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val shape = obj.optString("shape", "Cube")
                val color = obj.optString("color", "Ivory")
                sceneObjects.add(SceneObject(
                    obj.optInt("id", i + 1),
                    obj.optString("name", "$shape ${i + 1}"),
                    if (shape in listOf("Cube", "Sphere", "Cylinder", "Cone", "Plane", "Torus", "Capsule")) shape else "Cube",
                    if (colors.containsKey(color) || color.matches(Regex("#[0-9A-Fa-f]{6}"))) color else "Ivory",
                    obj.optDouble("x", 0.0).toFloat(),
                    obj.optDouble("y", 0.0).toFloat(),
                    obj.optDouble("z", 0.0).toFloat(),
                    obj.optDouble("rotationX", 0.0).toFloat(),
                    obj.optDouble("rotationY", 0.0).toFloat(),
                    obj.optDouble("rotationZ", 0.0).toFloat(),
                    obj.optDouble("scaleX", 1.0).toFloat().coerceIn(0.1f, 4f),
                    obj.optDouble("scaleY", 1.0).toFloat().coerceIn(0.1f, 4f),
                    obj.optDouble("scaleZ", 1.0).toFloat().coerceIn(0.1f, 4f),
                    obj.optDouble("metallic", 0.22).toFloat().coerceIn(0f, 1f),
                    obj.optDouble("roughness", 0.32).toFloat().coerceIn(0.05f, 1f),
                    obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.1f, 1f),
                    obj.optString("textureUri", "").takeIf { it.isNotBlank() },
                    obj.optBoolean("visible", true),
                    obj.optBoolean("locked", false),
                    obj.optString("groupName", "").takeIf { it.isNotBlank() },
                    obj.optInt("meshDetail", 1).coerceIn(1, 3),
                    obj.optBoolean("mirrorX", false),
                    obj.optBoolean("mirrorY", false),
                    obj.optBoolean("mirrorZ", false),
                    obj.optDouble("bevelAmount", 0.0).toFloat().coerceIn(0f, 0.24f)
                ))
            }
            nextId = max(root.optInt("nextId", 1), (sceneObjects.maxOfOrNull { it.id } ?: 0) + 1)
            selectedId = root.optInt("selectedId", sceneObjects.first().id)
            if (sceneObjects.none { it.id == selectedId }) selectedId = sceneObjects.first().id
            true
        } catch (_: Exception) {
            sceneObjects.clear()
            false
        }
    }

    private fun loadSavedScene() {
        if (!restoreScene()) {
            status.text = "NO SAVED SCENE FOUND"
        } else {
            refreshScene()
            status.text = "SAVED SCENE LOADED • ${sceneObjects.size} OBJECT(S)"
        }
    }

    private fun chooseCustomColor() {
        val item = selectedObject ?: return
        val field = EditText(this).apply {
            hint = "#C8B89A"
            setSingleLine(true)
            setText(if (item.color.startsWith("#")) item.color else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Custom material colour")
            .setMessage("Enter a six-digit HEX colour, for example #C8B89A.")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                val hex = field.text.toString().trim().uppercase()
                if (hex.matches(Regex("#[0-9A-F]{6}"))) {
                    item.color = hex
                    refreshScene()
                } else {
                    status.text = "ENTER A VALID HEX COLOUR"
                }
            }.show()
    }

    private fun materialColor(name: String): FloatArray {
        colors[name]?.let { return it }
        return try {
            val parsed = Color.parseColor(name)
            floatArrayOf(
                Color.red(parsed) / 255f,
                Color.green(parsed) / 255f,
                Color.blue(parsed) / 255f,
                1f
            )
        } catch (_: Exception) {
            colors.getValue("Ivory")
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun pillBackground(color: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(69, 70, 74))
        }

    private fun weightedParams() = LinearLayout.LayoutParams(0, dp(43), 1f).apply {
        marginStart = dp(3); marginEnd = dp(3)
    }

    private fun sectionLabel(label: String) = TextView(this).apply {
        text = label
        setTextColor(Color.rgb(193, 180, 158))
        textSize = 9f
        letterSpacing = 0.13f
        setTypeface(null, android.graphics.Typeface.BOLD)
        setPadding(dp(2), dp(14), dp(2), dp(7))
    }

    private fun actionButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(Color.rgb(232, 228, 219))
        background = pillBackground(0xFF303134.toInt(), 13)
        setPadding(dp(12), 0, dp(12), 0)
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun buttonStrip(labels: List<String>, onSelect: (String) -> Unit): HorizontalScrollView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(3), 0, dp(5))
        }
        labels.forEach { label ->
            row.addView(actionButton(label) { onSelect(label) },
                LinearLayout.LayoutParams(-2, dp(42)).apply { marginEnd = dp(7) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun axisControlRow(axis: String, step: Float = 0.25f, update: (SceneObject, Float) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = pillBackground(0xFF222326.toInt(), 14)
        }
        row.addView(TextView(this).apply {
            text = axis
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.rgb(193, 180, 158))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(38), dp(40)))
        row.addView(actionButton("−", { selectedObject?.let { if (it.locked) status.text = "OBJECT LOCKED • UNLOCK TO EDIT" else { update(it, -step); refreshScene() } } }),
            LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(6) })
        row.addView(actionButton("+", { selectedObject?.let { if (it.locked) status.text = "OBJECT LOCKED • UNLOCK TO EDIT" else { update(it, step); refreshScene() } } }),
            LinearLayout.LayoutParams(0, dp(38), 1f))
        return row.apply {
            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = dp(5)
            layoutParams = params
        }
    }

    private fun applyTemplate(template: String) {
        AlertDialog.Builder(this)
            .setTitle("Load $template template?")
            .setMessage("This replaces the current scene with a prepared starting composition. Save your current scene first if you want to keep it.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Load template") { _, _ ->
                val items = mutableListOf<SceneObject>()
                var id = 1
                fun add(
                    name: String, shape: String, color: String,
                    x: Float, y: Float, z: Float,
                    sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
                    metallic: Float = 0.22f, roughness: Float = 0.32f
                ) {
                    items.add(SceneObject(
                        id++, name, shape, color,
                        x = x, y = y, z = z,
                        scaleX = sx, scaleY = sy, scaleZ = sz,
                        metallic = metallic, roughness = roughness
                    ))
                }
                when (template) {
                    "Product" -> {
                        add("Display plinth", "Cylinder", "Ivory", 0f, -0.72f, 0f, 1.45f, 0.18f, 1.45f, 0.25f, 0.28f)
                        add("Hero product", "Cube", "Emerald", 0f, 0.12f, 0f, 0.72f, 0.82f, 0.48f, 0.42f, 0.2f)
                        add("Accent sphere", "Sphere", "Gold", 0.92f, 0.45f, 0.18f, 0.2f, 0.2f, 0.2f, 0.7f, 0.18f)
                        add("Backdrop", "Plane", "Ocean", 0f, -0.95f, 0f, 2.8f, 1f, 2.8f)
                    }
                    "Interior" -> {
                        add("Room floor", "Plane", "Ivory", 0f, -0.82f, 0f, 2.8f, 1f, 2.8f)
                        add("Sofa base", "Cube", "Ocean", 0f, -0.28f, 0.05f, 1.25f, 0.34f, 0.52f)
                        add("Sofa back", "Cube", "Ocean", 0f, 0.16f, -0.38f, 1.25f, 0.52f, 0.18f)
                        add("Side table", "Cylinder", "Gold", 1.12f, -0.42f, 0.05f, 0.34f, 0.38f, 0.34f, 0.65f, 0.22f)
                        add("Pendant light", "Sphere", "Ivory", -0.95f, 0.82f, 0f, 0.22f, 0.22f, 0.22f)
                        add("Feature wall", "Cube", "Rose", 0f, 0.15f, -1.1f, 2.2f, 1.2f, 0.08f)
                    }
                    "Architecture" -> {
                        add("Site base", "Plane", "Ivory", 0f, -0.9f, 0f, 2.8f, 1f, 2.8f)
                        add("Main structure", "Cube", "Ivory", 0f, 0.05f, 0f, 1.05f, 0.95f, 0.8f, 0.12f, 0.5f)
                        add("Left wing", "Cube", "Ocean", -1.18f, -0.18f, 0.08f, 0.48f, 0.68f, 0.72f)
                        add("Right wing", "Cube", "Emerald", 1.18f, -0.18f, 0.08f, 0.48f, 0.68f, 0.72f)
                        add("Entry canopy", "Cube", "Gold", 0f, 0.68f, 0.88f, 0.72f, 0.1f, 0.35f, 0.55f, 0.24f)
                        add("Tower", "Cylinder", "Rose", 0f, 1.08f, -0.3f, 0.28f, 0.48f, 0.28f)
                    }
                    "Character" -> {
                        add("Body", "Sphere", "Ocean", 0f, -0.12f, 0f, 0.48f, 0.68f, 0.32f)
                        add("Head", "Sphere", "Ivory", 0f, 0.78f, 0f, 0.34f, 0.34f, 0.34f)
                        add("Left arm", "Cylinder", "Rose", -0.62f, -0.08f, 0f, 0.16f, 0.58f, 0.16f)
                        add("Right arm", "Cylinder", "Rose", 0.62f, -0.08f, 0f, 0.16f, 0.58f, 0.16f)
                        add("Left leg", "Cylinder", "Emerald", -0.22f, -0.92f, 0f, 0.18f, 0.52f, 0.18f)
                        add("Right leg", "Cylinder", "Emerald", 0.22f, -0.92f, 0f, 0.18f, 0.52f, 0.18f)
                    }
                    "Abstract" -> {
                        add("Core cube", "Cube", "Emerald", 0f, 0f, 0f, 0.62f, 0.62f, 0.62f, 0.55f, 0.22f)
                        add("Orbit sphere", "Sphere", "Gold", 0.92f, 0.52f, 0f, 0.34f, 0.34f, 0.34f, 0.7f, 0.16f)
                        add("Tall form", "Cylinder", "Rose", -0.92f, 0.1f, 0f, 0.22f, 0.95f, 0.22f, 0.3f, 0.24f)
                        add("Cone accent", "Cone", "Ocean", 0f, 1.02f, -0.45f, 0.42f, 0.52f, 0.42f)
                        add("Ground plane", "Plane", "Ivory", 0f, -0.9f, 0f, 2.6f, 1f, 2.6f)
                    }
                }
                sceneObjects.clear()
                sceneObjects.addAll(items)
                nextId = id
                selectedId = sceneObjects.firstOrNull()?.id ?: -1
                importedPreviewBytes = null
                undoHistory.clear()
                redoHistory.clear()
                refreshScene()
                status.text = "$template TEMPLATE LOADED • ${sceneObjects.size} OBJECTS"
            }
            .show()
    }

    private fun addObject(shape: String) {
        val count = sceneObjects.count { it.shape == shape } + 1
        val item = SceneObject(nextId++, "$shape $count", shape, "Emerald")
        sceneObjects.add(item)
        selectedId = item.id
        refreshScene()
    }

    private fun toggleMeshMirror(axis: String) {
        val item = selectedObject ?: return
        if (item.locked) {
            status.text = "OBJECT LOCKED • UNLOCK TO EDIT MESH"
            return
        }
        when (axis) {
            "Mirror X" -> item.mirrorX = !item.mirrorX
            "Mirror Y" -> item.mirrorY = !item.mirrorY
            "Mirror Z" -> item.mirrorZ = !item.mirrorZ
        }
        refreshScene()
        status.text = "$axis ${if ((axis == "Mirror X" && item.mirrorX) || (axis == "Mirror Y" && item.mirrorY) || (axis == "Mirror Z" && item.mirrorZ)) "ON" else "OFF"} • ${item.name.uppercase()}"
    }

    private fun setSelectedBevel(amount: Float) {
        val item = selectedObject ?: return
        if (item.locked) {
            status.text = "OBJECT LOCKED • UNLOCK TO EDIT MESH"
            return
        }
        if (item.shape != "Cube") {
            status.text = "BEVEL CURRENTLY SUPPORTS CUBE OBJECTS"
            return
        }
        item.bevelAmount = amount.coerceIn(0f, 0.24f)
        if (item.bevelAmount > 0f) item.meshDetail = max(item.meshDetail, 3)
        refreshScene()
        status.text = if (item.bevelAmount == 0f) "BEVEL RESET • ${item.name.uppercase()}" else "BEVEL ${"%.2f".format(item.bevelAmount)} • ${item.name.uppercase()}"
    }

    private fun setSelectedMeshDetail(level: Int) {
        val item = selectedObject ?: return
        if (item.locked) {
            status.text = "OBJECT LOCKED • UNLOCK TO EDIT MESH"
            return
        }
        item.meshDetail = level.coerceIn(1, 3)
        refreshScene()
        status.text = "MESH DENSITY ${item.meshDetail} • ${item.name.uppercase()}"
    }

    private fun duplicateSelected() {
        val source = selectedObject ?: return
        if (source.locked) { status.text = "OBJECT LOCKED • UNLOCK TO DUPLICATE"; return }
        val copy = source.copy(
            id = nextId++,
            name = "${source.name} Copy",
            x = (source.x + 0.25f).coerceIn(-5f, 5f),
            z = (source.z + 0.25f).coerceIn(-5f, 5f)
        )
        sceneObjects.add(copy)
        selectedId = copy.id
        refreshScene()
    }

    private fun renameSelected() {
        val item = selectedObject ?: return
        if (item.locked) { status.text = "OBJECT LOCKED • UNLOCK TO RENAME"; return }
        val field = EditText(this).apply {
            setText(item.name)
            setSelection(text.length)
            hint = "Object name"
        }
        AlertDialog.Builder(this)
            .setTitle("Rename object")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = field.text.toString().trim()
                if (name.isNotEmpty()) {
                    item.name = name.take(32)
                    refreshScene()
                }
            }.show()
    }

    private fun deleteSelected() {
        if (selectedObject?.locked == true) { status.text = "OBJECT LOCKED • UNLOCK TO DELETE"; return }
        if (sceneObjects.size <= 1) {
            status.text = "Keep at least one object in the scene."
            return
        }
        val index = sceneObjects.indexOfFirst { it.id == selectedId }
        sceneObjects.removeAll { it.id == selectedId }
        selectedId = sceneObjects[max(0, index - 1)].id
        refreshScene()
    }

    private fun wrapDegrees(value: Float): Float {
        var result = value % 360f
        if (result > 180f) result -= 360f
        if (result < -180f) result += 360f
        return result
    }

    private fun applyPlacementAction(action: String) {
        val item = selectedObject ?: return
        if (item.locked) { status.text = "OBJECT LOCKED • UNLOCK TO MOVE"; return }
        when (action) {
            "Center X" -> item.x = 0f
            "Center Y" -> item.y = 0f
            "Center Z" -> item.z = 0f
            "Ground" -> item.y = item.scaleY * 0.5f
            "Origin" -> { item.x = 0f; item.y = 0f; item.z = 0f }
        }
        refreshScene()
        status.text = "$action APPLIED • ${item.name.uppercase()}"
    }

    private fun toggleSelectedVisibility() {
        val item = selectedObject ?: return
        if (item.locked) { status.text = "OBJECT LOCKED • UNLOCK TO CHANGE VISIBILITY"; return }
        if (item.visible && sceneObjects.none { it.visible && it.id != item.id }) {
            status.text = "AT LEAST ONE OBJECT MUST REMAIN VISIBLE"
            return
        }
        item.visible = !item.visible
        refreshScene()
        status.text = "${if (item.visible) "SHOWN" else "HIDDEN"} • ${item.name.uppercase()}"
    }

    private fun resetSelectedTransforms() {
        selectedObject?.let { item ->
            if (item.locked) { status.text = "OBJECT LOCKED • UNLOCK TO EDIT"; return }
            item.x = 0f; item.y = 0f; item.z = 0f
            item.rotationX = 0f; item.rotationY = 0f; item.rotationZ = 0f
            item.scaleX = 1f; item.scaleY = 1f; item.scaleZ = 1f
            refreshScene()
        }
    }

    private fun toggleSelectedLock() {
        val item = selectedObject ?: return
        item.locked = !item.locked
        refreshScene()
        status.text = "${if (item.locked) "LOCKED" else "UNLOCKED"} • ${item.name.uppercase()}"
    }

    private fun assignSelectedGroup() {
        val item = selectedObject ?: return
        val field = EditText(this).apply {
            hint = "Group name (e.g. Furniture)"
            setText(item.groupName ?: "")
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Assign object to group")
            .setMessage("Objects with the same group name appear together in the scene hierarchy.")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Assign") { _, _ ->
                val name = field.text.toString().trim().take(32)
                if (name.isNotEmpty()) {
                    item.groupName = name
                    refreshScene()
                    status.text = "GROUP • $name • ${item.name.uppercase()}"
                }
            }.show()
    }

    private fun clearSelectedGroup() {
        val item = selectedObject ?: return
        if (item.groupName == null) {
            status.text = "OBJECT IS NOT IN A GROUP"
            return
        }
        val previous = item.groupName
        item.groupName = null
        refreshScene()
        status.text = "REMOVED FROM GROUP • $previous"
    }

    private fun selectObject(id: Int) {
        selectedId = id
        refreshHierarchy()
        refreshStatus()
    }

    private fun refreshHierarchy() {
        if (!::objectStrip.isInitialized) return
        objectStrip.removeAllViews()
        val query = if (::objectSearch.isInitialized) objectSearch.text.toString().trim() else ""
        val matches = sceneObjects.filter { item ->
            query.isBlank() || item.name.contains(query, ignoreCase = true) ||
                item.shape.contains(query, ignoreCase = true)
        }
        if (::hierarchyEmpty.isInitialized) {
            hierarchyEmpty.visibility = if (matches.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }
        matches.forEach { item ->
            val visibility = if (item.visible) "" else "  ◌ HIDDEN"
            val lockMark = if (item.locked) "  [LOCKED]" else ""
            val groupMark = item.groupName?.let { "  /  $it" } ?: ""
            val label = (if (item.id == selectedId) "◆ " else "") + item.name + visibility + lockMark + groupMark
            objectStrip.addView(actionButton(label) { selectObject(item.id) }.apply {
                if (item.id == selectedId) setTextColor(Color.rgb(185, 170, 145))
            }, LinearLayout.LayoutParams(-2, 42).apply { marginEnd = 7 })
        }
    }

    private fun refreshStatus() {
        val item = selectedObject
        status.text = if (item == null) "SCENE EMPTY" else
            "${if (item.visible) "VISIBLE" else "HIDDEN"} • ${item.name.uppercase()} • ${item.shape.uppercase()} • POS ${"%.1f".format(item.x)},${"%.1f".format(item.y)},${"%.1f".format(item.z)} • ROT ${"%.0f".format(item.rotationX)},${"%.0f".format(item.rotationY)},${"%.0f".format(item.rotationZ)} • ${sceneObjects.size} OBJECT(S)"
        if (::statsPanel.isInitialized) {
            val visibleCount = sceneObjects.count { it.visible }
            val hiddenCount = sceneObjects.size - visibleCount
            val details = if (item == null) "No object selected" else
                "Selected: ${item.name} / ${item.shape}\nMaterial: ${item.color} • Metallic ${"%.2f".format(item.metallic)} • Roughness ${"%.2f".format(item.roughness)}\nOpacity: ${"%.0f".format(item.opacity * 100)}% • Scale ${"%.2f".format(item.scaleX)}, ${"%.2f".format(item.scaleY)}, ${"%.2f".format(item.scaleZ)}"
            statsPanel.text = "OBJECTS  ${sceneObjects.size}    VISIBLE  $visibleCount    HIDDEN  $hiddenCount\n$details"
        }
    }

    private fun refreshScene() {
        recordHistoryIfChanged()
        saveScene(false)
        if (!::modelViewer.isInitialized) {
            refreshHierarchy()
            refreshStatus()
            return
        }
        val imported = importedPreviewBytes
        if (imported != null) {
            val buffer = ByteBuffer.allocateDirect(imported.size).order(ByteOrder.LITTLE_ENDIAN)
            buffer.put(imported)
            buffer.flip()
            modelViewer.loadModelGlb(buffer)
        } else {
            modelViewer.loadModelGlb(createSceneGlb(sceneObjects.filter { it.visible }))
        }
        modelViewer.transformToUnitCube()
        refreshHierarchy()
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::modelViewer.isInitialized && !running) {
            running = true
            choreographer.postFrameCallback(frameCallback)
        }
    }

    override fun onPause() {
        running = false
        choreographer.removeFrameCallback(frameCallback)
        super.onPause()
    }

    override fun onDestroy() {
        running = false
        choreographer.removeFrameCallback(frameCallback)
        super.onDestroy()
    }

    private data class MeshData(
        val positions: MutableList<Float> = mutableListOf(),
        val normals: MutableList<Float> = mutableListOf(),
        val texcoords: MutableList<Float> = mutableListOf(),
        val indices: MutableList<Short> = mutableListOf()
    )

    private fun applyMeshMirrors(mesh: MeshData, item: SceneObject): MeshData {
        val oddMirror = (if (item.mirrorX) 1 else 0) +
            (if (item.mirrorY) 1 else 0) + (if (item.mirrorZ) 1 else 0)
        for (i in mesh.positions.indices step 3) {
            if (item.mirrorX) {
                mesh.positions[i] = -mesh.positions[i]
                mesh.normals[i] = -mesh.normals[i]
            }
            if (item.mirrorY) {
                mesh.positions[i + 1] = -mesh.positions[i + 1]
                mesh.normals[i + 1] = -mesh.normals[i + 1]
            }
            if (item.mirrorZ) {
                mesh.positions[i + 2] = -mesh.positions[i + 2]
                mesh.normals[i + 2] = -mesh.normals[i + 2]
            }
        }
        if (oddMirror % 2 == 1) {
            for (i in mesh.positions.indices step 9) {
                for (component in 0..2) {
                    val a = i + 3 + component
                    val b = i + 6 + component
                    val positionTemp = mesh.positions[a]
                    mesh.positions[a] = mesh.positions[b]
                    mesh.positions[b] = positionTemp
                    val normalTemp = mesh.normals[a]
                    mesh.normals[a] = mesh.normals[b]
                    mesh.normals[b] = normalTemp
                }
                for (component in 0..1) {
                    val a = (i / 3 + 1) * 2 + component
                    val b = (i / 3 + 2) * 2 + component
                    val uvTemp = mesh.texcoords[a]
                    mesh.texcoords[a] = mesh.texcoords[b]
                    mesh.texcoords[b] = uvTemp
                }
            }
        }
        return mesh
    }

    private fun createSceneGlb(objects: List<SceneObject>): ByteBuffer {
        val meshes = objects.map { item -> applyMeshMirrors(makeMesh(item.shape, 1f, item.meshDetail, item.bevelAmount), item) }
        val chunks = mutableListOf<ByteArray>()
        val meshInfo = mutableListOf<String>()
        val textureOffsets = MutableList<Int?>(objects.size) { null }
        val textureLengths = MutableList<Int?>(objects.size) { null }
        val textureMimes = MutableList<String?>(objects.size) { null }
        var offset = 0
        meshes.forEachIndexed { index, mesh ->
            val pos = ByteBuffer.allocate(mesh.positions.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            mesh.positions.forEach(pos::putFloat)
            val norm = ByteBuffer.allocate(mesh.normals.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            mesh.normals.forEach(norm::putFloat)
            val uv = ByteBuffer.allocate(mesh.texcoords.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            mesh.texcoords.forEach(uv::putFloat)
            val idx = ByteBuffer.allocate(mesh.indices.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            mesh.indices.forEach(idx::putShort)
            val posBytes = pos.array()
            val normBytes = norm.array()
            val uvBytes = uv.array()
            val idxBytes = idx.array()
            val posOffset = offset
            chunks.add(posBytes); offset += posBytes.size
            val normOffset = offset
            chunks.add(normBytes); offset += normBytes.size
            val uvOffset = offset
            chunks.add(uvBytes); offset += uvBytes.size
            val idxOffset = offset
            chunks.add(idxBytes); offset += idxBytes.size
            val padding = (4 - (offset % 4)) % 4
            if (padding > 0) { chunks.add(ByteArray(padding)); offset += padding }
            val minV = floatArrayOf(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            val maxV = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
            mesh.positions.forEachIndexed { i, v ->
                val axis = i % 3
                minV[axis] = min(minV[axis], v)
                maxV[axis] = max(maxV[axis], v)
            }
            meshInfo.add(
                """{"posOffset":$posOffset,"posLength":${posBytes.size},"normOffset":$normOffset,"normLength":${normBytes.size},"uvOffset":$uvOffset,"uvLength":${uvBytes.size},"idxOffset":$idxOffset,"idxLength":${idxBytes.size},"vertices":${mesh.positions.size / 3},"indices":${mesh.indices.size},"min":[${minV[0]},${minV[1]},${minV[2]}],"max":[${maxV[0]},${maxV[1]},${maxV[2]}]}"""
            )
        }
        objects.forEachIndexed { index, item ->
            val uriText = item.textureUri ?: return@forEachIndexed
            try {
                val uri = Uri.parse(uriText)
                val mime = contentResolver.getType(uri)
                if (mime !in listOf("image/png", "image/jpeg")) return@forEachIndexed
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@forEachIndexed
                if (bytes.isEmpty() || bytes.size > 12 * 1024 * 1024) return@forEachIndexed
                val padding = (4 - (offset % 4)) % 4
                if (padding > 0) { chunks.add(ByteArray(padding)); offset += padding }
                textureOffsets[index] = offset
                textureLengths[index] = bytes.size
                textureMimes[index] = mime
                chunks.add(bytes)
                offset += bytes.size
            } catch (_: Exception) {
                item.textureUri = null
            }
        }
        val binaryLength = (offset + 3) and 3.inv()
        val binary = ByteBuffer.allocate(binaryLength).order(ByteOrder.LITTLE_ENDIAN)
        chunks.forEach(binary::put)
        while (binary.position() < binaryLength) binary.put(0)

        val views = StringBuilder()
        val accessors = StringBuilder()
        val gltfMeshes = StringBuilder()
        val nodes = StringBuilder()
        val materials = StringBuilder()
        val images = StringBuilder()
        val textures = StringBuilder()
        var textureCount = 0
        meshInfo.forEachIndexed { i, info ->
            val values = org.json.JSONObject(info)
            if (i > 0) { views.append(","); accessors.append(","); gltfMeshes.append(","); nodes.append(","); materials.append(",") }
            val po = values.getInt("posOffset")
            val pl = values.getInt("posLength")
            val no = values.getInt("normOffset")
            val nl = values.getInt("normLength")
            val uvo = values.getInt("uvOffset")
            val uvl = values.getInt("uvLength")
            val io = values.getInt("idxOffset")
            val il = values.getInt("idxLength")
            val vc = values.getInt("vertices")
            val ic = values.getInt("indices")
            val minJson = values.getJSONArray("min").toString()
            val maxJson = values.getJSONArray("max").toString()
            val viewBase = i * 4
            val accessorBase = i * 4
            views.append("""{"buffer":0,"byteOffset":$po,"byteLength":$pl,"target":34962},{"buffer":0,"byteOffset":$no,"byteLength":$nl,"target":34962},{"buffer":0,"byteOffset":$uvo,"byteLength":$uvl,"target":34962},{"buffer":0,"byteOffset":$io,"byteLength":$il,"target":34963}""")
            accessors.append("""{"bufferView":$viewBase,"componentType":5126,"count":$vc,"type":"VEC3","min":$minJson,"max":$maxJson},{"bufferView":${viewBase + 1},"componentType":5126,"count":$vc,"type":"VEC3"},{"bufferView":${viewBase + 2},"componentType":5126,"count":$vc,"type":"VEC2"},{"bufferView":${viewBase + 3},"componentType":5123,"count":$ic,"type":"SCALAR"}""")
            gltfMeshes.append("""{"primitives":[{"attributes":{"POSITION":$accessorBase,"NORMAL":${accessorBase + 1},"TEXCOORD_0":${accessorBase + 2}},"indices":${accessorBase + 3},"material":$i}]}""")
            val item = objects[i]
            val layoutX = (i - (objects.size - 1) / 2f) * 2.4f
            val rx = Math.toRadians(item.rotationX.toDouble()).toFloat() / 2f
            val ry = Math.toRadians(item.rotationY.toDouble()).toFloat() / 2f
            val rz = Math.toRadians(item.rotationZ.toDouble()).toFloat() / 2f
            val cx = cos(rx); val sx = sin(rx)
            val cy = cos(ry); val sy = sin(ry)
            val cz = cos(rz); val sz = sin(rz)
            val qw = cx*cy*cz + sx*sy*sz
            val qx = sx*cy*cz - cx*sy*sz
            val qy = cx*sy*cz + sx*cy*sz
            val qz = cx*cy*sz - sx*sy*cz
            nodes.append("""{"mesh":$i,"translation":[${layoutX + item.x},${item.y},${item.z}],"rotation":[$qx,$qy,$qz,$qw],"scale":[${item.scaleX},${item.scaleY},${item.scaleZ}]}""")
            val c = materialColor(item.color)
            val alpha = item.opacity.coerceIn(0.1f, 1f)
            val alphaMode = if (alpha < 0.999f) "BLEND" else "OPAQUE"
            val textureOffset = textureOffsets[i]
            val textureLength = textureLengths[i]
            val textureMime = textureMimes[i]
            val texturePart = if (textureOffset != null && textureLength != null && textureMime != null) {
                val imageViewIndex = objects.size * 4 + textureCount
                val imageIndex = textureCount
                if (views.isNotEmpty()) views.append(",")
                views.append("""{"buffer":0,"byteOffset":$textureOffset,"byteLength":$textureLength}""")
                if (images.isNotEmpty()) { images.append(","); textures.append(",") }
                images.append("""{"bufferView":$imageViewIndex,"mimeType":"$textureMime"}""")
                textures.append("""{"sampler":0,"source":$imageIndex}""")
                textureCount++
                ",\"baseColorTexture\":{\"index\":$imageIndex}"
            } else ""
            materials.append("""{"name":"${item.color}","alphaMode":"$alphaMode","doubleSided":true,"pbrMetallicRoughness":{"baseColorFactor":[${c[0]},${c[1]},${c[2]},$alpha],"metallicFactor":${item.metallic.coerceIn(0f,1f)},"roughnessFactor":${item.roughness.coerceIn(0.05f,1f)}$texturePart}}""")
        }
        val sceneNodes = objects.indices.joinToString(",")
        val textureJson = if (textureCount > 0) ""","images":[$images],"textures":[$textures],"samplers":[{"magFilter":9729,"minFilter":9987,"wrapS":10497,"wrapT":10497}]""" else ""
        val json = """{"asset":{"version":"2.0","generator":"ELORA"},"scene":0,"scenes":[{"nodes":[$sceneNodes]}],"nodes":[$nodes],"meshes":[$gltfMeshes],"materials":[$materials],"buffers":[{"byteLength":$binaryLength}],"bufferViews":[$views],"accessors":[$accessors]$textureJson}"""
            .toByteArray(Charsets.UTF_8)
        val jsonLength = (json.size + 3) and 3.inv()
        val total = 12 + 8 + jsonLength + 8 + binaryLength
        return ByteBuffer.allocateDirect(total).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x465D5850); putInt(2); putInt(total)
            putInt(jsonLength); putInt(0x4E5A554D); put(json)
            repeat(jsonLength - json.size) { put(0x20.toByte()) }
            putInt(binaryLength); putInt(0x004E4942); put(binary.array())
            flip()
        }
    }

    private fun makeMesh(shape: String, scale: Float, detail: Int = 1, bevelAmount: Float = 0f): MeshData {
        val mesh = MeshData()
        fun triangle(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0]-a[0]; val uy = b[1]-a[1]; val uz = b[2]-a[2]
            val vx = c[0]-a[0]; val vy = c[1]-a[1]; val vz = c[2]-a[2]
            var nx = uy*vz-uz*vy; var ny = uz*vx-ux*vz; var nz = ux*vy-uy*vx
            val cx = (a[0]+b[0]+c[0])/3f
            val cy = (a[1]+b[1]+c[1])/3f
            val cz = (a[2]+b[2]+c[2])/3f
            val points = if (nx*cx+ny*cy+nz*cz < 0f) listOf(a,c,b) else listOf(a,b,c)
            val length = kotlin.math.sqrt(nx*nx+ny*ny+nz*nz).coerceAtLeast(0.00001f)
            nx /= length; ny /= length; nz /= length
            val absX = kotlin.math.abs(nx)
            val absY = kotlin.math.abs(ny)
            val absZ = kotlin.math.abs(nz)
            points.forEach { p ->
                mesh.positions.add(p[0]*scale); mesh.positions.add(p[1]*scale); mesh.positions.add(p[2]*scale)
                mesh.normals.add(nx); mesh.normals.add(ny); mesh.normals.add(nz)
                val u: Float
                val v: Float
                if (absY >= absX && absY >= absZ) {
                    u = (p[0] + 1f) * 0.5f
                    v = (p[2] + 1f) * 0.5f
                } else if (absX >= absZ) {
                    u = (p[2] + 1f) * 0.5f
                    v = (p[1] + 1f) * 0.5f
                } else {
                    u = (p[0] + 1f) * 0.5f
                    v = (p[1] + 1f) * 0.5f
                }
                mesh.texcoords.add(u.coerceIn(0f, 1f))
                mesh.texcoords.add(v.coerceIn(0f, 1f))
                mesh.indices.add(mesh.indices.size.toShort())
            }
        }
        fun quad(a: FloatArray,b: FloatArray,c: FloatArray,d: FloatArray) {
            triangle(a,b,c); triangle(a,c,d)
        }
        when (shape) {
            "Cube" -> {
                val p=1f
                quad(floatArrayOf(-p,-p,p),floatArrayOf(p,-p,p),floatArrayOf(p,p,p),floatArrayOf(-p,p,p))
                quad(floatArrayOf(p,-p,-p),floatArrayOf(-p,-p,-p),floatArrayOf(-p,p,-p),floatArrayOf(p,p,-p))
                quad(floatArrayOf(p,-p,p),floatArrayOf(p,-p,-p),floatArrayOf(p,p,-p),floatArrayOf(p,p,p))
                quad(floatArrayOf(-p,-p,-p),floatArrayOf(-p,-p,p),floatArrayOf(-p,p,p),floatArrayOf(-p,p,-p))
                quad(floatArrayOf(-p,p,p),floatArrayOf(p,p,p),floatArrayOf(p,p,-p),floatArrayOf(-p,p,-p))
                quad(floatArrayOf(-p,-p,-p),floatArrayOf(p,-p,-p),floatArrayOf(p,-p,p),floatArrayOf(-p,-p,p))
            }
            "Plane" -> quad(floatArrayOf(-1f,0f,-1f),floatArrayOf(1f,0f,-1f),floatArrayOf(1f,0f,1f),floatArrayOf(-1f,0f,1f))
            "Sphere" -> {
                val rings=12; val segments=20
                val points=Array(rings+1) { r -> Array(segments) { s ->
                    val phi=Math.PI.toFloat()*r/rings
                    val theta=(2.0*Math.PI*s/segments).toFloat()
                    floatArrayOf(sin(phi)*cos(theta),cos(phi),sin(phi)*sin(theta))
                } }
                for(r in 0 until rings) for(s in 0 until segments) {
                    val n=(s+1)%segments
                    quad(points[r][s],points[r+1][s],points[r+1][n],points[r][n])
                }
            }
            "Capsule" -> {
                val segments = 32
                val profile = mutableListOf<Pair<Float, Float>>()
                for (step in 0..12) {
                    val angle = (-Math.PI / 2.0 + Math.PI / 2.0 * step / 12.0).toFloat()
                    profile.add((-0.5f + 0.5f * sin(angle)) to (0.5f * cos(angle)))
                }
                profile.add(0.5f to 0.5f)
                for (step in 1..12) {
                    val angle = (Math.PI / 2.0 * step / 12.0).toFloat()
                    profile.add((0.5f + 0.5f * sin(angle)) to (0.5f * cos(angle)))
                }
                val rings = profile.map { (y, radius) ->
                    Array(segments) { index ->
                        val angle = (2.0 * Math.PI * index / segments).toFloat()
                        floatArrayOf(radius * cos(angle), y, radius * sin(angle))
                    }
                }
                for (ring in 0 until rings.size - 1) {
                    for (segment in 0 until segments) {
                        val next = (segment + 1) % segments
                        quad(rings[ring][segment], rings[ring + 1][segment], rings[ring + 1][next], rings[ring][next])
                    }
                }
            }
            "Torus" -> {
                val majorSegments = 40
                val minorSegments = 12
                val majorRadius = 0.68f
                val minorRadius = 0.28f
                val points = Array(majorSegments) { i ->
                    val u = (2.0 * Math.PI * i / majorSegments).toFloat()
                    Array(minorSegments) { j ->
                        val v = (2.0 * Math.PI * j / minorSegments).toFloat()
                        val ring = majorRadius + minorRadius * cos(v)
                        floatArrayOf(ring * cos(u), minorRadius * sin(v), ring * sin(u))
                    }
                }
                for (i in 0 until majorSegments) {
                    val nextI = (i + 1) % majorSegments
                    for (j in 0 until minorSegments) {
                        val nextJ = (j + 1) % minorSegments
                        quad(points[i][j], points[nextI][j], points[nextI][nextJ], points[i][nextJ])
                    }
                }
            }
            "Cylinder","Cone" -> {
                val segments=32; val topRadius=if(shape=="Cone") 0f else 1f
                for(i in 0 until segments) {
                    val a=(2.0*Math.PI*i/segments).toFloat()
                    val b=(2.0*Math.PI*(i+1)/segments).toFloat()
                    val p1=floatArrayOf(cos(a),-1f,sin(a))
                    val p2=floatArrayOf(cos(b),-1f,sin(b))
                    val t1=floatArrayOf(topRadius*cos(a),1f,topRadius*sin(a))
                    val t2=floatArrayOf(topRadius*cos(b),1f,topRadius*sin(b))
                    if(shape=="Cone") triangle(p1,t1,p2) else quad(p1,t1,t2,p2)
                    triangle(floatArrayOf(0f,-1f,0f),p2,p1)
                    if(shape=="Cylinder") triangle(floatArrayOf(0f,1f,0f),t1,t2)
                }
            }
        }
        val effectiveDetail = if (shape == "Cube" && bevelAmount > 0f) max(detail, 3) else detail
        repeat((effectiveDetail.coerceIn(1, 3)) - 1) {
            val refined = MeshData()
            fun vertex(position: FloatArray, normal: FloatArray, uv: FloatArray): FloatArray =
                floatArrayOf(position[0], position[1], position[2], normal[0], normal[1], normal[2], uv[0], uv[1])
            fun midpoint(a: FloatArray, b: FloatArray): FloatArray {
                val nx = a[3] + b[3]
                val ny = a[4] + b[4]
                val nz = a[5] + b[5]
                val length = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.00001f)
                return floatArrayOf(
                    (a[0] + b[0]) * 0.5f, (a[1] + b[1]) * 0.5f, (a[2] + b[2]) * 0.5f,
                    nx / length, ny / length, nz / length,
                    (a[6] + b[6]) * 0.5f, (a[7] + b[7]) * 0.5f
                )
            }
            fun emit(a: FloatArray, b: FloatArray, c: FloatArray) {
                listOf(a, b, c).forEach { v ->
                    refined.positions.add(v[0]); refined.positions.add(v[1]); refined.positions.add(v[2])
                    refined.normals.add(v[3]); refined.normals.add(v[4]); refined.normals.add(v[5])
                    refined.texcoords.add(v[6]); refined.texcoords.add(v[7])
                    refined.indices.add(refined.indices.size.toShort())
                }
            }
            for (i in mesh.positions.indices step 9) {
                val vertices = (0..2).map { corner ->
                    val p = i + corner * 3
                    val uv = (i / 3 + corner) * 2
                    vertex(
                        floatArrayOf(mesh.positions[p], mesh.positions[p + 1], mesh.positions[p + 2]),
                        floatArrayOf(mesh.normals[p], mesh.normals[p + 1], mesh.normals[p + 2]),
                        floatArrayOf(mesh.texcoords[uv], mesh.texcoords[uv + 1])
                    )
                }
                val a = vertices[0]; val b = vertices[1]; val c = vertices[2]
                val ab = midpoint(a, b); val bc = midpoint(b, c); val ca = midpoint(c, a)
                emit(a, ab, ca)
                emit(ab, b, bc)
                emit(ca, bc, c)
                emit(ab, bc, ca)
            }
            mesh.positions.clear(); mesh.positions.addAll(refined.positions)
            mesh.normals.clear(); mesh.normals.addAll(refined.normals)
            mesh.texcoords.clear(); mesh.texcoords.addAll(refined.texcoords)
            mesh.indices.clear(); mesh.indices.addAll(refined.indices)
        }
        if (shape == "Cube" && bevelAmount > 0f) {
            val radius = bevelAmount.coerceIn(0f, 0.24f)
            for (i in mesh.positions.indices step 3) {
                val x = mesh.positions[i]
                val y = mesh.positions[i + 1]
                val z = mesh.positions[i + 2]
                val cx = x.coerceIn(-1f + radius, 1f - radius)
                val cy = y.coerceIn(-1f + radius, 1f - radius)
                val cz = z.coerceIn(-1f + radius, 1f - radius)
                var nx = x - cx
                var ny = y - cy
                var nz = z - cz
                val length = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.00001f)
                nx /= length; ny /= length; nz /= length
                mesh.positions[i] = cx + nx * radius
                mesh.positions[i + 1] = cy + ny * radius
                mesh.positions[i + 2] = cz + nz * radius
                mesh.normals[i] = nx
                mesh.normals[i + 1] = ny
                mesh.normals[i + 2] = nz
            }
        }
        return mesh
    }
}
