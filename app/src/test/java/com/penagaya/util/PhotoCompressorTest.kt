package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PhotoCompressorTest {

    private val outDir = File("build/screenshots").apply { mkdirs() }

    /** Foto "biasa": gradasi + bentuk + teks + sedikit noise (mirip foto bangunan). */
    private fun typicalPhoto(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(120, 170, 230), Color.rgb(70, 110, 60), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        val r = Random(1)
        repeat(400) {
            p.color = Color.rgb(r.nextInt(256), r.nextInt(256), r.nextInt(256))
            val x = r.nextFloat() * w; val y = r.nextFloat() * h
            c.drawRect(x, y, x + r.nextFloat() * w / 8, y + r.nextFloat() * h / 8, p)
        }
        p.color = Color.WHITE; p.textSize = w / 30f
        repeat(20) { i -> c.drawText("Masjid Al-Ikhlas RT 03 RW 05 Trenggalek $i", 40f, 100f + i * p.textSize * 1.4f, p) }
        // noise ringan seperti sensor kamera
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices step 3) {
            val n = r.nextInt(-12, 13)
            val cc = px[i]
            px[i] = Color.rgb((Color.red(cc) + n).coerceIn(0, 255), (Color.green(cc) + n).coerceIn(0, 255), (Color.blue(cc) + n).coerceIn(0, 255))
        }
        b.setPixels(px, 0, w, 0, 0, w, h)
        return b
    }

    /** Kasus terburuk: noise acak penuh (mis. dedaunan rapat). */
    private fun worstCase(w: Int, h: Int): Bitmap {
        val r = Random(7)
        val px = IntArray(w * h) { Color.rgb(r.nextInt(256), r.nextInt(256), r.nextInt(256)) }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun check(name: String, src: Bitmap, expectFullSize: Boolean) {
        val bytes = PhotoCompressor.encodeWithinLimit(src)
        File(outDir, "kompres__$name.jpg").writeBytes(bytes)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        val longEdge = maxOf(opts.outWidth, opts.outHeight)
        val info = "$name: ${bytes.size / 1024} KB, ${opts.outWidth}x${opts.outHeight}"
        println(info)
        File(outDir, "kompres__$name.txt").writeText(info + "\n")
        assertTrue("Lebih dari 200 KB: $info", bytes.size <= PhotoCompressor.MAX_BYTES - PhotoCompressor.EXIF_RESERVE)
        if (expectFullSize) assertTrue("Resolusi turun terlalu jauh: $info", longEdge >= 1280)
        else assertTrue("Terlalu kecil: $info", longEdge >= PhotoCompressor.MIN_LONG_EDGE)
    }

    @Test fun fotoBiasa_tetapResolusiPenuh() = check("biasa", typicalPhoto(3000, 4000), expectFullSize = true)

    @Test fun fotoSangatDetail_tetapDiBawah200KB() = check("terburuk", worstCase(1500, 2000), expectFullSize = false)

    @Test fun sampleSize() {
        assertEquals(2, PhotoCompressor.sampleSizeFor(8160, 6120, 2048))   // 50 MP -> dibaca 4080 px
        assertEquals(1, PhotoCompressor.sampleSizeFor(4000, 3000, 2048))   // 12 MP -> dibaca penuh
        assertEquals(4, PhotoCompressor.sampleSizeFor(16320, 12240, 2048)) // 200 MP
    }
}
