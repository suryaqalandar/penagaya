package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PenaGeminiCheckTest {
    private val ok = "قال النووي في المجموع إن السفر بعد الزوال حرام على من تلزمه الجمعة"
    private val bad = "وهذا قول مخترع لا يوجد في أي كتاب من كتب الفقه المعتمدة"

    @Test fun kutipanYangTidakDitemukanDitandaiTidakDihapus() {
        val text = "Pendapat ulama:\n\n$ok\n(المجموع)\nArtinya: …\n\n$bad\nArtinya: …"
        val out = PenaGeminiCheck.mark(text, listOf(bad))
        assertTrue(ok in out && bad in out)
        assertEquals(1, Regex(Regex.escape(PenaGeminiCheck.MARK)).findAll(out).count())
        assertTrue(out.contains("$bad\n${PenaGeminiCheck.MARK}"))
        // Ditempel ulang: tanda tidak digandakan
        assertEquals(out, PenaGeminiCheck.mark(out, listOf(bad)))
    }

    @Test fun ringkasanBanner() {
        assertEquals("", PenaGeminiCheck.Result("", 0, 0, 0, 0).summary)
        assertEquals("Semua 3 kutipan Arab cocok dengan kitab rujukan.", PenaGeminiCheck.Result("", 3, 3, 0, 0).summary)
        assertEquals("4 kutipan Arab: 2 cocok dengan kitab, 1 belum ditemukan (ditandai), 1 belum dapat diperiksa karena situs kitab tidak terjangkau.",
            PenaGeminiCheck.Result("", 4, 2, 1, 1).summary)
    }
}
