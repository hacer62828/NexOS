package dev.hacer62828.nexos

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

class QemuRuntime(private val context: Context) {
    @Volatile private var process: Process? = null

    fun start(): Process {
        stop()
        val kernel = File(context.filesDir, "nexos-kernel")
        context.assets.open("nexos-kernel").use { input ->
            kernel.outputStream().use { output -> input.copyTo(output) }
        }

        val qemu = File(context.applicationInfo.nativeLibraryDir, "libqemu-system-aarch64.so")
        require(qemu.exists()) { "QEMU runtime was not packaged into this APK." }

        val log = File(context.filesDir, "qemu.log")
        val command = listOf(
            qemu.absolutePath,
            "-machine", "virt",
            "-cpu", "cortex-a57",
            "-m", "256M",
            "-device", "ramfb",
            "-display", "none",
            "-vnc", "127.0.0.1:0",
            "-serial", "null",
            "-monitor", "none",
            "-no-reboot",
            "-kernel", kernel.absolutePath
        )
        val nativeDir = context.applicationInfo.nativeLibraryDir
        val builder = ProcessBuilder(command).directory(context.filesDir)
        builder.environment()["LD_LIBRARY_PATH"] = "$nativeDir:${context.filesDir.absolutePath}"
        builder.redirectErrorStream(true)
        builder.redirectOutput(log)
        process = builder.start()
        return process!!
    }

    fun stop() {
        process?.let {
            it.destroy()
            if (!it.waitFor(1500, TimeUnit.MILLISECONDS)) it.destroyForcibly()
        }
        process = null
    }

    fun isRunning(): Boolean = process?.isAlive == true
}
