package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Tanda tangan dari foto maupun goresan jari. Hasilnya selalu tinta hitam berlatar transparan yang sudah
 * dipangkas pas, dengan sisi terpanjang [SISI] piksel, sehingga ukurannya di dokumen sebanding.
 */
object ImporTandaTangan {
    private const val SISI = 1000          // sisi terpanjang hasil akhir
    private const val SISI_DETEKSI = 1400  // gambar kecil untuk mencari letak coretan

    /** Ruang tanda tangan di dokumen (poin); perbandingan asli selalu dipertahankan. */
    const val MAKS_LEBAR_PT = 140f
    const val MAKS_TINGGI_PT = 60f

    /** Membaca foto [bytes]; null bila tidak ada tanda tangan yang terbaca. */
    fun dariFoto(bytes: ByteArray): Bitmap? {
        val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, ukuran)
        if (ukuran.outWidth <= 0 || ukuran.outHeight <= 0) return null
        var sampel = 1
        while (max(ukuran.outWidth, ukuran.outHeight) / (sampel * 2) >= SISI_DETEKSI) sampel *= 2
        val mentah = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opsi(sampel)) ?: return null
        val putar = arah(bytes)
        val sumber = if (putar.isIdentity) mentah else Bitmap.createBitmap(mentah, 0, 0, mentah.width, mentah.height, putar, true)

        val k = min(1f, SISI_DETEKSI.toFloat() / max(sumber.width, sumber.height))
        val kecil = skala(sumber, (sumber.width * k).roundToInt(), (sumber.height * k).roundToInt())
        val temuan = OlahTandaTangan.deteksi(piksel(kecil)) ?: return null

        // Potong di sekitar coretan dengan sedikit ruang napas
        val t = temuan.kotak; val jarak = max(4, max(t.lebar, t.tinggi) / 40)
        val kotak = OlahTandaTangan.Kotak(max(0, t.l - jarak), max(0, t.t - jarak), min(kecil.width, t.r + jarak), min(kecil.height, t.b + jarak))
        val fx = sumber.width.toFloat() / kecil.width; val fy = sumber.height.toFloat() / kecil.height
        val bagian = RectF(kotak.l * fx, kotak.t * fy, kotak.r * fx, kotak.b * fy)
        // Tanda tangan kecil di foto besar: ambil ulang bagian itu dari foto aslinya agar tetap tajam
        val potongan = (if (sampel > 1 && max(bagian.width(), bagian.height()) < SISI * 0.8f) potongAsli(bytes, bagian, mentah, sampel, putar) else null)
            ?: run {
                val x = bagian.left.toInt().coerceIn(0, sumber.width - 1); val y = bagian.top.toInt().coerceIn(0, sumber.height - 1)
                Bitmap.createBitmap(sumber, x, y, bagian.width().roundToInt().coerceIn(1, sumber.width - x), bagian.height().roundToInt().coerceIn(1, sumber.height - y))
            }
        val z = SISI.toFloat() / max(potongan.width, potongan.height)
        val siap = skala(potongan, max(1, (potongan.width * z).roundToInt()), max(1, (potongan.height * z).roundToInt()))
        val h = OlahTandaTangan.tinta(piksel(siap), kotak, temuan)
        return Bitmap.createBitmap(h.px, h.w, h.h, Bitmap.Config.ARGB_8888)
    }

    /** Goresan jari: dibesarkan sampai pas, dengan tebal tinta yang sama di dokumen seberapa pun besar goresannya. */
    fun dariGoresan(path: Path): Bitmap? {
        val b = RectF(); path.computeBounds(b, true)
        val panjang = max(b.width(), b.height())
        if (panjang < 8f) return null
        val k = SISI / panjang
        val w = b.width() * k; val h = b.height() * k
        val tebal = 1.1f / min(MAKS_LEBAR_PT / max(w, 1f), MAKS_TINGGI_PT / max(h, 1f))
        val bmp = Bitmap.createBitmap((w + 2 * tebal).roundToInt().coerceAtLeast(1), (h + 2 * tebal).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val m = Matrix().apply { setTranslate(-b.left, -b.top); postScale(k, k); postTranslate(tebal, tebal) }
        Canvas(bmp).drawPath(Path(path).apply { transform(m) }, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = tebal; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        })
        return bmp
    }

    /** Ditulis ke berkas sementara dulu: tanda tangan lama tidak rusak bila penyimpanan gagal di tengah jalan. */
    fun simpan(bmp: Bitmap, tujuan: File): Boolean {
        val sementara = File(tujuan.parentFile, tujuan.name + ".tmp")
        return try {
            sementara.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            sementara.renameTo(tujuan) || run { sementara.copyTo(tujuan, overwrite = true); true }
        } catch (e: Exception) {
            Log.e("ImporTandaTangan", "Gagal menyimpan: ${e.message}"); false
        } finally {
            sementara.delete()
        }
    }

    private fun opsi(sampel: Int) = BitmapFactory.Options().apply {
        inSampleSize = sampel; inPreferredConfig = Bitmap.Config.ARGB_8888
        inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
    }

    private fun arah(bytes: ByteArray): Matrix = Matrix().apply {
        val o = runCatching { ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        when (o) {
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(270f); postScale(-1f, 1f) }
        }
    }

    private fun potongAsli(bytes: ByteArray, bagian: RectF, mentah: Bitmap, sampel: Int, putar: Matrix): Bitmap? = runCatching {
        // Koordinat tegak -> koordinat berkas asli (sebelum diputar)
        val penuh = RectF(0f, 0f, mentah.width.toFloat(), mentah.height.toFloat()).also { putar.mapRect(it) }
        val r = RectF(bagian).apply { offset(penuh.left, penuh.top) }
        val balik = Matrix(); check(putar.invert(balik)); balik.mapRect(r)
        @Suppress("DEPRECATION")
        val d = BitmapRegionDecoder.newInstance(bytes, 0, bytes.size, false) ?: return null
        try {
            val sx = d.width.toFloat() / mentah.width; val sy = d.height.toFloat() / mentah.height
            val kotak = Rect((r.left * sx).roundToInt(), (r.top * sy).roundToInt(), (r.right * sx).roundToInt(), (r.bottom * sy).roundToInt())
            if (!kotak.intersect(0, 0, d.width, d.height)) return null
            var s = 1; while (max(kotak.width(), kotak.height()) / (s * 2) >= SISI && s < sampel) s *= 2
            val b = d.decodeRegion(kotak, opsi(s)) ?: return null
            if (putar.isIdentity) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, putar, true)
        } finally { d.recycle() }
    }.getOrNull()

    /** Pengecilan bertahap separuh-separuh supaya garis pena tipis tidak putus-putus. */
    private fun skala(b: Bitmap, w: Int, h: Int): Bitmap {
        var c = b
        while (c.width / 2 >= max(1, w) && c.height / 2 >= max(1, h)) c = Bitmap.createScaledBitmap(c, c.width / 2, c.height / 2, true)
        return Bitmap.createScaledBitmap(c, max(1, w), max(1, h), true)
    }

    private fun piksel(b: Bitmap): OlahTandaTangan.Gambar {
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        return OlahTandaTangan.Gambar(px, b.width, b.height)
    }
}
