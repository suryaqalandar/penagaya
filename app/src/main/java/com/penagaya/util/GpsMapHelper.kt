package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.asinh
import kotlin.math.tan

import java.io.File
import java.io.FileOutputStream

object GpsMapHelper {

    private val mapCache = ConcurrentHashMap<String, Bitmap>()
    private var diskCacheDir: File? = null

    fun initDiskCache(context: android.content.Context) {
        if (diskCacheDir == null) {
            diskCacheDir = File(context.cacheDir, "osm_tiles").apply { mkdirs() }
        }
    }

    suspend fun getMapBitmap(lat: Double, lon: Double, sizePx: Int = 256, headingDegrees: Float = 0f): Bitmap {
        if (lat == 0.0 && lon == 0.0) {
            return createProceduralMap(lat, lon, sizePx, headingDegrees)
        }

        val cacheKey = String.format(Locale.US, "%.4f,%.4f_%.0f", lat, lon, headingDegrees)
        mapCache[cacheKey]?.let { return it }

        val downloaded = withContext(Dispatchers.IO) {
            fetchSatelliteOrOsmTile(lat, lon, sizePx, headingDegrees)
        }

        val finalBitmap = downloaded ?: createProceduralMap(lat, lon, sizePx, headingDegrees)
        mapCache[cacheKey] = finalBitmap
        return finalBitmap
    }

    /**
     * Peta satelit dengan lokasi TEPAT di tengah. Satu ubin peta (256 px) jarang berpusat di lokasi, jadi
     * diambil ubin-ubin di sekitarnya (paling banyak 2x2), lalu dipotong sebesar satu ubin dengan lokasi
     * di titik tengah. Ujung pin menunjuk lokasi, tepat di tengah gambar.
     */
    private fun fetchSatelliteOrOsmTile(lat: Double, lon: Double, targetSize: Int, headingDegrees: Float): Bitmap? {
        return try {
            val zoom = 16
            val n = 1 shl zoom
            val tile = 256
            val xExact = (lon + 180.0) / 360.0 * n
            val latRad = Math.toRadians(lat)
            val yExact = (1.0 - asinh(tan(latRad)) / Math.PI) / 2.0 * n

            // Jendela 256 px berpusat di lokasi, dalam piksel dunia
            val left = xExact * tile - tile / 2.0
            val top = yExact * tile - tile / 2.0
            val firstX = Math.floorDiv(left.toLong(), tile.toLong()).toInt()
            val firstY = Math.floorDiv(top.toLong(), tile.toLong()).toInt()

            val window = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888)
            val wc = Canvas(window)
            wc.drawColor(android.graphics.Color.rgb(30, 41, 36))
            var any = false
            for (ty in firstY..firstY + 1) for (tx in firstX..firstX + 1) {
                if (ty < 0 || ty >= n) continue
                val wrappedX = ((tx % n) + n) % n
                val raw = loadTile(zoom, wrappedX, ty) ?: continue
                any = true
                val dx = (tx * tile.toDouble() - left).toFloat()
                val dy = (ty * tile.toDouble() - top).toFloat()
                wc.drawBitmap(raw, null, RectF(dx, dy, dx + tile, dy + tile), Paint(Paint.FILTER_BITMAP_FLAG))
                raw.recycle()
            }
            if (!any) {
                window.recycle()
                return null
            }

            val result = if (targetSize == tile) window else Bitmap.createScaledBitmap(window, targetSize, targetSize, true).also { window.recycle() }
            val s = targetSize.toFloat()
            drawMapMarker(Canvas(result), s / 2f, s / 2f, s, headingDegrees)
            result
        } catch (e: Exception) {
            Logger.error("Gagal mengunduh tile peta", e, "GpsMapHelper")
            null
        }
    }

    /** Satu ubin peta: dari cache disk, lalu satelit ESRI, lalu OpenStreetMap. */
    private fun loadTile(zoom: Int, tileX: Int, tileY: Int): Bitmap? {
        val satCacheFile = diskCacheDir?.resolve("sat_${zoom}_${tileX}_${tileY}.png")
        val osmCacheFile = diskCacheDir?.resolve("tile_${zoom}_${tileX}_${tileY}.png")
        if (satCacheFile != null && satCacheFile.exists()) BitmapFactory.decodeFile(satCacheFile.absolutePath)?.let { return it }
        if (osmCacheFile != null && osmCacheFile.exists()) BitmapFactory.decodeFile(osmCacheFile.absolutePath)?.let { return it }

        fun save(bmp: Bitmap, file: File?) {
            if (file == null) return
            try { FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) } } catch (_: Exception) {}
        }
        downloadBitmap("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$tileY/$tileX")?.let {
            save(it, satCacheFile); return it
        }
        downloadBitmap("https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png")?.let {
            save(it, osmCacheFile); return it
        }
        return null
    }

    private fun downloadBitmap(urlString: String): Bitmap? {
        return try {
            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "PenagayaGpsCamera/1.0 (Android; contact@penagaya.com)")
                connectTimeout = 3500
                readTimeout = 3500
                doInput = true
            }
            connection.connect()
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val bytes = connection.inputStream.readBytes()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun createProceduralMap(lat: Double, lon: Double, size: Int, headingDegrees: Float = 0f): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = size.toFloat()

        // 1. Tampilan satelit realistis (kombinasi hijau vegetasi & tanah gelap)
        val bgPaint = Paint().apply {
            color = Color.rgb(38, 54, 42) // Hijau gelap alam
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, s, s, bgPaint)

        // Patch vegetasi/persawahan/atap rumah satelit
        val fieldPaint1 = Paint().apply {
            color = Color.argb(80, 74, 94, 60)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRect(s * 0.1f, s * 0.15f, s * 0.55f, s * 0.5f, fieldPaint1)
        canvas.drawRect(s * 0.45f, s * 0.4f, s * 0.9f, s * 0.85f, fieldPaint1)

        val fieldPaint2 = Paint().apply {
            color = Color.argb(60, 105, 85, 65) // Warna tanah/pemukiman
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRect(s * 0.6f, s * 0.05f, s * 0.95f, s * 0.45f, fieldPaint2)
        canvas.drawRect(s * 0.05f, s * 0.6f, s * 0.4f, s * 0.95f, fieldPaint2)

        // Jalan raya & lorong satelit
        val roadPaint = Paint().apply {
            color = Color.argb(120, 203, 213, 225)
            strokeWidth = s * 0.024f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }
        canvas.drawLine(0f, s * 0.48f, s, s * 0.52f, roadPaint)
        canvas.drawLine(s * 0.52f, 0f, s * 0.48f, s, roadPaint)
        canvas.drawLine(s * 0.1f, s * 0.85f, s * 0.85f, s * 0.1f, roadPaint)

        // 2. Pin marker & radar cone di tengah
        val centerX = s / 2f
        val centerY = s / 2f
        drawMapMarker(canvas, centerX, centerY, s, headingDegrees)

        return bitmap
    }

    private fun drawMapMarker(canvas: Canvas, x: Float, y: Float, mapSize: Float, headingDegrees: Float = 0f) {
        // 1. Radar / Field of View Cone Hijau Transparan (Menghadap arah kompas)
        val conePaint = Paint().apply {
            color = Color.argb(110, 34, 197, 94) // Hijau Zamrud Transparan
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val coneRadius = mapSize * 0.46f
        val sweepAngle = 55f
        // Jika heading 0 (belum ada kompas), arahkan ke kiri-atas (-55°) seperti di gambar referensi pengguna
        val baseAngle = if (headingDegrees > 0f) headingDegrees - 90f else -55f
        val coneRect = RectF(x - coneRadius, y - coneRadius, x + coneRadius, y + coneRadius)
        canvas.drawArc(coneRect, baseAngle - (sweepAngle / 2f), sweepAngle, true, conePaint)

        // 2. Pulse ring halus di sekitar pin
        val pulsePaint = Paint().apply {
            color = Color.argb(100, 2, 132, 199)
            style = Paint.Style.STROKE
            strokeWidth = mapSize * 0.015f
            isAntiAlias = true
        }
        canvas.drawCircle(x, y, mapSize * 0.045f, pulsePaint)

        // 3. Bayangan dasar tanah
        val groundShadow = Paint().apply {
            color = Color.argb(120, 0, 0, 0)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawOval(RectF(x - (mapSize * 0.04f), y - 3f, x + (mapSize * 0.04f), y + 3f), groundShadow)

        // 4. Pin Biru Safir Khas Timemark/Google Maps
        val pinHeight = mapSize * 0.17f
        val pinWidth = pinHeight * 0.65f
        val headRadius = pinWidth / 2f
        val pinHeadCenterY = y - pinHeight + headRadius

        val pinPaint = Paint().apply {
            color = Color.rgb(2, 132, 199) // Biru Safir Google (#0284C7)
            style = Paint.Style.FILL
            isAntiAlias = true
            setShadowLayer(4f, 1f, 2f, Color.argb(160, 0, 0, 0))
        }

        val path = Path().apply {
            moveTo(x, y)
            quadTo(x - headRadius, pinHeadCenterY + (headRadius * 0.3f), x - headRadius, pinHeadCenterY)
            arcTo(
                RectF(x - headRadius, pinHeadCenterY - headRadius, x + headRadius, pinHeadCenterY + headRadius),
                180f,
                180f,
                false
            )
            quadTo(x + headRadius, pinHeadCenterY + (headRadius * 0.3f), x, y)
            close()
        }
        canvas.drawPath(path, pinPaint)

        // Lingkaran Putih di Dalam Pin
        val whiteDot = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(x, pinHeadCenterY, headRadius * 0.44f, whiteDot)

        // 5. Watermark "Google" di Pojok Kiri Bawah Peta
        val googlePaint = Paint().apply {
            color = Color.WHITE
            textSize = mapSize * 0.088f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(3f, 1f, 1f, Color.argb(220, 0, 0, 0))
        }
        canvas.drawText("Google", mapSize * 0.13f, mapSize * 0.93f, googlePaint) // di dalam area yang tersisa setelah peta dipangkas tegak
    }
}
