package com.penagaya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.swipe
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
            // Backup: belum nyala, nyala, dan terhenti (peringatannya juga tampil di menu)
            capture(device, "u1_backup-belum", failures) { bukaMenu(); klikMenu("Backup Data") }
            val sb = context.getSharedPreferences("status_backup", Context.MODE_PRIVATE); val pp = context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE)
            // Berkas sungguhan: backup otomatisnya benar-benar berjalan dan isinya bisa dibaca kembali
            val berkas = File(context.cacheDir, "com.google.android.apps.docs-uji.txt").apply { writeText("x".repeat(400_000)) }
            pp.edit().putString("backup_uri", android.net.Uri.fromFile(berkas).toString()).commit()
            capture(device, "u2_backup-nyala", failures) {
                bukaMenu(); klikMenu("Backup Data"); composeRule.onNodeWithText("Backup Sekarang").performScrollTo().performClick()
                composeRule.waitUntil(20_000) { com.penagaya.util.IsiBackup.dari(berkas.readText())?.let { it.aktivitas > 0 && it.catatan > 0 } == true }
                composeRule.waitUntil(20_000) { composeRule.onAllNodesWithText("Backup Sekarang").fetchSemanticsNodes().isNotEmpty() }
                composeRule.onNodeWithText("Backup Otomatis Nyala").assertExists()
            }
            pp.edit().putString("backup_uri", "content://com.google.android.apps.docs.storage/document/uji").commit()
            sb.edit().putInt("aktivitas", 512).putInt("catatan", 34).commit()
            sb.edit().putLong("terakhir", System.currentTimeMillis() - 3 * 86_400_000L).putLong("gagal", System.currentTimeMillis()).putBoolean("hilang", true).commit()
            capture(device, "u3_menu-backup-terhenti", failures) { bukaMenu(); composeRule.onNodeWithText("Backup Terhenti").assertExists() }
            capture(device, "u4_backup-terhenti", failures) { bukaMenu(); klikMenu("Backup Data") }
            check(pp.getString("backup_uri", null) != null) { "lokasi backup dilupakan setelah gagal" }
            sb.edit().clear().commit(); pp.edit().remove("backup_uri").commit()
            // Dialog Aktivitas di huruf besar dan HP kecil mendatar: tombolnya tetap utuh
            if (device.name.startsWith("L2_") || device.name.startsWith("7_")) {
                for ((nama, teks) in listOf("h_pilih-bulan" to "Pilih Bulan", "i_ekspor" to "Ekspor")) capture(device, nama, failures) { bukaAktivitas(); gulirKe(teks); composeRule.onAllNodesWithText(teks)[0].performClick() }
                capture(device, "o_kalender-saring", failures) { bukaAktivitas(); composeRule.onNodeWithContentDescription(context.getString(R.string.filter_by_date)).performClick() }
                capture(device, "p_tanda-tangan", failures) {
                    bukaAktivitas(); gulirKe("Ekspor"); composeRule.onAllNodesWithText("Ekspor")[0].performClick()
                    composeRule.waitForIdle(); composeRule.onAllNodesWithText("Atasan")[0].performClick(); composeRule.onAllNodesWithText("T.T. Atasan")[0].performClick()
                }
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
            // HP mendatar: template harus bisa dijangkau dengan menggulir
            if (device.name.startsWith("L1_") || device.name.startsWith("L2_")) capture(device, "d2_template-digulir", failures) {
                bukaAktivitas()
                composeRule.onAllNodesWithText("Tambah Aktivitas", substring = true)[0].performClick(); composeRule.waitForIdle()
                // Usapan jari sungguhan dari tombol Simpan ke atas, bukan performScrollTo (itu hanya menggulir bagian dalam)
                composeRule.onAllNodesWithText("Simpan")[0].performTouchInput { swipe(center, center.copy(y = center.y - 260.dp.toPx()), 400) }
                composeRule.waitForIdle()
                composeRule.onAllNodesWithText("Gunakan", substring = true)[0].assertIsDisplayed()
            }
            capture(device, "e_catatan", failures) {
                bukaMenu()
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Catatan").performClick()
            }
            // Info di layar kecil dan huruf besar: tombolnya tidak boleh terpotong
            if (device.name.startsWith("1_") || device.name.startsWith("5_") || device.name.startsWith("7_")) capture(device, "k_info", failures) {
                bukaMenu(); composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Information").performClick()
            }
            capture(device, "f_catatan-editor", failures) {
                bukaMenu()
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Catatan").performClick()
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(1000)
                composeRule.onAllNodesWithText("Makna Sabar")[0].performClick()
            }
            // Mode Mimbar dari Catatan: layar tetap menyala selama terbuka, dan padam seperti biasa sesudah ditutup
            capture(device, "f2_catatan-mimbar", failures) {
                bukaMenu(); klikMenu("Catatan"); composeRule.waitForIdle(); composeRule.mainClock.advanceTimeBy(1000)
                composeRule.onAllNodesWithText("Makna Sabar")[0].performClick(); composeRule.waitForIdle()
                composeRule.onNodeWithText("Mimbar").performClick(); composeRule.waitForIdle()
                composeRule.onNodeWithText("Mode Mimbar").assertIsDisplayed()
                val nyala = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                fun jendela() = aktivitas!!.window.attributes.flags and nyala != 0
                check(jendela()) { "layar bisa padam di Mode Mimbar" }
                composeRule.onNodeWithContentDescription("Tutup").performClick(); composeRule.waitForIdle()
                check(!jendela()) { "layar terus menyala sesudah Mode Mimbar ditutup" }
                composeRule.onNodeWithText("Mimbar").performClick()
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
                capture(device, "s_kalender-bulan", failures) {
                    bukaMenu(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick(); composeRule.waitForIdle()
                    bukaPilihanBulan(); composeRule.waitForIdle()
                    // Pilihan tahun dan bulan benar-benar berpindah
                    composeRule.onNodeWithContentDescription("Pilih tahun", useUnmergedTree = true).performClick(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithText("2027")[0].performClick(); composeRule.waitForIdle()
                    composeRule.onNodeWithText("Mar").performClick()
                }
                capture(device, "s1_kalender-tahun", failures) {
                    bukaMenu(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick(); composeRule.waitForIdle()
                    bukaPilihanBulan(); composeRule.waitForIdle()
                    composeRule.onNodeWithContentDescription("Pilih tahun", useUnmergedTree = true).performClick()
                }
                capture(device, "s3_kalender-pengaturan", failures) {
                    bukaMenu(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithContentDescription("Pengaturan")[0].performClick()
                }
                capture(device, "s2_kalender-terapkan", failures) {
                    bukaMenu(); composeRule.waitForIdle()
                    composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick(); composeRule.waitForIdle()
                    bukaPilihanBulan(); composeRule.waitForIdle()
                    composeRule.onNodeWithText("Mar").performClick(); composeRule.waitForIdle()
                    composeRule.onNodeWithText("Terapkan").performClick()
                }
                // Bulan enam minggu (Januari 2027 dan sejenisnya) harus tetap utuh di HP mendatar
                capture(device, "o2_kalender-bulan-berikutnya", failures) {
                    bukaAktivitas(); composeRule.onNodeWithContentDescription(context.getString(R.string.filter_by_date)).performClick()
                    composeRule.waitForIdle(); composeRule.onNodeWithContentDescription("Bulan Berikutnya").performClick()
                }
                // Dialog Aktivitas lainnya: kalender, tanda tangan, tandai lalu hapus massal, tambah template
                capture(device, "o_kalender-saring", failures) {
                    bukaAktivitas(); composeRule.onNodeWithContentDescription(context.getString(R.string.filter_by_date)).performClick()
                }
                capture(device, "p_tanda-tangan", failures) {
                    bukaAktivitas(); gulirKe("Ekspor"); composeRule.onAllNodesWithText("Ekspor")[0].performClick()
                    composeRule.waitForIdle(); composeRule.onAllNodesWithText("Atasan")[0].performClick()
                    composeRule.onAllNodesWithText("T.T. Atasan")[0].performClick()
                }
                // Tanda tangan tersimpan harus terbaca di tema terang maupun gelap
                val ttd = File(context.filesDir, "signature_atasan.png")
                com.penagaya.util.ImporTandaTangan.simpan(com.penagaya.util.ImporTandaTangan.dariGoresan(android.graphics.Path().apply {
                    moveTo(45f, 95f); cubicTo(20f, 50f, 30f, 5f, 75f, 2f); cubicTo(110f, 10f, 60f, 90f, 10f, 98f); cubicTo(-5f, 90f, 60f, 50f, 85f, 40f)
                })!!, ttd)
                capture(device, "p2_tanda-tangan-tersimpan", failures) {
                    bukaAktivitas(); gulirKe("Ekspor"); composeRule.onAllNodesWithText("Ekspor")[0].performClick()
                    composeRule.waitForIdle(); composeRule.onAllNodesWithText("Atasan")[0].performClick()
                    composeRule.onAllNodesWithText("T.T. Atasan")[0].performClick()
                }
                ttd.delete()
                if (!device.name.startsWith("L")) capture(device, "q_tandai", failures) {
                    bukaAktivitas(); composeRule.onAllNodesWithContentDescription("Opsi")[0].performClick()
                    composeRule.waitForIdle(); composeRule.onAllNodesWithText("Tandai")[0].performClick()
                }
                capture(device, "r_tambah-template", failures) {
                    bukaAktivitas(); composeRule.onAllNodesWithText("Tambah Aktivitas")[0].performClick()
                    composeRule.waitForIdle(); composeRule.onAllNodesWithText("Tambah")[0].performScrollTo().performClick()
                }
                for ((nama, teks) in listOf("k_info" to "Information", "m_bukti-dukung" to "Bukti Dukung"))
                    capture(device, nama, failures) {
                        bukaMenu()
                        composeRule.waitForIdle()
                        klikMenu(teks)
                    }
                for ((nama, judul) in listOf("k2_info-skp" to "Kamera GPS", "k3_info-portal" to "Backup & Restore", "k4_info-bawah" to "Ringan & Responsif"))
                    capture(device, nama, failures) {
                        bukaMenu(); composeRule.waitForIdle(); klikMenu("Information")
                        composeRule.waitForIdle(); composeRule.onNodeWithText(judul).performScrollTo()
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

    /** Judul di kepala Kalender; daftar pengingat di bawahnya juga memuat nama bulan yang sama. */
    private fun bukaPilihanBulan() {
        composeRule.onNode(androidx.compose.ui.test.SemanticsMatcher("judul Kalender") { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label == "Pilih bulan" }).performClick()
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

    /** Buka pratinjau PDF lalu tutup: isian Bukti Dukung harus tetap ada. */
    @Test
    fun isianBuktiDukungTidakHilangSetelahPratinjau() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("update_checker_prefs", Context.MODE_PRIVATE).edit().putLong("last_check_ms", System.currentTimeMillis()).commit()
        context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE).edit().putBoolean("notification_permission_asked", true).commit()
        seedData(context)
        RuntimeEnvironment.setQualifiers("in-rID-w360dp-h780dp-notnight-xxhdpi")
        RuntimeEnvironment.setFontScale(1f)
        val salah = mutableListOf<String>()
        var selesai = false
        capture(Device("BD", "", 1f), "kembali-dari-pratinjau", salah) {
            bukaMenu()
            klikMenu("Bukti Dukung")
            composeRule.waitForIdle()
            val materi = composeRule.onNodeWithContentDescription("Materi/tema")
            materi.performScrollTo()
            materi.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText) { it(androidx.compose.ui.text.AnnotatedString("Keutamaan sedekah")) }
            composeRule.onAllNodesWithText("Pratinjau PDF")[0].performClick()
            composeRule.waitUntil(20_000) { composeRule.onAllNodesWithText("Preview PDF").fetchSemanticsNodes().isNotEmpty() }
            composeRule.onNodeWithContentDescription("Tutup").performClick()
            composeRule.waitForIdle()
            check(composeRule.onAllNodesWithText("Preview PDF").fetchSemanticsNodes().isEmpty()) { "pratinjau belum tertutup" }
            check(composeRule.onAllNodesWithText("Keutamaan sedekah").fetchSemanticsNodes().isNotEmpty()) { "isian hilang" }
            check(composeRule.onAllNodesWithText("Pratinjau PDF").fetchSemanticsNodes().isNotEmpty()) { "formulir tertutup" }
            selesai = true
        }
        if (salah.isNotEmpty() || !selesai) throw AssertionError(salah.joinToString("\n"))
    }

    /** Beranda di banyak ukuran layar: tidak menindih, tidak menyentuh garis kubah, dan tidak terpotong. */
    @Test
    fun berandaPasDiSemuaUkuran() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("update_checker_prefs", Context.MODE_PRIVATE).edit().putLong("last_check_ms", System.currentTimeMillis()).commit()
        context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE).edit().putBoolean("notification_permission_asked", true).commit()
        seedData(context)
        val ukuran = listOf(
            Triple(280, 653, "xxhdpi"), Triple(320, 568, "xhdpi"), Triple(360, 640, "xhdpi"), Triple(360, 800, "xxhdpi"), Triple(436, 970, "xxhdpi"), Triple(384, 960, "xxhdpi"),
            Triple(600, 960, "hdpi"), Triple(673, 841, "xhdpi"), Triple(777, 1163, "xhdpi"), Triple(800, 1280, "mdpi"), Triple(1024, 1366, "mdpi"),
            Triple(640, 360, "xhdpi"), Triple(915, 412, "xxhdpi"), Triple(841, 673, "xhdpi"), Triple(960, 600, "hdpi"), Triple(1163, 777, "xhdpi"), Triple(1280, 720, "xhdpi"), Triple(1366, 1024, "mdpi"), Triple(1920, 1080, "mdpi"),
        )
        val salah = mutableListOf<String>()
        for ((w, h, dpi) in ukuran) for (huruf in listOf(1.0f, 1.3f)) {
            RuntimeEnvironment.setQualifiers("in-rID-w${w}dp-h${h}dp-${if (w > h) "land" else "port"}-notnight-$dpi")
            RuntimeEnvironment.setFontScale(huruf)
            val nama = "U_${w}x${h}_huruf-${(huruf * 100).toInt()}"
            capture(Device(nama, "", huruf), "a_beranda", salah) {
                val simpul = composeRule.onAllNodes(androidx.compose.ui.test.isRoot())[0].fetchSemanticsNode()
                val akar = simpul.boundsInRoot
                val d = simpul.layoutInfo.density.density
                fun kotak(teks: String) = composeRule.onAllNodesWithText(teks).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.takeIf { it.height > 0f }
                val judul = kotak("SuperApp")
                val kubah = com.penagaya.ui.BatikLatar.arch(akar.width, akar.height, d)
                val bagian = listOf("PENAGAYA", "SuperApp", "Profil Pengguna", "Kalender & Penanggalan", "Pena AI", "+ Aktivitas", "e-PA", "Pusaka", "Menu lainnya", "pena", "gaya").mapNotNull { t -> kotak(t)?.let { t to it } }
                for (i in bagian.indices) for (j in i + 1 until bagian.size) if (bagian[i].second.overlaps(bagian[j].second)) salah += "$nama: ${bagian[i].first} menindih ${bagian[j].first}"
                for ((t, b) in bagian) if (b.left < 0 || b.right > akar.width + 1) salah += "$nama: $t keluar dari samping"
                // Area ketuk kartu profil dimulai di tepi atas kartunya: harus di bawah garis emas
                val profil = kotak("Profil Pengguna")
                if (judul == null || profil == null) salah += "$nama: judul atau profil tidak tampil"
                else if (profil.top < kubah.baseY + com.penagaya.ui.BatikLatar.STROKE_DP / 2 * d) salah += "$nama: kartu profil menyentuh garis kubah"
                val menu = kotak("Menu lainnya"); val kaki = kotak("pena")
                if (menu != null && kaki != null && menu.bottom + 4 * d > kaki.top) salah += "$nama: pena-gaya tertutup bar menu"
                if (h >= 640 && huruf == 1.0f && (menu == null || menu.bottom > akar.height)) salah += "$nama: bar menu tidak muat di layar"
            }
        }
        if (salah.isNotEmpty()) throw AssertionError(salah.joinToString("\n"))
    }

    private var aktivitas: android.app.Activity? = null

    private fun capture(device: Device, screen: String, failures: MutableList<String>, navigate: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { aktivitas = it }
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
                name = "NAMA PEGAWAI, S.Ag.",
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
        // Kuning, biru muda, dan bawaan: judulnya harus terbaca di kartu warna apa pun
        listOf("Bahan Khutbah" to "#FFEB3B", "Daftar Majelis Binaan" to "#00BCD4", "Rapat Koordinasi" to "#3F3A3C").forEach { (j, c) -> db.noteDao().insertNote(com.penagaya.data.database.entity.Note(title = j, content = "Catatan contoh untuk memeriksa warna judul.", iconName = "Note", color = c)) }
        val today = LocalDate.now()
        com.penagaya.data.ReminderPreferences.setRemindersJson(context, """{"$today":["Siapkan bahan khutbah","Kirim laporan bulanan"],"${today.withDayOfMonth(9)}":["Rapat koordinasi"]}""")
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
