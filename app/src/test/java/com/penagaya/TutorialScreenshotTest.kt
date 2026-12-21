package com.penagaya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.database.PenagayaDatabase
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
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
 * Tangkapan layar untuk video tutorial: setiap langkah disimpan sebagai PNG utuh (1080×2340)
 * beserta JSON posisi tiap elemen (teks/deskripsi + kotak piksel), supaya sorotan di video presisi.
 * Hasil: app/build/screenshots/tutorial/.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class, qualifiers = "in-rID-w360dp-h780dp-notnight-xxhdpi")
class TutorialScreenshotTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val outDir = File("build/screenshots/tutorial").apply { mkdirs() }
    private val log = StringBuilder()

    private fun menu() {
        bukaMenu(); composeRule.waitForIdle()
    }
    private fun aktivitas() { tapText("Aktivitas Harian") }
    private fun tapText(t: String, i: Int = 0) { composeRule.onAllNodesWithText(t)[i].performClick(); composeRule.waitForIdle() }
    private fun tapDesc(t: String, i: Int = 0) { composeRule.onAllNodesWithContentDescription(t)[i].performClick(); composeRule.waitForIdle() }
    private fun settle() { composeRule.waitForIdle(); composeRule.mainClock.advanceTimeBy(1500); composeRule.waitForIdle() }

    @Test
    fun captureTutorial() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("update_checker_prefs", Context.MODE_PRIVATE)
            .edit().putLong("last_check_ms", System.currentTimeMillis()).commit()
        seedData(context)
        val prefs = context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE)
        val theme = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
        theme.edit().putBoolean("is_dark_theme", false).commit()

        prefs.edit().putBoolean("notification_permission_asked", false).commit()
        capture("t01_izin-notifikasi", dismissPermission = false) { }
        prefs.edit().putBoolean("notification_permission_asked", true).commit()

        capture("t02_beranda") { }
        capture("t03_profil") { tapText("Profil Pengguna") }
        capture("t04_profil-atasan") {
            tapText("Profil Pengguna")
            composeRule.onAllNodesWithText("NIP Atasan", substring = true, useUnmergedTree = true)[0].performScrollTo()
        }
        capture("t05_profil-simpan") {
            tapText("Profil Pengguna")
            composeRule.onAllNodesWithText("Simpan Profil", substring = true)[0].performScrollTo()
        }
        capture("t06_foto-profil") { tapDesc("Belum ada foto profil") }
        capture("t07_menu") { menu() }
        capture("t08_kalender") { menu(); composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick() }
        capture("t09_pengingat") {
            menu(); composeRule.onAllNodesWithText("Buka", substring = true)[0].performClick(); settle()
            tapText(LocalDate.now().plusDays(if (LocalDate.now().dayOfMonth > 25) -3 else 3).dayOfMonth.toString())
        }
        capture("t10_tambah-aktivitas") { aktivitas(); tapText("Tambah Aktivitas") }
        capture("t11_kegiatan") { aktivitas(); tapText("Pembinaan Badan Kesejahteraan Masjid (BKM) Desa Sumberdadi") }
        capture("t12_opsi-aktivitas") { aktivitas(); tapDesc("Opsi") }
        capture("t13_pilih-bulan") { aktivitas(); tapText("Pilih Bulan") }
        capture("t14_ekspor") { aktivitas(); tapText("Ekspor") }
        capture("t15_ekspor-pdf") { aktivitas(); tapText("Ekspor"); settle(); tapText("Ekspor ke PDF") }
        capture("t16_bukti-dukung") { menu(); tapDesc("Bukti Dukung") }
        capture("t17_catatan") { menu(); tapDesc("Catatan") }
        capture("t18_catatan-editor") { menu(); tapDesc("Catatan"); settle(); tapText("Makna Sabar") }
        capture("t19_info") { menu(); tapDesc("Information") }
        capture("t20_cadangan") { menu(); tapDesc("Backup Data") }
        theme.edit().putBoolean("is_dark_theme", true).commit()
        capture("t21_beranda-gelap") { }
        capture("t22_menu-gelap") { menu() }
        theme.edit().clear().commit()
        File(outDir, "_laporan.txt").writeText(log.toString().ifEmpty { "Semua langkah berhasil.\n" })
    }

    private fun bukaMenu() {
        composeRule.onAllNodes(androidx.compose.ui.test.hasScrollToNodeAction())[0]
            .performScrollToNode(androidx.compose.ui.test.hasText("Menu lainnya"))
        composeRule.onAllNodesWithText("Menu lainnya")[0].performClick()
        composeRule.waitForIdle()
    }

    private fun capture(name: String, dismissPermission: Boolean = true, navigate: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            composeRule.waitForIdle()
            if (dismissPermission) runCatching { composeRule.onAllNodesWithText("Nanti")[0].performClick(); composeRule.waitForIdle() }
            try { navigate(); settle() } catch (e: Throwable) {
                log.append("$name: navigasi gagal (${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()})\n")
            }
            val nodes = JSONArray()
            runCatching {
                composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().forEach { collect(it, nodes) }
            }.onFailure { log.append("$name: semantik gagal (${it.message?.lineSequence()?.firstOrNull()})\n") }
            File(outDir, "$name.json").writeText(nodes.toString(1))
            scenario.onActivity { activity ->
                val main = activity.window.decorView
                val bitmap = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                val canvas = Canvas(bitmap)
                for (root in rootViews().ifEmpty { listOf(main) }) {
                    if (!root.isShown || root.width == 0) continue
                    val loc = IntArray(2); root.getLocationOnScreen(loc)
                    canvas.save(); canvas.translate(loc[0].toFloat(), loc[1].toFloat()); root.draw(canvas); canvas.restore()
                }
                File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        } catch (e: Throwable) {
            log.append("$name: gagal merender (${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()})\n")
        } finally {
            scenario.close()
        }
    }

    private fun collect(node: SemanticsNode, out: JSONArray) {
        val c = node.config
        val text = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
        val desc = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
        val edit = c.getOrNull(SemanticsProperties.EditableText)?.text
        if (!text.isNullOrBlank() || !desc.isNullOrBlank() || !edit.isNullOrBlank()) {
            val p = node.positionOnScreen; val s = node.size
            out.put(JSONObject().apply {
                put("text", text ?: ""); put("desc", desc ?: ""); put("edit", edit ?: "")
                put("l", p.x.toInt()); put("t", p.y.toInt()); put("r", (p.x + s.width).toInt()); put("b", (p.y + s.height).toInt())
            })
        }
        node.children.forEach { collect(it, out) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun rootViews(): List<android.view.View> = try {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val instance = wmg.getMethod("getInstance").invoke(null)
        val field = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        (field.get(instance) as List<android.view.View>).toList()
    } catch (_: Throwable) { emptyList() }

    private fun seedData(context: Context) = runBlocking {
        val db = PenagayaDatabase.getDatabase(context)
        db.userProfileDao().upsertUserProfile(
            UserProfile(
                name = "MUH RIKA SURYAWAN, S.H.", nip = "199001012020121001",
                position = "Penyuluh Agama Islam Ahli Pertama", rank = "Penata Muda", group = "III/a"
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
        listOf(
            "Pembinaan Badan Kesejahteraan Masjid (BKM) Desa Sumberdadi" to "Melaksanakan pembinaan pengelolaan masjid dan administrasi takmir",
            "Pelaksanaan Kegiatan Jumat Berkah di Masjid Agung" to "Melaksanakan pembersihan dan penataan masjid bersama jamaah",
            "Pembacaan Doa pada Acara Rutinan Majelis Taklim" to "Menghadiri serta memimpin pembacaan doa bersama",
            "Bimbingan Perkawinan Calon Pengantin" to "Memberikan materi 5 Pilar Keluarga Sakinah",
        ).forEachIndexed { i, (name, desc) ->
            val millis = today.minusDays(i.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            db.activityDao().insertActivity(Activity(activityName = name, workDescription = desc, date = millis))
        }
    }
}
