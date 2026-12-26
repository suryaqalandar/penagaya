package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaPesantrenTest {
    private val P = PenaPesantren
    private val lirboyo = P.SITES.first()

    @Test fun hasilPencarianTerbaca() {
        val raw = """[{"id":1,"link":"https:\/\/lirboyo.net\/tata-cara-shalat-jama\/","title":{"rendered":"Tata Cara Shalat Jama&#8217; <!--:id-->dalam Perjalanan"}},
            {"id":2,"link":"https:\/\/lirboyo.net\/x\/","title":{"rendered":"KH Athoillah Resmi Buka Bahtsul Masail"}},{"id":3,"link":"https:\/\/contoh.com\/x","title":{"rendered":"Shalat"}}]"""
        val e = P.parseEntries(raw, lirboyo).single()
        assertEquals("Tata Cara Shalat Jama’ dalam Perjalanan", e.title)
        assertEquals("lirboyo.net/1", e.id)
        assertTrue(PenaAiPiss.score(e, PenaAiPiss.terms("jamak shalat perjalanan")) >= 2)
    }

    @Test fun alamatSitusDikenali() {
        assertEquals("Pondok Pesantren Lirboyo", P.siteOf("https://www.lirboyo.net/a")?.name)
        assertNull(P.siteOf("https://lirboyo.net.contoh.com/a")); assertNull(P.siteOf("https://shamela.ws/book/1"))
    }

    @Test fun isiArtikelDanLabelnya() {
        val e = PenaAiPiss.Entry("lirboyo.net/1", "Hukum Menjamak Shalat", "https://lirboyo.net/a", emptyList())
        val html = "<p>Menurut mazhab Syafi'i, hukum menjamak shalat boleh dengan syarat tertentu. Para ulama menjelaskan dalilnya dalam kitab fikih.</p>" +
            "<p>والسفر الذي يجوز فيه الجمع هو السفر الطويل المباح عند جمهور الفقهاء من أصحابنا</p><p>Baca juga: Jadwal pengajian</p>" +
            "<p>" + "Imam an-Nawawi menyebutkan syarat berikutnya secara rinci. ".repeat(4) + "</p>"
        val a = P.parseArticle(e, html)
        assertEquals("Pondok Pesantren Lirboyo: Hukum Menjamak Shalat — https://lirboyo.net/a", a.source)
        assertEquals(1, a.ibarat.size); assertFalse(a.text.contains("Jadwal")); assertTrue(P.substantial(a))
        assertFalse(P.substantial(a.copy(text = "Kegiatan haul berlangsung meriah. ".repeat(20), ibarat = emptyList())))
    }
}
