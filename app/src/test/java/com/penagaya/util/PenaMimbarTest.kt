package com.penagaya.util

import com.penagaya.ui.LineKind
import com.penagaya.ui.PenaLaporan
import com.penagaya.ui.isPulpitText
import com.penagaya.ui.pulpitLines
import com.penagaya.ui.pulpitMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaMimbarTest {
    @Test fun modelTerbaikDicobaDiSemuaKunciDulu() {
        val models = listOf("gemini-3.5-flash", "gemini-3.5-flash-lite", "gemini-3.0-flash")
        val order = PenaAi.geminiOrder(listOf("k1", "k2", "k3"), models, { k, m -> k == "k1" && m == "gemini-3.5-flash" }) { if (it == "k2") 9 else 0 }
        assertEquals("k3" to "gemini-3.5-flash", order[0])
        assertEquals("k2" to "gemini-3.5-flash", order[1])
        assertEquals(listOf("k1", "k3", "k2").map { it to "gemini-3.0-flash" }, order.subList(2, 5))
        assertTrue(order.takeLast(3).all { it.second.contains("lite") })
    }

    @Test fun penuhDihitungPerModel() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        PenaAiUsage.blockModel(ctx, "AIzaKunciTiga1234567", "gemini-3.5-flash", PenaAiUsage.State.PER_MINUTE, now = 1_000)
        assertTrue(PenaAiUsage.isModelBlocked(ctx, "AIzaKunciTiga1234567", "gemini-3.5-flash", now = 30_000))
        assertFalse(PenaAiUsage.isModelBlocked(ctx, "AIzaKunciTiga1234567", "gemini-3.5-flash-lite", now = 30_000))
        assertFalse(PenaAiUsage.isModelBlocked(ctx, "AIzaKunciTiga1234567", "gemini-3.5-flash", now = 70_000))
    }

    @Test fun naskahMimbar() {
        val t = "Menjaga Lisan\n\nKHUTBAH PERTAMA\n\nاَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ\n(إحياء علوم الدين — أبو حامد الغزالي، ج ٣، ص ١٦٤)\n\nJamaah yang dirahmati Allah.\n\nKHUTBAH KEDUA"
        assertEquals(listOf(LineKind.TITLE, LineKind.LABEL, LineKind.ARABIC, LineKind.CITATION, LineKind.PROSE, LineKind.LABEL), pulpitLines(t).map { it.second })
        assertTrue(isPulpitText(t)); assertTrue(isPulpitText("Syukur\n\nAssalamu’alaikum warahmatullahi wabarakatuh."))
        assertFalse(isPulpitText("Hukum menjamak shalat karena hujan adalah boleh."))
        assertEquals(10, pulpitMinutes("Judul.\n" + "kata ".repeat(1099)))
    }

    @Test fun laporanBerisiYangDilihatPengguna() {
        val isi = PenaLaporan.body("Terjemahan keliru", "Arti kata X salah", "Apa arti X?", "Artinya Y", true, "2.0.3")
        listOf("Terjemahan keliru", "Arti kata X salah", "Apa arti X?", "Artinya Y").forEach { assertTrue(it, it in isi) }
        assertFalse("Apa arti X?" in PenaLaporan.body("Lainnya", "", "Apa arti X?", "Y", false, "2.0.3"))
        val i = PenaLaporan.intent("Lainnya", isi)
        assertEquals(android.content.Intent.ACTION_SENDTO, i.action); assertEquals("mailto", i.data?.scheme)
        assertEquals("[Pena AI] Lainnya", i.getStringExtra(android.content.Intent.EXTRA_SUBJECT))
    }

    @Test fun catatanMenjadiNaskah() {
        val n = com.penagaya.ui.naskahCatatan("Makna Sabar", "**Sabar** ada _tiga_.\n\n---\n## Pertama\n۞إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ")
        org.junit.Assert.assertEquals("Makna Sabar\n\nSabar ada tiga.\n\nPertama\n۞إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ", n)
        val b = com.penagaya.ui.pulpitLines(n)
        org.junit.Assert.assertEquals(com.penagaya.ui.LineKind.TITLE, b.first().second); org.junit.Assert.assertEquals(com.penagaya.ui.LineKind.ARABIC, b.last().second)
        org.junit.Assert.assertFalse(b.any { "۞" in it.first })
        org.junit.Assert.assertEquals("Judul\nIsi", com.penagaya.ui.naskahCatatan("judul", "Judul\nIsi"))
    }
}
