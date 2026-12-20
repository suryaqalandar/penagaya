package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BuktiDukungPhotoTest {
    private fun jpeg(w: Int, h: Int, noisy: Boolean): ByteArray {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val r = Random(7)
        val px = IntArray(w * h) { if (noisy) (0xFF000000.toInt() or r.nextInt(0xFFFFFF)) else 0xFF3A7A60.toInt() }
        b.setPixels(px, 0, w, 0, 0, w, h)
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
    }

    private fun size(bytes: ByteArray) = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        .also { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }.let { it.outWidth to it.outHeight }

    @Test fun fotoBesarRamaiMuatDi200KB() {
        val out = EpaPhotoCompressor.encode(jpeg(3000, 2000, noisy = true), 200 * 1024)
        assertNotNull(out)
        assertTrue("ukuran ${out!!.size}", out.size <= 200 * 1024)
    }

    @Test fun fotoPolosTetapBesarDanTajam() {
        val out = EpaPhotoCompressor.encode(jpeg(3000, 2000, noisy = false), 200 * 1024)!!
        assertEquals(1800, size(out).first) // tidak perlu diperkecil di bawah 1.800 px
    }

    @Test fun fotoKecilTidakDiperbesar() {
        val out = EpaPhotoCompressor.encode(jpeg(400, 300, noisy = false), 200 * 1024)!!
        assertEquals(400 to 300, size(out))
    }
}
