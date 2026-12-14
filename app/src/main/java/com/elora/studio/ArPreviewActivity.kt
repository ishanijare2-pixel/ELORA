package com.elora.studio

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.google.ar.core.ArCoreApk

class ArPreviewActivity : Activity() {
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.rgb(23, 24, 25))
        }
        root.addView(TextView(this).apply {
            text = "ELORA  /  AR PREVIEW"
            textSize = 21f
            setTextColor(Color.rgb(242, 239, 232))
            gravity = Gravity.CENTER
        })
        statusView = TextView(this).apply {
            text = "CHECKING DEVICE COMPATIBILITY…"
            textSize = 14f
            setTextColor(Color.rgb(193, 180, 158))
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 18)
        }
        root.addView(statusView)
        root.addView(TextView(this).apply {
            text = "AR preview uses your camera and supported device motion sensors. Camera access will only be requested when the live AR viewer is ready to start."
            textSize = 12f
            setTextColor(Color.rgb(170, 166, 158))
            gravity = Gravity.CENTER
        })
        setContentView(root)

        ArCoreApk.getInstance().checkAvailabilityAsync(this) { availability ->
            runOnUiThread {
                statusView.text = if (availability.isSupported) {
                    "ARCORE SUPPORTED\n\nThis device can proceed to live AR setup."
                } else {
                    "ARCORE NOT SUPPORTED\n\nLive surface tracking is unavailable on this device. ELORA's normal 3D editor remains available."
                }
            }
        }
    }
}
