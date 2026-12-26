package com.penagaya.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Re-encodes e-PA photo uploads as JPEGs small enough for the form's 100 KB limit.
 * Dimensions are reduced gradually so quality is preserved as much as possible.
 */
object EpaPhotoCompressor {
    private const val MAX_BYTES = 100 * 1024
    private const val INITIAL_MAX_DIMENSION = 1800
    private const val MIN_MAX_DIMENSION = 160

    fun compress(context: Context, source: Uri): Uri? {
        val sourceBytes = context.contentResolver.openInputStream(source)?.use { it.readBytes() } ?: return null
        val encoded = encode(sourceBytes, MAX_BYTES) ?: return null
        val directory = File(context.cacheDir, "epa_photo_uploads").apply { mkdirs() }
        val file = File.createTempFile("epa_photo_", ".jpg", directory)
        file.writeBytes(encoded)
        return FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    /**
     * JPEG di bawah [maxBytes]: arah foto diluruskan (EXIF), foto kecil tidak diperbesar, kualitas turun dulu
     * (88 → 40), baru ukuran gambar diperkecil bertahap. Dipakai e-PA (100 KB) dan Bukti Dukung (200 KB).
     * Mengembalikan null bila bukan gambar atau tidak bisa muat.
     */
    fun encode(sourceBytes: ByteArray, maxBytes: Int, initialMaxDimension: Int = INITIAL_MAX_DIMENSION): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(sourceBytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / sampleSize > initialMaxDimension * 2) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            sourceBytes, 0, sourceBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null

        val oriented = orient(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        var bitmap = scaleToMax(oriented, initialMaxDimension)
        if (bitmap !== oriented) oriented.recycle()

        var dimension = max(bitmap.width, bitmap.height)
        try {
            while (true) {
                var quality = 88
                do {
                    val output = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    val encoded = output.toByteArray()
                    if (encoded.size <= maxBytes) return encoded
                    quality -= 8
                } while (quality >= 40)

                if (dimension <= MIN_MAX_DIMENSION) break
                dimension = (dimension * 0.82f).roundToInt().coerceAtLeast(MIN_MAX_DIMENSION)
                val smaller = scaleToMax(bitmap, dimension)
                if (smaller !== bitmap) bitmap.recycle()
                bitmap = smaller
            }
            return null
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun scaleToMax(source: Bitmap, maxDimension: Int): Bitmap {
        val longestSide = max(source.width, source.height)
        if (longestSide <= maxDimension) return source
        val scale = maxDimension.toFloat() / longestSide
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun orient(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
