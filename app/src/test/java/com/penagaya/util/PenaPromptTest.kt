package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Prompt Pena AI harus sama persis dengan berkas pemilik, dan kode harus memahami format barunya. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PenaPromptTest {
    private fun file(n: String) = javaClass.getResource("/prompt/$n.txt")!!.readText()
    private val P = PenaPrompt

    @Test fun samaPersisDenganBerkasPemilik() {
        val a = file("PenaAi1"); val b = file("PenaAi2")
        listOf(P.CORE, P.RELIGIOUS, P.JAWAB, P.ARTIKEL, P.KHUTBAH_JUMAT, P.KHUTBAH_ID, P.KULTUM, P.TERJEMAH, P.LAPKIN, P.RAPIKAN, P.UMUM, P.NASKAH,
            P.SUMBER, P.HADIS, P.PRIORITAS, P.NUKILAN, P.TIPIS, P.TANPA_SUMBER).forEach { assertTrue(it.take(80), it.length > 40 && it in a) }
        listOf(P.PERENCANA, P.PERENCANA_CADANGAN, P.PEMERIKSA_NUKILAN, P.PEMERIKSA_TERJEMAH, P.PEMERIKSA_AYAT, P.PEMERIKSA_KLAIM, P.PENAMBAH_QAUL)
            .forEach { assertTrue(it.take(80), it.length > 200 && it in b) }
        listOf(PenaPanjang.SEDANG, PenaPanjang.PANJANG, PenaPanjang.MENDALAM).forEach { assertTrue(it.name, it.rule(PenaAi.Mode.JAWAB) in a) }
        // Tidak ada baris berkas pertama yang tertinggal dari perintah yang dikirim
        val sent = (PenaAi.Mode.entries.map { PenaAi.systemFor(it) } + PenaAi.systemFor(PenaAi.Mode.KHUTBAH, khutbahId = true) +
            PenaPanjang.entries.map { it.rule(PenaAi.Mode.JAWAB) } + listOf(P.SUMBER, P.HADIS, P.PRIORITAS, P.nukilan(2), P.TIPIS, P.TANPA_SUMBER)).joinToString("\n")
        val lost = a.substringAfter("(selalu dikirim) ====================").substringBefore("==================== 7.").lines().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("===") && !it.startsWith("---") && "[" !in it && it != "Tidak ada petunjuk tambahan." && it !in sent }
        assertEquals(emptyList<String>(), lost)
    }

    @Test fun kurungSikuTerisi() {
        val all = PenaPanjang.entries.flatMap { p -> PenaAi.Mode.entries.map { PenaAi.systemFor(it, panjang = p) } + P.nukilan(p.minQaul) + P.nukilanTanpaPenanda(p.minQaul) } +
            P.perencana("Apa hukum X?", "riwayat lama") + P.perencanaCadangan("Apa hukum X?", "riwayat lama") + P.pemeriksaNukilan("Jawa") + P.pemeriksaTerjemah("Jawa") + P.penambahQaul(2, "Jawa", "Tanya", "Jawab")
        listOf("[jumlah", "[bahasa jawaban]", "[riwayat", "[permintaan", "[pertanyaan]", "[jawaban]").forEach { k -> all.forEach { assertFalse(k, k in it) } }
        assertTrue("Target jumlahnya minimal 3 qaul dari kitab yang berbeda" in PenaAi.systemFor(PenaAi.Mode.JAWAB, panjang = PenaPanjang.SEDANG))
        assertTrue("SEKURANGNYA 4 qaul ulama" in P.nukilan(4) && "kurang dari 4, nukil" in P.nukilan(4))
        val add = P.penambahQaul(2, "Indonesia", "Tanya?", "Jawab.")
        assertTrue("kurang 2 nukilan" in add && "maksimal 3 kalimat" in add && add.endsWith("KALIMAT:") && "PERTANYAAN: Tanya?" in add)
        val plan = P.perencana("Apa hukum X?", "riwayat lama")
        assertTrue(plan.trimEnd().endsWith("Apa hukum X?") && "riwayat lama" in plan && "\"subjenis\"" in plan)
        assertFalse("CARA MENULIS" in P.nukilanTanpaPenanda(2))
    }

    @Test fun khutbahHariRayaPunyaPedomanDanTakbirSendiri() {
        val id = PenaAi.systemFor(PenaAi.Mode.KHUTBAH, khutbahId = true); val jumat = PenaAi.systemFor(PenaAi.Mode.KHUTBAH)
        assertTrue("JENIS TUGAS: KHUTBAH ID" in id && "JENIS TUGAS: KHUTBAH JUMAT" !in id)
        assertTrue("JENIS TUGAS: KHUTBAH JUMAT" in jumat && "KHUTBAH ID PEMBUKA" !in jumat)
        assertTrue(PenaKhutbah.isId("Buatkan khutbah lebaran tentang silaturahmi", "idul_fitri"))
        assertFalse(PenaKhutbah.isId("Buatkan khutbah Jumat menjelang lebaran", "idul_fitri"))
        assertFalse(PenaKhutbah.isId("Buatkan khutbah tentang sabar", "jumat"))
        fun takbir(s: String) = Regex("اَللهُ أَكْبَرُ").findAll(s).count()
        val draft = "Judul\n\nKHUTBAH PERTAMA\n{{KHUTBAH ID PEMBUKA I}}\nIsi khutbah.\n{{KHUTBAH ID PENUTUP I}}"
        // Penanda hari raya cukup sebagai tanda; takbir tidak dobel
        for (asked in listOf(true, false)) {
            val full = PenaKhutbah.complete(draft, asked)
            assertEquals(emptyList<String>(), PenaKhutbah.missingParts(full))
            val text = PenaKhutbah.expand(full)
            assertFalse(PenaKhutbah.hasTags(text))
            assertEquals(9, takbir(text.substringBefore("KHUTBAH KEDUA"))); assertEquals(7, takbir(text.substringAfter("KHUTBAH KEDUA")))
        }
        assertEquals(9, takbir(PenaKhutbah.expand(draft)))
        assertEquals(0, takbir(PenaKhutbah.expand(PenaKhutbah.complete("J\n\nKHUTBAH PERTAMA\n{{KHUTBAH PEMBUKA I}}\nIsi\n{{KHUTBAH PENUTUP I}}"))))
    }

    @Test fun formatBaruPemeriksaNukilanTerbaca() {
        val text = "Imam al-Ghazali menjelaskan:\n\nالحسد تمني زوال النعمة عن المحسود\nArtinya: Terjemah yang keliru sama sekali.\n(al-Minhāj al-Qawīm — Ibnu Hajar al-Haitami, hlm. 12)"
        val v = PenaNukilan.parse("""{"nukilan":[{"no":1,"status":"tepat","pengantar_baru":"Dalam al-Minhāj al-Qawīm disebutkan:","artinya_baru":"Hasad ialah menginginkan hilangnya nikmat dari orang yang didengki."}]}""")
        val both = PenaNukilan.apply(text, PenaNukilan.blocks(text), v.map { it.copy(status = "perbaiki") })
        assertTrue(both, "Dalam al-Minhāj al-Qawīm disebutkan:" in both && "Artinya: Hasad ialah" in both && "keliru" !in both && "al-Ghazali" !in both)
        // Komentar pemeriksa tidak boleh menggantikan terjemah
        val remark = PenaNukilan.apply(text, PenaNukilan.blocks(text), listOf(PenaNukilan.Verdict(1, "perbaiki", "Pengantar sudah sesuai.", "Terjemahan sudah akurat.")))
        assertEquals(text, remark)
    }

    @Test fun rencanaRusakTetapTerbacaKolomBarunya() {
        val o = PenaAi.salvagePlan("""{"jenis": "khutbah", "subjenis": "idul_adha", "perbandinganMazhab": true, "ayat": ["22:37"], "kitab": ["فضل الأضحية"], "hadis": [ """)!!
        assertEquals("idul_adha", o.optString("subjenis")); assertTrue(o.optBoolean("perbandinganMazhab"))
        val plan = org.json.JSONObject("""{"hukum":true,"sederhana":true,"targetQaul":2,"perbandinganMazhab":true}""")
        assertFalse(PenaAi.mayUseEarlySources("Batalkah wudu menyentuh istri?", PenaAi.Mode.JAWAB, PenaPanjang.PENDEK, plan))
        assertTrue(PenaAi.mayUseEarlySources("Batalkah wudu menyentuh istri?", PenaAi.Mode.JAWAB, PenaPanjang.PENDEK, plan.put("perbandinganMazhab", false)))
    }
}
