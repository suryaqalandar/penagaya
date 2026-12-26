package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.activity.compose.setContent
import com.penagaya.ui.GalleryThumb
import com.penagaya.ui.GpsQuality
import com.penagaya.ui.KameraBarAtas
import com.penagaya.ui.KameraKontrol
import com.penagaya.ui.KameraTata
import com.penagaya.ui.ShutterButton
import com.penagaya.ui.SwitchCameraButton
import com.penagaya.ui.TimemarkWatermarkOverlay
import com.penagaya.ui.ZoomSegments
import com.penagaya.ui.lanskap
import com.penagaya.util.GpsLocationDetails
import com.penagaya.util.GpsWatermarkStyle
import com.penagaya.util.WatermarkUtils
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tata letak Kamera GPS tegak dan lanskap di banyak ukuran layar: tidak bertindihan dan tidak terpotong. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class KameraTataScreenshotTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val out = File("build/screenshots/kamera").apply { mkdirs() }
    private val lokasi = GpsLocationDetails(
        latitude = -8.0507, longitude = 111.7085, ddCoordinates = "-8.050700, 111.708500", accuracy = 4f, headingDegrees = 268f, hasFix = true,
        fullAddress = "RT 01/RW 02, Ngantru, Kec. Trenggalek, Kab. Trenggalek, Jawa Timur, 66311", timestampMillis = 0L
    )

    @Test
    fun semuaUkuran() {
        val ukuran = listOf(
            Triple(320, 568, "xhdpi"), Triple(360, 800, "xxhdpi"), Triple(436, 970, "xxhdpi"), Triple(673, 841, "xhdpi"), Triple(777, 1163, "xhdpi"),
            Triple(568, 320, "xhdpi"), Triple(640, 360, "xhdpi"), Triple(800, 360, "xxhdpi"), Triple(915, 412, "xxhdpi"), Triple(970, 436, "xxhdpi"),
            Triple(841, 673, "xhdpi"), Triple(960, 600, "hdpi"), Triple(1163, 777, "xhdpi"), Triple(1366, 1024, "mdpi"),
        )
        val salah = mutableListOf<String>()
        for ((w, h, dpi) in ukuran) for (huruf in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setQualifiers("in-rID-w${w}dp-h${h}dp-${if (w > h) "land" else "port"}-notnight-$dpi")
            RuntimeEnvironment.setFontScale(huruf)
            val nama = "tata_${w}x${h}_${(huruf * 100).toInt()}"
            ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
                sc.onActivity { a ->
                    a.setContent {
                        val l = lanskap()
                        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
                            KameraTata(
                                lanskap = l,
                                atas = { Box(Modifier.testTag("atas")) { KameraBarAtas(l, GpsQuality.ACCURATE, lokasi, false, {}, {}, {}) } },
                                bidik = {
                                    Box(Modifier.testTag("bidik").fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF6B7F74))) {
                                        TimemarkWatermarkOverlay(isi(), Modifier.fillMaxSize(), GpsWatermarkStyle.MINIMAL_GLASS)
                                    }
                                },
                                kontrol = {
                                    Box(Modifier.testTag("kontrol")) {
                                        KameraKontrol(l, h < (if (l) 480 else 720), "Editorial Clean", "", {}, {},
                                            zoom = { ZoomSegments(listOf(0.6f, 1f, 2f, 5f), 1f) {} },
                                            galeri = { GalleryThumb(null, false) {} },
                                            rana = { ShutterButton(false, if (l && h < 340) 56.dp else if (h < (if (l) 480 else 720)) 68.dp else 76.dp) {} },
                                            gantiKamera = { SwitchCameraButton {} })
                                    }
                                }
                            )
                        }
                    }
                }
                rule.waitForIdle()
                val akar = rule.onNodeWithTag("bidik").fetchSemanticsNode().root!!.let { android.graphics.Rect(0, 0, it.semanticsOwner.rootSemanticsNode.size.width, it.semanticsOwner.rootSemanticsNode.size.height) }
                fun b(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                val atas = b("atas"); val bidik = b("bidik"); val kontrol = b("kontrol")
                for ((n, r) in listOf("atas" to atas, "bidik" to bidik, "kontrol" to kontrol))
                    if (r.left < -1 || r.top < -1 || r.right > akar.right + 1 || r.bottom > akar.bottom + 1) salah += "$nama: $n keluar layar $r"
                if (atas.overlaps(bidik) || atas.overlaps(kontrol) || bidik.overlaps(kontrol)) salah += "$nama: bertindihan $atas $bidik $kontrol"
                val rasio = bidik.width / bidik.height
                if (kotlin.math.abs(rasio - (if (w > h) 4f / 3f else 3f / 4f)) > 0.02f) salah += "$nama: rasio bingkai $rasio"
                val rana = rule.onNodeWithContentDescription("Ambil foto").fetchSemanticsNode()
                if (kotlin.math.abs(rana.boundsInRoot.height - rana.size.height) > 1f) salah += "$nama: tombol jepret terpotong"
                sc.onActivity { a ->
                    val v = a.window.decorView
                    val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(bmp))
                    File(out, "$nama.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
        assertTrue(salah.joinToString("\n"), salah.isEmpty())
    }

    /** Foto lanskap: bingkai tidak menutupi separuh gambar, dan tetap di dalam foto pada ketiga gaya. */
    @Test
    fun bingkaiFotoLanskap() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        for (st in GpsWatermarkStyle.values()) {
            val foto = Bitmap.createBitmap(1440, 1080, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(107, 127, 116)) }
            val r = WatermarkUtils.drawTimemark(Canvas(foto), 1440, 1080, isi(), st, com.penagaya.util.WatermarkFonts.get(context))
            File(out, "lanskap_${st.id}.png").outputStream().use { foto.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue("$st: $r", r.left >= 0 && r.right <= 1440 && r.bottom <= 1080 && r.height() < 1080 * 0.45f)
        }
    }

    private fun isi() = WatermarkUtils.buildTimemarkContent(lokasi, 1_797_150_000_000L, true, true, true, true, "")
}
