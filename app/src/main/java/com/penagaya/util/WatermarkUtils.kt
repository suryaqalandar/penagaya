package com.penagaya.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.location.Geocoder
import android.location.Location
import androidx.core.content.res.ResourcesCompat
import com.penagaya.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gaya bingkai foto Kamera GPS. Ketiganya digambar oleh satu mesin ([WatermarkUtils.drawTimemark]) yang dipakai
 * bersama oleh pratinjau dan hasil jepretan, sehingga yang terlihat di layar sama dengan isi foto.
 */
enum class GpsWatermarkStyle(
    val id: String,
    val title: String,
    val subtitle: String
) {
    MINIMAL_GLASS("minimal_glass", "Minimal Glass", "Panel kaca gelap mengikuti warna foto"),
    EDITORIAL_CLEAN("editorial_clean", "Editorial Clean", "Tanpa panel, teks langsung di atas foto"),
    COMPACT_PRO("compact_pro", "Compact Pro", "Panel ringkas dengan tanda penagaya verified");

    companion object {
        val DEFAULT = MINIMAL_GLASS
        fun fromId(id: String?): GpsWatermarkStyle = values().firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Huruf watermark: Inter (sama dengan antarmuka). Dimuat sekali lalu dipakai pratinjau dan foto. */
object WatermarkFonts {
    @Volatile private var inter: Typeface? = null

    fun get(context: Context): Typeface {
        inter?.let { return it }
        val tf = try {
            ResourcesCompat.getFont(context.applicationContext, R.font.inter)
        } catch (e: Exception) {
            null
        } ?: Typeface.SANS_SERIF
        inter = tf
        return tf
    }
}

object WatermarkUtils {

    /** Panggilan lama: bingkai dengan gaya bawaan. */
    fun applyWatermark(
        context: Context,
        inputBitmap: Bitmap,
        selectedLogoIds: List<Int> = emptyList(),
        showDate: Boolean = true,
        showTime: Boolean = true,
        showLocation: Boolean = true,
        location: Location? = null,
        profileImageUri: android.net.Uri? = null,
        showLogoBackground: Boolean = false,
        logoScale: Float = 1.0f
    ): Bitmap {
        return applyGpsWatermark(
            context = context,
            inputBitmap = inputBitmap,
            style = GpsWatermarkStyle.DEFAULT,
            showDate = showDate,
            showTime = showTime,
            showLocation = showLocation,
            showMap = true,
            locationDetails = location?.let { loc ->
                val lat = loc.latitude
                val lon = loc.longitude
                GpsLocationDetails(
                    latitude = lat,
                    longitude = lon,
                    altitude = loc.altitude,
                    accuracy = loc.accuracy,
                    ddCoordinates = String.format(Locale.US, "%.6f°, %.6f°", lat, lon),
                    dmsCoordinates = GpsLocationHelper.formatDms(lat, lon),
                    fullAddress = getLocationString(context, loc),
                    timezone = GpsLocationHelper.detectIndonesianTimezone(lon),
                    hasFix = true
                )
            },
            customNote = null
        )
    }

    /** Koordinat bergaya Timemark, misalnya "Koordinat: 8.024943°S, 111.703148°E". */
    fun formatTimemarkCoordinates(lat: Double, lon: Double): String {
        if (lat == 0.0 && lon == 0.0) return "Koordinat: Mencari sinyal GPS..."
        val latDir = if (lat < 0) "S" else "N"
        val lonDir = if (lon < 0) "W" else "E"
        return String.format(Locale.US, "Koordinat: %.6f°%s, %.6f°%s", kotlin.math.abs(lat), latDir, kotlin.math.abs(lon), lonDir)
    }

    /** Isi watermark. Dipakai bersama oleh pratinjau kamera dan hasil jepretan. */
    data class TimemarkContent(
        val timeString: String?,
        val dateString: String?,
        val dayString: String?,
        val addressString: String?,
        val coordString: String?,
        val customNote: String?,
        val mapBitmap: Bitmap?
    )

    /**
     * Susun isi watermark dari pengaturan kamera. Pratinjau dan hasil jepretan WAJIB memakai fungsi ini
     * dengan data yang sama agar hasilnya identik.
     */
    fun buildTimemarkContent(
        locationDetails: GpsLocationDetails?,
        timeMillis: Long,
        showDate: Boolean,
        showTime: Boolean,
        showLocation: Boolean,
        showMap: Boolean,
        customNote: String?
    ): TimemarkContent {
        val now = Date(timeMillis)
        val idLocale = Locale("id", "ID")
        val hasFix = locationDetails != null && (locationDetails.latitude != 0.0 || locationDetails.longitude != 0.0)
        return TimemarkContent(
            timeString = if (showTime) SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) else null,
            dateString = if (showDate) SimpleDateFormat("d MMMM yyyy", idLocale).format(now) else null,
            dayString = if (showDate) SimpleDateFormat("EEEE", idLocale).format(now).replaceFirstChar { it.uppercase() } else null,
            addressString = if (showLocation) {
                locationDetails?.fullAddress?.takeIf { it.isNotBlank() }
                    ?: locationDetails?.ddCoordinates?.takeIf { hasFix && it.isNotBlank() }
                    ?: "Mencari sinyal GPS..."
            } else null,
            coordString = if (showLocation) {
                if (hasFix) formatTimemarkCoordinates(locationDetails!!.latitude, locationDetails.longitude)
                else "Koordinat: Mencari sinyal GPS..."
            } else null,
            customNote = customNote?.takeIf { it.isNotBlank() },
            mapBitmap = if (showMap) {
                locationDetails?.mapBitmap ?: GpsMapHelper.createProceduralMap(
                    locationDetails?.latitude ?: 0.0,
                    locationDetails?.longitude ?: 0.0,
                    256,
                    locationDetails?.headingDegrees ?: 0f
                )
            } else null
        )
    }

    fun applyGpsWatermark(
        context: Context,
        inputBitmap: Bitmap,
        style: GpsWatermarkStyle = GpsWatermarkStyle.DEFAULT,
        showDate: Boolean = true,
        showHijriDate: Boolean = true,
        showTime: Boolean = true,
        showLocation: Boolean = true,
        showMap: Boolean = true,
        locationDetails: GpsLocationDetails? = null,
        customNote: String? = null,
        showAltitude: Boolean = true,
        showAccuracy: Boolean = true,
        timeMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        // Warna foto dibiarkan asli agar sama dengan yang terlihat di pratinjau
        val resultBitmap = inputBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(resultBitmap)
        val content = buildTimemarkContent(
            locationDetails = locationDetails,
            timeMillis = timeMillis,
            showDate = showDate,
            showTime = showTime,
            showLocation = showLocation,
            showMap = showMap,
            customNote = customNote
        )
        val scene = if (style == GpsWatermarkStyle.MINIMAL_GLASS) WatermarkGlass.scene(resultBitmap) else null
        drawTimemark(canvas, resultBitmap.width, resultBitmap.height, content, style, WatermarkFonts.get(context), scene)
        return resultBitmap
    }

    /** Warna aksen garis pemisah, garis tepi info, dan tanda verified. */
    private val ACCENT = Color.rgb(8, 158, 164)

    /** Tinggi peta mini terkecil (satuan u) agar tetap terbaca bila teksnya sangat sedikit. */
    private const val MAP_MIN_HEIGHT = 96f

    /**
     * Gambar watermark pada kanvas berukuran [width] x [height] (pratinjau maupun foto) dan kembalikan
     * batas areanya. Semua ukuran memakai satuan u = lebar/485, diukur dari desain acuan, sehingga tampilan
     * sama di semua resolusi. Elemen yang tidak ada (jam, tanggal, lokasi, catatan, peta) tidak digambar
     * dan susunannya merapat. [scene] adalah latar kaca Minimal Glass: isi foto, atau pratinjau kamera saat ini.
     */
    fun drawTimemark(
        canvas: Canvas,
        width: Int,
        height: Int,
        content: TimemarkContent,
        style: GpsWatermarkStyle = GpsWatermarkStyle.DEFAULT,
        typeface: Typeface = Typeface.SANS_SERIF,
        scene: GlassScene? = null
    ): RectF {
        // Foto lanskap: bingkai di kiri bawah selebar tinggi foto, jadi ukuran hurufnya sama seperti foto tegak
        // dan bingkai tidak menutupi separuh gambar.
        val W = minOf(width, height).toFloat()
        val H = height.toFloat()
        val u = W / 485f
        val glass = style == GpsWatermarkStyle.MINIMAL_GLASS
        val compact = style == GpsWatermarkStyle.COMPACT_PRO
        val hasPanel = style != GpsWatermarkStyle.EDITORIAL_CLEAN

        // Tanpa panel, teks butuh bayangan lembut agar tetap terbaca di foto yang terang
        fun paint(size: Float, weight: Int, color: Int = Color.WHITE) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
            linearTextSafe()
            try { fontVariationSettings = "'wght' $weight" } catch (e: Exception) { }
            if (!hasPanel) setShadowLayer(3.2f * u, 0f, 0.8f * u, Color.argb(150, 0, 0, 0))
            else if (glass) setShadowLayer(2.6f * u, 0f, 0.4f * u, Color.argb(56, 0, 0, 0))
        }
        fun line(color: Int, stroke: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.FILL
            strokeWidth = stroke
            if (!hasPanel) setShadowLayer(2.4f * u, 0f, 0.6f * u, Color.argb(130, 0, 0, 0))
        }

        // Di atas kaca yang mengikuti warna foto, garis aksen putih selalu serasi
        val accent = if (glass) Color.argb(230, 255, 255, 255) else ACCENT
        val timePaint = paint(if (compact) 25.5f * u else 43f * u, 600)
        val datePaint = paint(15f * u, 500)
        val addressPaint = paint(15f * u, 500)
        val infoPaint = paint(14.6f * u, 500)
        val verifiedPaint = paint(15f * u, 500)
        fun cap(p: Paint) = p.textSize * 0.727f // tinggi huruf kapital dan angka Inter

        // Peta: posisinya sama di ketiga gaya. Ini ukuran terbesarnya; disesuaikan dengan tinggi teks di akhir.
        val map = content.mapBitmap
        val mapRect = RectF(W - 26f * u - 124f * u, H - 33.5f * u - 145f * u, W - 26f * u, H - 33.5f * u)
        val panelInset = 14f * u
        val left = when (style) {
            GpsWatermarkStyle.EDITORIAL_CLEAN -> 29f * u
            GpsWatermarkStyle.COMPACT_PRO -> 32f * u
            GpsWatermarkStyle.MINIMAL_GLASS -> 33f * u
        }
        val textRight = when {
            map != null -> mapRect.left - 20f * u
            hasPanel -> W - panelInset - 18f * u
            else -> W - 29f * u
        }
        val maxWidth = textRight - left

        // Susun dari bawah ke atas; gambar setelah tinggi panel diketahui
        val draws = mutableListOf<(Canvas) -> Unit>()
        var top = Float.MAX_VALUE
        // Garis dasar baris terbawah berikutnya (selisih kecil per gaya mengikuti desain acuan)
        var cursor = mapRect.bottom + when (style) {
            GpsWatermarkStyle.EDITORIAL_CLEAN -> 3f * u
            GpsWatermarkStyle.MINIMAL_GLASS -> -2.5f * u
            GpsWatermarkStyle.COMPACT_PRO -> 0f
        }

        if (compact) {
            val verifiedBase = cursor + 2f * u
            val dashY = verifiedBase - 3.5f * u
            draws += { c ->
                c.drawRect(left, dashY - 1f * u, left + 22f * u, dashY + 1f * u, line(ACCENT, 2f * u))
                c.drawText("penagaya verified", left + 28f * u, verifiedBase, verifiedPaint)
            }
            val sepY = verifiedBase - 19.5f * u
            draws += { c -> c.drawRect(left, sepY - 0.5f * u, textRight, sepY + 0.5f * u, line(Color.argb(46, 255, 255, 255), 1f * u)) }
            top = minOf(top, verifiedBase - cap(verifiedPaint))
            cursor = sepY - 12f * u
        }

        val infoPitch = if (compact) 19f * u else 18.5f * u
        val addressPitch = if (compact) 19f * u else 20f * u
        val infoToAddress = if (compact) 29.5f * u else 31f * u
        val toTime = if (compact) 28f * u else 32f * u

        // Koordinat & catatan dengan garis aksen di kiri
        val infoTextX = left + 10.5f * u
        val noteLines = content.customNote?.let { note ->
            val wrapped = wrapText("Catatan: $note", infoPaint, textRight - infoTextX)
            if (wrapped.size > 2) listOf(wrapped[0], ellipsize(wrapped.drop(1).joinToString(" "), infoPaint, textRight - infoTextX))
            else wrapped
        }.orEmpty()
        val infoLines = listOfNotNull(content.coordString) + noteLines
        if (infoLines.isNotEmpty()) {
            val textX = infoTextX
            val firstBase = cursor - infoPitch * (infoLines.size - 1)
            val lastBase = cursor
            val barTop = firstBase - cap(infoPaint) - 1f * u
            draws += { c ->
                c.drawRect(left - 0.5f * u, barTop, left + 1.5f * u, lastBase, line(accent, 2f * u))
                infoLines.forEachIndexed { i, text ->
                    c.drawText(ellipsize(text, infoPaint, textRight - textX), textX, firstBase + infoPitch * i, infoPaint)
                }
            }
            top = minOf(top, barTop)
            cursor = firstBase - infoToAddress
        }

        // Alamat lengkap (maks. 3 baris)
        val address = content.addressString
        if (!address.isNullOrBlank()) {
            val wrapped = wrapText(address, addressPaint, maxWidth)
            val lines = if (wrapped.size > 4) {
                wrapped.take(3) + ellipsize(wrapped.drop(3).joinToString(" "), addressPaint, maxWidth)
            } else wrapped
            val firstBase = cursor - addressPitch * (lines.size - 1)
            draws += { c -> lines.forEachIndexed { i, text -> c.drawText(text, left, firstBase + addressPitch * i, addressPaint) } }
            top = minOf(top, firstBase - cap(addressPaint))
            cursor = firstBase - toTime
        }

        // Jam besar, garis pemisah, tanggal dan hari
        val time = content.timeString?.takeIf { it.isNotBlank() }
        val date = content.dateString?.takeIf { it.isNotBlank() }
        val day = content.dayString?.takeIf { it.isNotBlank() }
        if (time != null || date != null) {
            val timeBase = cursor
            var dateX = left
            if (time != null) {
                val timeTop = timeBase - cap(timePaint)
                val dividerX = left + timePaint.measureText(time) + (if (compact) 13f else 14.5f) * u
                draws += { c -> c.drawText(time, left, timeBase, timePaint) }
                if (date != null) {
                    val dTop = timeTop - (if (compact) 0f else 2f) * u
                    draws += { c -> c.drawRect(dividerX - 1f * u, dTop, dividerX + 1f * u, timeBase + 1f * u, line(accent, 2f * u)) }
                    dateX = dividerX + 11f * u
                    top = minOf(top, dTop)
                }
                top = minOf(top, timeTop)
            }
            // Baris tanggal sejajar bagian atas peta, jadi boleh lebih dekat ke peta. Bila tetap tidak muat
            // (jam berangka lebar seperti 08:20), huruf tanggal dikecilkan sedikit sebelum dipotong.
            val dateRight = if (map != null) mapRect.left - 8f * u else textRight
            fun fitDate(vararg texts: String) {
                val widest = texts.maxOf { datePaint.measureText(it) }
                val room = dateRight - dateX
                if (widest > room) datePaint.textSize = maxOf(datePaint.textSize * room / widest, 15f * u * 0.86f)
            }
            if (date != null) {
                if (compact) fitDate(listOfNotNull(date, day).joinToString(" ")) else fitDate(*listOfNotNull(date, day).toTypedArray())
                if (compact) {
                    val text = listOfNotNull(date, day).joinToString(" ")
                    val base = if (time != null) timeBase - (cap(timePaint) - cap(datePaint)) / 2f else timeBase
                    draws += { c -> c.drawText(ellipsize(text, datePaint, dateRight - dateX), dateX, base, datePaint) }
                    top = minOf(top, base - cap(datePaint))
                } else {
                    val dayBase = timeBase - 1f * u
                    val dateBase = if (day != null) dayBase - 20f * u else dayBase
                    draws += { c ->
                        c.drawText(ellipsize(date, datePaint, dateRight - dateX), dateX, dateBase, datePaint)
                        if (day != null) c.drawText(day, dateX, dayBase, datePaint)
                    }
                    top = minOf(top, dateBase - cap(datePaint))
                }
            }
        }

        if (map != null) {
            // Teks lebih pendek daripada peta (mis. tanpa catatan): peta mengecil sampai sejajar bagian atas teks,
            // supaya tidak ada ruang kosong di atas jam. Bentuknya dijaga mendekati persegi agar tulisan "Google" utuh.
            if (top != Float.MAX_VALUE && top > mapRect.top) {
                mapRect.top = minOf(top, mapRect.bottom - MAP_MIN_HEIGHT * u)
                mapRect.left = maxOf(mapRect.left, mapRect.right - mapRect.height() * 1.04f)
            }
            top = minOf(top, mapRect.top)
        }
        if (top == Float.MAX_VALUE) return RectF()

        // Panel latar
        val bounds = if (hasPanel) {
            RectF(panelInset, top - 16.5f * u, W - panelInset, H - 17f * u)
        } else {
            RectF(left - 4f * u, top - 4f * u, if (map != null) mapRect.right else textRight, H - 29f * u)
        }
        if (glass) {
            WatermarkGlass.draw(canvas, bounds, width, height, u, scene)
        } else if (hasPanel) {
            val radius = 14f * u
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(163, 36, 36, 36) }
            canvas.drawRoundRect(bounds, radius, radius, fill)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 1f * u
                color = Color.argb(18, 255, 255, 255)
            }
            val half = border.strokeWidth / 2f
            canvas.drawRoundRect(RectF(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half), radius, radius, border)
        }

        if (map != null) drawMap(canvas, map, mapRect, u, hasPanel, (if (glass) WatermarkGlass.MAP_RADIUS else 8f) * u)
        draws.forEach { it(canvas) }
        return bounds
    }

    /** Peta mini: dipotong di tengah (tidak gepeng), sudut membulat, bingkai putih tipis. */
    private fun drawMap(canvas: Canvas, map: Bitmap, dst: RectF, u: Float, hasPanel: Boolean, r: Float) {
        if (!hasPanel) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(1, 0, 0, 0)
                setShadowLayer(5f * u, 0f, 1.5f * u, Color.argb(120, 0, 0, 0))
            }
            canvas.drawRoundRect(dst, r, r, shadow)
        }
        val path = Path().apply { addRoundRect(dst, r, r, Path.Direction.CW) }
        val srcAspect = map.width.toFloat() / map.height
        val dstAspect = dst.width() / dst.height()
        val src = if (srcAspect > dstAspect) {
            val w = (map.height * dstAspect).toInt()
            val x = (map.width - w) / 2
            Rect(x, 0, x + w, map.height)
        } else {
            val h = (map.width / dstAspect).toInt()
            val y = (map.height - h) / 2
            Rect(0, y, map.width, y + h)
        }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(map, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        canvas.restore()
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * u
        }
        val h = border.strokeWidth / 2f
        canvas.drawRoundRect(RectF(dst.left + h, dst.top + h, dst.right - h, dst.bottom - h), r - h, r - h, border)
    }

    /**
     * Matikan "hinting" huruf agar lebar teks persis sebanding dengan ukurannya. Tanpa ini teks di
     * pratinjau (resolusi layar) dan di foto (resolusi penuh) bisa berbeda lebar beberapa piksel.
     */
    private fun Paint.linearTextSafe() {
        isLinearText = true
        isSubpixelText = true
        if (android.os.Build.VERSION.SDK_INT >= 29) hinting = Paint.HINTING_OFF
    }

    /** Potong teks dengan "…" bila lebih lebar dari [maxWidth]. */
    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 0 && paint.measureText(text, 0, end) + paint.measureText("…") > maxWidth) end--
        return text.substring(0, end).trimEnd() + "…"
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (maxWidth <= 0f) return listOf(text)
        val result = mutableListOf<String>()
        val paragraphs = text.split("\n")
        for (paragraph in paragraphs) {
            val words = paragraph.split(" ")
            var currentLine = StringBuilder()

            for (word in words) {
                if (word.isEmpty()) continue
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (paint.measureText(testLine) <= maxWidth) {
                    currentLine = StringBuilder(testLine)
                } else {
                    if (currentLine.isNotEmpty()) {
                        result.add(currentLine.toString())
                        currentLine = StringBuilder()
                    }
                    if (paint.measureText(word) > maxWidth) {
                        var subWord = StringBuilder()
                        for (ch in word) {
                            if (paint.measureText(subWord.toString() + ch) <= maxWidth) {
                                subWord.append(ch)
                            } else {
                                if (subWord.isNotEmpty()) {
                                    result.add(subWord.toString())
                                }
                                subWord = StringBuilder(ch.toString())
                            }
                        }
                        if (subWord.isNotEmpty()) {
                            currentLine = subWord
                        }
                    } else {
                        currentLine = StringBuilder(word)
                    }
                }
            }
            if (currentLine.isNotEmpty()) {
                result.add(currentLine.toString())
            }
        }
        return if (result.isEmpty()) listOf(text) else result
    }

    private fun getLocationString(context: Context, location: Location): String {
        return try {
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                RtRw.format(
                    listOf(
                        RtRw.street(address), address.subLocality.orEmpty(),
                        address.locality?.replace("Kecamatan", "Kec.").orEmpty(),
                        address.subAdminArea?.replace("Kabupaten", "Kab.").orEmpty()
                    ),
                    RtRw.extract(address), address.getAddressLine(0).orEmpty()
                ).ifEmpty { "${location.latitude}, ${location.longitude}" }
            } else {
                "${location.latitude}, ${location.longitude}"
            }
        } catch (e: Exception) {
            "${location.latitude}, ${location.longitude}"
        }
    }

    fun getHijriDate(timeMillis: Long = System.currentTimeMillis()): String {
        return try {
            val instant = java.time.Instant.ofEpochMilli(timeMillis)
            val zoneId = java.time.ZoneId.systemDefault()
            val localDate = instant.atZone(zoneId).toLocalDate()
            // Mengikuti kalender LF PBNU (sama dengan tampilan kalender di aplikasi)
            val h = CalendarUtils.hijriFor(localDate)
            val monthNames = arrayOf(
                "Muharram", "Safar", "Rabi'ul Awwal", "Rabi'ul Akhir",
                "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
                "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
            )
            "${h.day} ${monthNames[(h.month - 1).coerceIn(0, 11)]} ${h.year} H"
        } catch (e: Exception) {
            ""
        }
    }
}
