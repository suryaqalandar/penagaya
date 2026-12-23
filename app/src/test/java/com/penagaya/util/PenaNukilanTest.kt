package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kesalahan isi yang ditemukan di laporan uji mutu 17 Desember 2026. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaNukilanTest {
    private val N = PenaNukilan
    private val text = """
        Shalat Jumat harus di kawasan permukiman.

        Imam Ibnu Hajar menjelaskan dalam kitabnya:

        ولو تركها أهل بلد تلزمهم وصلوا الظهر لم تصح
        (المنهاج القويم — ابن حجر الهيتمي، ج ١، ص ١٧٤)
        Artinya: Jika penduduk negeri meninggalkannya, zuhurnya tidak sah.

        Terkait hal itu, Imam al-Khatib menjelaskan:

        أن من ترك رخصة رغبة عن السنة كره له تركها
        (مغني المحتاج — الخطيب الشربيني، ج ١، ص ٥٢٩)
        Artinya: Barang siapa meninggalkan rukhsah, makruh baginya.

        Demikian penjelasannya.
    """.trimIndent()

    @Test fun contohMenyertakanKlausaHukumDariHalamanYangSama() {
        val quote = "(كقوله لعاطس رحمك الله) لأنه من كلام الآدميين حينئذ"
        // Halaman sintetis untuk memastikan pemilihan rentang tanpa mengandalkan jaringan.
        val rule = "وتبطل الصلاة بالكلام لغير مصلحتها"
        val page = "فصل في الصلاة. $rule $quote."
        assertEquals("$rule $quote", PenaAiSources.exampleWithContext(page, quote))
        assertEquals(null, PenaAiSources.exampleWithContext("$rule.\n\n$quote", quote))
        assertEquals(null, PenaAiSources.exampleWithContext(quote, quote))
    }

    @Test fun putusanHarusDidukungPetikanDariSumberYangMasihDipakai() {
        val snippet = "وتبطل الصلاة بالكلام لغير مصلحتها"
        val result = org.json.JSONObject(
            """{"putusan":{"status":"didukung","bukti":[{"id":"N1","petikan":"$snippet"}]}}"""
        )
        assertTrue(PenaNukilan.rulingSupported(result, mapOf("N1" to snippet)))
        assertTrue(!PenaNukilan.rulingSupported(result, mapOf("P1" to snippet)))
        assertTrue(!PenaNukilan.rulingSupported(result, mapOf("N1" to "بطل الوضوء عند النوم")))
        assertTrue(!PenaNukilan.rulingSupported(org.json.JSONObject(), mapOf("N1" to snippet)))
    }

    @Test fun keteranganHadisShahihainTetapDikecualikan() {
        assertTrue(PenaEvidence.quotesConsensus("Ulama sepakat.\nصَدَقَةٌ وَدُعَاءٌ بِالْإِجْمَاعِ"))
    }

    @Test fun nukilanMelencengDibuangBesertaPengantarnya() {
        val b = N.blocks(text)
        assertEquals(2, b.size)
        assertTrue(b[1].citation.contains("مغني المحتاج") && b[1].meaning.startsWith("Barang siapa"))
        val out = N.apply(text, b, listOf(PenaNukilan.Verdict(2, "melenceng", "")))
        listOf("مغني", "rukhsah", "al-Khatib").forEach { assertFalse(it, it in out) }
        assertTrue(out, "المنهاج القويم" in out && out.endsWith("Demikian penjelasannya."))
        val fixed = N.apply(text, b, N.parse("""{"nukilan":[{"no":1,"status":"salah nisbat","pengantar":"Dalam al-Minhaj al-Qawim disebutkan:"}]}"""))
        assertTrue(fixed, "Dalam al-Minhaj al-Qawim disebutkan:" in fixed && "Ibnu Hajar menjelaskan" !in fixed)
    }

    @Test fun isiParagrafTidakIkutTerbuang() {
        val t = "Hukumnya haram menurut mazhab Syafi'i. Imam al-Khatib menjelaskan:\n\nأن من ترك رخصة رغبة عن السنة كره له تركها\nArtinya: Makruh.\n(Kitab, juz 1, hlm. 5)"
        assertEquals("Hukumnya haram menurut mazhab Syafi'i.", N.apply(t, N.blocks(t), listOf(PenaNukilan.Verdict(1, "melenceng", ""))))
    }

    @Test fun jsonCacatTetapTerbacaSebagian() {
        val rows = PenaEvidence.looseRows("""{"klaim":[{"kalimat":"a","status":"didukung"},{"kalimat":"b "c"","status":"x"},{"kalimat":"d","status":"kurang"}]}""", "klaim")
        assertEquals(listOf("a", "d"), rows.map { it.optString("kalimat") })
    }

    @Test fun daftarJsonTanpaBungkusTerbaca() {
        fun no(raw: String) = PenaEvidence.looseRows(raw, "pilihan").map { it.optInt("no") }
        assertEquals(listOf(3), no("""[{"no": 3, "awal": "a"}]"""))
        assertEquals(listOf(3, 7), no("```json\n[{\"no\": 3}, {\"no\": 7}]\n```"))
        assertEquals(emptyList<Int>(), no("[]"))
        assertEquals(emptyList<Int>(), no("""{"pilihan": []}"""))
        assertEquals(listOf(5), no("""{"pilihan": [{"no": 5}]}"""))
        assertEquals(listOf(4), no("""{"no": 4, "awal": "a"}"""))
    }

    @Test fun penisbatanTanpaTeksArabDibuang() {
        val t = "Ayatnya:\n\n{{AYAT 18:66}}\n\nMengenai hal itu, Imam al-Sya'rawi dalam tafsirnya menjelaskan:\n\nKesantunan murid membuka pintu ilmu."
        assertEquals("Ayatnya:\n\n{{AYAT 18:66}}\n\nKesantunan murid membuka pintu ilmu.", N.dropEmptyAttribution(t))
        assertEquals(text, N.dropEmptyAttribution(text))
    }

    @Test fun jawabanMendahuluiDalil() {
        val hukum = "Mengambil tabungan istri tanpa izin untuk membayar utang hukumnya haram dan wajib diganti."
        val out = N.answerFirst("{{AYAT 4:29}}\n\nفإن أخذ شيئا لزمه رده وضمنه\n(تحفة المحتاج، ج ١٠، ص ٢٨٨)\nArtinya: Wajib dikembalikan.\n\n$hukum\n\nKewajibannya:")
        assertTrue(out, out.startsWith(hukum) && out.indexOf("{{AYAT 4:29}}") > 0)
        assertEquals(text, N.answerFirst(text))
    }

    @Test fun artikelTidakSepersoalanTidakDipilih() {
        val P = PenaAiPiss
        fun e(t: String) = PenaAiPiss.Entry(t, t, "https://www.piss-ktb.com/x", emptyList())
        assertFalse(P.matches(e("HUKUM MENGULANG SHALAT JAMA'AH DI MASJID LAIN"), P.terms("jamaah masjid menjamak shalat")))
        assertFalse(P.matches(e("TAFSIR MIMPI MEMBACA SURAH AL KAHFI"), P.terms("tafsir surah insyirah")))
        assertFalse(P.matches(e("TUJUH PULUH DUA GOLONGAN ISLAM"), P.terms("sifat dua puluh")))
        assertTrue(P.matches(e("SYARAT MENJAMAK SHOLAT KETIKA HUJAN"), P.terms("jamak shalat hujan")))
    }

    @Test fun khutbahTanpaNukilanDisisipiSebelumPenutup() {
        val t = "Judul\n\nKHUTBAH PERTAMA\n\n{{KHUTBAH PEMBUKA I}}\n\nIsi.\n\n{{KHUTBAH PENUTUP I}}\n\nKHUTBAH KEDUA"
        val out = PenaAi.insertAfterQuotes(t, "NUKILAN")
        assertTrue(out, out.indexOf("Isi.") < out.indexOf("NUKILAN") && out.indexOf("NUKILAN") < out.indexOf("PENUTUP I"))
    }

    @Test fun panjangJawabanSesuaiPilihan() {
        val M = PenaAi.Mode.JAWAB
        assertEquals(PenaAi.systemFor(M), PenaAi.systemFor(M, panjang = PenaPanjang.PENDEK))
        val rules = PenaPanjang.entries.map { it.rule(M) }
        assertEquals(4, rules.toSet().size)
        assertTrue(PenaAi.systemFor(M, panjang = PenaPanjang.MENDALAM).endsWith(rules.last()))
        listOf(PenaAi.Mode.TERJEMAH, PenaAi.Mode.RAPIKAN, PenaAi.Mode.LAPKIN).forEach { assertEquals("", PenaPanjang.MENDALAM.rule(it)) }
        assertFalse(PenaPanjang.MENDALAM.rule(PenaAi.Mode.UMUM).contains("qaul"))
        assertTrue(PenaPanjang.SEDANG.rule(PenaAi.Mode.KHUTBAH).contains("15 menit"))
    }

    @Test fun terjemahTidakBolehMilikKalimatLain() {
        val a = PenaAiSources.Labeled("(الحاوي — الماوردي، ج ٣، ص ١)", "x", null); val b = PenaAiSources.Labeled("(المغني — ابن قدامة، ج ٥، ص ٤١٦)", "y", null)
        val options = listOf(a to "وأبو حنيفة يجوز إخراج القيم في الزكوات كلها", b to "وبهذا قال الشافعي وقال مالك يقوم الصيد لا المثل")
        fun row(no: Int, awal: String) = org.json.JSONArray("""[{"no":$no,"awal":"$awal","pengantar":"Imam al-Mawardi menjelaskan:","artinya":"Abu Hanifah membolehkan mengeluarkan nilai dalam zakat."}]""")
        val fixed = PenaAi.insertChosen("Isi.\n\nPenutup.", options, row(2, "وأبو حنيفة يجوز إخراج"), 1)
        assertTrue(fixed, "الحاوي" in fixed && "المغني" !in fixed)
        assertEquals("Isi.\n\nPenutup.", PenaAi.insertChosen("Isi.\n\nPenutup.", options, row(2, "كلام لا وجود له"), 1))
    }

    @Test fun judulBabDanKalimatTerpotongBukanNukilan() {
        assertTrue(PenaAiSources.isHeading("بَابُ قَوْلِهِ ﷺ إِنَّمَا الْأَعْمَالُ بِالنِّيَّةِ وَأَنَّهُ يَدْخُلُ فِيهِ الْغَزْوِ وَغَيْرِهِ مِنَ الْأَعْمَالِ"))
        assertFalse(PenaAiSources.isHeading("ويبادر من مر بفائت وجوبا إن فات بلا عذر"))
        assertTrue(PenaAiSources.isHanging("والقديم سبحانه يستحيل أن")); assertFalse(PenaAiSources.isHanging("فيلزمه القضاء فورا."))
        assertEquals("لئن شكرتم نعمتي بالتوحيد ﴿لأزيدنكم﴾", PenaAiSources.exactQuote("﴿ربكم لئن شكرتم﴾ نعمتي بالتوحيد ﴿لأزيدنكم﴾ والسلام", "لئن شكرتم نعمتي بالتوحيد لأزيدنكم")?.let { if (it.endsWith("﴾")) it else "$it﴾" })
    }

    @Test fun pengantarTanpaKutipanDipotong() {
        assertEquals("Kewajiban ini adalah utang kepada Allah yang harus dilunasi.\n\nDalam mazhab Syafi'i wajib segera.",
            N.dropEmptyAttribution("Kewajiban ini adalah utang kepada Allah yang harus dilunasi, sebagaimana sabda Rasulullah ﷺ:\n\nDalam mazhab Syafi'i wajib segera."))
        assertEquals("Tawassul itu sarana.", N.dropEmptyAttribution("Terkait hal ini, Syekh Zakariya memberikan isyarat mengenai para ulama:\n\nTawassul itu sarana."))
        val ok = "Catatan penting:\n\nPertama, periksa niat."
        assertEquals(ok, N.dropEmptyAttribution(ok))
    }

    @Test fun terjemahDanKalimatBertentanganDibetulkan() {
        val out = N.apply(text, N.blocks(text), listOf(PenaNukilan.Verdict(1, "salah_terjemah", "", "Seandainya penduduk negeri itu meninggalkannya, tidak sah.")))
        assertTrue(out, "Artinya: Seandainya penduduk negeri itu" in out && "zuhurnya tidak sah" !in out)
        val t = "Secara istilah, qadha adalah penciptaan sesuatu oleh Allah pada waktunya. Sikap mukmin adalah sabar."
        val (fixed, n) = N.applyFixes(t, listOf(PenaNukilan.Fix("Secara istilah, qadha adalah penciptaan sesuatu oleh Allah pada waktunya.", "Menurut Asy'ariyah, qadha adalah kehendak Allah yang azali."), PenaNukilan.Fix("tidak ada kalimat seperti ini di sana", "x")))
        assertEquals(1, n); assertTrue(fixed.startsWith("Menurut Asy'ariyah"))
    }

    @Test fun terjemahIndonesiaDiNaskahJawaDikenali() {
        assertTrue(PenaBahasa.looksIndonesian("Artinya: Dan ingatlah ketika Tuhanmu memaklumkan, sesungguhnya jika kamu bersyukur niscaya Aku akan menambah"))
        assertFalse(PenaBahasa.looksIndonesian("Artinya: Lan nalika Pangeran panjenengan paring dhawuh, menawi sira sami syukur, tamtu Ingsun badhe nambah nikmat dhateng sira"))
        assertFalse(PenaBahasa.looksIndonesian("Artinya: If you are grateful, I will surely increase you in favor"))
    }

    @Test fun laporanMenyebutModelDanKunci() {
        PenaAi.ModelLog.reset(); PenaAi.ModelLog.answered("gemini-3.5-flash", "AIzaKunciDua1234567")
        PenaAi.ModelLog.refused("gemini-3.5-flash", 429, """{"error":{"details":[{"quotaId": "GenerateRequestsPerDayPerProjectPerModel-FreeTier","quotaValue": "20"}]}}""")
        val s = PenaAi.ModelLog.summary(PenaAi.Keys(gemini = "AIzaKunciSatu123456\nAIzaKunciDua1234567"))
        assertTrue(s, "ke-1 0×, ke-2 1×" in s && "PerDay" in s && "(batas 20)" in s && "AIza" !in s)
        PenaAi.ModelLog.reset()
    }

    @Test fun tanggalHariIniDanKlaimSepakat() {
        assertTrue(PenaAi.systemFor(PenaAi.Mode.UMUM).contains("HARI INI: ") && PenaAi.systemFor(PenaAi.Mode.UMUM).contains("[tanggal]"))
        assertTrue(PenaEvidence.needsEvidence("Hal ini dianjurkan serta disepakati oleh para ulama."))
        assertFalse(PenaEvidence.needsEvidence("Suami dan istri bersepakat menyisihkan uang belanja."))
        val c = PenaUji.CASES.first { it.id == "U1" }
        val r = PenaUji.evaluate(c, "Undangan untuk hari Minggu, 27 Oktober 2024 pukul 07.00 di balai RT.", PenaAi.Mode.UMUM, 0, 0)
        assertTrue(r.any { !it.ok && it.name == "Tanpa tanggal karangan" })
    }

    @Test fun sandBaseDanUrutanPenyedia() {
        val D = PenaAi.Provider.SANDBASE
        assertEquals(listOf("deepseek/deepseek-v4.1-flash:free", "deepseek/deepseek-v4.1-flash"), PenaAi.rankSandBase(listOf("openai/gpt-6.2-sol", "deepseek/deepseek-v4-flash", "deepseek/deepseek-v4.1-flash-economy",
            "deepseek/deepseek-v4.1-flash", "deepseek/deepseek-v4.1-flash:free", "deepseek/deepseek-v4-pro", "deepseek/deepseek-v4.1-flash-1214")))
        assertTrue(D.looksLikeKey("sk-0123456789abcdef0123456789abcdef")); assertFalse(D.looksLikeKey("sk-ant-0123456789abcdef0123"))
        assertFalse(PenaAi.Provider.OPENAI.looksLikeKey("sk-0123456789abcdef0123456789abcdef"))
        val k = PenaAi.Keys(gemini = "AIzaKunciSatu123456", sandbase = "sk-sandbaseKunci1", order = listOf(D))
        assertEquals(listOf(D, PenaAi.Provider.GEMINI), k.ordered().map { it.first })
        assertEquals(listOf(D, PenaAi.Provider.CLAUDE), com.penagaya.data.AiPreferences.parseOrder("SANDBASE,LAIN,CLAUDE,SANDBASE"))
        val helper = PenaAi.sandBaseBody("deepseek/deepseek-v4.1-flash", listOf(PenaAi.Message("user", "Balas HANYA JSON")), null, true)
        assertEquals("disabled", helper.getJSONObject("thinking").getString("type")); assertEquals("json_object", helper.getJSONObject("response_format").getString("type"))
        val answer = PenaAi.sandBaseBody("deepseek/deepseek-v4.1-flash", listOf(PenaAi.Message("user", "a"), PenaAi.Message("model", "b")), "s", false)
        assertEquals("low", answer.getString("reasoning_effort")); assertEquals("assistant", answer.getJSONArray("messages").getJSONObject(2).getString("role")); assertFalse(answer.has("response_format"))
    }

    @Test fun modelMacetDiistirahatkanSebentar() {
        PenaAiUsage.warmUp(); val now = 1_000_000L
        assertFalse(PenaAiUsage.isCooling("gemini-x", now)); PenaAiUsage.cool("gemini-x", now)
        assertTrue(PenaAiUsage.isCooling("gemini-x", now + 60_000)); assertFalse(PenaAiUsage.isCooling("gemini-x", now + 300_000)); PenaAiUsage.warmUp()
    }

    @Test fun temuanLaporan1928() {
        assertEquals("5. Tiga keadaan:\n• Saat takbir.\n• Saat salam.", PenaAi.tidyFormat("5. Tiga keadaan:\n- Saat takbir.\n- Saat salam."))
        assertEquals("وأن لا يدخل يحتاج فيه إلى استئذان", PenaAi.tidyFormat("* وأن لا يدخل يحتاج فيه إلى * استئذان"))
        assertEquals("Imam al-Mahalli dan Imam as-Suyuthi ketika menafsirkan ayat ini.", PenaAi.tidyFormat("Imam Al-Jalalain ketika menafsirkan ayat ini."))
        assertEquals("Melalui ketakwaan (QS. Al-Hujurat [49]: 13).\n\n{{AYAT 49:13}}", PenaAi.tidyFormat("Melalui ketakwaan {{AYAT 49:13}}.\n\n{{AYAT 49:13}}"))
        assertTrue(PenaAiSources.isOpening("الحمد لله ربّ العالمين، والصلاة والسلام على رسوله الصادق الأمين، محمد ﷺ، وعلى آله وصحبه والتابعين"))
        assertFalse(PenaAiSources.isOpening("الشكر قيد النعمة ومفتاح الزيادة وثمن الجنة"))
        assertEquals("Imam Ath-Thabari menjelaskan bahwa pesan ayat ini merupakan ajakan mengambil pelajaran.\n\n2. Tafakur menambah bashirah",
            N.dropEmptyAttribution("Imam Ath-Thabari menjelaskan bahwa pesan ayat ini merupakan ajakan mengambil pelajaran:\n\n2. Tafakur menambah bashirah"))
        val t = "7. Qudrah\n{{AYAT 2:255}}\n\n13. Kalam\n{{AYAT 2:255}}"
        assertEquals("7. Qudrah\n{{AYAT 2:20}}\n\n13. Kalam\n{{AYAT 4:164}}", N.applyVerses(t, listOf(1, 4), mapOf(1 to "2:20", 2 to "4:164")))
    }

    @Test fun tugasRinganMemakaiModelTercepat() {
        val all = listOf("k1" to "gemini-3.8-flash", "k2" to "gemini-3.8-flash", "k1" to "gemini-3.6-flash", "k1" to "gemini-3.5-flash-lite", "k2" to "gemini-3.5-flash-lite")
        assertEquals(all, PenaAi.orderFor(PenaAi.Task.ANSWER, all))
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.5-flash-lite", "gemini-3.8-flash"), PenaAi.orderFor(PenaAi.Task.FAST, all).map { it.second }.take(3))
        assertEquals(listOf("gemini-3.8-flash", "gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-3.5-flash-lite", "gemini-3.6-flash"), PenaAi.orderFor(PenaAi.Task.CAREFUL, all).map { it.second })
    }

    @Test fun keteranganKlaimDipasangPadaJawabanAkhir() {
        val f = PenaEvidence.Finding("Para ulama sepakat bahwa ini wajib.", "", "(x)")
        assertEquals("Pembuka.\nPara ulama sepakat bahwa ini wajib (x).", PenaEvidence.apply("Pembuka.\nPara ulama sepakat bahwa ini wajib.", PenaEvidence.Found(listOf(f))))
        assertEquals("Kalimat itu sudah diganti.", PenaEvidence.apply("Kalimat itu sudah diganti.", PenaEvidence.Found(listOf(f))))
        assertTrue("belum selesai" in PenaEvidence.apply("Isi.", PenaEvidence.Found(emptyList(), failed = true)))
    }

    @Test fun rujukanGandaDibuangTanpaMenulisUlang() {
        val src = mapOf("K1" to PenaAiSources.Labeled("(فتح المعين — زين الدين المعبري، ج ١، ص ٣٧)", "ويبادر من مر بفائت وجوبا إن فات بلا عذر فيلزمه القضاء فورا", null))
        val out = PenaAiSources.resolveNukil("{{NUKIL K1|ويبادر من مر بفائت وجوبا إن فات بلا عذر}}\nArtinya: Wajib bersegera.\n(Fathul Mu'in, juz 1, hlm. 37)\n\nPenutup.", src).text
        assertTrue(out, "hlm. 37" !in out && "ص ٣٧" in out && "Wajib bersegera." in out && out.trim().endsWith("Penutup."))
    }

    @Test fun batasWaktuTotal() {
        assertTrue(PenaAi.tryBudget(PenaAi.Task.FAST) <= 20_000L)
        assertTrue(PenaAi.tryBudget(PenaAi.Task.ANSWER) <= 90_000L)
    }

    @Test fun nukilanPeralihanBabDibuang() {
        assertTrue(PenaNukilan.endsAtHeading("وإذا كان الزهد لا يتم إلا بالتوكل فلنشرع في بيانه إن شاء الله تعالى\nكتاب التوحيد والتوكل"))
        assertTrue(!PenaNukilan.endsAtHeading("فمن جملة الرضا بالقضاء أن يتوصل الى محبوبه بمباشرة ما جعله سببا"))
    }
}
