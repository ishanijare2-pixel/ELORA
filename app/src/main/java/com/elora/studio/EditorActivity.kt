package com.elora.studio

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Choreographer
import android.view.Gravity
import android.view.SurfaceView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EditorActivity : Activity() {

    companion object {
        init { Utils.init() }
    }

    private lateinit var surfaceView: SurfaceView
    private lateinit var modelViewer: ModelViewer
    private val choreographer = Choreographer.getInstance()
    private var running = false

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
            setPadding(22, 18, 22, 18)
        }
        root.addView(header, LinearLayout.LayoutParams(-1, 58))

        surfaceView = SurfaceView(this).apply {
            setBackgroundColor(Color.rgb(14, 22, 18))
        }
        root.addView(surfaceView, LinearLayout.LayoutParams(-1, 0, 1f))

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 18)
            setBackgroundColor(Color.rgb(20, 29, 25))
        }

        val cubeButton = Button(this).apply {
            text = "Reset object"
            setOnClickListener { loadStarterObject() }
        }
        val resetButton = Button(this).apply {
            text = "Reset view"
            setOnClickListener { modelViewer.resetToDefaultState() }
        }
        toolbar.addView(cubeButton, LinearLayout.LayoutParams(0, 52, 1f).apply { marginEnd = 6 })
        toolbar.addView(resetButton, LinearLayout.LayoutParams(0, 52, 1f).apply { marginStart = 6 })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 78))

        setContentView(root)

        modelViewer = ModelViewer(surfaceView)
        surfaceView.setOnTouchListener(modelViewer)
        loadStarterObject()
    }

    private fun loadStarterObject() {
        modelViewer.loadModelGlb(createStarterCubeGlb())
        modelViewer.transformToUnitCube()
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
        if (::modelViewer.isInitialized) modelViewer.destroy()
        super.onDestroy()
    }

    private fun createStarterCubeGlb(): ByteBuffer {
        val positions = floatArrayOf(
            // front
            -1f,-1f, 1f,  1f,-1f, 1f,  1f, 1f, 1f,  -1f,1f,1f,
            // back
             1f,-1f,-1f, -1f,-1f,-1f, -1f,1f,-1f,  1f,1f,-1f,
            // right
             1f,-1f, 1f,  1f,-1f,-1f,  1f,1f,-1f,  1f,1f,1f,
            // left
            -1f,-1f,-1f, -1f,-1f, 1f, -1f,1f,1f, -1f,1f,-1f,
            // top
            -1f,1f, 1f,  1f,1f, 1f,  1f,1f,-1f, -1f,1f,-1f,
            // bottom
            -1f,-1f,-1f, 1f,-1f,-1f, 1f,-1f,1f, -1f,-1f,1f
        )
        val normals = floatArrayOf(
            0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f,
            0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f,
            1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f,
            -1f,0f,0f, -1f,0f,0f, -1f,0f,0f, -1f,0f,0f,
            0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f,
            0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f
        )
        val indices = ShortArray(36)
        for (face in 0 until 6) {
            val base = face * 4
            val offset = face * 6
            indices[offset] = base.toShort()
            indices[offset + 1] = (base + 1).toShort()
            indices[offset + 2] = (base + 2).toShort()
            indices[offset + 3] = base.toShort()
            indices[offset + 4] = (base + 2).toShort()
            indices[offset + 5] = (base + 3).toShort()
        }

        val binary = ByteBuffer.allocate(648).order(ByteOrder.LITTLE_ENDIAN)
        positions.forEach(binary::putFloat)
        normals.forEach(binary::putFloat)
        indices.forEach(binary::putShort)
        val binBytes = binary.array()

        val json = """
            {
              "asset":{"version":"2.0","generator":"ELORA"},
              "scene":0,
              "scenes":[{"nodes":[0]}],
              "nodes":[{"mesh":0}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],
              "materials":[{"pbrMetallicRoughness":{"baseColorFactor":[0.20,0.78,0.48,1.0],"metallicFactor":0.28,"roughnessFactor":0.26}}],
              "buffers":[{"byteLength":648}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":288,"target":34962},
                {"buffer":0,"byteOffset":288,"byteLength":288,"target":34962},
                {"buffer":0,"byteOffset":576,"byteLength":72,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":24,"type":"VEC3","min":[-1,-1,-1],"max":[1,1,1]},
                {"bufferView":1,"componentType":5126,"count":24,"type":"VEC3"},
                {"bufferView":2,"componentType":5123,"count":36,"type":"SCALAR"}
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val jsonLength = (json.size + 3) and 3.inv()
        val binLength = (binBytes.size + 3) and 3.inv()
        val totalLength = 12 + 8 + jsonLength + 8 + binLength
        val glb = ByteBuffer.allocateDirect(totalLength).order(ByteOrder.LITTLE_ENDIAN)
        glb.putInt(0x46546C67)
        glb.putInt(2)
        glb.putInt(totalLength)
        glb.putInt(jsonLength)
        glb.putInt(0x4E4F534A)
        glb.put(json)
        repeat(jsonLength - json.size) { glb.put(0x20.toByte()) }
        glb.putInt(binLength)
        glb.putInt(0x004E4942)
        glb.put(binBytes)
        repeat(binLength - binBytes.size) { glb.put(0) }
        glb.flip()
        return glb
    }
}
