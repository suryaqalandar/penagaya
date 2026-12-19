package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaAiPissTest {
    private val P = PenaAiPiss

    @Test fun ejaanBerbedaTetapDicari() {
        assertEquals(listOf("batal", "wudhu", "istri"), P.terms("Batal wudu istrinya"))
        val q = P.feedQuery(P.terms("wudu istri"))
        assertTrue(q, q.startsWith("(wudhu|wudu|wudlu") && q.contains(") (istri|isteri"))
        assertEquals(listOf("shalat", "jumat"), P.terms("hukum sholat Jum'at"))
    }

    @Test fun hanyaArtikelYangJudulnyaMembahas() {
        fun e(t: String, vararg l: String) = PenaAiPiss.Entry("1", t, "https://www.piss-ktb.com/x", l.toList())
        val t = P.terms("batal wudu istri")
        assertTrue(P.score(e("5751. APAKAH PERSENTUHAN GIGI ANTARA SUAMI DAN ISTRI MEMBATALKAN WUDHU ?", "Fiqih Thoharoh"), t) == 3)
        assertEquals(0, P.score(e("1186. DAFTAR ISI DOCUMENT WUDHU ISTRI BATAL", "Daftar Isi Dokumen"), t))
        assertEquals(0, P.score(e("0005. INILAH DALIL AMALAN WARGA NAHDLIYIN (NU)", "Aqidah"), t))
        assertEquals(0, P.score(e("Pandangan Ibnu Taimiyah tentang wudhu istri"), t))
    }

    @Test fun artikelYangMelencengTidakDipilih() {
        fun e(id: String, t: String) = PenaAiPiss.Entry(id, t, "https://www.piss-ktb.com/$id", emptyList())
        val harta = P.pick(listOf(e("b", "6028. STATUS ISTRI JIKA SUAMI LAMA TIDAK DIKETAHUI KEBERADAANNYA"), e("a", "5941. SUAMI TIDAK PUNYA HAQ ATAS HARTA ISTRI")),
            listOf(P.terms("harta istri suami"), P.terms("utang suami istri")), 2)
        assertEquals("a", harta.first().id)
        val safar = P.pick(listOf(e("x", "6296. BENARKAH SHOLAT JUMAT NYA MUSAFIR HARUS NUNGGU TAKBIRNYA 40 MUSTAUTHIN ?"),
            e("y", "1728. SAFAR SEBELUM FAJAR MENGGUGURKAN KEWAJIBAN SHOLAT JUM'AT")), listOf(P.terms("safar hari jumat"), P.terms("bepergian jumat")), 2)
        assertEquals("y", safar.first().id)
        assertTrue(P.pick(listOf(e("z", "INILAH DO'A BUAT PARA PETANI")), listOf(P.terms("tawassul nabi")), 2).isEmpty())
        assertFalse(P.parseArticle("x", "u", "PERTANYAAN :<br /><br />> Polem Useuman<br />Mohon penjelasan tentang penyakit hati.").text.contains("Polem"))
    }

    @Test fun isiArtikelDipisah() {
        val html = """<p>PERTANYAAN :</p><br /><p>Apakah gigi suami dan istri bertemu membatalkan wudhu ? [Eray].</p><br /><p>JAWABAN :</p><br />
            <p>Tidak batal. Gigi, kuku dan rambut menurut pendapat yang raajih tidak batal. [Umronuddin, Abi Nadhif].</p><br />
            <p>Referensi: Kifayatul akhyar juz 1, hal 35</p><br />
            <p>ولا ينقض لمس الشعر والظفر والسن، لأن معظم الإلتذاذ بهذه الأشياء بالنظر فليست في مظنة الشهوة باللمس</p><br />
            <p>وقال ابن القيم في كتاب الروح كلاما طويلا في هذا الباب لا نحتاج إليه هنا أبدا</p><br />
            <p>Menurut Ibnu Qayyim dalam ar-Ruh demikian.</p><br /><p>LINK ASAL : www.fb.com/groups/piss.ktb/1</p>"""
        val a = P.parseArticle("5751. APAKAH GIGI MEMBATALKAN WUDHU ?", "https://www.piss-ktb.com/a", html)
        assertEquals("APAKAH GIGI MEMBATALKAN WUDHU ?", a.title)
        assertEquals(1, a.ibarat.size); assertTrue(a.ibarat[0].startsWith("ولا ينقض لمس الشعر"))
        assertTrue(a.text, a.text.contains("Tidak batal.") && a.text.contains("Kifayatul akhyar"))
        listOf("Eray", "Umronuddin", "Qayyim", "fb.com", "ولا ينقض").forEach { assertFalse(it, a.text.contains(it)) }
    }

    @Test fun umpanBloggerTerbaca() {
        val raw = """{"feed":{"entry":[{"id":{"${'$'}t":"tag:blogger.com,1999:blog-1.post-77"},"title":{"${'$'}t":"4888. SYARAT MENJAMAK SHOLAT"},
            "category":[{"term":"Fiqih Shalat"}],"link":[{"rel":"self","href":"x"},{"rel":"alternate","href":"http://www.piss-ktb.com/2015/01/4888.html"}]}]}}"""
        val e = P.parseEntries(raw).single()
        assertEquals("77", e.id); assertEquals("https://www.piss-ktb.com/2015/01/4888.html", e.url); assertEquals(listOf("Fiqih Shalat"), e.labels)
        assertTrue(P.parseEntries("""{"feed":{}}""").isEmpty())
    }

    @Test fun tampilDiUrutanPertamaDaftarSumber() {
        val p = PenaAi.Prepared("x", listOf("q"), emptyList(), listOf("Tafsir Al-Jalalain atas QS. Al-Ma'idah [5]: 6"),
            piss = listOf(PenaAiPiss.Article("SYARAT MENJAMAK SHOLAT KETIKA HUJAN", "https://www.piss-ktb.com/2015/01/4888.html", "isi", emptyList())), nuTopic = "jamak karena hujan")
        val items = PenaAi.parseSources(PenaAi.finalize("Boleh.", p))
        assertEquals("PISS-KTB: SYARAT MENJAMAK SHOLAT KETIKA HUJAN", items.first().title)
        assertEquals("https://www.piss-ktb.com/2015/01/4888.html", items.first().url)
        assertTrue(items.last().title.startsWith("Baca juga di NU Online"))
    }

    @Test fun namaSitusTidakDisebutDiJawaban() {
        fun d(t: String, q: String = "Hukum haid membaca Al-Qur'an?") = PenaAiPiss.dropMentions(t, q)
        assertEquals("Wanita haid haram membaca Al-Qur'an.", d("Menurut pembahasan bahtsul masail PISS-KTB, wanita haid haram membaca Al-Qur'an."))
        assertEquals("Hukumnya boleh. Jamak sah bila hujan.", d("Hukumnya boleh. Dalam tulisan di situs Pondok Pesantren Lirboyo dijelaskan bahwa jamak sah bila hujan."))
        assertEquals("Niat itu wajib.", d("Niat itu wajib, sebagaimana dijelaskan dalam bahtsul masail PISS-KTB."))
        assertEquals("Niat itu wajib.", d("Kesimpulan bahtsul masail PISS-KTB menyatakan bahwa niat itu wajib."))
        assertEquals("Niat itu wajib.", d("Niat itu wajib (bahtsul masail PISS-KTB)."))
        val both = "Menurut PISS-KTB dan kitab Fathul Mu'in, niat itu wajib."
        assertEquals(both, d(both))
        val asked = "Menurut PISS-KTB, hukumnya boleh."
        assertEquals(asked, d(asked, "Apa pendapat PISS-KTB?"))
        val other = "Menurut Imam an-Nawawi, hukumnya haram."
        assertEquals(other, d(other))
    }

    @Test fun iklanDiblokir() {
        assertFalse(PenaAdBlock.scriptsAllowed("https://www.piss-ktb.com/2012/02/363.html?m=1"))
        assertTrue(PenaAdBlock.scriptsAllowed("https://shamela.ws/book/1/2"))
        assertTrue(PenaAdBlock.isAd("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js")); assertTrue(PenaAdBlock.isAd("http://st-n.ads1-adnow.com/js/a.js"))
        assertFalse(PenaAdBlock.isAd("https://lirboyo.net/a?x=doubleclick.net")); assertFalse(PenaAdBlock.isAd("https://api.turath.io/page"))
    }

    @Test fun lamanPissDirapikanDanDiberiKolomCari() {
        val html = "<html><head><title>x</title></head><body><div id='luarnya'><div id='mnceo-tr' itemprop='mainContentOfPage'>\n<center>\n<a href='/'><img src='banner.jpg'/></a>\n</center><div class='ntfC'>Download Aplikasi</div><div id='HTML7'>kaos</div></div></div></body></html>"
        val out = PenaAdBlock.cleanPiss(html)
        org.junit.Assert.assertTrue(out, out.contains("#HTML7,#HTML6,.ntfC"))
        org.junit.Assert.assertTrue(out, out.indexOf("</center>") < out.indexOf("pena-cari\" action=\"/search\"") && out.indexOf("pena-cari\" action") < out.indexOf("ntfC'>"))
        org.junit.Assert.assertEquals(out, PenaAdBlock.cleanPiss(out))
        org.junit.Assert.assertTrue(PenaAdBlock.isPiss("https://www.piss-ktb.com/search?q=jamak") && !PenaAdBlock.isPiss("https://lirboyo.net/"))
    }
}
