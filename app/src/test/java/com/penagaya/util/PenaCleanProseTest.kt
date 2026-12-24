package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pembersihan akhir jawaban Pena AI, dari temuan laporan uji mutu 22 Des 2026. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaCleanProseTest {
    @Test fun kalimatTokohTerlarangDibuang() {
        val t = "Penjelasan tersebut dikuatkan oleh Imam Ibnul Qayyim Al-Jauziyyah dalam kitabnya, yang menguraikan taubat. Allah membuka pintu seluas-luasnya bagi hamba yang ingin memperbaiki diri."
        val out = PenaAi.cleanProse(t)
        assertFalse(out.contains("Qayyim"))
        assertEquals("Allah membuka pintu seluas-luasnya bagi hamba yang ingin memperbaiki diri.", out)
        listOf("Ibnu Taimiyyah berkata", "menurut Ibn al-Qayyim", "dinilai sahih oleh al-Albani", "fatwa Bin Baz", "Syekh Utsaimin", "Muhammad bin Abdul Wahhab")
            .forEach { assertTrue(it, PenaAiPiss.bannedLatin(it)) }
        listOf("Ibnul Jauzi dalam Shaid al-Khathir", "Ibnu Hajar al-Haitami", "Ibnu Qudamah", "Imam al-Baqillani", "Abu Bakar al-Baihaqi")
            .forEach { assertFalse(it, PenaAiPiss.bannedLatin(it)) }
    }

    @Test fun pemisahMarkdownDibuang() {
        val out = PenaAi.cleanProse("Paragraf akhir khutbah pertama.\n\n***\n\nKHUTBAH KEDUA")
        assertEquals("Paragraf akhir khutbah pertama.\n\nKHUTBAH KEDUA", out)
    }

    @Test fun artinyaGandaDirapikan() {
        val out = PenaAi.cleanProse("Artinya: (Pencipta langit) yakni dari tiada.Artinya: (Pencipta langit) yakni dari tiada, menjadikan pasangan.")
        assertEquals("Artinya: (Pencipta langit) yakni dari tiada, menjadikan pasangan.", out)
    }

    @Test fun kataAsingDibuang() {
        assertEquals("Penjelasan:", PenaAi.cleanProse("Penjelasan rutzerklärung:"))
    }

    @Test fun paragrafTerpotongDipangkas() {
        val cut = "Kesulitan disebut dua kali dalam bentuk ma'rifah. Penjelasan ini diperkuat oleh atsar dari sahabat dan penjelasan para"
        assertEquals("Kesulitan disebut dua kali dalam bentuk ma'rifah.", PenaAi.cleanProse(cut))
        val only = "Awal paragraf.\n\nPenjelasan ini diperkuat oleh atsar dari sahabat dan penjelasan para ulama tafsir yang"
        assertEquals("Awal paragraf.", PenaAi.cleanProse(only))
        // Butir daftar dan teks Arab di akhir tidak disentuh
        val list = "Syaratnya:\n1. Hujan harus masih turun saat memulai shalat kedua di masjid yang jauh dari rumah"
        assertEquals(list, PenaAi.cleanProse(list))
        val arab = "Doa penutup:\nرَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"
        assertEquals(arab, PenaAi.cleanProse(arab))
    }

    @Test fun judulTafsirThabariBukanNukilan() {
        assertTrue(PenaAiSources.isHeading("• * القول في تأويل قوله: ﴿إِنَّ فِي خَلْقِ السَّمَاوَاتِ وَالأرْضِ﴾"))
    }

    @Test fun ujiTidakMenganggapBarisRujukanSebagaiJudul() {
        val case = PenaUji.CASES.first { it.id == "R1" }
        val answer = "Moderasi beragama di desa tampak dari hubungan bertetangga yang baik antara warga yang berbeda pandangan.\n\n" +
            "الْجِيرَانُ ثَلَاثَةٌ فَمِنْهُمْ مَنْ لَهُ ثَلَاثَةُ حُقُوقٍ وَمِنْهُمْ مَنْ لَهُ حَقَّانِ وَمِنْهُمْ مَنْ لَهُ حَقٌّ وَاحِدٌ\n" +
            "(تنبيه الغافلين بأحاديث سيد الأنبياء والمرسلين للسمرقندي — أبو الليث السمرقندي، ج ١، ص ١٤٢)\n" +
            "Artinya: Tetangga itu ada tiga macam."
        val checks = PenaUji.evaluate(case, answer, case.mode, 2, 6)
        assertTrue(checks.first { it.name == "Nukilan bukan sekadar judul bab" }.ok)
        assertTrue(checks.first { it.name == "Jawaban utuh (tidak terpotong)" }.ok)
    }

    // ---- Laporan uji mutu 22 Des 2026 20:13 ----
    @Test fun penandaNukilanSisaDibuangBesertaPengantarnya() {
        val t = "Rincian adab murid sudah disebutkan.\n\nPenjelasan mengenai adab-adab tersebut termuat dalam kitab al-Adab fid Din:\n\n{{NUKIL P1|Adab murid bersama gurunya. Memulai mengucapkan salam.}}\n\nSelain itu, kedudukan guru sangat mulia."
        assertEquals("Rincian adab murid sudah disebutkan.\n\nSelain itu, kedudukan guru sangat mulia.", PenaAi.cleanProse(t))
    }

    @Test fun rujukanYatimDibuang() {
        val t = "Menjenguk orang sakit hukumnya sunnah.\n\n(Mukhtasar Minhaj Al-Qasidin — Ibnu Qudamah Al-Maqdisi, juz 1, hlm. 107)\n\nإِنْ تَعُدْ يَوْمًا مَرِيضًا فَلْيَكُنْ فِي زَمَانٍ لَاقَ فِيهِ أَنْ تَعُودْ\nArtinya: Jika engkau menjenguk orang sakit, pilihlah waktu yang pantas.\n(Najm al-Din al-Ghazzi, Husn al-Tanabbuh, juz 1, hlm. 29)"
        val out = PenaAi.cleanProse(t)
        assertFalse(out.contains("Mukhtasar Minhaj"))
        assertTrue(out.contains("(Najm al-Din al-Ghazzi"))
    }

    @Test fun pengantarBeruntunTanpaNukilanDibuang() {
        val t = "The following are the specific acts that invalidate a fast in the Shafi'i school:\n\nRegarding the intention and the definition of fasting, the Shafi'i school emphasizes:\n\nConcerning the specific act of sexual intercourse, it is a major breach:\n\n(والحاصل) الواطئ عليه ثلاثة أشياء: القضاء، والكفارة، والتعزير"
        val out = PenaAi.cleanProse(t, PenaBahasa.INGGRIS)
        assertFalse(out.contains("The following"))
        assertFalse(out.contains("Regarding the intention"))
        assertTrue(out.contains("Concerning the specific act"))
        // "Catatan penting:" yang diikuti paragraf tetap
        val note = "Catatan penting:\nPersentuhan yang membatalkan wudu adalah kulit dengan kulit."
        assertEquals(note, PenaAi.cleanProse(note))
    }

    @Test fun hurufArabMenempelDiKataLatinDibetulkan() {
        assertEquals("Allah berfirman di dalam Al-Qur'an:", PenaAi.cleanProse("Allah berfirman di dalam Al-Qur'ان:"))
    }

    @Test fun soalAkidahBukanSoalHukum() {
        assertTrue(PenaAi.akidahTopic("Sebutkan sifat dua puluh yang wajib bagi Allah secara ringkas beserta dalil naqlinya."))
        assertFalse(PenaAi.akidahTopic("Bolehkah membayar zakat fitrah dengan uang?"))
    }

    @Test fun pengantarPenyuntingYangMenolakTakwilDibuang() {
        assertTrue(PenaAiSources.bannedVoice("رد عليهم أهل السنة بإثبات استواء الله سبحانه على عرشه المجيد بذاته، وأنه سبحانه بائن من خلقه، وأنه استواء حقيقة."))
        assertFalse(PenaAiSources.bookAllowed(97806))
    }

    // ---- Laporan uji mutu 22 Des 2026 21:18 ----
    @Test fun penandaKhutbahYangSalahTulisDibuang() {
        assertEquals("Para jamaah ingkang dipun rahmati Allah,", PenaAi.cleanProse("{{KHUTBA I}}\n\nPara jamaah ingkang dipun rahmati Allah,"))
    }

    @Test fun judulPendekArabDiAtasKutipanDibuang() {
        val t = "Penjelasan qadha dan qadar.\n\nالْقَضَاء وَالْقدر\n\nفصل\n\nفِي الْقَضَاء وَالْقدر اعْلَم بِأَن الْقدر سر وَالْقَضَاء ظُهُور السِّرّ\n(أصول الدين — الغزنوي، ج ١، ص ١٨٣)\nArtinya: Ketahuilah bahwa qadar adalah rahasia."
        val out = PenaAi.cleanProse(t)
        assertFalse(out.lines().any { it.trim() == "فصل" || it.trim() == "الْقَضَاء وَالْقدر" })
        assertTrue(out.contains("اعْلَم بِأَن الْقدر سر"))
    }

    @Test fun jawabanUmumTanpaDalil() {
        val t = "Gunakan rumus SUMIF.\n\n{{AYAT 2:1}}\n\nRumusnya adalah:\n\n=SUMIF(B:B, \"Hadir\", C:C)"
        assertEquals("Gunakan rumus SUMIF.\n\nRumusnya adalah:\n\n=SUMIF(B:B, \"Hadir\", C:C)", PenaAi.withoutDalil(t))
    }

    @Test fun rujukanKePertanyaanPertama() {
        val thread = listOf(
            PenaAi.Message("user", "Apa penyebab ban motor cepat gundul dan bagaimana mencegahnya?"),
            PenaAi.Message("model", "Tekanan angin yang tidak sesuai."),
            PenaAi.Message("user", "Bolehkah berwudu memakai air hujan yang ditampung di ember?"),
            PenaAi.Message("model", "Boleh."),
            PenaAi.Message("user", "Kembali ke pertanyaan saya yang pertama tadi: ringkas jawabannya dalam dua kalimat."))
        assertEquals("Apa penyebab ban motor cepat gundul dan bagaimana mencegahnya?", PenaConversationMemory.referredQuestion(thread))
        assertTrue(PenaConversationMemory.from(thread).planQuestion!!.contains("ban motor"))
    }

    // ---- Lanjutan perbaikan 21:35 ----
    @Test fun lanjutanTidakMengulangPotonganKata() {
        val st = PenaAi.Stitch("طَلَبُ العِلْمِ يَحْتَ")
        val out = st.feed("«يَحْتَاجُ إِلَى الصَّبْرِ، وَالصِّدْقِ، وَشَيْخٍ يُرْشِدُهُ».") + st.flush()
        assertEquals("طَلَبُ العِلْمِ يَحْتَاجُ إِلَى الصَّبْرِ، وَالصِّدْقِ، وَشَيْخٍ يُرْشِدُهُ.", "طَلَبُ العِلْمِ يَحْتَ" + out)
        // Lanjutan biasa tidak terpotong walau huruf awalnya kebetulan sama
        val st2 = PenaAi.Stitch("Hal ini berlaku pada")
        assertEquals(" dasarnya untuk semua orang.", st2.feed(" dasarnya untuk semua orang.") + st2.flush())
        val st3 = PenaAi.Stitch("Hal ini berlaku pa")
        assertEquals("da semua orang.", st3.feed("da semua orang.") + st3.flush())
    }

    @Test fun nomorAyatDiDepanTidakMenghalangiPencocokanAyat() {
        assertFalse(PenaAiSources.verseKey("٣٥ - يَا أَيُّهَا الَّذِينَ آمَنُواْ اتَّقُوا اللَّهَ").contains("٣٥"))
    }

    @Test fun pertanyaanBerbahasaInggris() {
        assertEquals(PenaBahasa.INGGRIS, PenaBahasa.written("What breaks the fast during Ramadan according to the Shafi'i school?"))
        assertEquals(null, PenaBahasa.written("Apakah bersentuhan kulit dengan istri membatalkan wudu?"))
    }

    @Test fun soalPerangkatBukanSoalAgama() {
        assertTrue(PenaAi.everydayTopic("HP Android saya terasa lambat dan memorinya hampir penuh. Apa yang sebaiknya saya lakukan?"))
        assertFalse(PenaAi.looksReligious("HP Android saya terasa lambat dan memorinya hampir penuh. Apa yang sebaiknya saya lakukan?"))
    }

    @Test fun kataArabDalamKurungDiKalimatLatin() {
        val t = "Artinya: suami memenuhi hak istri berupa mahar, nafkah, giliran (قسم), dan pergaulan yang baik."
        assertEquals("Artinya: suami memenuhi hak istri berupa mahar, nafkah, giliran, dan pergaulan yang baik.", PenaAi.cleanProse(t))
    }

    @Test fun pengumumanBukanKultum() {
        assertEquals(PenaAi.Mode.UMUM, PenaAi.guessMode("Buatkan pengumuman singkat bahwa pengajian Kamis malam minggu ini diliburkan karena ada kerja bakti."))
        assertEquals(PenaAi.Mode.UMUM, PenaAi.guessMode("Buat surat undangan rapat pengurus masjid"))
        assertEquals(PenaAi.Mode.KULTUM, PenaAi.guessMode("Buatkan materi pengajian tentang syukur"))
    }

    @Test fun ulamaYangDitanyakan() {
        assertEquals("الغزالي", PenaAi.namedAuthor("Bagaimana cara mengobati penyakit hasad menurut Imam al-Ghazali?"))
        assertEquals("النووي", PenaAi.namedAuthor("Apa pendapat Imam an-Nawawi tentang ini?"))
        assertEquals(null, PenaAi.namedAuthor("Apa perbedaan qadha dan qadar?"))
    }

    @Test fun catatanIkutBahasaJawaban() {
        val t = "Answer text.\n\n" + PenaAi.RULING_NOTE
        val out = PenaAi.localizedNotes(t, PenaBahasa.INGGRIS)
        assertTrue(out.contains("Note: this legal conclusion"))
        assertFalse(out.contains("Catatan:"))
        assertEquals(t, PenaAi.localizedNotes(t, PenaBahasa.ID))
    }

    @Test fun potonganArabDiDepanPenandaAyat() {
        val out = PenaAi.tidyFormat("Menempuh tahapan sabar dan penyerahan diri (تَف{{AYAT 2:156}}")
        assertEquals("Menempuh tahapan sabar dan penyerahan diri.\n\n{{AYAT 2:156}}", out)
        assertEquals("Allah berfirman:\n\n{{AYAT 2:156}}", PenaAi.tidyFormat("Allah berfirman:\n\n{{AYAT 2:156}}"))
    }

    @Test fun titikDiAwalNukilanDibuang() {
        val out = PenaAi.cleanProse(".................................. ــ غيرِ إذْنٍ، كالغُلامِ، ولأنَّ المرأةَ مِن أهْلِ التَّصَرُّفِ")
        assertEquals("غيرِ إذْنٍ، كالغُلامِ، ولأنَّ المرأةَ مِن أهْلِ التَّصَرُّفِ", out)
        val biasa = "الشكر قيد النعمة... ومفتاح الزيادة"
        assertEquals(biasa, PenaAi.cleanProse(biasa))
    }

    @Test fun spasiSesudahTaala() {
        assertEquals("Allah Subhānahu wa Ta‘ālā kanthi nindakaken.", PenaAi.cleanProse("Allah Subhānahu wa Ta‘ālākanthi nindakaken.", PenaBahasa.JAWA))
        assertEquals("Allah Ta‘ālā sampun ngendika.", PenaAi.cleanProse("Allah Ta‘ālā sampun ngendika.", PenaBahasa.JAWA))
    }

    @Test fun soalAdabTanpaCatatanHukum() {
        assertTrue(PenaAi.adabTopic("Apa saja adab murid kepada guru?"))
        assertFalse(PenaAi.adabTopic("Apa hukum melanggar adab kepada guru?"))
        assertFalse(PenaAi.adabTopic("Bagaimana hukum jamak karena hujan?"))
    }

    @Test fun terjemahDalilYangMasihIndonesia() {
        val ayat = "Dan jika kamu menghitung nikmat Allah, niscaya kamu tidak akan mampu menghitungnya."
        val text = "Khutbah\n\n{{AYAT 16:18}}\n\nArtinya: $ayat"
        assertEquals(listOf(ayat), PenaBahasa.leftoverLines(text))
        val jawa = "Lan menawi panjenengan ngetang nikmatipun Allah, saestu boten badhe kuwawi ngetang."
        val out = PenaBahasa.applyTranslations(text, listOf(ayat), listOf(jawa))
        assertTrue(out.contains("Artinya: $jawa"))
        assertEquals(text, PenaBahasa.applyTranslations(text, listOf(ayat), listOf(ayat)))
    }

    @Test fun bacaUlangTerjemahHanyaBilaBentuknyaSama() {
        val lama = "طَلَبُ العِلْمِ يَحْتََج الصَّبْرَ، وَالصِّدْقَ، وَشَيْخًا يُرْشِدُ."
        val baru = "طَلَبُ العِلْمِ يَحْتَاجُ إِلَى الصَّبْرِ وَالصِّدْقِ وَشَيْخٍ يُرْشِدُ."
        assertEquals(baru, PenaBahasa.acceptProofread(lama, baru))
        assertEquals(lama, PenaBahasa.acceptProofread(lama, "Terjemahan sudah benar, tidak ada yang perlu diubah."))
        assertEquals(lama, PenaBahasa.acceptProofread(lama, ""))
    }

    @Test fun judulBabDiAtasNukilanDibuang() {
        val isi = "وهو والصَوم مصدران، معناهما لغةً الإمساك، وشرعًا إمساك عن مفطر بنية مخصوصة، جميعَ نهار قابل للصوم"
        val rujukan = "(فتح القريب المجيب — محمد بن قاسم الغزي، ج ١، ص ١٣٦)"
        val sesudah = "Meaning: Both fasting and saum are verbal nouns."
        val teks = "كتاب بيان أحكام الصيام\n$isi\n\n$rujukan\n\nMeaning: The book of explaining the rulings of fasting. Both fasting and saum are verbal nouns."
        assertEquals("$isi\n\n$rujukan\n\n$sesudah", PenaAi.dropQuoteHeadings(teks))
        // Tanpa judul bab: tidak ada yang berubah
        val biasa = "$isi\n\n$rujukan\n\nArtinya: Kitab ini menerangkan puasa. Puasa adalah menahan diri."
        assertEquals(biasa, PenaAi.dropQuoteHeadings(biasa))
    }

    @Test fun kalimatLainDitawarkanPadaKesempatanBerikutnya() {
        val k = (1..12).map { "k$it" }
        assertEquals(k.take(9), PenaAi.optionWindow(k, 0))
        assertEquals(k.drop(9), PenaAi.optionWindow(k, 1))
        assertEquals(k.take(9), PenaAi.optionWindow(k, 2))
    }

    @Test fun terjemahBerbahasaAsingIkutTerbuangBersamaNukilannya() {
        val arab = "وشرعا إمساك مسلم مميز عن المفطرات سالم من الحيض"
        val teks = "Eating breaks the fast.\n\n$arab\n(نهاية المحتاج — الرملي، ج ٣، ص ١٤٨)\nMeaning: Abstention from the invalidators.\n\nVomiting also breaks it."
        val sama = PenaBahasa.unifyLabels(teks)
        val b = PenaNukilan.blocks(sama).single()
        assertEquals("Abstention from the invalidators.", b.meaning)
        assertEquals("Eating breaks the fast.\n\nVomiting also breaks it.", PenaNukilan.apply(sama, listOf(b), listOf(PenaNukilan.Verdict(1, "melenceng", ""))))
        // Label yatim yang terlanjur tertinggal juga dibersihkan, dan label kembali ke bahasa jawaban di akhir
        assertEquals("Isi.\n\nLanjut.", PenaAi.dropOrphans(PenaBahasa.unifyLabels("Isi.\n\nMeaning: Expiation is obligatory.\n\nLanjut.")))
        assertEquals(teks, PenaBahasa.localize(sama, PenaBahasa.INGGRIS))
        assertEquals("Artinya: a\nArtinya: b", PenaBahasa.unifyLabels("Hartosna: a\nTegesipun: b"))
        assertEquals("The Meaning: of it", PenaBahasa.unifyLabels("The Meaning: of it"))
    }

    @Test fun rujukanAyatKembarDibuang() {
        val teks = "1. Wujud\n{{AYAT 3:26}}\nDalil naqli: (QS. Ali 'Imran [3]: 26)\n\n2. Qidam\n{{AYAT 57:3}}\n\nDalil naqli: (QS. Al-Hadid [57]: 3)"
        assertEquals("1. Wujud\n{{AYAT 3:26}}\n\n2. Qidam\n{{AYAT 57:3}}", PenaNukilan.dropRepeatedRefs(teks))
        // Ayat lain, atau rujukan tanpa penanda di atasnya, tetap
        val lain = "{{AYAT 3:26}}\nDalil naqli: (QS. Al-Hadid [57]: 3)\n\nIsi.\n(QS. Al-Ikhlas [112]: 1)"
        assertEquals(lain, PenaNukilan.dropRepeatedRefs(lain))
    }

    @Test fun kataSambungTerlewatTetapCocokDenganNomornya() {
        val a = PenaAiSources.Labeled("(الأول — أ، ج ١، ص ١)", "x", null); val b = PenaAiSources.Labeled("(الثاني — ب، ج ٢، ص ٢)", "y", null)
        fun row(no: Int) = org.json.JSONArray("""[{"no":$no,"awal":"ينبغي للمتعلم أن يتواضع","pengantar":"Dalam kitab itu disebutkan:","artinya":"Seorang murid hendaknya merendahkan diri kepada gurunya."}]""")
        val satu = listOf(a to "(٢) ثم إنه ينبغي للمتعلم أن يتواضع لمعلمه", b to "وحق المعلم عظيم على من علمه")
        assertTrue("الأول" in PenaAi.insertChosen("Isi.", satu, row(1), 1))
        // Nomor salah, atau kata yang sama ada di dua kalimat: tidak ditebak
        assertEquals("Isi.", PenaAi.insertChosen("Isi.", satu, row(2), 1))
        val dua = listOf(a to "ثم إنه ينبغي للمتعلم أن يتواضع", b to "وقالوا ينبغي للمتعلم أن يصبر")
        assertEquals("Isi.", PenaAi.insertChosen("Isi.", dua, row(1), 1))
    }

    @Test fun modelPenuhBeristirahatMakinLama() {
        PenaAiUsage.warmUp()
        val m = "gemini-uji"; val menit = 60_000L; val t = 1_000_000L
        PenaAiUsage.coolBusy(m, t); PenaAiUsage.coolBusy(m, t + 1_000)
        assertTrue(PenaAiUsage.isCooling(m, t + 3 * menit)); assertTrue(!PenaAiUsage.isCooling(m, t + 5 * menit))
        PenaAiUsage.coolBusy(m, t + 5 * menit)
        assertTrue(PenaAiUsage.isCooling(m, t + 14 * menit)); assertTrue(!PenaAiUsage.isCooling(m, t + 16 * menit))
        PenaAiUsage.coolBusy(m, t + 20 * menit)
        assertTrue(PenaAiUsage.isCooling(m, t + 34 * menit)); assertTrue(!PenaAiUsage.isCooling(m, t + 36 * menit))
        PenaAiUsage.recovered(m); PenaAiUsage.coolBusy(m, t + 40 * menit)
        assertTrue(!PenaAiUsage.isCooling(m, t + 45 * menit)); PenaAiUsage.warmUp()
    }
}
