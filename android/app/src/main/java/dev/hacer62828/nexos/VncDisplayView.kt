package dev.hacer62828.nexos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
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
    @Volatile var onConnectionError: ((String) -> Unit)? = null

    fun connect() {
        if (active.compareAndSet(false, true)) Thread({ runClient() }, "NexOS-VNC").start()
    }

    fun disconnect() {
        active.set(false)
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        frame = null
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF050907.toInt())
        val bitmap = frame ?: return
        val scale = minOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        val left = (width - w) / 2f
        val top = (height - h) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + w, top + h), paint)
    }

    private fun runClient() {
        try {
            val s = Socket()
            socket = s
            var connected = false
            for (attempt in 0 until 40) {
                if (!active.get()) return
                try {
                    s.connect(InetSocketAddress("127.0.0.1", 5900), 500)
                    connected = true
                    break
                } catch (_: Exception) { Thread.sleep(250) }
            }
            check(connected) { "Could not connect to the NexOS framebuffer." }
            s.soTimeout = 15000
            val input = BufferedInputStream(s.getInputStream())
            val output = BufferedOutputStream(s.getOutputStream())

            readFully(input, 12)
            output.write("RFB 003.008\n".toByteArray(Charsets.US_ASCII)); output.flush()
            val securityCount = input.read()
            require(securityCount > 0) { "VNC server rejected the connection." }
            val securityTypes = readFully(input, securityCount)
            require(securityTypes.contains(1.toByte())) { "Unsupported VNC authentication mode." }
            output.write(1); output.flush()
            require(readInt(input) == 0) { "VNC authentication failed." }
            output.write(1); output.flush()

            val width = readU16(input)
            val height = readU16(input)
            readFully(input, 16)
            val nameLength = readInt(input)
            if (nameLength > 0) readFully(input, nameLength)

            // XRGB8888 pixels, little-endian byte order, true colour.
            output.write(byteArrayOf(
                0,0,0,0, 32,24,0,1,
                0,255.toByte(), 0,255.toByte(), 0,255.toByte(),
                16,8,0,0,0,0
            ))
            // Request only raw rectangles; this keeps the decoder small and deterministic.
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
                                else -> throw IllegalStateException("Unsupported framebuffer encoding: $encoding")
                            }
                        }
                        postInvalidate()
                        requestFrame(output, bitmap.width, bitmap.height, true)
                    }
                    1 -> {
                        readFully(input, 5)
                        val entries = readU16(input)
                        if (entries > 0) readFully(input, entries * 6)
                    }
                    2 -> Unit // Bell
                    3 -> {
                        readFully(input, 3)
                        val length = readInt(input)
                        if (length > 0) readFully(input, length)
                    }
                    -1 -> break
                    else -> throw IllegalStateException("Unexpected VNC server message.")
                }
            }
        } catch (e: Exception) {
            if (active.get()) {
                val message = e.message ?: e.javaClass.simpleName
                post { onConnectionError?.invoke(message) }
            }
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
        while(offset<length) {
            val n=input.read(result,offset,length-offset)
            if(n<0) throw IllegalStateException("VNC connection closed")
            offset+=n
        }
        return result
    }
    private fun readU16(input: BufferedInputStream): Int =
        ((input.read() and 255) shl 8) or (input.read() and 255)
    private fun readInt(input: BufferedInputStream): Int {
        val b=readFully(input,4)
        return ((b[0].toInt() and 255) shl 24) or ((b[1].toInt() and 255) shl 16) or
            ((b[2].toInt() and 255) shl 8) or (b[3].toInt() and 255)
    }
}
