package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignatureTrimTest {
    @Test fun ruangKosongDipangkas() {
        // Panel tanda tangan selebar layar, coretan kecil di tengah
        val bmp = Bitmap.createBitmap(1080, 600, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawLine(400f, 250f, 700f, 350f, Paint().apply { color = Color.BLACK; strokeWidth = 6f })
        val png = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val (w, h) = WordExporter.pngSize(WordExporter.trimSignature(png))!!
        assertTrue("lebar $w", w in 300..330)
        assertTrue("tinggi $h", h in 100..130)
    }
}
