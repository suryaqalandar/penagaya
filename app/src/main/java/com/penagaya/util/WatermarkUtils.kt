package com.penagaya.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.location.Geocoder
import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class GpsWatermarkStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconEmoji: String
) {
    TIMEMARK_PENAGAYA("timemark_penagaya", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸"),
    TIMEMARK_CLASSIC("timemark_classic", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸"),
    MODERN_CARD("modern_card", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸"),
    GPS_MAP_INSPECTOR("gps_map_inspector", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸"),
    OFFICIAL_BADGE("official_badge", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸"),
    MINIMAL_ELEGANT("minimal_elegant", "Timemark Penagaya", "Format resmi Timemark Penagaya GPS", "📸")
}

object WatermarkUtils {

    /**
     * Backward-compatible overload for legacy calls
     */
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
            style = GpsWatermarkStyle.TIMEMARK_CLASSIC,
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
            customNote = null,
            showAltitude = true,
            showAccuracy = true
        )
    }

    /**
     * Enhanced high-accuracy GPS Watermark engine with Live Maps & Clean Layouts
     */
    /**
     * Format koordinat persis sesuai gaya Timemark GPS pada referensi (misal: 8.024895°S, 111.703068°E)
     */
    fun formatTimemarkCoordinates(lat: Double, lon: Double): String {
        if (lat == 0.0 && lon == 0.0) return "Koordinat: Mencari sinyal GPS..."
        val latDir = if (lat < 0) "S" else "N"
        val lonDir = if (lon < 0) "W" else "E"
        val absLat = kotlin.math.abs(lat)
        val absLon = kotlin.math.abs(lon)
        return String.format(Locale.US, "Koordinat: %.6f°%s, %.6f°%s", absLat, latDir, absLon, lonDir)
    }

    /**
     * Enhanced high-accuracy GPS Watermark engine with Live Maps & Clean Layouts
     * Mengikuti 100% gaya foto referensi pengguna (Timemark Penagaya).
     */
    /** Isi watermark Timemark Penagaya. Dipakai bersama oleh pratinjau kamera dan hasil jepretan. */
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

    /** Gambar watermark Timemark pada kanvas berukuran [width] x [height] (pratinjau maupun foto). */
    fun drawTimemark(canvas: Canvas, width: Int, height: Int, content: TimemarkContent) {
        drawPenagayaTimemarkWatermark(canvas, width, height, content)
    }

    fun applyGpsWatermark(
        context: Context,
        inputBitmap: Bitmap,
        style: GpsWatermarkStyle = GpsWatermarkStyle.TIMEMARK_PENAGAYA,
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
        // Warna foto dibiarkan asli (tanpa color grading) agar sama dengan yang terlihat di pratinjau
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
        drawPenagayaTimemarkWatermark(canvas, resultBitmap.width, resultBitmap.height, content)
        return resultBitmap
    }

    /**
     * Render watermark Timemark Penagaya. Semua ukuran (termasuk bayangan teks) proporsional terhadap
     * lebar gambar, sehingga pratinjau di layar dan foto beresolusi penuh tampil identik.
     * Elemen yang dimatikan benar-benar tidak digambar.
     */
    private fun drawPenagayaTimemarkWatermark(
        canvas: Canvas,
        width: Int,
        height: Int,
        content: TimemarkContent
    ) {
        val W = width.toFloat()
        val H = height.toFloat()
        val k = W / 1080f // skala bayangan teks relatif terhadap lebar 1080 px

        val leftMargin = W * 0.045f
        val rightMargin = W * 0.045f
        val bottomMargin = H * 0.042f
        val mapBottom = H - bottomMargin

        // 1. Teks Verifikasi Vertikal di Tepi Kanan ("penagaya verified")
        val vertPaint = Paint().apply {
            color = Color.argb(195, 255, 255, 255)
            textSize = W * 0.0155f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
            linearTextSafe()
            textAlign = Paint.Align.CENTER
            setShadowLayer(2f * k, 1f * k, 1f * k, Color.argb(160, 0, 0, 0))
        }
        val vertX = W - (rightMargin * 0.38f)
        val vertY = mapBottom - (W * 0.17f)
        canvas.save()
        canvas.rotate(-90f, vertX, vertY)
        canvas.drawText("penagaya verified", vertX, vertY, vertPaint)
        canvas.restore()

        // 2. Peta Mini di Pojok Kanan Bawah
        val mapWidth = W * 0.285f
        val mapHeight = mapWidth * 1.05f
        val mapRight = W - rightMargin - (W * 0.038f)
        val mapLeft = mapRight - mapWidth
        val mapTop = mapBottom - mapHeight
        val mapCornerRadius = W * 0.016f
        val mapBitmap = content.mapBitmap
        if (mapBitmap != null) {
            val dst = RectF(mapLeft, mapTop, mapRight, mapBottom)
            val mapPath = Path().apply { addRoundRect(dst, mapCornerRadius, mapCornerRadius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(mapPath)
            // Center-crop agar proporsi peta tidak gepeng
            val srcAspect = mapBitmap.width.toFloat() / mapBitmap.height
            val dstAspect = mapWidth / mapHeight
            val src = if (srcAspect > dstAspect) {
                val w = (mapBitmap.height * dstAspect).toInt()
                val x = (mapBitmap.width - w) / 2
                Rect(x, 0, x + w, mapBitmap.height)
            } else {
                val h = (mapBitmap.width / dstAspect).toInt()
                val y = (mapBitmap.height - h) / 2
                Rect(0, y, mapBitmap.width, y + h)
            }
            canvas.drawBitmap(mapBitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
            val borderPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = W * 0.0038f
                isAntiAlias = true
            }
            canvas.drawRoundRect(dst, mapCornerRadius, mapCornerRadius, borderPaint)
        }

        // 3. Kolom Konten di Sisi Kiri (disusun dari bawah ke atas)
        val contentRight = if (mapBitmap != null) mapLeft - (W * 0.032f) else W - rightMargin - (W * 0.038f)
        val contentLeft = leftMargin
        val contentWidth = contentRight - contentLeft
        var cursorBottom = mapBottom // batas bawah elemen berikutnya

        // A. Kapsul Koordinat & Catatan
        val infoLines = listOfNotNull(content.coordString, content.customNote?.let { "Catatan: $it" })
        if (infoLines.isNotEmpty()) {
            val infoFontSize = W * 0.024f
            val infoLineSpacing = W * 0.008f
            val infoPadX = W * 0.022f
            val infoPadY = W * 0.016f
            val infoHeight = (infoFontSize * infoLines.size) + (infoLineSpacing * (infoLines.size - 1)) + (infoPadY * 2f)
            val infoTop = cursorBottom - infoHeight
            val infoBgPaint = Paint().apply {
                color = Color.argb(125, 15, 23, 42)
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val infoCornerR = W * 0.012f
            canvas.drawRoundRect(RectF(contentLeft, infoTop, contentRight, cursorBottom), infoCornerR, infoCornerR, infoBgPaint)
            val infoTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = infoFontSize
                isAntiAlias = true
                linearTextSafe()
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                setShadowLayer(3f * k, 1f * k, 1f * k, Color.argb(220, 0, 0, 0))
            }
            val maxTextWidth = contentWidth - infoPadX * 2f
            infoLines.forEachIndexed { i, line ->
                val fitted = ellipsize(line, infoTextPaint, maxTextWidth)
                val baseline = infoTop + infoPadY + infoFontSize * (i + 1) + infoLineSpacing * i - infoFontSize * 0.15f
                canvas.drawText(fitted, contentLeft + infoPadX, baseline, infoTextPaint)
            }
            cursorBottom = infoTop - (W * 0.018f)
        }

        // B. Alamat Lengkap (maks. 3 baris)
        val addressFontSize = W * 0.028f
        val addressLineHeight = W * 0.037f
        val address = content.addressString
        var timeBaseline = cursorBottom
        if (!address.isNullOrBlank()) {
            val addressPaint = Paint().apply {
                color = Color.WHITE
                textSize = addressFontSize
                isAntiAlias = true
                linearTextSafe()
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                setShadowLayer(4f * k, 1.2f * k, 1.5f * k, Color.argb(230, 0, 0, 0))
            }
            val wrapped = wrapText(address, addressPaint, contentWidth)
            val addressLines = if (wrapped.size > 3) {
                wrapped.take(2) + ellipsize(wrapped.drop(2).joinToString(" "), addressPaint, contentWidth)
            } else wrapped
            val addressStartY = cursorBottom - (addressLines.size * addressLineHeight) + addressFontSize
            addressLines.forEachIndexed { idx, line ->
                canvas.drawText(line, contentLeft, addressStartY + (idx * addressLineHeight), addressPaint)
            }
            timeBaseline = addressStartY - addressFontSize - (W * 0.02f)
        }

        // C. Jam Besar + Garis Pemisah Emas + Tanggal & Hari
        val timeString = content.timeString
        val hasDate = !content.dateString.isNullOrBlank()
        var dateX = contentLeft
        if (!timeString.isNullOrBlank()) {
            val timePaint = Paint().apply {
                color = Color.WHITE
                textSize = W * 0.088f
                isAntiAlias = true
                linearTextSafe()
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(6f * k, 1.5f * k, 2f * k, Color.argb(240, 0, 0, 0))
            }
            canvas.drawText(timeString, contentLeft, timeBaseline, timePaint)
            dateX = contentLeft + timePaint.measureText(timeString) + (W * 0.016f)
        }
        if (hasDate) {
            val dateBlockHeight = W * 0.065f
            val dateBlockTop = timeBaseline - dateBlockHeight - (W * 0.005f)
            if (!timeString.isNullOrBlank()) {
                val dividerPaint = Paint().apply {
                    color = Color.rgb(245, 158, 11) // Amber 500
                    strokeWidth = W * 0.0038f
                    style = Paint.Style.STROKE
                    isAntiAlias = true
                    setShadowLayer(3f * k, 1f * k, 1f * k, Color.argb(180, 0, 0, 0))
                }
                canvas.drawLine(dateX, dateBlockTop, dateX, timeBaseline - (W * 0.004f), dividerPaint)
                dateX += W * 0.016f
            }
            val dateFontSize = W * 0.027f
            val datePaint = Paint().apply {
                color = Color.WHITE
                textSize = dateFontSize
                isAntiAlias = true
                linearTextSafe()
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(4f * k, 1.2f * k, 1.5f * k, Color.argb(230, 0, 0, 0))
            }
            canvas.drawText(content.dateString!!, dateX, dateBlockTop + dateFontSize, datePaint)
            content.dayString?.let {
                canvas.drawText(it, dateX, dateBlockTop + (dateFontSize * 2f) + (W * 0.006f), datePaint)
            }
        }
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

    // --- STYLE 1: TIMEMARK CLASSIC (Rapi, Sejajar, Card Plate Emerald Mewah) ---
    private fun drawTimemarkClassic(
        canvas: Canvas,
        width: Int,
        height: Int,
        refSize: Float,
        padding: Float,
        mapBitmap: Bitmap?,
        timeString: String?,
        dateString: String?,
        addressString: String?,
        ddCoords: String?,
        altString: String?,
        accString: String?,
        headingString: String? = null,
        customNote: String?
    ) {
        val cardMargin = padding * 0.65f
        val cardWidth = width - (cardMargin * 2f)
        val cardLeft = cardMargin
        val cardRight = cardLeft + cardWidth

        val padX = refSize * 0.022f
        val padY = refSize * 0.018f
        val rowGap = refSize * 0.0075f

        val fontTimeSize = refSize * 0.035f
        val fontBadgeSize = refSize * 0.0125f
        val fontDateSize = refSize * 0.0165f
        val fontAddressSize = refSize * 0.0155f
        val fontChipSize = refSize * 0.0135f
        val fontNoteSize = refSize * 0.0135f
        val fontFooterSize = refSize * 0.011f

        val timePaint = Paint().apply {
            color = Color.rgb(52, 211, 153) // Mint hero
            this.textSize = fontTimeSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(3f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val badgeTextPaint = Paint().apply {
            color = Color.rgb(110, 231, 183)
            this.textSize = fontBadgeSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        val datePaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            this.textSize = fontDateSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val addrPaint = Paint().apply {
            color = Color.rgb(255, 255, 255)
            this.textSize = fontAddressSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val chipPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            this.textSize = fontChipSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val noteTextPaint = Paint().apply {
            color = Color.rgb(253, 224, 71) // Bright warm gold
            this.textSize = fontNoteSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val footerPaint = Paint().apply {
            color = Color.argb(150, 148, 163, 184)
            this.textSize = fontFooterSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val mapSize = if (mapBitmap != null) refSize * 0.165f else 0f
        val mapX = cardLeft + padX
        val textStartX = if (mapSize > 0f) mapX + mapSize + (padX * 1.0f) else mapX
        val textAvailableW = cardRight - padX - textStartX

        // Wrap lines
        val badgeText = "● TERVERIFIKASI"
        val bW = badgeTextPaint.measureText(badgeText) + (refSize * 0.020f)
        val bH = fontBadgeSize * 1.85f
        val headerRowH = if (timeString != null) kotlin.math.max(fontTimeSize, bH) else 0f

        val wrappedDate = if (dateString != null) wrapText(dateString, datePaint, textAvailableW).take(1) else emptyList()
        val dateRowH = if (wrappedDate.isNotEmpty()) fontDateSize * 1.25f else 0f

        val wrappedAddr = if (addressString != null) wrapText("📍 $addressString", addrPaint, textAvailableW).take(2) else emptyList()
        val addrRowH = wrappedAddr.size * (fontAddressSize * 1.28f)

        val chips = listOfNotNull(
            ddCoords?.let { "🎯 $it" },
            altString?.let { "⛰️ $it" },
            accString?.let { "📡 $it" },
            headingString?.let { "🧭 $it" }
        )
        val teleLine = chips.joinToString("  •  ")
        val wrappedTele = if (teleLine.isNotBlank()) wrapText(teleLine, chipPaint, textAvailableW).take(1) else emptyList()
        val teleRowH = if (wrappedTele.isNotEmpty()) fontChipSize * 1.25f else 0f

        val hasNote = !customNote.isNullOrBlank()
        val notePillH = if (hasNote) fontNoteSize * 1.8f else 0f
        val noteRowH = notePillH

        val footerRowH = fontFooterSize * 1.2f

        // Calculate exact total content height
        var totalContentH = 0f
        var activeRows = 0
        if (headerRowH > 0f) { totalContentH += headerRowH; activeRows++ }
        if (dateRowH > 0f) { totalContentH += (if (activeRows > 0) rowGap else 0f) + dateRowH; activeRows++ }
        if (addrRowH > 0f) { totalContentH += (if (activeRows > 0) rowGap else 0f) + addrRowH; activeRows++ }
        if (teleRowH > 0f) { totalContentH += (if (activeRows > 0) rowGap else 0f) + teleRowH; activeRows++ }
        if (noteRowH > 0f) { totalContentH += (if (activeRows > 0) rowGap else 0f) + noteRowH; activeRows++ }
        if (footerRowH > 0f) { totalContentH += (if (activeRows > 0) rowGap else 0f) + footerRowH; activeRows++ }

        val cardHeight = kotlin.math.max(totalContentH + (padY * 2f), mapSize + (padY * 2f))
        val cardTop = height - cardMargin - cardHeight
        val cardBottom = cardTop + cardHeight

        // Draw Soft Protective Gradient beneath card
        drawProtectiveGradient(canvas, width, height, cardHeight + (padding * 2.0f))

        // Draw Frosted Card Plate
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val cornerR = refSize * 0.018f
        val bgPaint = Paint().apply {
            color = Color.argb(228, 15, 23, 42) // Dark Slate 900
            style = Paint.Style.FILL
            isAntiAlias = true
            setShadowLayer(refSize * 0.02f, 0f, refSize * 0.008f, Color.argb(180, 0, 0, 0))
        }
        val strokeW = refSize * 0.0018f
        val borderPaint = Paint().apply {
            color = Color.argb(60, 255, 255, 255) // Refined frosted border
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            isAntiAlias = true
        }
        canvas.drawRoundRect(cardRect, cornerR, cornerR, bgPaint)
        val borderRect = RectF(cardLeft + (strokeW / 2f), cardTop + (strokeW / 2f), cardRight - (strokeW / 2f), cardBottom - (strokeW / 2f))
        val borderR = kotlin.math.max(2f, cornerR - (strokeW / 2f))
        canvas.drawRoundRect(borderRect, borderR, borderR, borderPaint)

        // Draw Map Thumbnail on Left (Vertically Centered with frosted border)
        if (mapBitmap != null && mapSize > 0f) {
            val mapY = cardTop + ((cardHeight - mapSize) / 2f)
            drawMapThumbnail(
                canvas = canvas,
                mapBitmap = mapBitmap,
                left = mapX,
                top = mapY,
                size = mapSize,
                cornerRadius = mapSize * 0.12f,
                borderColor = Color.argb(80, 255, 255, 255)
            )
        }

        // Draw Content Block on Right (Vertically Centered inside card)
        var curY = cardTop + ((cardHeight - totalContentH) / 2f)

        // 1. Header: Time & Verified Badge perfectly vertically centered on the same centerline
        if (headerRowH > 0f && timeString != null) {
            val rowCenterY = curY + (headerRowH / 2f)

            // Draw Time
            val timeFontMetrics = timePaint.fontMetrics
            val timeBaseline = rowCenterY - (timeFontMetrics.ascent + timeFontMetrics.descent) / 2f
            canvas.drawText(timeString, textStartX, timeBaseline, timePaint)

            // Draw Verified Badge
            val bX = cardRight - padX - bW
            val bY = rowCenterY - (bH / 2f)
            val bRect = RectF(bX, bY, bX + bW, bY + bH)
            val pillBg = Paint().apply {
                color = Color.argb(45, 16, 185, 129)
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val pillBorder = Paint().apply {
                color = Color.argb(180, 16, 185, 129)
                style = Paint.Style.STROKE
                strokeWidth = refSize * 0.0016f
                isAntiAlias = true
            }
            canvas.drawRoundRect(bRect, bH / 2f, bH / 2f, pillBg)
            canvas.drawRoundRect(bRect, bH / 2f, bH / 2f, pillBorder)

            val badgeFontMetrics = badgeTextPaint.fontMetrics
            val badgeBaseline = rowCenterY - (badgeFontMetrics.ascent + badgeFontMetrics.descent) / 2f
            val badgeX = bX + (bW - badgeTextPaint.measureText(badgeText)) / 2f
            canvas.drawText(badgeText, badgeX, badgeBaseline, badgeTextPaint)

            curY += headerRowH + rowGap
        }

        // 2. Date Row
        for (line in wrappedDate) {
            val dateBaseline = curY + fontDateSize * 0.88f
            canvas.drawText(line, textStartX, dateBaseline, datePaint)
            curY += fontDateSize * 1.25f
        }
        if (wrappedDate.isNotEmpty()) curY += rowGap

        // 3. Address Lines
        for (line in wrappedAddr) {
            val addrBaseline = curY + fontAddressSize * 0.88f
            canvas.drawText(line, textStartX, addrBaseline, addrPaint)
            curY += fontAddressSize * 1.28f
        }
        if (wrappedAddr.isNotEmpty()) curY += rowGap

        // 4. Telemetry Line (Coordinates, Elevation, Accuracy)
        for (line in wrappedTele) {
            val teleBaseline = curY + fontChipSize * 0.88f
            canvas.drawText(line, textStartX, teleBaseline, chipPaint)
            curY += fontChipSize * 1.25f
        }
        if (wrappedTele.isNotEmpty()) curY += rowGap

        // 5. Kegiatan / Agenda Row (Sleek Pill Container)
        if (hasNote && !customNote.isNullOrBlank()) {
            val noteText = "📋 Kegiatan: $customNote"
            val noteTextW = noteTextPaint.measureText(noteText)
            val pillW = kotlin.math.min(noteTextW + (fontNoteSize * 1.6f), textAvailableW)
            val pillRect = RectF(textStartX, curY, textStartX + pillW, curY + notePillH)
            val noteBg = Paint().apply {
                color = Color.argb(40, 245, 158, 11) // Warm amber glow
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val noteBorder = Paint().apply {
                color = Color.argb(120, 245, 158, 11)
                style = Paint.Style.STROKE
                strokeWidth = refSize * 0.0015f
                isAntiAlias = true
            }
            val pillR = notePillH * 0.35f
            canvas.drawRoundRect(pillRect, pillR, pillR, noteBg)
            canvas.drawRoundRect(pillRect, pillR, pillR, noteBorder)

            val noteFontMetrics = noteTextPaint.fontMetrics
            val noteBaseline = curY + (notePillH / 2f) - (noteFontMetrics.ascent + noteFontMetrics.descent) / 2f

            canvas.save()
            canvas.clipRect(pillRect)
            canvas.drawText(noteText, textStartX + (fontNoteSize * 0.8f), noteBaseline, noteTextPaint)
            canvas.restore()

            curY += notePillH + rowGap
        }

        // 6. Subtle footer watermark inside card
        val footerBaseline = curY + fontFooterSize * 0.88f
        canvas.drawText("Penagaya GPS • Presensi & Dokumentasi Lapangan", textStartX, footerBaseline, footerPaint)
    }

    // --- STYLE 2: MODERN CARD (Frosted Glass Panel Bersih & Teratur) ---
    private fun drawModernCard(
        canvas: Canvas,
        width: Int,
        height: Int,
        refSize: Float,
        padding: Float,
        mapBitmap: Bitmap?,
        timeString: String?,
        dateString: String?,
        addressString: String?,
        ddCoords: String?,
        altString: String?,
        accString: String?,
        headingString: String? = null,
        customNote: String?
    ) {
        val cardMargin = padding * 0.7f
        val cardWidth = width - (cardMargin * 2)

        val fontHeaderSize = refSize * 0.0175f
        val fontTimeSize = refSize * 0.034f
        val fontTextSize = refSize * 0.0175f
        val fontChipSize = refSize * 0.015f
        val fontFooterSize = refSize * 0.0115f

        val normalPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            this.textSize = fontTextSize
            isAntiAlias = true
            typeface = Typeface.DEFAULT
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val datePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            this.textSize = fontTextSize * 1.02f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val notePaint = Paint().apply {
            color = Color.rgb(254, 240, 138)
            this.textSize = fontTextSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        val footerPaint = Paint().apply {
            color = Color.argb(130, 148, 163, 184)
            this.textSize = fontFooterSize
            isAntiAlias = true
            typeface = Typeface.DEFAULT
        }

        val mapSize = if (mapBitmap != null) refSize * 0.175f else 0f
        val contentAvailableW = cardWidth - (padding * 1.5f) - (if (mapSize > 0) mapSize + (padding * 0.65f) else 0f)

        val wrappedDate = if (dateString != null) wrapText(dateString, datePaint, contentAvailableW).take(1) else emptyList()
        val wrappedAddr = if (addressString != null) wrapText("📍 $addressString", normalPaint, contentAvailableW).take(2) else emptyList()
        val wrappedNote = if (!customNote.isNullOrBlank()) wrapText("🎯 Agenda: $customNote", notePaint, contentAvailableW).take(2) else emptyList()

        val chips = listOfNotNull(
            ddCoords?.let { "📌 $it" },
            altString?.let { "⛰️ $it" },
            accString?.let { "🎯 $it" },
            headingString?.let { "🧭 $it" }
        )

        val chipPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            this.textSize = fontChipSize
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }
        val chipBgPaint = Paint().apply {
            color = Color.argb(140, 30, 41, 59)
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        // Measure chip rows
        var chipRowsCount = 0
        if (chips.isNotEmpty()) {
            chipRowsCount = 1
            var testX = 0f
            for (chip in chips) {
                val textW = chipPaint.measureText(chip) + 16f
                if (testX > 0 && testX + textW > contentAvailableW) {
                    chipRowsCount++
                    testX = textW + 10f
                } else {
                    testX += textW + 10f
                }
            }
        }

        val textLinesCount = (if (timeString != null) 1 else 0) + wrappedDate.size + wrappedAddr.size + wrappedNote.size
        val baseCardH = (fontHeaderSize * 1.8f) + (textLinesCount * fontTextSize * 1.35f) + (chipRowsCount * fontChipSize * 2.0f) + (padding * 1.1f)
        val cardHeight = kotlin.math.max(baseCardH, mapSize + (padding * 1.35f))

        val cardLeft = cardMargin
        val cardTop = height - cardMargin - cardHeight
        val cardRight = cardLeft + cardWidth
        val cardBottom = cardTop + cardHeight

        // Protective Gradient
        drawProtectiveGradient(canvas, width, height, cardHeight + (padding * 2.0f))

        // Frosted Glass Card Background
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val bgPaint = Paint().apply {
            color = Color.argb(215, 15, 23, 42) // Dark translucent slate
            isAntiAlias = true
            style = Paint.Style.FILL
            setShadowLayer(refSize * 0.02f, 0f, refSize * 0.008f, Color.argb(180, 0, 0, 0))
        }
        val strokeW = refSize * 0.0022f
        val borderPaint = Paint().apply {
            color = Color.argb(60, 255, 255, 255) // Frosted stroke
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            isAntiAlias = true
        }
        val cornerR = refSize * 0.022f
        canvas.drawRoundRect(cardRect, cornerR, cornerR, bgPaint)
        val borderRect = RectF(cardLeft + (strokeW / 2f), cardTop + (strokeW / 2f), cardRight - (strokeW / 2f), cardBottom - (strokeW / 2f))
        val borderR = kotlin.math.max(2f, cornerR - (strokeW / 2f))
        canvas.drawRoundRect(borderRect, borderR, borderR, borderPaint)

        // Draw Map on left inside card
        var curX = cardLeft + (padding * 0.65f)
        if (mapBitmap != null) {
            val mapY = cardTop + ((cardHeight - mapSize) / 2f)
            drawMapThumbnail(canvas, mapBitmap, curX, mapY, mapSize, cornerRadius = 14f, borderColor = Color.argb(180, 56, 189, 248))
            curX += mapSize + (padding * 0.65f)
        }

        var curY = cardTop + (padding * 0.55f)

        // Header Row: [📍 LOKASI GPS TERVERIFIKASI] and [TIME]
        val badgePaint = Paint().apply {
            color = Color.rgb(56, 189, 248)
            this.textSize = fontHeaderSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("📍 LOKASI GPS TERVERIFIKASI", curX, curY + fontHeaderSize, badgePaint)

        if (timeString != null) {
            val timePaint = Paint().apply {
                color = Color.WHITE
                this.textSize = fontTimeSize
                typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
                setShadowLayer(3f, 1f, 1f, Color.argb(160, 0, 0, 0))
            }
            canvas.drawText(timeString, cardRight - (padding * 0.65f), curY + fontHeaderSize + 2f, timePaint)
        }

        curY += fontHeaderSize * 1.8f

        // Date Lines
        for (line in wrappedDate) {
            canvas.drawText(line, curX, curY, datePaint)
            curY += fontTextSize * 1.35f
        }

        // Address Lines
        for (line in wrappedAddr) {
            canvas.drawText(line, curX, curY, normalPaint)
            curY += fontTextSize * 1.3f
        }

        // Custom Note (Wrapped)
        for (line in wrappedNote) {
            canvas.drawText(line, curX, curY, notePaint)
            curY += fontTextSize * 1.35f
        }

        // Telemetry Chips (With auto multi-row wrapping)
        if (chips.isNotEmpty()) {
            var chipX = curX
            var chipY = curY + (fontChipSize * 0.3f)
            for (chip in chips) {
                val textW = chipPaint.measureText(chip)
                val fullChipW = textW + 18f
                if (chipX > curX && chipX + fullChipW > cardRight - (padding * 0.5f)) {
                    chipX = curX
                    chipY += fontChipSize * 1.8f
                }
                val chipRect = RectF(chipX, chipY - fontChipSize - 5f, chipX + fullChipW, chipY + 5f)
                canvas.drawRoundRect(chipRect, 8f, 8f, chipBgPaint)
                canvas.drawText(chip, chipX + 9f, chipY, chipPaint)
                chipX += fullChipW + 8f
            }
        }
    }

    // --- STYLE 3: GPS MAP INSPECTOR (Field Camera Modern Tactical HUD) ---
    private fun drawGpsMapInspector(
        canvas: Canvas,
        width: Int,
        height: Int,
        refSize: Float,
        padding: Float,
        mapBitmap: Bitmap?,
        timeString: String?,
        dateString: String?,
        addressString: String?,
        ddCoords: String?,
        altString: String?,
        accString: String?,
        headingString: String? = null,
        customNote: String?
    ) {
        val boxMargin = padding * 0.7f
        val boxWidth = width - (boxMargin * 2)
        val fontTextSize = refSize * 0.0175f
        val fontHeaderSize = refSize * 0.019f
        val fontFooterSize = refSize * 0.0115f

        val normalPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            this.textSize = fontTextSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }

        val yellowPaint = Paint().apply {
            color = Color.rgb(245, 158, 11) // Safety Amber
            this.textSize = fontTextSize
            isAntiAlias = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }

        val rows = mutableListOf<Pair<String, String>>()
        if (timeString != null || dateString != null) {
            val dt = listOfNotNull(dateString, timeString).joinToString("  |  ")
            rows.add(Pair("WAKTU    ", dt))
        }
        if (addressString != null) {
            rows.add(Pair("LOKASI   ", addressString))
        }
        if (ddCoords != null) {
            rows.add(Pair("KOORDINAT", "$ddCoords (WGS84)"))
        }
        val altAcc = listOfNotNull(
            altString?.let { "ALT: $it" },
            accString?.let { "ACC: $it" },
            headingString?.let { "DIR: $it" }
        ).joinToString(" | ")
        if (altAcc.isNotEmpty()) {
            rows.add(Pair("TELEMETRI", altAcc))
        }
        if (!customNote.isNullOrBlank()) {
            rows.add(Pair("AGENDA   ", customNote))
        }

        val mapSize = if (mapBitmap != null) refSize * 0.175f else 0f
        val lineHeight = fontTextSize * 1.35f
        val maxLabelW = yellowPaint.measureText("KOORDINAT: ") + 4f
        val textMaxW = boxWidth - (padding * 1.4f) - (if (mapSize > 0) mapSize + (padding * 0.65f) else 0f) - maxLabelW

        var totalLines = 0
        val wrappedRows = mutableListOf<Pair<String, List<String>>>()
        for ((label, value) in rows) {
            val wrapped = wrapText(value, normalPaint, textMaxW).take(3)
            wrappedRows.add(Pair(label, wrapped))
            totalLines += wrapped.size
        }

        val baseHeight = (totalLines * lineHeight) + (fontHeaderSize * 2.6f) + (padding * 0.8f)
        val boxHeight = kotlin.math.max(baseHeight, mapSize + (padding * 1.35f))
        val boxLeft = boxMargin
        val boxTop = height - boxMargin - boxHeight
        val boxRight = boxLeft + boxWidth
        val boxBottom = boxTop + boxHeight

        drawProtectiveGradient(canvas, width, height, boxHeight + (padding * 2.0f))

        val bgPaint = Paint().apply {
            color = Color.argb(230, 15, 20, 26) // Tactical slate carbon
            style = Paint.Style.FILL
            isAntiAlias = true
            setShadowLayer(refSize * 0.02f, 0f, refSize * 0.008f, Color.argb(180, 0, 0, 0))
        }
        val cornerR = refSize * 0.018f
        canvas.drawRoundRect(RectF(boxLeft, boxTop, boxRight, boxBottom), cornerR, cornerR, bgPaint)

        val strokeW = refSize * 0.0018f
        val borderPaint = Paint().apply {
            color = Color.argb(70, 245, 158, 11) // Crisp tactical amber border
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            isAntiAlias = true
        }
        val borderRect = RectF(boxLeft + (strokeW / 2f), boxTop + (strokeW / 2f), boxRight - (strokeW / 2f), boxBottom - (strokeW / 2f))
        val borderR = kotlin.math.max(2f, cornerR - (strokeW / 2f))
        canvas.drawRoundRect(borderRect, borderR, borderR, borderPaint)

        // Header text + status tag
        val headerPaint = Paint().apply {
            color = Color.rgb(245, 158, 11)
            this.textSize = fontHeaderSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("⌖ SURVEY & INSPEKSI LAPANGAN", boxLeft + (padding * 0.65f), boxTop + fontHeaderSize + 8f, headerPaint)

        val lockPaint = Paint().apply {
            color = Color.rgb(52, 211, 153)
            this.textSize = fontHeaderSize * 0.85f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("[GPS LOCK: ACTIVE]", boxRight - (padding * 0.65f), boxTop + fontHeaderSize + 8f, lockPaint)

        // Divider line
        val divPaint = Paint().apply {
            color = Color.argb(60, 245, 158, 11)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawLine(boxLeft + (padding * 0.65f), boxTop + fontHeaderSize + 16f, boxRight - (padding * 0.65f), boxTop + fontHeaderSize + 16f, divPaint)

        var startTextX = boxLeft + (padding * 0.65f)
        val contentTopY = boxTop + fontHeaderSize + 28f

        if (mapBitmap != null) {
            val mapY = boxTop + ((boxHeight - mapSize) / 2f) + (fontHeaderSize * 0.3f)
            drawMapThumbnail(canvas, mapBitmap, startTextX, mapY, mapSize, cornerRadius = 12f, borderColor = Color.rgb(245, 158, 11))
            startTextX += mapSize + (padding * 0.65f)
        }

        var curY = contentTopY + fontTextSize
        for ((label, lines) in wrappedRows) {
            canvas.drawText("$label: ", startTextX, curY, yellowPaint)
            val lineX = startTextX + maxLabelW
            for (i in lines.indices) {
                canvas.drawText(lines[i], lineX, curY, normalPaint)
                curY += lineHeight
            }
        }
    }

    // --- STYLE 4: OFFICIAL BADGE (Stempel Kedinasan Resmi & Rapi) ---
    private fun drawOfficialBadge(
        canvas: Canvas,
        width: Int,
        height: Int,
        refSize: Float,
        padding: Float,
        mapBitmap: Bitmap?,
        timeString: String?,
        dateString: String?,
        addressString: String?,
        ddCoords: String?,
        altString: String?,
        accString: String?,
        headingString: String? = null,
        customNote: String?
    ) {
        val cardMargin = padding * 0.7f
        val cardW = width - (cardMargin * 2)
        val fontTitleSize = refSize * 0.020f
        val fontTextSize = refSize * 0.0175f
        val fontTimeSize = refSize * 0.030f
        val fontFooterSize = refSize * 0.0115f

        val normalPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            this.textSize = fontTextSize
            isAntiAlias = true
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }

        val goldText = Paint().apply {
            color = Color.rgb(253, 224, 71)
            this.textSize = fontTitleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }

        val mapSize = if (mapBitmap != null) refSize * 0.175f else 0f
        val textMaxW = cardW - (padding * 1.5f) - (if (mapSize > 0) mapSize + (padding * 0.65f) else 0f)

        val wrappedDate = if (dateString != null) wrapText("🗓️ $dateString", normalPaint, textMaxW).take(1) else emptyList()
        val wrappedAddr = if (addressString != null) wrapText("📍 $addressString", normalPaint, textMaxW).take(2) else emptyList()
        val geo = listOfNotNull(
            ddCoords?.let { "🛰️ $it" },
            altString?.let { "⛰️ $it" },
            accString?.let { "Akurasi: $it" },
            headingString?.let { "Arah: $it" }
        ).joinToString("  •  ")
        val wrappedGeo = if (geo.isNotEmpty()) wrapText(geo, normalPaint, textMaxW).take(1) else emptyList()
        val wrappedNote = if (!customNote.isNullOrBlank()) wrapText("📋 KEGIATAN: $customNote", goldText, textMaxW).take(2) else emptyList()

        val totalLines = wrappedDate.size + wrappedAddr.size + wrappedGeo.size + wrappedNote.size + 1
        val lineHeight = fontTextSize * 1.35f
        val cardHeight = kotlin.math.max(mapSize + (padding * 1.35f), (fontTitleSize * 2.2f) + (totalLines * lineHeight) + (padding * 0.9f))

        val cardLeft = cardMargin
        val cardTop = height - cardMargin - cardHeight
        val cardRight = cardLeft + cardW
        val cardBottom = cardTop + cardHeight

        drawProtectiveGradient(canvas, width, height, cardHeight + (padding * 2.0f))

        // Official Deep Forest Green container
        val bgPaint = Paint().apply {
            color = Color.argb(235, 6, 36, 20)
            style = Paint.Style.FILL
            isAntiAlias = true
            setShadowLayer(refSize * 0.02f, 0f, refSize * 0.008f, Color.argb(180, 0, 0, 0))
        }
        val strokeW = refSize * 0.0025f
        val goldBorder = Paint().apply {
            color = Color.argb(180, 217, 119, 6) // Elegant brushed gold
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            isAntiAlias = true
        }

        val cornerR = refSize * 0.020f
        val rectF = RectF(cardLeft, cardTop, cardRight, cardBottom)
        canvas.drawRoundRect(rectF, cornerR, cornerR, bgPaint)
        val borderRect = RectF(cardLeft + (strokeW / 2f), cardTop + (strokeW / 2f), cardRight - (strokeW / 2f), cardBottom - (strokeW / 2f))
        val borderR = kotlin.math.max(2f, cornerR - (strokeW / 2f))
        canvas.drawRoundRect(borderRect, borderR, borderR, goldBorder)

        var curX = cardLeft + (padding * 0.65f)
        val curY = cardTop + (padding * 0.55f)

        if (mapBitmap != null) {
            val mapY = cardTop + ((cardHeight - mapSize) / 2f)
            drawMapThumbnail(canvas, mapBitmap, curX, mapY, mapSize, cornerRadius = 14f, borderColor = Color.rgb(234, 179, 8))
            curX += mapSize + (padding * 0.65f)
        }

        canvas.drawText("DOKUMENTASI KEDINASAN RESMI", curX, curY + fontTitleSize, goldText)

        val timePaint = Paint().apply {
            color = Color.WHITE
            this.textSize = fontTimeSize
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }
        if (timeString != null) {
            canvas.drawText(timeString, cardRight - (padding * 0.65f), curY + fontTitleSize, timePaint)
        }

        // Gold divider line
        val divPaint = Paint().apply {
            color = Color.argb(50, 234, 179, 8)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawLine(curX, curY + fontTitleSize + 10f, cardRight - (padding * 0.65f), curY + fontTitleSize + 10f, divPaint)

        var textY = curY + fontTitleSize + (fontTextSize * 1.5f)
        for (line in wrappedDate) {
            canvas.drawText(line, curX, textY, normalPaint)
            textY += lineHeight
        }
        for (line in wrappedAddr) {
            canvas.drawText(line, curX, textY, normalPaint)
            textY += lineHeight
        }
        for (line in wrappedGeo) {
            canvas.drawText(line, curX, textY, normalPaint)
            textY += lineHeight
        }
        for (line in wrappedNote) {
            canvas.drawText(line, curX, textY, goldText)
            textY += lineHeight
        }

        val footerPaint = Paint().apply {
            color = Color.argb(120, 253, 224, 71)
            this.textSize = fontFooterSize
            isAntiAlias = true
            typeface = Typeface.DEFAULT
        }
        canvas.drawText("VERIFIKASI SISTEM ELEKTRONIK KEDINASAN • PENAGAYA", curX, textY + (fontFooterSize * 0.3f), footerPaint)
    }

    // --- STYLE 5: MINIMAL ELEGANT (Kapsul Pojok Bersih) ---
    private fun drawMinimalElegant(
        canvas: Canvas,
        width: Int,
        height: Int,
        refSize: Float,
        padding: Float,
        mapBitmap: Bitmap?,
        timeString: String?,
        dateString: String?,
        addressString: String?,
        ddCoords: String?,
        altString: String?,
        accString: String?,
        headingString: String? = null,
        customNote: String?
    ) {
        val fontTextSize = refSize * 0.0175f
        val fontTimeSize = refSize * 0.034f
        val fontBadgeSize = refSize * 0.013f

        val timePaint = Paint().apply {
            color = Color.WHITE
            this.textSize = fontTimeSize
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(4f, 1f, 1f, Color.BLACK)
        }

        val datePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            this.textSize = fontTextSize * 1.02f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(3f, 1f, 1f, Color.BLACK)
        }

        val normalPaint = Paint().apply {
            color = Color.rgb(248, 250, 252)
            this.textSize = fontTextSize
            isAntiAlias = true
            setShadowLayer(3f, 1f, 1f, Color.BLACK)
        }

        val notePaint = Paint().apply {
            color = Color.rgb(254, 240, 138)
            this.textSize = fontTextSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            setShadowLayer(3f, 1f, 1f, Color.BLACK)
        }

        val mapSize = if (mapBitmap != null) refSize * 0.15f else 0f
        val mapColW = if (mapSize > 0) mapSize + (padding * 0.6f) else 0f
        val textMaxW = width - (padding * 2.2f) - mapColW

        val wrappedDate = if (dateString != null) wrapText(dateString, datePaint, textMaxW).take(1) else emptyList()
        val wrappedAddr = if (addressString != null) wrapText("📍 $addressString", normalPaint, textMaxW).take(2) else emptyList()
        val line3 = listOfNotNull(
            ddCoords,
            altString,
            accString,
            headingString?.let { "🧭 $it" }
        ).joinToString("  •  ")
        val wrappedTele = if (line3.isNotEmpty()) wrapText(line3, normalPaint, textMaxW).take(1) else emptyList()
        val wrappedNote = if (!customNote.isNullOrBlank()) wrapText("📝 $customNote", notePaint, textMaxW).take(2) else emptyList()

        val totalLines = (if (timeString != null) 1 else 0) + wrappedDate.size + wrappedAddr.size + wrappedTele.size + wrappedNote.size
        val lineHeight = fontTextSize * 1.35f
        val contentH = (totalLines * lineHeight) + (if (timeString != null) fontTimeSize * 0.4f else 0f)
        val blockH = kotlin.math.max(contentH, mapSize)

        // Soft gradient at bottom
        drawProtectiveGradient(canvas, width, height, blockH + (padding * 2.5f))

        val startY = height - padding - blockH
        var curX = padding

        if (mapBitmap != null) {
            val mapY = startY + ((blockH - mapSize) / 2f)
            drawMapThumbnail(canvas, mapBitmap, curX, mapY, mapSize, cornerRadius = 12f, borderColor = Color.argb(160, 255, 255, 255))
            curX += mapColW
        }

        var pillY = startY + fontTimeSize

        if (timeString != null) {
            canvas.drawText(timeString, curX, pillY, timePaint)

            // Draw mini "● LIVE GPS" tag next to time
            val tagText = "● LIVE GPS"
            val tagP = Paint().apply {
                this.textSize = fontBadgeSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val tW = tagP.measureText(tagText) + 16f
            val tH = fontBadgeSize * 1.6f
            val tX = curX + timePaint.measureText(timeString) + 16f
            val tY = pillY - fontTimeSize * 0.75f
            val tagBg = Paint().apply {
                color = Color.argb(140, 16, 185, 129)
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val tagTextP = Paint().apply {
                color = Color.WHITE
                this.textSize = fontBadgeSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawRoundRect(RectF(tX, tY, tX + tW, tY + tH), tH / 2f, tH / 2f, tagBg)
            canvas.drawText(tagText, tX + 8f, tY + (fontBadgeSize * 1.15f), tagTextP)

            pillY += fontTimeSize * 0.45f
        }

        for (line in wrappedDate) {
            canvas.drawText(line, curX, pillY, datePaint)
            pillY += lineHeight
        }

        for (line in wrappedAddr) {
            canvas.drawText(line, curX, pillY, normalPaint)
            pillY += lineHeight
        }

        for (line in wrappedTele) {
            canvas.drawText(line, curX, pillY, normalPaint)
            pillY += lineHeight
        }

        for (line in wrappedNote) {
            canvas.drawText(line, curX, pillY, notePaint)
            pillY += lineHeight
        }
    }

    // --- SHARED DRAWING UTILITIES ---

    private fun drawProtectiveGradient(canvas: Canvas, width: Int, height: Int, gradientHeight: Float) {
        val shader = android.graphics.LinearGradient(
            0f, height - gradientHeight,
            0f, height.toFloat(),
            intArrayOf(Color.TRANSPARENT, Color.argb(140, 0, 0, 0), Color.argb(210, 0, 0, 0)),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint().apply {
            this.shader = shader
            isAntiAlias = true
        }
        canvas.drawRect(0f, height - gradientHeight, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawMapThumbnail(
        canvas: Canvas,
        mapBitmap: Bitmap,
        left: Float,
        top: Float,
        size: Float,
        cornerRadius: Float = 14f,
        borderColor: Int = Color.WHITE
    ) {
        val rect = RectF(left, top, left + size, top + size)

        // Drop Shadow
        val shadowPaint = Paint().apply {
            color = Color.argb(160, 0, 0, 0)
            style = Paint.Style.FILL
            isAntiAlias = true
            setShadowLayer(size * 0.08f, 0f, size * 0.03f, Color.argb(160, 0, 0, 0))
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, shadowPaint)

        // Dark slate backing behind tile
        val bgPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

        // Rounded clip for Map Tile
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        val srcRect = Rect(0, 0, mapBitmap.width, mapBitmap.height)
        canvas.drawBitmap(mapBitmap, srcRect, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()

        // Outer crisp inset border (strictly framed within bounds)
        val strokeW = size * 0.022f
        val insetRect = RectF(left + (strokeW / 2f), top + (strokeW / 2f), left + size - (strokeW / 2f), top + size - (strokeW / 2f))
        val insetR = kotlin.math.max(2f, cornerRadius - (strokeW / 2f))
        val borderPaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            isAntiAlias = true
        }
        canvas.drawRoundRect(insetRect, insetR, insetR, borderPaint)
    }

    private fun applyColorGrading(inputBitmap: Bitmap, canvas: Canvas, width: Int, height: Int) {
        // Fast sparse luminance sampling without allocating large heap arrays
        var totalLum = 0L
        var pixelCount = 0
        val stepX = kotlin.math.max(1, width / 40)
        val stepY = kotlin.math.max(1, height / 40)
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val color = inputBitmap.getPixel(x, y)
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                val lum = (0.2126 * r + 0.7152 * g + 0.0722 * b).toInt()
                totalLum += lum
                pixelCount++
                x += stepX
            }
            y += stepY
        }

        val avgLum = if (pixelCount > 0) totalLum / pixelCount else 128
        val colorMatrix = android.graphics.ColorMatrix()
        // Natural gentle vibrance (preserves true camera colors)
        colorMatrix.setSaturation(1.05f)

        // Gentle contrast enhancement
        val scale = 1.03f
        val translate = (-.5f * scale + .5f) * 255f

        // Only boost shadow brightness if the scene is genuinely underexposed (< 60 avg lum)
        var brightnessBoost = 0f
        if (avgLum < 60) {
            brightnessBoost = (60 - avgLum) * 0.35f
        }
        val finalTranslate = translate + brightnessBoost

        val contrastMatrix = android.graphics.ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, finalTranslate,
                0f, scale, 0f, 0f, finalTranslate,
                0f, 0f, scale, 0f, finalTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        colorMatrix.postConcat(contrastMatrix)

        val paintGrading = Paint().apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(inputBitmap, 0f, 0f, paintGrading)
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
                val street = address.thoroughfare
                val rtRw = GpsLocationHelper.extractRtRw(address)
                val subLocality = address.subLocality
                val locality = address.locality?.replace("Kecamatan", "Kec.")
                val subAdmin = address.subAdminArea?.replace("Kabupaten", "Kab.")

                val parts = mutableListOf<String>()
                if (!street.isNullOrEmpty()) parts.add(street)
                if (rtRw.isNotEmpty()) parts.add(rtRw)
                if (!subLocality.isNullOrEmpty()) parts.add(subLocality)
                if (!locality.isNullOrEmpty()) parts.add(locality)
                if (!subAdmin.isNullOrEmpty()) parts.add(subAdmin)

                if (parts.isNotEmpty()) parts.joinToString(", ") else "${location.latitude}, ${location.longitude}"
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
