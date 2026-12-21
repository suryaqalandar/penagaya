package com.penagaya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.database.PenagayaDatabase
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tes tangkapan layar: merender layar utama Penagaya di berbagai ukuran layar,
 * ukuran huruf, dan tema, lalu menyimpannya sebagai PNG di app/build/screenshots/.
 *
 * Jalankan: ./gradlew :app:testDebugUnitTest --tests "com.penagaya.ScreenshotTest"
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class ScreenshotTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private data class Device(val name: String, val qualifiers: String, val fontScale: Float, val dark: Boolean = false)

    private val devices = listOf(
        Device("1_hp-kecil-320dp", "in-rID-w320dp-h640dp-notnight-xhdpi", 1.0f),
        Device("2_hp-standar-360dp", "in-rID-w360dp-h780dp-notnight-xxhdpi", 1.0f),
        Device("3_hp-besar-411dp", "in-rID-w411dp-h891dp-notnight-xxhdpi", 1.0f),
        Device("4_tablet-800dp", "in-rID-w800dp-h1280dp-notnight-xhdpi", 1.0f),
        Device("5_hp-kecil-huruf-130", "in-rID-w320dp-h640dp-notnight-xhdpi", 1.3f),
        Device("6_hp-standar-huruf-130", "in-rID-w360dp-h780dp-notnight-xxhdpi", 1.3f),
        Device("7_hp-standar-huruf-160", "in-rID-w360dp-h780dp-notnight-xxhdpi", 1.6f),
        // Tema diatur lewat tombol bulan di aplikasi, bukan tema HP: aplikasi gelap di HP bertema terang
        Device("8_hp-standar-gelap", "in-rID-w360dp-h780dp-notnight-xxhdpi", 1.0f, dark = true),
        Device("9_tablet-gelap", "in-rID-w800dp-h1280dp-night-xhdpi", 1.0f, dark = true),
        // Lanskap (HP diputar)
        Device("L1_hp-standar-lanskap", "in-rID-w780dp-h360dp-land-notnight-xxhdpi", 1.0f),
        Device("L2_hp-kecil-lanskap", "in-rID-w640dp-h320dp-land-notnight-xhdpi", 1.0f),
        Device("L3_tablet-lanskap", "in-rID-w1280dp-h800dp-land-notnight-xhdpi", 1.0f),
    )

    private val outDir = File("build/screenshots").apply { mkdirs() }

    @Test
    fun captureScreens() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Jangan tampilkan dialog pembaruan saat tes
        context.getSharedPreferences("update_checker_prefs", Context.MODE_PRIVATE)
            .edit().putLong("last_check_ms", System.currentTimeMillis()).commit()
        // Lewati dialog izin notifikasi (sudah pernah ditanyakan)
        context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("notification_permission_asked", true).commit()
        seedData(context)

        val failures = mutableListOf<String>()
        for (device in devices) {
            RuntimeEnvironment.setQualifiers(device.qualifiers)
            RuntimeEnvironment.setFontScale(device.fontScale)
            context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit().putBoolean("is_dark_theme", device.dark).commit()

            capture(device, "a_beranda", failures) { }
            capture(device, "a2_aktivitas-harian", failures) { bukaAktivitas() }
            capture(device, "a6_aktivitas-digulir", failures) {
                bukaAktivitas()
                composeRule.onAllNodes(androidx.compose.ui.test.hasScrollToNodeAction()).let { it[it.fetchSemanticsNodes().size - 1] }
                    .performScrollToIndex(3)
            }
            capture(device, "b_menu-layanan", failures) {
                bukaMenu()
            }
            capture(device, "c_kalender", failures) {
                bukaMenu()
                composeRule.waitForIdle()
                composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick()
            }
            capture(device, "d_tambah-aktivitas", failures) {
                bukaAktivitas()
                composeRule.onAllNodesWithText("Tambah Aktivitas", substring = true)[0].performClick()
            }
            capture(device, "e_catatan", failures) {
                bukaMenu()
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Catatan").performClick()
            }
            capture(device, "f_catatan-editor", failures) {
                bukaMenu()
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Catatan").performClick()
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(1000)
                composeRule.onAllNodesWithText("Makna Sabar")[0].performClick()
            }
            if (device.name.startsWith("2_") || device.name.startsWith("L")) {
                capture(device, "n_kamera-gps", failures) {
                    bukaMenu()
                    composeRule.waitForIdle()
                    klikMenu("Kamera GPS")
                }
            }
            if (device.name.startsWith("2_") || device.name.startsWith("8_") || device.name.startsWith("L1")) {
                // Keadaan sedang ditekan (jari belum diangkat): latar, garis tepi dan sorotan harus mengecil bersama
                for ((nama, teks) in listOf("a3_tekan-aktivitas" to "+ Aktivitas", "a4_tekan-pena-ai" to "Pena", "a5_tekan-kalender" to "Kalender & Penanggalan"))
                    capture(device, nama, failures) {
                        composeRule.onAllNodesWithText(teks, substring = true)[0].performTouchInput { down(center) }
                    }
                capture(device, "g_profil", failures) { composeRule.onAllNodesWithText("Profil Pengguna")[0].performClick() }
                for ((nama, teks) in listOf("h_pilih-bulan" to "Pilih Bulan", "i_ekspor" to "Ekspor", "j_kegiatan" to "Pembinaan Badan Kesejahteraan Masjid (BKM) Desa Sumberdadi"))
                    capture(device, nama, failures) { bukaAktivitas(); gulirKe(teks); composeRule.onAllNodesWithText(teks)[0].performClick() }
                for ((nama, teks) in listOf("k_info" to "Information", "m_bukti-dukung" to "Bukti Dukung"))
                    capture(device, nama, failures) {
                        bukaMenu()
                        composeRule.waitForIdle()
                        klikMenu(teks)
                    }
            }
        }
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        File(outDir, "_laporan.txt").writeText(
            if (failures.isEmpty()) "Semua langkah navigasi berhasil.\n"
            else failures.joinToString("\n", postfix = "\n")
        )
    }

    private fun bukaAktivitas() {
        composeRule.onAllNodesWithText("+ Aktivitas")[0].performClick()
        composeRule.waitForIdle()
    }

    private fun bukaMenu() {
        gulirKe("Menu lainnya")
        composeRule.onAllNodesWithText("Menu lainnya")[0].performClick()
        composeRule.waitForIdle()
    }

    /** Ketuk ikon di lembar Menu lainnya; di lanskap ikon bisa di luar layar, jadi digulir dulu. */
    private fun klikMenu(deskripsi: String) {
        val node = composeRule.onNodeWithContentDescription(deskripsi)
        runCatching { node.performScrollTo() }
        composeRule.waitForIdle()
        node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    /** Gulir daftar mana pun yang memuat [teks] (lanskap punya lebih dari satu daftar). */
    private fun gulirKe(teks: String) {
        val lists = composeRule.onAllNodes(androidx.compose.ui.test.hasScrollToNodeAction())
        for (i in 0 until lists.fetchSemanticsNodes().size) {
            if (runCatching { lists[i].performScrollToNode(androidx.compose.ui.test.hasText(teks)) }.isSuccess) return
        }
    }

    private fun capture(device: Device, screen: String, failures: MutableList<String>, navigate: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            composeRule.waitForIdle()
            // Tutup dialog izin notifikasi yang muncul saat pertama dibuka
            runCatching { composeRule.onAllNodesWithText("Nanti")[0].performClick(); composeRule.waitForIdle() }
            try {
                navigate()
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(1500)
                composeRule.waitForIdle()
            } catch (e: Throwable) {
                failures += "${device.name}/$screen: navigasi gagal (${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()})"
            }
            scenario.onActivity { activity ->
                val main = activity.window.decorView
                val bitmap = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                val canvas = Canvas(bitmap)
                // Gambar semua jendela (layar utama + bottom sheet/dialog) sesuai urutan tumpukan
                for (root in rootViews().ifEmpty { listOf(main) }) {
                    if (!root.isShown || root.width == 0) continue
                    val loc = IntArray(2)
                    root.getLocationOnScreen(loc)
                    canvas.save()
                    canvas.translate(loc[0].toFloat(), loc[1].toFloat())
                    root.draw(canvas)
                    canvas.restore()
                }
                File(outDir, "${device.name}__$screen.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        } catch (e: Throwable) {
            failures += "${device.name}/$screen: gagal merender (${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()})"
        } finally {
            scenario.close()
        }
    }

    /** Semua root view jendela yang sedang tampil (lewat WindowManagerGlobal). */
    @Suppress("UNCHECKED_CAST")
    private fun rootViews(): List<android.view.View> = try {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val instance = wmg.getMethod("getInstance").invoke(null)
        val field = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        (field.get(instance) as List<android.view.View>).toList()
    } catch (_: Throwable) {
        emptyList()
    }

    /** Isi data contoh agar layar tampil realistis (nama panjang, beberapa aktivitas). */
    private fun seedData(context: Context) = runBlocking {
        val db = PenagayaDatabase.getDatabase(context)
        db.userProfileDao().upsertUserProfile(
            UserProfile(
                name = "MUH RIKA SURYAWAN, S.H.",
                nip = "199001012020121001",
                position = "Penyuluh Agama Islam Ahli Pertama",
                rank = "Penata Muda",
                group = "III/a"
            )
        )
        db.noteDao().insertNote(
            com.penagaya.data.database.entity.Note(
                title = "Makna Sabar",
                content = "Dalam Iḥyāʾ ʿUlūm al-Dīn, sabar dibagi menjadi tiga: sabar dalam ketaatan, sabar menjauhi maksiat, dan sabar ketika ditimpa musibah.\n\nتجرع المرارة من غير تعبيس\n\nArtinya: Menelan kepahitan tanpa bermuka masam.",
                iconName = "Note", color = "#FFF9C4"
            )
        )
        val today = LocalDate.now()
        val samples = listOf(
            "Pembinaan Badan Kesejahteraan Masjid (BKM) Desa Sumberdadi" to "Melaksanakan pembinaan pengelolaan masjid dan administrasi takmir",
            "Pelaksanaan Kegiatan Jumat Berkah di Masjid Agung" to "Melaksanakan pembersihan dan penataan masjid bersama jamaah",
            "Pembacaan Doa pada Acara Rutinan Majelis Taklim" to "Menghadiri serta memimpin pembacaan doa bersama",
            "Bimbingan Perkawinan Calon Pengantin" to "Memberikan materi 5 Pilar Keluarga Sakinah",
        )
        samples.forEachIndexed { i, (name, desc) ->
            val millis = today.minusDays(i.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            db.activityDao().insertActivity(Activity(activityName = name, workDescription = desc, date = millis))
        }
    }
}
