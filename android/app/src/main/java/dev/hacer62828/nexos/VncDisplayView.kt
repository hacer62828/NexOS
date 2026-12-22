package dev.hacer62828.nexos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class VncDisplayView(context: Context) : View(context) {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    @Volatile private var frame: Bitmap? = null
    private val active = AtomicBoolean(false)
    @Volatile private var socket: Socket? = null

    fun connect() {
        if (!active.compareAndSet(false, true)) return
        Thread({ runClient() }, "NexOS-VNC").start()
    }

    fun disconnect() {
        active.set(false)
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF050907.toInt())
        val bitmap = frame
        if (bitmap != null) {
            val scale = minOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            val left = (width - w) / 2f
            val top = (height - h) / 2f
            canvas.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + w, top + h), paint)
        }
    }

    private fun runClient() {
        try {
            val s = Socket()
            socket = s
            var connected = false
            repeat(40) {
                if (!active.get()) return
                try {
                    s.connect(InetSocketAddress("127.0.0.1", 5900), 500)
                    connected = true
                    return@repeat
                } catch (_: Exception) { Thread.sleep(250) }
            }
            check(connected) { "Could not connect to NexOS display." }
            s.soTimeout = 10000
            val input = BufferedInputStream(s.getInputStream())
            val output = BufferedOutputStream(s.getOutputStream())

            val version = readFully(input, 12)
            output.write("RFB 003.008\n".toByteArray(Charsets.US_ASCII)); output.flush()
            val securityCount = input.read()
            require(securityCount > 0) { "VNC server rejected connection." }
            val security = readFully(input, securityCount)
            require(security.contains(1.toByte())) { "VNC server requires unsupported authentication." }
            output.write(1); output.flush()
            require(readInt(input) == 0) { "VNC authentication failed." }
            output.write(1); output.flush()

            val width = readU16(input)
            val height = readU16(input)
            readFully(input, 16)
            val nameLength = readInt(input)
            if (nameLength > 0) readFully(input, nameLength)

            // 32-bit little-endian true-colour pixels: XRGB8888.
            output.write(byteArrayOf(0,0,0,0, 32,24,0,1, 0,255.toByte(), 0,255.toByte(), 0,255.toByte(), 16,8,0,0,0,0))
            output.write(byteArrayOf(2,0,0,1, 0,0,0,0))
            output.flush()

            var bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            frame = bitmap
            postInvalidate()
            requestFrame(output, width, height, false)

            while (active.get()) {
                when (input.read()) {
                    0 -> {
                        readFully(input, 1)
                        val count = readU16(input)
                        repeat(count) {
                            val x=readU16(input); val y=readU16(input)
                            val w=readU16(input); val h=readU16(input)
                            val encoding=readInt(input)
                            when (encoding) {
                                0 -> {
                                    val bytes = readFully(input, w*h*4)
                                    val pixels = IntArray(w*h)
                                    for (i in pixels.indices) {
                                        val p=i*4
                                        val b=bytes[p].toInt() and 255
                                        val g=bytes[p+1].toInt() and 255
                                        val r=bytes[p+2].toInt() and 255
                                        pixels[i]=(0xFF shl 24) or (r shl 16) or (g shl 8) or b
                                    }
                                    bitmap.setPixels(pixels,0,w,x,y,w,h)
                                }
                                -223 -> {
                                    bitmap = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                                    frame=bitmap
                                }
                                else -> throw IllegalStateException("Unsupported VNC rectangle encoding: $encoding")
                            }
                        }
                        postInvalidate()
                        requestFrame(output, bitmap.width, bitmap.height, true)
                    }
                    2 -> readFully(input, 3)
                    3 -> { readFully(input, 7); val n=readInt(input); if(n>0) readFully(input,n) }
                    -1 -> break
                    else -> throw IllegalStateException("Unexpected VNC server message.")
                }
            }
        } catch (_: Exception) {
            // The Activity owns the VM lifecycle; the view simply stops drawing.
        } finally {
            active.set(false)
            try { socket?.close() } catch (_: Exception) {}
            socket = null
        }
    }

    private fun requestFrame(out: BufferedOutputStream, w: Int, h: Int, incremental: Boolean) {
        out.write(byteArrayOf(3, if (incremental) 1 else 0, 0,0,0,0,
            ((w shr 8) and 255).toByte(), (w and 255).toByte(),
            ((h shr 8) and 255).toByte(), (h and 255).toByte()))
        out.flush()
    }

    private fun readFully(input: BufferedInputStream, length: Int): ByteArray {
        val result=ByteArray(length); var offset=0
        while(offset<length) { val n=input.read(result,offset,length-offset); if(n<0) throw IllegalStateException("VNC connection closed"); offset+=n }
        return result
    }
    private fun readU16(input: BufferedInputStream): Int = ((input.read() and 255) shl 8) or (input.read() and 255)
    private fun readInt(input: BufferedInputStream): Int {
        val b=readFully(input,4)
        return ((b[0].toInt() and 255) shl 24) or ((b[1].toInt() and 255) shl 16) or ((b[2].toInt() and 255) shl 8) or (b[3].toInt() and 255)
    }
}
