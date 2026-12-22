package dev.hacer62828.nexos

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 11, 10)
    private val panel = Color.rgb(16, 25, 22)
    private val green = Color.rgb(52, 211, 153)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0x2000 or 0x1000

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(bg)
        }
        val logo = TextView(this).apply {
            text = "NEXOS"
            textSize = 38f
            letterSpacing = .18f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "A new system. Built from the ground up."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        val status = TextView(this).apply {
            text = "ANDROID HOST APP"
            textSize = 11f
            letterSpacing = .12f
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 34, 0, 10)
        }
        val message = TextView(this).apply {
            text = "The NexOS kernel is an experimental ARM64 guest.\n\nThe Android QEMU runtime and live display bridge are not packaged yet, so this build does not claim to boot the OS.\n\nNext required components: Android-native QEMU engine, framebuffer display, and touchscreen input."
            textSize = 15f
            setTextColor(Color.rgb(220, 230, 225))
            gravity = Gravity.CENTER
            setPadding(22, 24, 22, 24)
            setBackgroundColor(panel)
        }
        root.addView(logo, LinearLayout.LayoutParams(-1, -2))
        root.addView(subtitle, LinearLayout.LayoutParams(-1, -2))
        root.addView(status, LinearLayout.LayoutParams(-1, -2))
        root.addView(message, LinearLayout.LayoutParams(-1, -2))
        setContentView(root, ViewGroup.LayoutParams(-1, -1))
    }
}
