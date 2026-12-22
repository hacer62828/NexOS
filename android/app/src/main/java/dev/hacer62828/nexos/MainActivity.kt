package dev.hacer62828.nexos

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private val bg = Color.rgb(5, 9, 7)
    private val green = Color.rgb(52, 211, 153)
    private lateinit var status: TextView
    private lateinit var display: VncDisplayView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var runtime: QemuRuntime
    private var bootThread: Thread? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runtime = QemuRuntime(this)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(bg)
        }
        val header = TextView(this).apply {
            text = "NEXOS"
            textSize = 28f
            letterSpacing = .2f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
        }
        status = TextView(this).apply {
            text = "ARM64 VIRTUAL DEVICE • READY"
            textSize = 11f
            letterSpacing = .08f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 12)
        }
        display = VncDisplayView(this).apply {
            setBackgroundColor(bg)
            onConnectionError = { message ->
                status.text = "DISPLAY ERROR: $message"
                startButton.visibility = View.VISIBLE
                startButton.isEnabled = true
                stopButton.visibility = View.GONE
                Thread { runtime.stop() }.start()
            }
        }
        startButton = Button(this).apply {
            text = "BOOT NEXOS"
            setTextColor(Color.BLACK)
            setBackgroundColor(green)
            setOnClickListener { bootNexOS() }
        }
        stopButton = Button(this).apply {
            text = "POWER OFF"
            setOnClickListener { stopNexOS() }
            visibility = View.GONE
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        root.addView(status, LinearLayout.LayoutParams(-1, -2))
        root.addView(display, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(startButton, LinearLayout.LayoutParams(-1, -2))
        root.addView(stopButton, LinearLayout.LayoutParams(-1, -2))
        setContentView(root, ViewGroup.LayoutParams(-1, -1))
    }

    private fun bootNexOS() {
        startButton.isEnabled = false
        status.text = "STARTING ARM64 MACHINE…"
        bootThread = Thread {
            try {
                runOnUiThread { status.text = "LOADING NEXOS KERNEL…" }
                runtime.start()
                runOnUiThread {
                    status.text = "CONNECTING TO NEXOS DISPLAY…"
                    startButton.visibility = View.GONE
                    stopButton.visibility = View.VISIBLE
                    display.connect()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "BOOT FAILED: ${e.message ?: "UNKNOWN ERROR"}"
                    startButton.isEnabled = true
                }
            }
        }.also { it.start() }
    }

    private fun stopNexOS() {
        display.disconnect()
        Thread { runtime.stop() }.start()
        status.text = "NEXOS POWERED OFF"
        stopButton.visibility = View.GONE
        startButton.visibility = View.VISIBLE
        startButton.isEnabled = true
    }

    override fun onDestroy() {
        display.disconnect()
        Thread { runtime.stop() }.start()
        super.onDestroy()
    }
}
