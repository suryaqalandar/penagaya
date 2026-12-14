package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Membuat foto Kamera GPS berukuran file maksimal [MAX_BYTES] (500 KB) dengan kualitas setinggi mungkin.
 *
 * Caranya:
 * 1. Foto kamera (bisa 12–50 MP) dibaca langsung dalam ukuran kecil (hemat RAM).
 * 2. Sisi terpanjang dijadikan [TARGET_LONG_EDGE] px, cukup tajam untuk dokumen/laporan dan layar HP.
 * 3. Kualitas JPEG dicari setinggi mungkin (92 → 72) yang masih muat 500 KB.
 * 4. Bila foto sangat detail sehingga kualitas 72 pun belum muat, ukuran diperkecil bertahap
 *    (bukan kualitasnya yang dihancurkan), dengan batas bawah [MIN_LONG_EDGE] px.
 */
object PhotoCompressor {
    const val MAX_BYTES = 500 * 1024
    /** Cadangan untuk metadata EXIF (GPS, tanggal, keterangan) yang ditulis setelah kompresi. */
    private const val EXIF_RESERVE = 12 * 1024
    const val TARGET_LONG_EDGE = 2048
    private const val MIN_LONG_EDGE = 1280
    private const val MAX_QUALITY = 92
    private const val MIN_QUALITY = 72
    private const val FLOOR_QUALITY = 60

    /** Baca file foto dalam ukuran secukupnya (tidak memuat 50 MP penuh ke RAM). */
    fun decodeSampled(path: String, targetLongEdge: Int = TARGET_LONG_EDGE): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, targetLongEdge)
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    /** Versi untuk sumber stream (foto dari galeri); [open] dipanggil dua kali. */
    fun decodeSampled(open: () -> java.io.InputStream?, targetLongEdge: Int = TARGET_LONG_EDGE): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, targetLongEdge)
        }
        return open()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    /** inSampleSize terbesar (pangkat 2) yang hasilnya masih ≥ target, agar tetap tajam setelah diskalakan. */
    internal fun sampleSizeFor(width: Int, height: Int, targetLongEdge: Int): Int {
        val longEdge = max(width, height)
        if (longEdge <= 0) return 1
        var sample = 1
        while (longEdge / (sample * 2) >= targetLongEdge) sample *= 2
        return sample
    }

    /** Perkecil (bila perlu) sampai sisi terpanjang = [longEdge]. */
    fun scaleToLongEdge(src: Bitmap, longEdge: Int = TARGET_LONG_EDGE): Bitmap {
        val current = max(src.width, src.height)
        if (current <= longEdge) return src
        val scale = longEdge.toFloat() / current
        return Bitmap.createScaledBitmap(
            src,
            (src.width * scale).roundToInt().coerceAtLeast(1),
            (src.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    /**
     * Encode JPEG ≤ [maxBytes]. Mengembalikan byte JPEG siap tulis.
     * [bitmap] sebaiknya sudah berukuran [TARGET_LONG_EDGE] (pakai [scaleToLongEdge]).
     */
    fun encodeWithinLimit(bitmap: Bitmap, maxBytes: Int = MAX_BYTES): ByteArray {
        val budget = maxBytes - EXIF_RESERVE
        var current = scaleToLongEdge(bitmap, TARGET_LONG_EDGE)
        while (true) {
            val best = bestQuality(current, budget, MIN_QUALITY, MAX_QUALITY)
            if (best != null) return best
            val longEdge = max(current.width, current.height)
            if (longEdge <= MIN_LONG_EDGE) {
                // Foto ekstrem (mis. dedaunan sangat rapat): turunkan kualitas sedikit lagi.
                return bestQuality(current, budget, FLOOR_QUALITY, MIN_QUALITY)
                    ?: encode(current, FLOOR_QUALITY)
            }
            current = scaleToLongEdge(current, max(MIN_LONG_EDGE, (longEdge * 0.85f).roundToInt()))
        }
    }

    /** Pencarian biner kualitas tertinggi dalam [lo, hi] yang ukurannya ≤ budget. */
    private fun bestQuality(bitmap: Bitmap, budget: Int, lo: Int, hi: Int): ByteArray? {
        encode(bitmap, hi).let { if (it.size <= budget) return it }
        var low = lo
        var high = hi - 1
        var best: ByteArray? = null
        while (low <= high) {
            val mid = (low + high) / 2
            val bytes = encode(bitmap, mid)
            if (bytes.size <= budget) {
                best = bytes
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }

    private fun encode(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream(256 * 1024).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
}
