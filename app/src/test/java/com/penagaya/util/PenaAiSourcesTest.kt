package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PenaAiSourcesTest {
    private val S = PenaAiSources

    @Test fun rujukanAyat() {
        assertEquals("QS. Al-Baqarah [2]: 153", S.parseRef("2:153")!!.label)
        assertEquals("QS. Asy-Syarh (Al-Insyirah) [94]: 5-6", S.parseRef("94:5-6")!!.label)
        assertNull(S.parseRef("2:300"))   // Al-Baqarah hanya 286 ayat
        assertNull(S.parseRef("115:1"))
        assertNull(S.parseRef("1:0"))
        assertEquals(listOf("2:153", "94:5-6"), S.refsIn("a\n{{AYAT 2:153}}\nb {{ ayat 94:5-6 }} {{AYAT 2:153}}").map { it.key })
        assertTrue(S.expand("{{AYAT 2:999}}").startsWith("⚠️"))
    }

    @Test fun pengarangDisaring() {
        assertTrue(S.authorAllowed("النووي"))
        assertTrue(S.authorAllowed("ابن حجر العسقلاني"))
        assertTrue(S.authorAllowed("محمد نووي الجاوي"))
        assertFalse(S.authorAllowed("ابن تيمية"))
        assertFalse(S.authorAllowed("ابن القيم الجوزية"))
        assertFalse(S.authorAllowed("ابن عثيمين"))
        assertFalse(S.authorAllowed("الألباني"))
        assertFalse(S.authorAllowed("عبد الرحمن السعدي"))
        assertFalse(S.authorAllowed("مؤلف مجهول"))  // tidak di daftar mu'tabar → tidak dipakai
    }

    @Test fun hasilTurathHanyaPengarangMutabar() {
        val raw = """{"count":3,"data":[
          {"book_id":7687,"author_id":57,"meta":"{\"book_name\":\"لقاء الباب المفتوح\",\"author_name\":\"ابن عثيمين\",\"page\":32,\"page_id\":5638,\"vol\":\"202\"}","snip":"x","text":"<b>الصبر</b> عند الصدمة الأولى قال الشيخ كلاما طويلا في هذا الباب لا نحتاجه هنا"},
          {"book_id":1711,"author_id":9,"meta":"{\"book_name\":\"فتح الباري\",\"author_name\":\"ابن حجر العسقلاني\",\"page\":149,\"page_id\":2000,\"vol\":\"3\"}","snip":"y","text":"قوله إنما <span>الصبر</span> عند الصدمة الأولى أي إذا وقع الثبات أول شيء يهجم على القلب"}
        ]}"""
        val hits = S.parseTurath(raw)
        assertEquals(1, hits.size)
        assertEquals("فتح الباري — ابن حجر العسقلاني, juz 3, hlm. 149", hits[0].citation)
        assertFalse(hits[0].text.contains("<"))
        assertEquals("https://app.turath.io/book/1711?page=2000", hits[0].url)
    }

    @Test fun kutipanArabDicocokkan() {
        val src = listOf("قوله إنما الصبر عند الصدمة الأولى أي إذا وقع الثبات أول شيء يهجم على القلب")
        assertTrue(S.quoteFound("إِنَّمَا الصَّبْرُ عِنْدَ الصَّدْمَةِ الْأُولَى", src))
        assertFalse(S.quoteFound("الصبر مفتاح الفرج وهو من أعظم العبادات", src))
        val answer = "Judul\n\nإِنَّمَا الصَّبْرُ عِنْدَ الصَّدْمَةِ الْأُولَى\nTerjemah\n\nالصبر مفتاح الفرج وهو من أعظم العبادات\nTerjemah lain"
        val marked = S.markUnverified(answer, src)
        assertEquals(1, Regex(Regex.escape(S.UNVERIFIED_NOTE)).findAll(marked).count())
        assertTrue(marked.contains("العبادات\n" + S.UNVERIFIED_NOTE))
    }

    @Test fun terjemahBersih() {
        assertEquals("Mohonlah pertolongan dengan sabar dan salat.", S.cleanTranslation("Mohonlah pertolongan dengan sabar dan salat.39)"))
    }
}
