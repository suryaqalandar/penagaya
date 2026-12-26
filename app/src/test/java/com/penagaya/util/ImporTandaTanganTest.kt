package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.max

/** Tanda tangan dari foto: latar berwarna, bayangan, terlalu kecil, terputar, dan hasilnya di PDF. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImporTandaTanganTest {
    private fun coretan(x: Float, y: Float, w: Float, h: Float) = Path().apply {
        moveTo(x + .3f * w, y + .98f * h)
        cubicTo(x + .35f * w, y + .6f * h, x + .45f * w, y + .2f * h, x + .6f * w, y + .02f * h)
        cubicTo(x + .75f * w, y + .2f * h, x + .2f * w, y + .5f * h, x + .15f * w, y + .55f * h)
        cubicTo(x + .4f * w, y + .45f * h, x + .7f * w, y + .6f * h, x + .8f * w, y + .98f * h)
        moveTo(x + .05f * w, y + .7f * h); cubicTo(x + .4f * w, y + .62f * h, x + .7f * w, y + .62f * h, x + .95f * w, y + .66f * h)
    }

    private fun foto(w: Int, h: Int, kertas: Int, tinta: Int, kotak: RectF?, tebal: Float = 7f, meja: Int? = null, bayangan: Boolean = false): ByteArray {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        c.drawColor(meja ?: kertas)
        if (meja != null) c.drawRect(w * .15f, h * .12f, w * .88f, h * .9f, Paint().apply { color = kertas })
        if (kotak != null) c.drawPath(coretan(kotak.left, kotak.top, kotak.width(), kotak.height()), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tinta; style = Paint.Style.STROKE; strokeWidth = tebal })
        if (bayangan) c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0, Color.argb(130, 0, 0, 0), Shader.TileMode.CLAMP) })
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray()
    }

    /** Hasil harus pas di coretannya: perbandingan sisi sama, latar bening, tidak ada noda besar. */
    private fun periksa(nama: String, b: Bitmap?, w: Float, h: Float) {
        assertNotNull("$nama tidak terbaca", b); b!!
        assertTrue("$nama: sisi ${b.width}x${b.height}", max(b.width, b.height) in 990..1010)
        val asli = .9f * w / (.96f * h)
        val hasil = b.width.toFloat() / b.height
        assertTrue("$nama: perbandingan $hasil, seharusnya $asli", abs(hasil / asli - 1) < 0.09f)
        var isi = 0; for (y in 0 until b.height step 4) for (x in 0 until b.width step 4) if (Color.alpha(b.getPixel(x, y)) > 128) isi++
        val padat = isi * 16f / (b.width * b.height)
        assertTrue("$nama: kepadatan $padat", padat in 0.004f..0.2f)
    }

    @Test fun beragamLatarDanUkuran() {
        val hitam = Color.rgb(25, 25, 30)
        periksa("putih", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.WHITE, hitam, RectF(400f, 350f, 1200f, 800f))), 800f, 450f)
        periksa("kuning", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(244, 214, 90), hitam, RectF(400f, 350f, 1200f, 800f))), 800f, 450f)
        periksa("biru berbayang", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(150, 195, 235), Color.rgb(30, 45, 150), RectF(400f, 350f, 1200f, 800f), bayangan = true)), 800f, 450f)
        periksa("kertas di meja", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(238, 234, 226), hitam, RectF(500f, 420f, 1000f, 700f), meja = Color.rgb(110, 70, 45))), 500f, 280f)
        periksa("tinta putih", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(30, 42, 60), Color.WHITE, RectF(400f, 350f, 1200f, 800f))), 800f, 450f)
        periksa("sangat kecil", ImporTandaTangan.dariFoto(foto(4000, 3000, Color.rgb(236, 234, 228), hitam, RectF(2700f, 2100f, 3040f, 2290f), tebal = 5f)), 340f, 190f)
        periksa("mungil", ImporTandaTangan.dariFoto(foto(160, 100, Color.WHITE, hitam, RectF(20f, 15f, 140f, 85f), tebal = 2f)), 120f, 70f)
        periksa("memenuhi foto", ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(240, 238, 232), hitam, RectF(30f, 40f, 1570f, 1160f), tebal = 40f)), 1540f, 1120f)
    }

    @Test fun fotoKosongDitolak() {
        assertNull(ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(240, 236, 228), Color.BLACK, null)))
        assertNull(ImporTandaTangan.dariFoto(foto(1600, 1200, Color.rgb(240, 236, 228), Color.BLACK, null, meja = Color.rgb(110, 70, 45))))
        assertNull(ImporTandaTangan.dariFoto(byteArrayOf(1, 2, 3)))
    }

    @Test fun fotoTerputarDitegakkan() {
        val f = File.createTempFile("putar", ".jpg")
        for ((besar, w, h) in listOf(Triple(1600, 800f, 450f), Triple(4000, 340f, 190f))) {
            f.writeBytes(foto(besar, besar * 3 / 4, Color.rgb(240, 238, 230), Color.BLACK, RectF(besar * .3f, besar * .3f, besar * .3f + w, besar * .3f + h), tebal = 6f))
            ExifInterface(f).apply { setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString()); saveAttributes() }
            val b = ImporTandaTangan.dariFoto(f.readBytes())!!
            assertTrue("seharusnya berdiri: ${b.width}x${b.height}", b.height == 1000 && abs(b.width / 1000f / ((.96f * h) / (.9f * w)) - 1) < 0.1f)
        }
    }

    @Test fun goresanBesarDanKecilSama() {
        val a = ImporTandaTangan.dariGoresan(coretan(0f, 0f, 900f, 500f))!!; val b = ImporTandaTangan.dariGoresan(coretan(400f, 200f, 180f, 100f))!!
        assertEquals(a.width.toFloat(), b.width.toFloat(), 2f); assertEquals(a.height.toFloat(), b.height.toFloat(), 2f)
        assertNull(ImporTandaTangan.dariGoresan(Path().apply { moveTo(5f, 5f); lineTo(7f, 6f) }))
    }

    @Test fun laporanPdf() {
        val dir = File("build/screenshots/pdf").apply { mkdirs() }
        val atasan = File.createTempFile("atasan", ".png"); val pegawai = File.createTempFile("pegawai", ".png")
        ImporTandaTangan.simpan(ImporTandaTangan.dariFoto(foto(4000, 3000, Color.rgb(244, 214, 90), Color.rgb(25, 25, 30), RectF(2600f, 2000f, 2960f, 2200f), tebal = 5f, bayangan = true))!!, atasan)
        ImporTandaTangan.simpan(ImporTandaTangan.dariGoresan(coretan(100f, 50f, 500f, 600f))!!, pegawai)
        val profil = UserProfile(name = "Ahmad Fauzi, S.Ag.", nip = "198501012010011001", position = "Penyuluh Agama Islam Ahli Pertama", rank = "Penata Muda", group = "III/a")
        val kegiatan = listOf(Activity(activityName = "Bimbingan Perkawinan", workDescription = "Memberikan materi keluarga sakinah", date = 1_798_000_000_000L))
        for ((nama, p) in listOf("laporan_ttd_dua" to pegawai, "laporan_ttd_satu" to null)) File(dir, "$nama.pdf").outputStream().use {
            PdfExporter.createPdfToStream(profil, kegiatan, "Dicetak 24 Desember 2026", "Drs. H. Mahmud Yusuf, M.Ag.", "197001011995031001", "Kepala KUA Trenggalek", "Trenggalek", "24 Desember 2026",
                "Ahmad Fauzi, S.Ag.", "198501012010011001", "Penyuluh Agama Islam", atasan, p, it)
        }
        assertTrue(File(dir, "laporan_ttd_dua.pdf").length() > 2000)
    }
}
