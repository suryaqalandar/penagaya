package com.penagaya.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

/**
 * Memuat wallpaper kustom dengan hemat RAM.
 *
 * Sebelumnya foto wallpaper di-decode resolusi penuh (foto kamera 12 MP ≈ 48 MB RAM)
 * dan dua kali (MainActivity + BatikBackground). Di sini foto diperkecil mendekati
 * ukuran layar saat di-decode, dan hasilnya disimpan satu salinan untuk dipakai bersama.
 * Panggil dari background thread.
 */
object WallpaperLoader {
    private var cachedUri: String? = null
    private var cachedBitmap: Bitmap? = null

    @Synchronized
    fun load(context: Context, uriString: String): Bitmap? {
        if (uriString == cachedUri && cachedBitmap != null) return cachedBitmap

        val bitmap = try {
            val uri = Uri.parse(uriString)
            val resolver = context.contentResolver
            val metrics = context.resources.displayMetrics
            val reqWidth = metrics.widthPixels.coerceAtLeast(1)
            val reqHeight = metrics.heightPixels.coerceAtLeast(1)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= reqWidth &&
                bounds.outHeight / (sampleSize * 2) >= reqHeight
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565 // wallpaper tidak butuh transparansi
            }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (e: Exception) {
            null
        }

        cachedUri = uriString
        cachedBitmap = bitmap
        return bitmap
    }

    @Synchronized
    fun clear() {
        cachedUri = null
        cachedBitmap = null
    }
}
