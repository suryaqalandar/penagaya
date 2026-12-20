package com.penagaya

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.ProfilePhoto
import com.penagaya.ui.profileInitials
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class ProfilePhotoTest {
    @Test fun inisialDariNama() {
        assertEquals("MR", profileInitials("MUH RIKA SURYAWAN, S.H."))
        assertEquals("S", profileInitials("Surya"))
        assertEquals("", profileInitials(""))
    }

    @Test fun hasilPotongPersegi256DanTengahnyaBenar() {
        // Gambar 400x200: kiri merah, kanan biru. Lingkaran 100 px di tengah tanpa geser → tengah hasil di batas warna.
        val src = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        for (x in 0 until 400) for (y in 0 until 200) src.setPixel(x, y, if (x < 200) Color.RED else Color.BLUE)
        val out = ProfilePhoto.crop(src, circlePx = 100f, scale = 1f, offset = Offset.Zero)
        assertEquals(256, out.width); assertEquals(256, out.height)
        assertEquals(Color.RED, out.getPixel(60, 128))
        assertEquals(Color.BLUE, out.getPixel(196, 128))
        // Geser gambar ke kiri sejauh 50 px layar → bagian tengah menjadi biru seluruhnya
        val geser = ProfilePhoto.crop(src, 100f, 1f, Offset(-50f, 0f))
        assertEquals(Color.BLUE, geser.getPixel(60, 128))
    }
}
