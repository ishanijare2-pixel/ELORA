package com.elora.studio

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Choreographer
import android.view.Gravity
import android.view.SurfaceView
import android.widget.Button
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

class EditorActivity : Activity() {

    companion object {
        init { Utils.init() }
    }

    private lateinit var surfaceView: SurfaceView
    private lateinit var modelViewer: ModelViewer
    private lateinit var status: TextView
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var selectedShape = "Cube"
    private var selectedColor = "Emerald"
    private var objectScale = 1f

    private val colors = mapOf(
        "Emerald" to floatArrayOf(0.20f, 0.78f, 0.48f, 1f),
        "Ivory" to floatArrayOf(0.88f, 0.85f, 0.75f, 1f),
        "Ocean" to floatArrayOf(0.12f, 0.42f, 0.82f, 1f),
        "Rose" to floatArrayOf(0.78f, 0.25f, 0.38f, 1f),
        "Gold" to floatArrayOf(0.88f, 0.62f, 0.18f, 1f)
    )

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            modelViewer.render(frameTimeNanos)
            choreographer.postFrameCallback(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(11, 16, 14))
        }
        val header = TextView(this).apply {
            text = "ELORA  /  3D WORKSPACE"
            setTextColor(Color.rgb(234, 242, 236))
            textSize = 15f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 14, 20, 8)
        }
        root.addView(header, LinearLayout.LayoutParams(-1, 48))

        status = TextView(this).apply {
            text = "OBJECT  •  CUBE     MATERIAL  •  EMERALD"
            setTextColor(Color.rgb(114, 214, 160))
            textSize = 10f
            letterSpacing = 0.08f
            setPadding(20, 0, 20, 10)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, 28))

        surfaceView = SurfaceView(this).apply {
            setBackgroundColor(Color.rgb(14, 22, 18))
        }
        root.addView(surfaceView, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(sectionLabel("OBJECT LIBRARY"))
        root.addView(buttonStrip(listOf("Cube", "Sphere", "Cylinder", "Cone", "Plane")) { shape ->
            selectedShape = shape
            objectScale = 1f
            refreshObject()
        })

        root.addView(sectionLabel("TRANSFORM  •  UNIFORM SCALE"))
        val transformRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 2, 12, 4)
            setBackgroundColor(Color.rgb(20, 29, 25))
        }
        transformRow.addView(actionButton("− Scale") {
            objectScale = max(0.25f, objectScale - 0.25f)
            refreshObject()
        }, LinearLayout.LayoutParams(0, 46, 1f).apply { marginEnd = 5 })
        transformRow.addView(actionButton("Reset") {
            objectScale = 1f
            refreshObject()
        }, LinearLayout.LayoutParams(0, 46, 1f).apply { marginStart = 5; marginEnd = 5 })
        transformRow.addView(actionButton("+ Scale") {
            objectScale = min(2.5f, objectScale + 0.25f)
            refreshObject()
        }, LinearLayout.LayoutParams(0, 46, 1f).apply { marginStart = 5 })
        root.addView(transformRow)

        root.addView(sectionLabel("MATERIAL PRESETS"))
        root.addView(buttonStrip(colors.keys.toList()) { color ->
            selectedColor = color
            refreshObject()
        })

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 8, 12, 12)
            setBackgroundColor(Color.rgb(20, 29, 25))
        }
        footer.addView(actionButton("Reset object") {
            objectScale = 1f
            selectedShape = "Cube"
            selectedColor = "Emerald"
            refreshObject()
        }, LinearLayout.LayoutParams(0, 48, 1f).apply { marginEnd = 5 })
        footer.addView(actionButton("Reset view") {
            objectScale = 1f
            refreshObject()
        }, LinearLayout.LayoutParams(0, 48, 1f).apply { marginStart = 5 })
        root.addView(footer)

        setContentView(root)
        modelViewer = ModelViewer(surfaceView)
        surfaceView.setOnTouchListener(modelViewer)
        refreshObject()
    }

    private fun sectionLabel(label: String) = TextView(this).apply {
        text = label
        setTextColor(Color.rgb(155, 175, 163))
        textSize = 9f
        letterSpacing = 0.14f
        setPadding(16, 9, 16, 5)
        setBackgroundColor(Color.rgb(20, 29, 25))
    }

    private fun buttonStrip(labels: List<String>, onSelect: (String) -> Unit): HorizontalScrollView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 4, 12, 8)
            setBackgroundColor(Color.rgb(20, 29, 25))
        }
        labels.forEach { label ->
            row.addView(actionButton(label) { onSelect(label) },
                LinearLayout.LayoutParams(-2, 42).apply { marginEnd = 7 })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun refreshObject() {
        if (!::modelViewer.isInitialized) return
        modelViewer.loadModelGlb(createPrimitiveGlb(selectedShape, colors[selectedColor] ?: colors.getValue("Emerald"), objectScale))
        modelViewer.transformToUnitCube()
        status.text = "OBJECT  •  ${selectedShape.uppercase()}     MATERIAL  •  ${selectedColor.uppercase()}     SCALE  •  ${"%.2f".format(objectScale)}×"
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
        val indices: MutableList<Short> = mutableListOf()
    )

    private fun createPrimitiveGlb(shape: String, color: FloatArray, scale: Float): ByteBuffer {
        val mesh = MeshData()
        fun vertex(x: Float, y: Float, z: Float) {
            mesh.positions.add(x * scale); mesh.positions.add(y * scale); mesh.positions.add(z * scale)
        }
        fun triangle(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val cx = (a[0] + b[0] + c[0]) / 3f
            val cy = (a[1] + b[1] + c[1]) / 3f
            val cz = (a[2] + b[2] + c[2]) / 3f
            if (nx * cx + ny * cy + nz * cz < 0f) {
                val temp = b
                triangleInternal(a, c, temp, scale, mesh, nx, ny, nz)
            } else {
                triangleInternal(a, b, c, scale, mesh, nx, ny, nz)
            }
        }
        fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray) {
            triangle(a, b, c); triangle(a, c, d)
        }

        when (shape) {
            "Cube" -> {
                val p = 1f
                quad(floatArrayOf(-p,-p,p), floatArrayOf(p,-p,p), floatArrayOf(p,p,p), floatArrayOf(-p,p,p))
                quad(floatArrayOf(p,-p,-p), floatArrayOf(-p,-p,-p), floatArrayOf(-p,p,-p), floatArrayOf(p,p,-p))
                quad(floatArrayOf(p,-p,p), floatArrayOf(p,-p,-p), floatArrayOf(p,p,-p), floatArrayOf(p,p,p))
                quad(floatArrayOf(-p,-p,-p), floatArrayOf(-p,-p,p), floatArrayOf(-p,p,p), floatArrayOf(-p,p,-p))
                quad(floatArrayOf(-p,p,p), floatArrayOf(p,p,p), floatArrayOf(p,p,-p), floatArrayOf(-p,p,-p))
                quad(floatArrayOf(-p,-p,-p), floatArrayOf(p,-p,-p), floatArrayOf(p,-p,p), floatArrayOf(-p,-p,p))
            }
            "Plane" -> quad(floatArrayOf(-1f,0f,-1f), floatArrayOf(1f,0f,-1f), floatArrayOf(1f,0f,1f), floatArrayOf(-1f,0f,1f))
            "Sphere" -> {
                val rings = 12
                val segments = 20
                val points = Array(rings + 1) { r ->
                    Array(segments) { s ->
                        val phi = Math.PI.toFloat() * r / rings
                        val theta = (2.0 * Math.PI * s / segments).toFloat()
                        floatArrayOf(
                            sin(phi) * cos(theta),
                            cos(phi),
                            sin(phi) * sin(theta)
                        )
                    }
                }
                for (r in 0 until rings) for (s in 0 until segments) {
                    val next = (s + 1) % segments
                    quad(points[r][s], points[r + 1][s], points[r + 1][next], points[r][next])
                }
            }
            "Cylinder", "Cone" -> {
                val segments = 32
                val topY = 1f
                val bottomY = -1f
                val topRadius = if (shape == "Cone") 0f else 1f
                for (i in 0 until segments) {
                    val a = (2.0 * Math.PI * i / segments).toFloat()
                    val b = (2.0 * Math.PI * (i + 1) / segments).toFloat()
                    val p1 = floatArrayOf(cos(a), bottomY, sin(a))
                    val p2 = floatArrayOf(cos(b), bottomY, sin(b))
                    val t1 = floatArrayOf(topRadius * cos(a), topY, topRadius * sin(a))
                    val t2 = floatArrayOf(topRadius * cos(b), topY, topRadius * sin(b))
                    if (shape == "Cone") triangle(p1, t1, p2) else quad(p1, t1, t2, p2)
                    triangle(floatArrayOf(0f,bottomY,0f), p2, p1)
                    if (shape == "Cylinder") triangle(floatArrayOf(0f,topY,0f), t1, t2)
                }
            }
        }

        val vertexCount = mesh.positions.size / 3
        val indexCount = mesh.indices.size
        val minValues = floatArrayOf(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        val maxValues = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
        for (i in mesh.positions.indices) {
            val axis = i % 3
            minValues[axis] = min(minValues[axis], mesh.positions[i])
            maxValues[axis] = max(maxValues[axis], mesh.positions[i])
        }

        val positionBytes = mesh.positions.size * 4
        val normalBytes = mesh.normals.size * 4
        val indexOffset = positionBytes + normalBytes
        val rawIndexBytes = indexCount * 2
        val binaryLength = (indexOffset + rawIndexBytes + 3) and 3.inv()
        val binary = ByteBuffer.allocate(binaryLength).order(ByteOrder.LITTLE_ENDIAN)
        mesh.positions.forEach(binary::putFloat)
        mesh.normals.forEach(binary::putFloat)
        mesh.indices.forEach(binary::putShort)
        while (binary.position() < binaryLength) binary.put(0)

        val json = """
            {
              "asset":{"version":"2.0","generator":"ELORA"},
              "scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],
              "materials":[{"pbrMetallicRoughness":{"baseColorFactor":[${color[0]},${color[1]},${color[2]},${color[3]}],"metallicFactor":0.22,"roughnessFactor":0.32}}],
              "buffers":[{"byteLength":$binaryLength}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":$positionBytes,"target":34962},
                {"buffer":0,"byteOffset":$positionBytes,"byteLength":$normalBytes,"target":34962},
                {"buffer":0,"byteOffset":$indexOffset,"byteLength":$rawIndexBytes,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":$vertexCount,"type":"VEC3","min":[${minValues[0]},${minValues[1]},${minValues[2]}],"max":[${maxValues[0]},${maxValues[1]},${maxValues[2]}]},
                {"bufferView":1,"componentType":5126,"count":$vertexCount,"type":"VEC3"},
                {"bufferView":2,"componentType":5123,"count":$indexCount,"type":"SCALAR"}
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val jsonLength = (json.size + 3) and 3.inv()
        val totalLength = 12 + 8 + jsonLength + 8 + binaryLength
        val glb = ByteBuffer.allocateDirect(totalLength).order(ByteOrder.LITTLE_ENDIAN)
        glb.putInt(0x46546C67); glb.putInt(2); glb.putInt(totalLength)
        glb.putInt(jsonLength); glb.putInt(0x4E4F534A); glb.put(json)
        repeat(jsonLength - json.size) { glb.put(0x20.toByte()) }
        glb.putInt(binaryLength); glb.putInt(0x004E4942); glb.put(binary.array())
        glb.flip()
        return glb
    }

    private fun triangleInternal(
        a: FloatArray, b: FloatArray, c: FloatArray, scale: Float,
        mesh: MeshData, rawNx: Float, rawNy: Float, rawNz: Float
    ) {
        val length = kotlin.math.sqrt(rawNx * rawNx + rawNy * rawNy + rawNz * rawNz).coerceAtLeast(0.00001f)
        val nx = rawNx / length; val ny = rawNy / length; val nz = rawNz / length
        listOf(a, b, c).forEach { point ->
            mesh.positions.add(point[0] * scale)
            mesh.positions.add(point[1] * scale)
            mesh.positions.add(point[2] * scale)
            mesh.normals.add(nx); mesh.normals.add(ny); mesh.normals.add(nz)
            mesh.indices.add((mesh.indices.size).toShort())
        }
    }
}
