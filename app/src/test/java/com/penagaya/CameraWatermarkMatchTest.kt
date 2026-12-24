package com.penagaya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.TimemarkWatermarkOverlay
import com.penagaya.util.GpsLocationDetails
import com.penagaya.util.GpsWatermarkStyle
import com.penagaya.util.WatermarkFonts
import com.penagaya.util.WatermarkUtils
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * Membuktikan pratinjau watermark Kamera GPS identik dengan hasil jepretan.
 * Pratinjau dirender di layar (1080x1440 px, viewfinder 3:4), foto dirender pada 3000x4000 px
 * lalu diperkecil ke 1080x1440 dan dibandingkan piksel per piksel.
 * Hasil gambar & angka: app/build/screenshots/kamera/
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-xxhdpi")
class CameraWatermarkMatchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private data class Scenario(
        val name: String,
        val showTime: Boolean = true,
        val showDate: Boolean = true,
        val showLocation: Boolean = true,
        val showMap: Boolean = true,
        val note: String = "Bimbingan Majelis Taklim At-Taubah",
        val fontScale: Float = 1.0f,
        val style: GpsWatermarkStyle = GpsWatermarkStyle.DEFAULT
    )

    // Semua skenario diuji pada ketiga gaya bingkai
    private val scenarios = GpsWatermarkStyle.values().flatMap { st ->
        listOf(
            Scenario("1_semua-aktif", style = st),
            Scenario("2_huruf-hp-130", fontScale = 1.3f, style = st),
            Scenario("3_tanpa-jam-tanggal", showTime = false, showDate = false, style = st),
            Scenario("4_tanpa-lokasi-peta", showLocation = false, showMap = false, style = st),
            Scenario("5_tanpa-catatan", note = "", style = st),
        )
    }

    private val outDir = File("build/screenshots/kamera").apply { mkdirs() }

    private val location = GpsLocationDetails(
        latitude = -8.0507,
        longitude = 111.7085,
        ddCoordinates = "-8.050700, 111.708500",
        fullAddress = "Jl. Soekarno-Hatta No. 1, Kelurahan Ngantru, Kecamatan Trenggalek, " +
            "Kabupaten Trenggalek, Jawa Timur 66311",
        timestampMillis = 0L
    )
    private val timeMillis = 1_797_150_000_000L // waktu tetap agar hasil bisa diulang

    @Test
    fun previewMatchesCapturedPhoto() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val report = StringBuilder("Perbandingan pratinjau vs hasil jepretan (1080x1440)\n\n")
        val failures = mutableListOf<String>()

        setupPreview()
        for (sc in scenarios) {
            val content = WatermarkUtils.buildTimemarkContent(
                locationDetails = location,
                timeMillis = timeMillis,
                showDate = sc.showDate,
                showTime = sc.showTime,
                showLocation = sc.showLocation,
                showMap = sc.showMap,
                customNote = sc.note
            )

            // A. Hasil jepretan: foto 3000x4000 -> diperkecil ke 1080x1440
            val photo = sampleScene(3000, 4000)
            val captured = WatermarkUtils.applyGpsWatermark(
                context = context,
                inputBitmap = photo,
                style = sc.style,
                showDate = sc.showDate,
                showTime = sc.showTime,
                showLocation = sc.showLocation,
                showMap = sc.showMap,
                locationDetails = location,
                customNote = sc.note,
                timeMillis = timeMillis
            )
            val capturedSmall = Bitmap.createScaledBitmap(captured, 1080, 1440, true)

            // B. Pratinjau di layar: viewfinder 360x480 dp (= 1080x1440 px pada xxhdpi)
            val preview = renderPreview(content, sc.fontScale, sc.style)

            val diff = compare(preview, capturedSmall)
            // Pembanding utama pada setengah ukuran: mengabaikan beda anti-aliasing di tepi huruf,
            // tetapi tetap menangkap pergeseran posisi/tata letak sekecil 2 px.
            val half = compare(
                Bitmap.createScaledBitmap(preview, 540, 720, true),
                Bitmap.createScaledBitmap(capturedSmall, 540, 720, true)
            )
            val ok = half.mismatchPercent < 0.2
            report.append(
                "%-16s %-22s beda nyata (1/2 ukuran): %.3f%%  | piksel penuh: %.3f%%  rata-rata selisih: %.2f -> %s\n".format(
                    sc.style.id, sc.name, half.mismatchPercent, diff.mismatchPercent, diff.meanDelta, if (ok) "SAMA" else "BERBEDA"
                )
            )
            if (!ok) failures += "${sc.style.id}/${sc.name}"
            saveSideBySide("${sc.style.id}__${sc.name}", preview, capturedSmall, diff.heatmap)
        }
        File(outDir, "_laporan.txt").writeText(report.toString())
        assertTrue("Pratinjau berbeda dari foto pada: $failures\n$report", failures.isEmpty())
    }

    /** Tiap gaya digambar dengan data yang sama dengan desain acuan, di atas latar gelap (bandingkan dengan acuan). */
    @Test
    fun renderStylesLikeReference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ref = GpsLocationDetails(
            latitude = -8.024943,
            longitude = 111.703148,
            ddCoordinates = "-8.024943, 111.703148",
            fullAddress = "RT 19/RW 05, Ngares, Kec. Trenggalek, Kab. Trenggalek, Jawa Timur, 66319",
            timestampMillis = 0L
        )
        val cal = java.util.Calendar.getInstance().apply { set(2026, 11, 19, 18, 31, 0) }
        val strip = Bitmap.createBitmap(485 * 2 * 3 + 40, 1293, Bitmap.Config.ARGB_8888)
        val sc = Canvas(strip).apply { drawColor(Color.rgb(235, 235, 238)) }
        GpsWatermarkStyle.values().forEachIndexed { i, st ->
            val photo = Bitmap.createBitmap(970, 1293, Bitmap.Config.ARGB_8888)
            Canvas(photo).drawRect(0f, 0f, 970f, 1293f, Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, 1293f, intArrayOf(Color.rgb(28, 20, 16), Color.rgb(18, 12, 9)), null, Shader.TileMode.CLAMP)
            })
            val out = WatermarkUtils.applyGpsWatermark(
                context = context, inputBitmap = photo, style = st, locationDetails = ref,
                customNote = "Penyuluhan Agama", timeMillis = cal.timeInMillis
            )
            File(outDir, "gaya_${st.id}.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            sc.drawBitmap(out, (i * (970 + 20)).toFloat(), 0f, null)
        }
        File(outDir, "gaya__semua.png").outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(WatermarkFonts.get(context) != android.graphics.Typeface.SANS_SERIF)
    }

    /** Tanpa catatan, peta mini mengikuti tinggi teks: tidak ada ruang kosong di atas jam. */
    @Test
    fun mapFollowsTextHeightWithoutNote() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val u = 970f / 485f
        val address = "RT 19/RW 05, Ngares, Kec. Trenggalek, Kab. Trenggalek, Jawa Timur, 66319"
        fun bounds(style: GpsWatermarkStyle, address: String, note: String, map: Boolean): android.graphics.RectF {
            val photo = Bitmap.createBitmap(970, 1293, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(60, 52, 44)) }
            val content = WatermarkUtils.buildTimemarkContent(location.copy(fullAddress = address), timeMillis, true, true, true, map, note)
            val b = WatermarkUtils.drawTimemark(Canvas(photo), 970, 1293, content, style, WatermarkFonts.get(context))
            if (map && note.isEmpty()) File(outDir, "tanpa-catatan_${style.id}_${address.length}.png").outputStream().use { photo.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return b
        }
        for (st in GpsWatermarkStyle.values()) for (a in listOf(address, "Ngares, Trenggalek")) bounds(st, a, "", true)
        val glass = GpsWatermarkStyle.MINIMAL_GLASS
        val short = "Ngares, Trenggalek"
        assertTrue("panel lebih tinggi daripada teksnya", abs(bounds(glass, short, "", true).top - bounds(glass, short, "", false).top) < 1f)
        assertTrue("peta tidak mengecil", bounds(glass, address, "", true).height() < (145f + 33f - 15f) * u)
        assertTrue("dengan catatan, peta tidak boleh lebih kecil dari semula", bounds(glass, address, "Penyuluhan Agama", true).height() >= (145f - 8f + 33f) * u)
    }

    /** Kaca mengikuti warna foto, tetapi selalu cukup gelap untuk teks putih, bahkan di foto serba putih. */
    @Test
    fun glassFollowsPhotoAndStaysReadable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        fun lum(c: Int): Double { fun f(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
            return 0.2126 * f(Color.red(c)) + 0.7152 * f(Color.green(c)) + 0.0722 * f(Color.blue(c)) }
        val centers = mutableMapOf<String, Int>()
        val photos = listOf("putih" to Color.WHITE, "merah" to Color.rgb(140, 74, 98), "hijau" to Color.rgb(60, 120, 60), "hitam" to Color.BLACK)
        for ((name, base) in photos) for ((w, h) in listOf(970 to 1293, 1293 to 970)) {
            val photo = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(base) }
            val out = WatermarkUtils.applyGpsWatermark(context, photo, GpsWatermarkStyle.MINIMAL_GLASS, locationDetails = location, customNote = "Penyuluhan", timeMillis = timeMillis)
            File(outDir, "kaca_${name}_$w.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val u = 2f
            // Celah kosong antara teks dan tepi bawah panel
            val c = out.getPixel((60 * u).toInt(), h - (25 * u).toInt())
            centers[name] = c
            assertTrue("$name $w: kontras teks kurang", 1.05 / (lum(c) + 0.05) >= 4.5)
        }
        assertTrue(Color.red(centers["merah"]!!) > Color.green(centers["merah"]!!) + 15)
        assertTrue(Color.green(centers["hijau"]!!) > Color.red(centers["hijau"]!!) + 15)
        // Foto berisi bidang warna: hasilnya disimpan untuk dilihat
        val scene = sampleScene(1080, 1440)
        val bmp = WatermarkUtils.applyGpsWatermark(context, scene, GpsWatermarkStyle.MINIMAL_GLASS, locationDetails = location, customNote = "", timeMillis = timeMillis)
        File(outDir, "kaca_pemandangan.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun saveRoot(name: String) {
        composeRule.waitForIdle()
        val root = composeRule.activity.window.decorView
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        File(outDir, name).outputStream().use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Susunan kontrol Kamera GPS (bar atas, bingkai 3:4, kontrol bawah) memakai komponen yang sama dengan layar kamera. */
    @Test
    fun renderCameraControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val content = WatermarkUtils.buildTimemarkContent(location.copy(hasFix = true, accuracy = 3f), timeMillis, true, true, true, true, "")
        composeRule.setContent {
            androidx.compose.foundation.layout.Column(Modifier.size(360.dp, 800.dp).background(com.penagaya.ui.Cam.Bg)) {
                androidx.compose.foundation.layout.Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 28.dp, bottom = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    com.penagaya.ui.GpsStatusChip(com.penagaya.ui.GpsQuality.ACCURATE, location.copy(hasFix = true, accuracy = 3f, headingDegrees = 281f)) {}
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    com.penagaya.ui.CamIconButton(androidx.compose.material.icons.Icons.Default.FlashOff, "Flash", {})
                    com.penagaya.ui.CamIconButton(androidx.compose.material.icons.Icons.Outlined.AddPhotoAlternate, "Impor", {})
                }
                Box(Modifier.size(360.dp, 480.dp)) {
                    Image(bitmap = previewScene.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    TimemarkWatermarkOverlay(content = content, typeface = WatermarkFonts.get(context), modifier = Modifier.fillMaxSize(), scene = { previewGlass })
                }
                androidx.compose.foundation.layout.Column(Modifier.padding(16.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        com.penagaya.ui.CamPill(androidx.compose.material.icons.Icons.Outlined.Style, "Minimal Glass", "Gaya", {})
                        com.penagaya.ui.CamPill(androidx.compose.material.icons.Icons.Outlined.EditNote, "Tambah catatan", "Catatan", {})
                    }
                    com.penagaya.ui.ZoomSegments(listOf(0.6f, 1f, 2f, 5f), 1f) {}
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        com.penagaya.ui.GalleryThumb(null, false) {}
                        com.penagaya.ui.ShutterButton(false, 76.dp) {}
                        com.penagaya.ui.SwitchCameraButton {}
                    }
                }
            }
        }
        saveRoot("ui_kontrol.png")
    }

    /** Isi lembar Lokasi GPS dan Catatan foto. */
    @Test
    fun renderCameraSheets() {
        composeRule.setContent {
            androidx.compose.foundation.layout.Row(Modifier.size(360.dp, 800.dp).background(androidx.compose.ui.graphics.Color.Black)) {
                Box(Modifier.size(360.dp, 800.dp).background(com.penagaya.ui.Cam.Sheet).padding(top = 24.dp)) {
                    com.penagaya.ui.LocationSheetBody(
                        location.copy(hasFix = true, accuracy = 4.2f, headingDegrees = 281f, headingDirection = "281° Barat (W)", rtRw = "RT 19/RW 05",
                            dmsCoordinates = "8°3'2.5\"S 111°42'30.6\"E", altitude = 102.4, timestampMillis = timeMillis, addressId = 1L),
                        com.penagaya.ui.GpsQuality.ACCURATE, true, timeMillis, {}, {}, startExpanded = true
                    )
                }
            }
        }
        saveRoot("ui_lembar.png")
    }

    @Test
    fun renderNoteSheet() {
        composeRule.setContent {
            Box(Modifier.size(360.dp, 800.dp).background(com.penagaya.ui.Cam.Sheet).padding(top = 24.dp)) {
                com.penagaya.ui.NoteSheetBody("Penyuluhan Agama", {}, autoFocus = false)
            }
        }
        saveRoot("ui_catatan.png")
    }

    /** Tangkapan layar lembar pilihan gaya bingkai. */
    @Test
    fun renderStylePicker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val content = WatermarkUtils.buildTimemarkContent(location, timeMillis, true, true, true, true, "Penyuluhan Agama")
        composeRule.setContent {
            Box(Modifier.size(360.dp, 800.dp).background(androidx.compose.ui.graphics.Color(0xFF0F1A1C))) {
                com.penagaya.ui.WatermarkStylePicker(
                    selected = GpsWatermarkStyle.DEFAULT,
                    content = content,
                    typeface = WatermarkFonts.get(context),
                    onSelect = {}
                )
            }
        }
        composeRule.waitForIdle()
        val root = composeRule.activity.window.decorView
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        File(outDir, "pilihan_gaya.png").outputStream().use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val previewState = androidx.compose.runtime.mutableStateOf<Triple<WatermarkUtils.TimemarkContent, Float, GpsWatermarkStyle>?>(null)
    private val previewScene by lazy { sampleScene(1080, 1440) }
    // Seperti di layar kamera: latar kaca diambil dari pratinjau yang sudah dikecilkan
    private val previewGlass by lazy { com.penagaya.util.WatermarkGlass.scene(Bitmap.createScaledBitmap(previewScene, 240, 320, true)) }

    private fun setupPreview() {
        composeRule.setContent {
            val state = previewState.value ?: return@setContent
            val base = LocalDensity.current
            // Simulasi setelan ukuran huruf HP
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides androidx.compose.ui.unit.Density(base.density, state.second)
            ) {
                val w = with(LocalDensity.current) { 1080.toDp() }
                val h = with(LocalDensity.current) { 1440.toDp() }
                Box(Modifier.size(w, h)) {
                    Image(
                        bitmap = previewScene.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    TimemarkWatermarkOverlay(content = state.first, style = state.third, modifier = Modifier.fillMaxSize(), scene = { previewGlass })
                }
            }
        }
    }

    private fun renderPreview(content: WatermarkUtils.TimemarkContent, fontScale: Float, style: GpsWatermarkStyle): Bitmap {
        previewState.value = Triple(content, fontScale, style)
        composeRule.waitForIdle()
        val root = composeRule.activity.window.decorView
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        val contentView = composeRule.activity.findViewById<android.view.View>(android.R.id.content)
        val loc = IntArray(2).also { contentView.getLocationInWindow(it) }
        return Bitmap.createBitmap(full, loc[0], loc[1], 1080, 1440)
    }

    /** Pemandangan contoh (langit-tanah) sebagai pengganti foto kamera. */
    private fun sampleScene(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.rgb(120, 170, 220), Color.rgb(200, 210, 190), Color.rgb(90, 120, 70)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        })
        c.drawCircle(w * 0.5f, h * 0.45f, w * 0.18f, Paint().apply { color = Color.rgb(230, 225, 210); isAntiAlias = true })
        return bmp
    }

    private class Diff(val mismatchPercent: Double, val meanDelta: Double, val heatmap: Bitmap)

    private fun compare(a: Bitmap, b: Bitmap): Diff {
        val w = a.width; val h = a.height
        val pa = IntArray(w * h).also { a.getPixels(it, 0, w, 0, 0, w, h) }
        val pb = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h) }
        val heat = IntArray(w * h)
        var mismatch = 0L; var total = 0.0
        for (i in pa.indices) {
            val d = (abs(Color.red(pa[i]) - Color.red(pb[i])) + abs(Color.green(pa[i]) - Color.green(pb[i])) +
                abs(Color.blue(pa[i]) - Color.blue(pb[i]))) / 3
            total += d
            // Selisih > 48 dianggap beda nyata (bukan sekadar anti-aliasing tepi huruf)
            if (d > 48) { mismatch++; heat[i] = Color.RED } else heat[i] = Color.argb(255, 255 - d * 3, 255 - d * 3, 255 - d * 3)
        }
        return Diff(mismatch * 100.0 / pa.size, total / pa.size, Bitmap.createBitmap(heat, w, h, Bitmap.Config.ARGB_8888))
    }

    private fun saveSideBySide(name: String, preview: Bitmap, captured: Bitmap, heat: Bitmap) {
        val gap = 24
        val out = Bitmap.createBitmap(1080 * 3 + gap * 2, 1440, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(preview, 0f, 0f, null)
        c.drawBitmap(captured, (1080 + gap).toFloat(), 0f, null)
        c.drawBitmap(heat, (2 * (1080 + gap)).toFloat(), 0f, null)
        File(outDir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
