package com.penagaya.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.AiPreferences
import com.penagaya.ui.PenaAiScreen
import com.penagaya.ui.theme.PenagayaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Merender layar Pena AI (PNG di app/build/screenshots/) dan memeriksa alur dasarnya. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w384dp-h832dp-notnight-xhdpi")
class PenaAiScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val outDir = File("build/screenshots").apply { mkdirs() }

    private val jawaban = """
        Sabar adalah menahan diri untuk tetap taat dan tidak mengeluh kepada selain Allah ketika menghadapi kesulitan.

        Imam al-Junaid ketika ditanya tentang sabar menjawab:

        تجرع المرارة من غير تعبيس
        (الرسالة القشيرية — عبد الكريم القشيري، ج ١، ص ٣٢٢)
        Artinya: Menelan kepahitan tanpa bermuka masam.

        Dalam keseharian, sabar tampak pada tiga keadaan:
        1. Sabar dalam menjalankan ketaatan.
        2. Sabar dalam menjauhi maksiat.
        3. Sabar ketika ditimpa musibah.

        ${PenaAi.SOURCES_HEADER}
        • الرسالة القشيرية — عبد الكريم القشيري, juz 1, hlm. 322 — https://shamela.ws/book/9953/308
        • Tafsir Al-Jalalain atas QS. Al-Baqarah [2]: 153
    """.trimIndent()

    /** Tafsir al-Jalalain atas QS. Al-Baqarah: 153, dari data yang sama dengan aplikasi. */
    private val TAFSIR_CONTOH = "﴿يا أيّها الَّذِينَ آمَنُوا اسْتَعِينُوا﴾ عَلى الآخِرَة ﴿بِالصَّبْرِ﴾ عَلى الطّاعَة والبَلاء ﴿والصَّلاة﴾ خَصَّها بِالذِّكْرِ لِتَكَرُّرِها وعِظَمها ﴿إنّ اللَّه مَعَ الصّابِرِينَ﴾ بِالعَوْنِ"

    @Before fun siapkan() = runBlocking {
        PenaGate.setUnlocked(context, true)
        PenaAi.Store.clear(context)
        context.getSharedPreferences("pena_ui_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        AiPreferences.saveKey(context, PenaAi.Provider.GEMINI, "")
    }
    @After fun bersihkan() = runBlocking {
        PenaAi.Store.clear(context)
        context.getSharedPreferences("pena_ui_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        AiPreferences.saveKey(context, PenaAi.Provider.GEMINI, "")
    }

    private fun isi(kunci: Boolean = true, riwayat: Boolean = true) = runBlocking {
        if (kunci) AiPreferences.saveKey(context, PenaAi.Provider.GEMINI, "contoh-kunci-uji-0000")
        if (riwayat) {
            val now = System.currentTimeMillis(); val hari = 86_400_000L
            listOf("Apa makna sabar menurut ulama tasawuf?" to 0L, "Uraian kegiatan Bimwin" to 1L, "Khutbah Jumat menjaga lisan" to 3L,
                "Hukum bepergian pada hari Jumat sebelum zawal" to 5L, "Kultum syukur nikmat" to 20L).forEachIndexed { i, (t, d) ->
                PenaAi.Store.save(context, PenaAi.Conversation("c$i", t, now - d * hari, listOf(PenaAi.Message("user", t), PenaAi.Message("model", jawaban))))
            }
        }
    }

    private fun tampilkan(gelap: Boolean = false, onBack: () -> Unit = {}) {
        rule.setContent {
            PenagayaTheme(darkTheme = gelap, forceFontDark = gelap) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 640.dp).fillMaxWidth()) { PenaAiScreen(gelap, onBack, onTambahAktivitas = { a, b -> aktivitas = a to b }) {} }
                }
            }
        }
        tunggu()
    }

    private fun tunggu() { repeat(6) { rule.waitForIdle(); Thread.sleep(60) }; rule.mainClock.advanceTimeBy(800); rule.waitForIdle() }

    private fun bukaKunci() {
        rule.onNodeWithText("Pengaturan").performClick(); tunggu()
        rule.onNodeWithText("Kunci API").performClick()
    }

    private fun bukaPanel() {
        rule.onNodeWithContentDescription("Menu dan riwayat").performClick()
        tunggu()
    }

    private fun bukaObrolan() {
        bukaPanel()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Apa makna sabar menurut ulama tasawuf?").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Apa makna sabar menurut ulama tasawuf?").performClick()
        tunggu()
    }

    @Suppress("UNCHECKED_CAST")
    private fun simpan(nama: String) {
        rule.runOnIdle {
            val main = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            val canvas = Canvas(bmp)
            val wmg = Class.forName("android.view.WindowManagerGlobal")
            val views = wmg.getDeclaredField("mViews").apply { isAccessible = true }.get(wmg.getMethod("getInstance").invoke(null)) as List<android.view.View>
            for (v in views) {
                if (!v.isShown || v.width == 0) continue
                if (v !== main) canvas.drawColor(0x66000000) // peredup di belakang dialog
                val loc = IntArray(2); v.getLocationOnScreen(loc)
                canvas.save(); canvas.translate(loc[0].toFloat(), loc[1].toFloat()); v.draw(canvas); canvas.restore()
            }
            File(outDir, "pena_$nama.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun terkunciSampaiDiizinkan() {
        PenaGate.setUnlocked(context, false)
        isi(); tampilkan()
        rule.onNodeWithText("Terkunci").assertIsDisplayed()
        rule.onNodeWithText("Menunggu izin Pengembang Penagaya.").assertIsDisplayed()
        // Latar tidak bisa dipakai: kolom ketik asli tidak ada
        rule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        simpan("00_terkunci")
        // Kurang dari 5 ketukan: kolom kata sandi belum muncul
        repeat(4) { rule.onNodeWithText("Terkunci").performClick() }
        tunggu()
        rule.onAllNodesWithText("Izin Pengembang").assertCountEquals(0)
        // Ketukan ke-5 membuka kolom kata sandi. Kolom ketik di dalam jendela dialog tidak pernah "diam"
        // di Robolectric, jadi dialognya tidak dirender di sini; pencocokan kata sandi diuji di PenaGateFlowTest.
        assertTrue(!PenaGate.unlocked(context).value)
        PenaGate.setUnlocked(context, true)
    }

    @Test fun terkunciGelap() {
        PenaGate.setUnlocked(context, false)
        isi(); tampilkan(gelap = true)
        rule.onNodeWithText("Terkunci").assertIsDisplayed()
        simpan("00c_terkunci-gelap")
        PenaGate.setUnlocked(context, true)
    }

    @Test fun layarAwalBersih() {
        isi(); tampilkan()
        rule.onNodeWithText("Tanya Pena AI…").assertIsDisplayed()
        rule.onAllNodesWithText("silaturahmi", substring = true).assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Kembali").assertCountEquals(0)
        // Ikon jam/baterai gelap di latar terang
        rule.runOnIdle { rule.activity.window.let { assertTrue(androidx.core.view.WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars) } }
        simpan("1_awal")
    }

    @Test fun panelSampingDanTombolKembaliHp() {
        var keluar = 0
        isi(); tampilkan { keluar++ }
        bukaPanel()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Uraian kegiatan Bimwin").fetchSemanticsNodes().isNotEmpty() }
        listOf("Pengaturan", "Hapus riwayat").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        // Alat pengembang dan ikon hapus per baris tidak tampil untuk pengguna umum
        rule.onAllNodesWithText("Uji mutu").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Hapus obrolan").assertCountEquals(0)
        simpan("2_panel")
        // Tombol kembali HP: pertama menutup panel, berikutnya keluar dari Pena AI
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }; tunggu()
        assertEquals(0, keluar)
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }; tunggu()
        assertEquals(1, keluar)
    }

    @Test fun percakapanLaluObrolanBaru() {
        isi(); tampilkan(); bukaObrolan()
        rule.onNodeWithText("Lihat sumber (2)").performScrollTo().assertIsDisplayed()
        simpan("3_obrolan")
        rule.onNodeWithText("Salin").assertExists(); rule.onNodeWithContentDescription("Lainnya").assertExists()
        rule.onNodeWithText("Lihat sumber (2)").performClick(); tunggu(); simpan("4_sumber")
        rule.onNode(hasText("Buka kitab ↗"), useUnmergedTree = true).performClick(); tunggu()
        rule.onNodeWithText("Membuka Maktabah Syamilah…").assertIsDisplayed()
        listOf("Bagikan tautan", "Buka di peramban").forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        simpan("16_web")
        kembaliDialog()
        rule.onNodeWithContentDescription("Tutup").performClick(); tunggu()
        rule.onNodeWithContentDescription("Obrolan baru").performClick(); tunggu()
        rule.onNodeWithText("ada yang bisa dibantu?", substring = true).assertIsDisplayed()
    }

    private fun kembaliDialog() {
        rule.runOnIdle { (org.robolectric.shadows.ShadowDialog.getLatestDialog() as androidx.activity.ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        tunggu()
    }

    @Test fun tahapKerjaSederhana() {
        rule.setContent {
            PenagayaTheme(darkTheme = false, forceFontDark = false) {
                androidx.compose.foundation.layout.Column {
                    listOf("Merencanakan dalil…", "Menulis jawaban (Gemini)…", "Memeriksa kutipan di kitab…").forEach { com.penagaya.ui.ThinkingLine(it, false) }
                }
                com.penagaya.ui.PenaWritingDialog(false, "Mengambil ayat, ibarat kitab, dan bahtsul masail NU Online…", "", null, {}, {})
            }
        }
        rule.waitForIdle()
        listOf("dalil", "kitab", "NU Online", "Gemini", "mushaf").forEach { rule.onAllNodesWithText(it, substring = true, ignoreCase = true).assertCountEquals(0) }
        simpan("19_berpikir")
    }

    @Test fun halamanUjiMutu() {
        isi(); tampilkan(); bukaPanel(); munculkanUji(); rule.onNodeWithText("Uji mutu").performClick(); tunggu()
        rule.onNodeWithText("Mulai uji (42 soal)").assertIsDisplayed(); simpan("17_uji")
        kembaliDialog()
        rule.onAllNodesWithText("Mulai uji (42 soal)").assertCountEquals(0)
    }

    @Test fun halamanTafsir() {
        isi()
        // Tafsir contoh ditaruh di cache agar tidak bergantung internet
        File(context.cacheDir, "pena_ai_sumber").mkdirs()
        File(context.cacheDir, "pena_ai_sumber/t_ar-tafsir-al-jalalayn_2_153.json").writeText(org.json.JSONObject().put("text", TAFSIR_CONTOH).toString())
        PenaAi.Store.save(context, PenaAi.Conversation("t", "Ayat tentang sabar", System.currentTimeMillis() + 1000,
            listOf(PenaAi.Message("user", "Ayat tentang sabar"), PenaAi.Message("model", "Allah memerintahkan sabar dan shalat.\n\n{{AYAT 2:153}}"))))
        tampilkan(); bukaPanel(); rule.onNodeWithText("Ayat tentang sabar").performClick(); tunggu()
        rule.onNodeWithContentDescription("Lainnya").performScrollTo().performClick(); tunggu(); rule.onNodeWithText("Ulangi").assertIsDisplayed(); rule.onNodeWithText("Tafsir Ayatnya").performClick(); tunggu()
        rule.onNodeWithText("Tafsir QS. Al-Baqarah: 153").assertIsDisplayed()
        simpan("18_tafsir")
    }

    @Test fun pilihanPanjangJawaban() {
        isi(); tampilkan(); rule.onNodeWithText("Pendek").performClick(); tunggu()
        listOf("Sedang", "Panjang", "Detail dan mendalam").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        simpan("32_panjang"); rule.onNodeWithText("Detail dan mendalam").performClick(); tunggu()
        rule.onNodeWithText("Detail dan mendalam").assertIsDisplayed(); simpan("33_panjang_dipilih")
        assertEquals(PenaPanjang.MENDALAM, PenaPanjang.load(context))
    }

    @Test fun pilihanPanjangGelap() { isi(); tampilkan(gelap = true); rule.onNodeWithText("Pendek").performClick(); tunggu(); simpan("34_gelap_panjang") }

    private fun bukaKhutbah(gelap: Boolean) {
        isi()
        val naskah = "Menjaga Lisan dan Tutur Kata\n\nKHUTBAH PERTAMA\n\n" + PenaKhutbah.expand("{{KHUTBAH PEMBUKA I}}") +
            "\n\nMa'asyiral muslimin rahimakumullah, marilah kita tingkatkan takwa dengan menjaga lisan dari ghibah dan dusta.\n\nKHUTBAH KEDUA\n\n" + PenaKhutbah.expand("{{KHUTBAH PEMBUKA II}}")
        PenaAi.Store.save(context, PenaAi.Conversation("k", "Khutbah lisan", System.currentTimeMillis() + 1000,
            listOf(PenaAi.Message("user", "Khutbah lisan"), PenaAi.Message("model", naskah))))
        tampilkan(gelap = gelap); bukaPanel(); rule.onNodeWithText("Khutbah lisan").performClick(); tunggu()
        // Naskah panjang: gulir ke bawah dengan tombol panah, baru tombol di bawah jawaban terlihat
        rule.onNodeWithContentDescription("Ke bagian bawah").performClick(); tunggu()
    }

    /** "Kata A ganti B" diganti aplikasi sendiri di naskah yang sama, lalu ditawarkan untuk diingat. */
    @Test fun gantiKataLaluIngat() {
        isi()
        val naskah = "Njagi Lisan\n\nKHUTBAH PERTAMA\n\nPara jamaah ingkang dipun rahmati Allah, sumangga kita nggilut takwa kanthi njagi lisan saking ghibah saha goroh, awit lisan menika saged dados sebab kabegjan nanging ugi saged dados sebab cilaka.\n\nKHUTBAH KEDUA\n\nSumangga kita nggilut kesabaran ing sadinten-dinten supados gesang kita pikantuk berkah saking Allah."
        PenaAi.Store.save(context, PenaAi.Conversation("j", "Khutbah Jawa", System.currentTimeMillis() + 1000, listOf(PenaAi.Message("user", "Khutbah Jawa"), PenaAi.Message("model", naskah))))
        tampilkan(); bukaPanel(); rule.onNodeWithText("Khutbah Jawa").performClick(); tunggu()
        rule.onNodeWithText("Tanya Pena AI…").performTextInput("Kata nggilut ganti nindakaken"); tunggu()
        val kirim = hasClickAction() and (hasContentDescription("Kirim") or hasAnyDescendant(hasContentDescription("Kirim")))
        rule.onNode(kirim).performClick()
        rule.waitUntil(15_000) { rule.waitForIdle(); rule.onAllNodesWithText("Ingat untuk seterusnya?").fetchSemanticsNodes().isNotEmpty() }; tunggu(); simpan("33_ingat_koreksi")
        val hasil = PenaAi.Store.all(context).first { it.id == "j" }.messages.last().text
        assertEquals(naskah.replace("nggilut", "nindakaken"), hasil)
        rule.onNodeWithText("Ingat").performScrollTo().performClick(); tunggu()
        assertEquals(listOf(PenaKoreksi.Butir("nggilut", "nindakaken", true)), PenaKoreksi.daftar)
        rule.onAllNodesWithText("Ingat untuk seterusnya?").assertCountEquals(0)
        bukaPanel(); rule.onNodeWithText("Periksa Naskah").assertIsDisplayed(); simpan("34_panel")
        rule.onNodeWithText("Pengaturan").performClick(); tunggu(); rule.onNodeWithText("1 kata diingat").assertExists(); simpan("35_pengaturan")
        PenaKoreksi.hapus(context, PenaKoreksi.daftar.first())
    }

    private var aktivitas: Pair<String, String>? = null
    private val tombolKirim get() = rule.onNode(hasClickAction() and (hasContentDescription("Kirim") or hasAnyDescendant(hasContentDescription("Kirim"))))

    /** Uraian aktivitas mengisi formulir; naskah asalnya menjadi nama kegiatan. */
    @Test fun uraianKeAktivitas() {
        isi()
        val naskah = "Menjaga Lisan\n\nKHUTBAH PERTAMA\n\nMa'asyiral muslimin rahimakumullah, marilah kita menjaga lisan dari ghibah dan dusta."
        val uraian = "Menyampaikan khutbah bertema menjaga lisan dari ghibah dan dusta, dengan ajakan menahan diri dari ucapan yang menyakiti sesama."
        PenaAi.Store.save(context, PenaAi.Conversation("u", "Khutbah lisan", System.currentTimeMillis() + 1000, listOf(PenaAi.Message("user", "Khutbah lisan"), PenaAi.Message("model", naskah), PenaAi.Message("user", "Jadikan uraian aktivitas"), PenaAi.Message("model", uraian))))
        tampilkan(); bukaPanel(); rule.onNodeWithText("Khutbah lisan").performClick(); tunggu(); rule.onNodeWithText("Jadikan").assertExists(); simpan("36_uraian")
        rule.onAllNodesWithText("Tambah ke Aktivitas").assertCountEquals(1); rule.onNodeWithText("Tambah ke Aktivitas").performScrollTo().performClick()
        assertEquals("Khutbah: Menjaga Lisan" to uraian, aktivitas)
    }

    /** Tema dan tempat yang sama: jawaban belum dibuat sebelum pengguna memilih. */
    @Test fun pernahDisampaikan() {
        isi(riwayat = false)
        PenaSampai.simpan(context, PenaSampai.Butir("s", "Syukur lan Muhasabah", "QS. Ibrahim: 7", "Masjid Al-Ikhlas", java.time.LocalDate.of(2027, 1, 1).toEpochDay()))
        try {
            tampilkan(); rule.onNodeWithText("Tanya Pena AI…").performTextInput("Khutbah tentang syukur untuk Masjid Al-Ikhlas"); tunggu(); tombolKirim.performClick(); tunggu()
            rule.onNodeWithText("Pernah disampaikan di sini").assertIsDisplayed(); simpan("37_pernah")
            rule.onNodeWithText("Ganti Tema").performScrollTo().performClick(); tunggu()
            rule.onAllNodesWithText("Pernah disampaikan di sini").assertCountEquals(0); rule.onNode(hasSetTextAction()).assertTextContains("Khutbah tentang syukur untuk Masjid Al-Ikhlas")
        } finally { PenaSampai.hapus(context, "s") }
    }

    @Config(sdk = [34], qualifiers = "in-rID-w800dp-h360dp-land-notnight-xhdpi") @Test fun awalMendatar() { isi(); tampilkan(); rule.onNodeWithText("Tanya Pena AI…").assertIsDisplayed(); simpan("38_awal-mendatar") }
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.6f) @Test fun awalKecilHurufBesar() { isi(); tampilkan(gelap = true); rule.onNodeWithText("Tanya Pena AI…").assertIsDisplayed(); simpan("39_awal-kecil") }

    @Test fun modeMimbar() {
        bukaKhutbah(false); rule.onNodeWithText("Mimbar").performScrollTo().performClick(); tunggu(); rule.onNodeWithText("Mode Mimbar").assertIsDisplayed(); rule.onNodeWithText("Khutbah kedua").assertIsDisplayed()
        rule.onNodeWithContentDescription("Perbesar huruf").performClick(); tunggu(); simpan("27_mimbar")
        rule.onNodeWithText("Khutbah kedua").performClick(); tunggu(); simpan("28_mimbar_kedua")
    }

    @Test fun modeMimbarGelap() { bukaKhutbah(true); rule.onNodeWithText("Mimbar").performScrollTo().performClick(); tunggu(); rule.onNodeWithText("Mode Mimbar").assertIsDisplayed(); simpan("29_gelap_mimbar") }

    @Test fun laporkanJawaban() {
        bukaKhutbah(false); rule.onNodeWithContentDescription("Lainnya").performScrollTo().performClick(); tunggu(); simpan("29b_lainnya"); rule.onNodeWithText("Laporkan Jawaban").performClick(); tunggu(); rule.onNodeWithText("Laporkan jawaban").assertIsDisplayed()
        rule.onNodeWithText("Terjemahan keliru").performClick(); tunggu(); simpan("30_laporkan")
        rule.onNodeWithText("Buka email").performScrollTo().assertIsEnabled(); simpan("31_laporkan_bawah")
    }

    @Test fun mengetikMengaktifkanTombolKirim() {
        isi(); tampilkan()
        val kirim = hasClickAction() and hasAnyDescendant(hasContentDescription("Kirim"))
        rule.onNode(kirim or (hasClickAction() and hasContentDescription("Kirim"))).assertIsNotEnabled()
        rule.onNodeWithText("Tanya Pena AI…").performTextInput("Apa hukum menjamak shalat karena hujan menurut mazhab Syafi'i, dan apa saja syaratnya?")
        tunggu()
        rule.onNode(kirim or (hasClickAction() and hasContentDescription("Kirim"))).assertIsEnabled()
        simpan("5_mengetik")
    }

    @Test fun pengaturanAwalKunci() { isi(kunci = false, riwayat = false); tampilkan(); rule.onNodeWithText("Aktifkan Pena AI").assertIsDisplayed(); simpan("6_aktifkan") }

    @Test fun namaPanggilanUntukSapaan() {
        isi(); tampilkan(); rule.onNodeWithText("Assalamu'alaikum,\nada yang bisa dibantu?").assertIsDisplayed()
        bukaPanel(); rule.onNodeWithText("Pengaturan").performClick(); tunggu()
        rule.onNodeWithText("Misalnya: Ustaz Ahmad").performTextInput("Gus Surya"); tunggu(); simpan("30_pengaturan")
        rule.onNodeWithText("Selesai").performClick(); tunggu()
        rule.onNodeWithText("Assalamu'alaikum, Gus Surya.\nAda yang bisa dibantu?").assertIsDisplayed(); simpan("31_sapaan")
    }

    @Test fun gelapPengaturan() { isi(); tampilkan(gelap = true); bukaPanel(); simpan("32_gelap_panel"); rule.onNodeWithText("Pengaturan").performClick(); tunggu(); simpan("33_gelap_pengaturan") }

    @Test fun dialogKunci() {
        isi(); tampilkan(); bukaPanel(); bukaKunci(); tunggu()
        rule.onNodeWithText("Urutan pemakaian").assertIsDisplayed(); simpan("7_kunci")
    }

    /** SandBase digeser ke atas Gemini: urutannya tersimpan dan langsung berlaku. */
    @Test fun urutanPenyediaBisaDigeser() {
        isi(); kotlinx.coroutines.runBlocking { AiPreferences.saveKey(context, PenaAi.Provider.SANDBASE, "sk-contoh-sandbase-0001"); AiPreferences.saveKey(context, PenaAi.Provider.CLAUDE, "sk-ant-contoh-0002"); AiPreferences.saveOrder(context, listOf(PenaAi.Provider.GEMINI, PenaAi.Provider.SANDBASE, PenaAi.Provider.CLAUDE)) }
        try {
            tampilkan(); bukaPanel(); bukaKunci(); tunggu(); simpan("26_urutan_awal")
            rule.onNode(hasContentDescription("Geser urutan SandBase")).performTouchInput { down(center); repeat(14) { moveBy(androidx.compose.ui.geometry.Offset(0f, -height / 5f)) } }; tunggu(); simpan("27_sedang_digeser")
            rule.onNode(hasContentDescription("Geser urutan SandBase")).performTouchInput { up() }; tunggu(); simpan("28_urutan_digeser")
            try { rule.waitUntil(5_000) { kotlinx.coroutines.runBlocking { AiPreferences.currentKeys(context) }.providers().first() == PenaAi.Provider.SANDBASE } }
            catch (e: Throwable) { println("URUTAN=" + kotlinx.coroutines.runBlocking { AiPreferences.currentKeys(context) }.order); throw e }
            val order = kotlinx.coroutines.runBlocking { PenaAi.usableOrder(context, AiPreferences.currentKeys(context)) }.map { it.first }
            assertEquals(listOf(PenaAi.Provider.SANDBASE, PenaAi.Provider.GEMINI, PenaAi.Provider.CLAUDE), order)
            rule.onNodeWithText("SandBase").performClick(); tunggu(); simpan("29_urutan_rincian")
        } finally {
            kotlinx.coroutines.runBlocking { AiPreferences.saveKey(context, PenaAi.Provider.SANDBASE, ""); AiPreferences.saveKey(context, PenaAi.Provider.CLAUDE, ""); AiPreferences.saveOrder(context, emptyList()) }
        }
    }

    /** Logo di panel diketuk 5 kali memunculkan menu uji mutu. */
    private fun munculkanUji() {
        val logo = rule.onAllNodes(hasText("Pena AI") and hasClickAction())[0]
        repeat(4) { logo.performClick() }; tunggu()
        rule.onAllNodesWithText("Uji mutu").assertCountEquals(0)
        logo.performClick(); tunggu()
    }

    @Test fun tekanLamaMenghapusSatuObrolan() {
        isi(); tampilkan(); bukaPanel()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Uraian kegiatan Bimwin").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Uraian kegiatan Bimwin").performTouchInput { longClick() }; tunggu()
        rule.onNodeWithText("Hapus obrolan ini?").assertIsDisplayed(); simpan("20_tekan_lama")
        assertEquals(5, PenaAi.Store.all(context).size)
        rule.onNodeWithText("Hapus").performClick(); tunggu()
        assertEquals(listOf("c0", "c2", "c3", "c4"), PenaAi.Store.all(context).map { it.id }.sorted())
    }

    @Test fun gelapAwalDanKunci() { isi(); tampilkan(gelap = true); simpan("21_gelap_awal"); bukaPanel(); bukaKunci(); tunggu(); simpan("22_gelap_kunci") }

    @Test fun gelapSumber() { isi(); tampilkan(gelap = true); bukaObrolan(); rule.onNodeWithText("Lihat sumber (2)").performScrollTo().performClick(); tunggu(); simpan("23_gelap_sumber") }

    @Test fun gelapUji() { isi(); tampilkan(gelap = true); bukaPanel(); munculkanUji(); rule.onNodeWithText("Uji mutu").performClick(); tunggu(); simpan("24_gelap_uji") }

    @Test fun gelapAktifkan() { isi(kunci = false, riwayat = false); tampilkan(gelap = true); simpan("25_gelap_aktifkan") }

    @Test fun gelapHapus() {
        isi(); tampilkan(gelap = true); bukaPanel()
        rule.onNodeWithText("Uraian kegiatan Bimwin").performTouchInput { longClick() }; tunggu(); simpan("26_gelap_hapus")
    }

    @Test fun obrolanGelap() { isi(); tampilkan(gelap = true); bukaObrolan(); simpan("8_gelap_obrolan"); bukaPanel(); simpan("9_gelap_panel") }

    @Config(qualifiers = "in-rID-w800dp-h1200dp-notnight-hdpi")
    @Test fun tablet() { isi(); tampilkan(); simpan("10_tablet_awal"); bukaObrolan(); simpan("11_tablet_obrolan"); bukaPanel(); simpan("12_tablet_panel") }

    @Config(qualifiers = "in-rID-w320dp-h640dp-notnight-xhdpi", fontScale = 1.3f)
    @Test fun hpKecilHurufBesar() { isi(); tampilkan(); simpan("13_kecil_awal"); bukaObrolan(); simpan("14_kecil_obrolan"); bukaPanel(); simpan("15_kecil_panel") }
}
