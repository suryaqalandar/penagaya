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
        assertEquals("(rujukan ayat tidak valid: 2:999)", S.expand("{{AYAT 2:999}}").trim())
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
        assertTrue(S.authorAllowed("مؤلف آخر"))  // pengarang lain boleh, selama bukan Wahabi
        assertFalse(S.authorAllowed("صالح الفوزان"))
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
        assertEquals("https://shamela.ws/book/1711/2000", hits[0].url)
    }

    @Test fun terjemahBersih() {
        assertEquals("Mohonlah pertolongan dengan sabar dan salat.", S.cleanTranslation("Mohonlah pertolongan dengan sabar dan salat.39)"))
    }

    @Test fun penulisKontemporerHanyaYangAswaja() {
        assertTrue(S.authorOk("ابن أبي شيبة", 235))
        assertTrue(S.authorOk("الحارث المحاسبي", 243))
        assertFalse(S.authorOk("سعيد بن مسفر", 0))        // kontemporer, bukan daftar Aswaja
        assertFalse(S.authorOk("حسن أبو الأشبال الزهيري", 0))
        assertFalse(S.authorOk("ابن عثيمين", 1421))
        assertTrue(S.authorOk("وهبة الزحيلي", 1436))
        assertTrue(S.authorOk("محمد بن علوي المالكي", 1425))
        assertFalse(S.authorOk("ابن تيمية", 728))          // terdahulu tetapi dilarang
    }
}
