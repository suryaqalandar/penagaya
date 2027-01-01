package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaAiTest {
    @Test fun gagalDnsMelewatiModelDanKunciPadaHostYangSama() {
        val gemini = PenaAi.Provider.GEMINI
        val sandbase = PenaAi.Provider.SANDBASE
        val connections = PenaAi.ProviderConnections { false }
        val candidates = List(36) { gemini } + List(3) { sandbase }
        val tried = mutableListOf<PenaAi.Provider>()
        for (provider in candidates) {
            if (!connections.canTry(provider)) continue
            tried += provider
            val cause = if (provider == gemini) java.net.UnknownHostException() else java.net.ConnectException()
            assertTrue(connections.record(provider, java.io.IOException(cause)))
        }
        assertEquals(listOf(gemini, sandbase), tried)
        val message = PenaAi.friendlyError(requireNotNull(connections.failure(null)))
        assertTrue(message.contains("Gemini"))
        assertTrue(message.contains("SandBase"))
        assertTrue(!message.contains("Tidak ada koneksi internet"))
        assertTrue(PenaAi.ProviderConnections { false }.canTry(gemini)) // Coba lagi mulai dari kondisi baru.
    }

    @Test fun kuotaDanTimeoutTidakMemblokirSeluruhPenyedia() {
        val provider = PenaAi.Provider.GEMINI
        val connections = PenaAi.ProviderConnections { false }
        assertTrue(!connections.record(provider, PenaAi.PenaAiException("Kuota harian habis.", 429)))
        assertTrue(!connections.record(provider, java.net.SocketTimeoutException()))
        assertTrue(connections.canTry(provider))
        assertEquals(null, connections.failure(null))
    }

    @Test fun perangkatTanpaJaringanAktifBerhentiSetelahGagalKoneksi() {
        val connections = PenaAi.ProviderConnections { true }
        val error = org.junit.Assert.assertThrows(PenaAi.ConnectionFailure::class.java) {
            connections.record(PenaAi.Provider.SANDBASE, java.net.NoRouteToHostException())
        }
        assertTrue(PenaAi.friendlyError(error).contains("Tidak ada jaringan aktif di perangkat"))
    }

    @Test fun risetDipercepatHanyaUntukPertanyaanFikihSederhana() {
        val plan = org.json.JSONObject().put("hukum", true).put("sederhana", true)
        fun early(question: String, size: PenaPanjang = PenaPanjang.SEDANG) =
            PenaAi.mayUseEarlySources(question, PenaAi.Mode.JAWAB, size, plan)
        assertTrue(early("Hukum berbicara saat salat"))
        assertTrue(!early("Hukum mengucapkan selamat Natal"))
        assertTrue(!early("Bandingkan pendapat mazhab tentang wudu"))
        assertTrue(!early("Hukum berbicara saat salat", PenaPanjang.PANJANG))
        val article = PenaAiPiss.Article("Hukum Berbicara Ketika Shalat", "", "", emptyList())
        assertTrue(PenaAi.matchesArticle("Hukum berbicara saat salat", article))
        assertTrue(!PenaAi.matchesArticle("Hukum bersin saat salat", article))
    }

    @Test fun jawabanTetapTampilWalauPemeriksaanBelumSelesai() {
        val raw = "Hukumnya wajib menurut ulama Syafi'iyah.\n\nImam an-Nawawi menjelaskan:\nويجب قضاء الفائتة على الفور\n(المجموع، ج ٣، ص ٦٩)\nArtinya: Wajib mengqadha segera.\n\n{{AYAT 2:43}}\n\nPenutupnya, segeralah bertobat."
        val out = PenaAi.withoutUncheckedQuotes(raw)
        assertTrue(out, "Hukumnya wajib menurut ulama" in out && "{{AYAT 2:43}}" in out && "segeralah bertobat" in out)
        assertTrue(out, "ويجب" !in out && "Artinya" !in out && "المجموع" !in out && "menjelaskan:" !in out)
        // Pratinjau saat menulis: penjelasan biasa tampil, kutipan dan pengantarnya ditahan
        assertEquals("Menurut ulama, hukumnya wajib.", PenaAi.prosePreview("Menurut ulama, hukumnya wajib.\n\nImam an-Nawawi menjelaskan:\n\nويجب\n\nLanjut"))
    }

    @Test fun sapaanMurniDijawabLokal() {
        assertTrue(PenaAi.simpleGreeting("  Assalamu’alaikum! ")!!.startsWith("Waalaikumsalam"))
        assertEquals(null, PenaAi.simpleGreeting("Assalamualaikum, bagaimana hukum mengucapkan selamat Natal?"))
    }

    @Test fun streamingMenahanNukilanDanParagrafYangBelumLengkap() {
        val draft = "Ada beberapa pertimbangan.\n\nMenurut Imam Syafi'i:\n{{NUKIL K1|نص من كتاب}}\n\nAtribusi bel"
        assertEquals("Ada beberapa pertimbangan.", PenaAi.prosePreview(draft))
    }

    @Test fun pilihModelFlashTerbaru() {
        val names = listOf(
            "models/gemini-2.5-flash", "models/gemini-3.0-flash", "models/gemini-3.0-flash-lite",
            "models/gemini-3.5-flash-preview-09", "models/gemini-3.0-pro", "models/gemini-3.0-flash-image",
            "models/gemini-embedding-001", "models/gemini-flash-latest"
        )
        assertEquals("gemini-3.5-flash-preview-09", PenaAi.pickModel(names))
        assertEquals("gemini-3.5-flash-preview-09", PenaAi.pickModel(listOf("models/gemini-3.5-flash-preview-09", "models/gemini-2.0-flash-lite")))
        assertEquals(null, PenaAi.pickModel(listOf("models/gemini-3.0-pro")))
    }

    @Test fun potonganJawabanTanpaBagianBerpikir() {
        val json = """{"candidates":[{"content":{"role":"model","parts":[{"text":"rencana...","thought":true},{"text":"Sabar adalah "},{"text":"kekuatan."}]}}]}"""
        assertEquals("Sabar adalah kekuatan.", PenaAi.chunkText(json))
        assertEquals("", PenaAi.chunkText("""{"usageMetadata":{}}"""))
        assertEquals("", PenaAi.chunkText("bukan json"))
    }

    @Test fun judulObrolan() {
        assertEquals("Apa dalil keutamaan silaturahmi?", PenaAi.Store.titleFor("Apa dalil keutamaan silaturahmi?\nlengkap"))
        assertTrue(PenaAi.Store.titleFor("x".repeat(100)).endsWith("…"))
        assertEquals("Obrolan baru", PenaAi.Store.titleFor("  "))
    }

    @Test fun urutanModelCadangan() {
        val names = listOf("models/gemini-3.0-flash", "models/gemini-2.5-flash", "models/gemini-3.5-flash-preview-09",
            "models/gemini-3.0-flash-lite", "models/gemini-3.0-pro", "models/gemini-2.0-flash")
        assertEquals(listOf("gemini-3.5-flash-preview-09", "gemini-3.0-flash", "gemini-2.5-flash", "gemini-2.0-flash", "gemini-3.0-flash-lite"), PenaAi.rankModels(names))
    }

    @Test fun modelPenggantiDariPesan404() {
        val msg = "This model models/gemini-2.5-flash is no longer available to new users. Please update your code to use models/gemini-3.5-flash-lite for the latest features and improvements."
        assertEquals("gemini-3.5-flash-lite", PenaAi.suggestedModel(msg, "gemini-2.5-flash"))
        assertEquals(null, PenaAi.suggestedModel("Not found", "gemini-2.5-flash"))
    }

    @Test fun urutanClaudeDanChatGpt() {
        assertEquals(listOf("claude-sonnet-5-5", "claude-haiku-5-5"),
            PenaAi.rankClaude(listOf("claude-opus-5-5", "claude-sonnet-4-5-20250929", "claude-sonnet-5-5", "claude-haiku-4-5", "claude-haiku-5-5")))
        assertEquals(listOf("gpt-6.2-sol", "gpt-6.2-astra"),
            PenaAi.rankOpenAi(listOf("gpt-6.2-astra", "gpt-6.2-sol", "gpt-5.5", "gpt-5.5-pro", "gpt-realtime-2.1", "gpt-image-2", "gpt-5.4-mini-2026-03-17")))
        val k = PenaAi.Keys(claude = " ", gemini = "AIzaKunciGemini123", openai = "sk-KunciOpenAi1234")
        assertEquals(listOf(PenaAi.Provider.GEMINI, PenaAi.Provider.OPENAI), k.ordered().map { it.first })
    }

    @Test fun sumberTidakIkutKeCatatan() {
        val t = "Judul\n\nIsi.\n\n" + PenaAi.SOURCES_HEADER + "\n• Kitab — https://app.turath.io/book/1?page=2"
        assertEquals("Judul\n\nIsi.", PenaAi.withoutSources(t))
        assertEquals("Tanpa sumber", PenaAi.withoutSources("Tanpa sumber"))
    }

    @Test fun daftarSumberDipisahRapi() {
        val t = "Jawaban.\n\n${PenaAi.SOURCES_HEADER}\n• Tafsir Ath-Thabari atas QS. Al-Falaq [113]: 5\n• التمهيد - ابن عبد البر — ابن عبد البر, juz 6, hlm. 124 — https://app.turath.io/book/1719?page=1909"
        val items = PenaAi.parseSources(t)
        assertEquals(2, items.size)
        assertEquals(false, items[0].arabic)
        assertEquals("التمهيد - ابن عبد البر — ابن عبد البر", items[1].title)
        assertEquals("Juz 6 · Hlm. 124", items[1].detail)
        assertEquals("https://app.turath.io/book/1719?page=1909", items[1].url)
        assertTrue(items[1].arabic)
    }

    @Test fun nomorDiAwalIbaratDibuang() {
        assertEquals("وقال: دب إليكم داء الأمم", PenaAiSources.cleanIbarat("١٢٦٦ - ٣٩١٧ - وقال: دب إليكم داء الأمم"))
        assertEquals("الحسد والبغضاء", PenaAiSources.cleanIbarat("الحسد والبغضاء"))
    }

    @Test fun tafsirPunyaTautanSumber() {
        assertEquals("https://tafsir.app/tabari/18/66", PenaAiSources.tafsirUrl("ar-tafsir-al-tabari", 18, 66))
        assertEquals("https://quran.com/18/66/tafsirs/ar-tafsir-al-wasit", PenaAiSources.tafsirUrl("ar-tafsir-al-wasit", 18, 66))
        // baris sumber lama (tanpa tautan) tetap mendapat tautan
        val items = PenaAi.parseSources("x\n\n${PenaAi.SOURCES_HEADER}\n• Tafsir Al-Jalalain atas QS. Al-Kahf [18]: 66")
        assertEquals("https://tafsir.app/jalalayn/18/66", items[0].url)
        // semua kitab tafsir di daftar punya tautan
        PenaAiSources.TAFSIR.forEach { assertTrue(it.name, PenaAiSources.tafsirUrl(it.slug, 1, 1) != null) }
    }

    @Test fun jawabanTerpotongDilanjutkan() {
        assertTrue(PenaAi.isTruncated("MAX_TOKENS"))
        assertTrue(PenaAi.isTruncated("length"))
        assertTrue(PenaAi.isTruncated("max_tokens"))
        assertTrue(PenaAi.isTruncated("CUT"))
        assertTrue(PenaAi.isTruncated(null))
        assertTrue(!PenaAi.isTruncated("STOP"))
        assertTrue(!PenaAi.isTruncated("end_turn"))
        assertTrue(!PenaAi.isTruncated("stop"))
    }

    @Test fun portalLainUntukRujukanTurath() {
        val ms = PenaAiSources.mirrors("https://turath.io/book/12036?page=408", "فتح الوهاب بشرح منهج الطلاب — زكريا الأنصاري")
        assertEquals("https://turath.io/book/12036?page=408", ms[0].url)
        assertEquals("https://shamela.ws/book/12036/408", PenaAiSources.primaryUrl("https://app.turath.io/book/12036?page=408"))
        assertEquals(4, PenaAiSources.mirrors("https://shamela.ws/book/12036/408", "x").size)
        assertTrue(ms.size == 4)
        assertEquals("تكملة حاشية ابن عابدين", PenaAiSources.searchTitle("تكملة حاشية ابن عابدين = قرة عيون الأخيار تكملة رد المحتار - ط الفكر — نجل ابن عابدين"))
        assertTrue(PenaAiSources.mirrors("https://islam.nu.or.id/syariah/x", "y").isEmpty())
    }

    @Test fun pemeriksaanKutipanArab() {
        assertEquals("انما الاعمال بالنيات", PenaAiSources.normalizeArabic("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ،"))
        val answer = "Judul\n\n{{AYAT 2:275}}\n\nإِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى\nArtinya: amal tergantung niat.\n(HR. Bukhari no. 1)"
        val q = PenaAiSources.arabicQuotes(answer)
        assertEquals(1, q.size)
        assertEquals(5, PenaAiSources.probe(q[0]).split(' ').size)
        // baris Latin campur sedikit Arab tidak dianggap kutipan
        assertTrue(PenaAiSources.arabicQuotes("Kata الحسد artinya dengki dan iri hati yang tercela").isEmpty())
    }

    @Test fun penilaianAlbaniDibuang() {
        val t = PenaAiSources.cleanIbarat("حدثنا قتيبة قال حدثنا الليث\n[حكم الألباني] : صحيح\nعن النبي صلى الله عليه وسلم")
        assertTrue(!t.contains("الألباني"))
        assertTrue(t.contains("حدثنا قتيبة"))
    }

    @Test fun kitabPesantrenDidahulukan() {
        fun h(id: Int, cat: Int) = PenaAiSources.KitabHit(id, 1, "b", "a", 1, "1", "1", "t", cat)
        val r = PenaAiSources.rank(listOf(h(1, 17), h(2, 16), h(11327, 16), h(735, 6)))
        assertEquals(listOf(11327, 735, 2, 1), r.map { it.bookId })
    }

    @Test fun banyakKunciDipakaiBergiliran() {
        val k = PenaAi.Keys(claude = null, gemini = "AIzaKunciSatu123456\nAIzaKunciDua1234567\n\nAIzaKunciSatu123456", openai = "sk-openaiKunci12345")
        assertEquals(listOf("AIzaKunciSatu123456", "AIzaKunciDua1234567"), k.list(PenaAi.Provider.GEMINI))
        assertEquals(
            listOf(PenaAi.Provider.GEMINI to "AIzaKunciSatu123456", PenaAi.Provider.GEMINI to "AIzaKunciDua1234567", PenaAi.Provider.OPENAI to "sk-openaiKunci12345"),
            k.ordered()
        )
        // kunci lama (satu baris) tetap terbaca
        assertEquals(listOf("AIzaLamaSatuSaja999"), PenaAi.Keys(gemini = "AIzaLamaSatuSaja999").list(PenaAi.Provider.GEMINI))
    }

    @Test fun lamanBuatKunciLangsung() {
        assertEquals("https://aistudio.google.com/apikey", PenaAi.Provider.GEMINI.createKeyUrl(false))
        assertTrue(PenaAi.Provider.GEMINI.createKeyUrl(true).startsWith("https://accounts.google.com/AccountChooser?continue=https%3A%2F%2Faistudio.google.com%2Fapikey"))
        assertEquals("https://platform.claude.com/keys/api-keys", PenaAi.Provider.CLAUDE.createKeyUrl(true))
        assertTrue(PenaAi.Provider.GEMINI.looksLikeKey("AIzaSyD-contohKunciGemini_123456"))
        assertTrue(!PenaAi.Provider.GEMINI.looksLikeKey("teks biasa yang disalin"))
        assertTrue(PenaAi.Provider.CLAUDE.looksLikeKey("sk-ant-api03-contohkunci1234567"))
        assertTrue(!PenaAi.Provider.OPENAI.looksLikeKey("sk-ant-api03-contohkunci1234567"))
    }

    @Test fun perintahPerbaikanMenyebutAyatYangSalahNisbat() {
        val t = PenaAi.revisionPrompt(emptyList(), ayat = listOf("كتب عليكم القتال وهو كره لكم" to "2:216"))
        assertTrue(t.contains("AYAT AL-QUR'AN"))
        assertTrue(t.contains("QS 2:216"))
    }

    @Test fun nukilDipasangAplikasiDariHalamanAsli() {
        val page = "١٢ - وقال الإمام: الْحَسَدُ هُوَ تَمَنِّي زَوَالِ النِّعْمَةِ عَنِ الْمُنْعَمِ عَلَيْهِ، وَهُوَ حَرَامٌ بِالْإِجْمَاعِ. ثم قال غيره"
        val labeled = mapOf(
            "K1" to PenaAiSources.Labeled("(كتاب ب — مؤلف ب)", "نص آخر لا علاقة له بالموضوع هنا أبدا", null),
            "K2" to PenaAiSources.Labeled("(إحياء علوم الدين — الغزالي، ج ٣، ص ١٨٦)", page, null)
        )
        // AI salah menyebut K1 dan menulis tanpa harakat: aplikasi memasang teks asli + rujukan K2
        val r = PenaAiSources.resolveNukil("Pengantar.\n{{NUKIL K1|الحسد هو تمني زوال النعمة عن المنعم عليه وهو حرام بالإجماع}}\nTerjemah.", labeled)
        assertTrue(r.text.contains("الْحَسَدُ هُوَ تَمَنِّي زَوَالِ النِّعْمَةِ عَنِ الْمُنْعَمِ عَلَيْهِ، وَهُوَ حَرَامٌ بِالْإِجْمَاعِ"))
        assertTrue(r.text.contains("(إحياء علوم الدين — الغزالي، ج ٣، ص ١٨٦)"))
        assertTrue(r.unresolved.isEmpty())
        // teks karangan yang tidak ada di sumber mana pun dibuang
        val bad = PenaAiSources.resolveNukil("{{NUKIL K2|هذا كلام مخترع لا يوجد في أي كتاب من الكتب}}", labeled)
        assertEquals(1, bad.unresolved.size)
        assertTrue(!bad.text.contains("مخترع"))
    }

    @Test fun nukilTanpaPenutupDanTidakSebaris() {
        val page = "قال رحمه الله: كَانَ لِي أُخْتٌ فَقِيرَةٌ هَجَرْتُهَا وَكُنْتُ لَا أَحْنُو عَلَيْهَا فَعَاقَبَنِي اللَّهُ بِسَبَبِهَا. انتهى"
        val labeled = mapOf("K3" to PenaAiSources.Labeled("(الزواجر — ابن حجر الهيتمي، ج ٢، ص ١٣٠)", page, null))
        // penanda lupa ditutup "}}" dan ditulis di tengah kalimat
        val r = PenaAiSources.resolveNukil("Beliau berkata {{NUKIL K3|كان لي أخت فقيرة هجرتها وكنت لا أحنو عليها\nArtinya: ...", labeled)
        assertTrue(!r.text.contains("{{"))
        assertTrue(r.text.contains("Beliau berkata\nكَانَ لِي أُخْتٌ"))
        assertTrue(r.text.contains("(الزواجر — ابن حجر الهيتمي، ج ٢، ص ١٣٠)\nArtinya: ..."))
    }

    @Test fun nukilPresisiAwalAkhirKalimat() {
        val page = "بابٌ في الحسد. قال الإمام: الْحَسَدُ هُوَ تَمَنِّي زَوَالِ النِّعْمَةِ عَنِ الْمُنْعَمِ عَلَيْهِ، وَهُوَ حَرَامٌ بِالْإِجْمَاعِ. ثم ذكر الأدلة."
        assertEquals(null, PenaAiSources.locate(page, "تمني زوال النعمة عن المنعم وهو حرام"))
        assertEquals(null, PenaAiSources.locate("هذا الفعل لا يجوز في الصلاة", "هذا الفعل يجوز في الصلاة"))
        assertEquals(null, PenaAiSources.locate("لا يجوز في الصلاة", "يجوز في الصلاة"))
        assertEquals("تَمَنِّي زَوَالِ النِّعْمَةِ", PenaAiSources.locate(page, "تمني زوال النعمة"))
        // spasi keliru tanwin–alif di data mushaf
        assertEquals("قِيَٰمࣰا وَقُعُودࣰا", PenaAiSources.fixUthmani("قِيَٰمࣰ ا وَقُعُودࣰ ا"))
    }

    @Test fun nukilTidakMenyeretKalimatYangTakDiterjemahkan() {
        val page = "﴿إِنْ تُسْمِعُ﴾ أي (١): ما تسمع مواعظ القرآن ولا نصائحه ﴿إِلَّا مَنْ يُؤْمِنُ بِآيَاتِنَا﴾ التنزيلية والتكوينية، فإن إيمانهم يدعوهم إلى التدبر فيها وتلقيها بالقبول، أي: ما تسمع إلا هؤلاء، لكونهم أهل التفكر والتدبر والاستدلال بالآثار على المؤثر، يعني أن الإيمان حياة القلب، فإذا كان القلب حياً ."
        val got = PenaAiSources.locate(page, "ما تسمع مواعظ القرآن ولا نصائحه إلا من يؤمن بآياتنا التنزيلية والتكوينية فإن إيمانهم يدعوهم إلى التدبر فيها وتلقيها بالقبول أي ما تسمع إلا هؤلاء لكونهم أهل التفكر والتدبر والاستدلال بالآثار على المؤثر")!!
        assertTrue(got, got.endsWith("على المؤثر"))
        assertTrue(got, !got.contains("حياة القلب"))
        assertTrue(got, !got.contains("(١)"))
    }

    @Test fun tandaBacaSesudahBlokDanJarakArabLatin() {
        val src = PenaAiSources
        val rendered = src.expand("Pengantar\n\n\n{{NUKIL K1|قال أهل العلم}}. Kalimat berikutnya.")
        assertEquals("Pengantar\n\nقال أهل العلم\n\nKalimat berikutnya.", rendered)
        val heading = PenaAi.SOURCES_HEADER + "\n• Tajuk — https://example.org"
        assertEquals("Teks\n\nقال أهل العلم\n\nArtinya.\n\n" + heading,
            src.spaceQuotationParagraphs("Teks\nقال أهل العلم\n\n\nArtinya.\n\n" + heading))
    }

    @Test fun mendeteksiPengulanganRujukanSesudahTerjemahan() {
        val quote = "{{NUKIL T1|قال أهل العلم}}\nArtinya: Para ahli ilmu berkata."
        assertTrue(PenaAiSources.hasRepeatedCitation(quote + "\n\n(Tafsir Al-Jalalain, QS. 3:190)"))
        assertTrue(!PenaAiSources.hasRepeatedCitation(quote + "\n\nPembahasan berikutnya."))
    }

    @Test fun rujukanLatinMemerlukanPasanganJudulDanPengarangKatalog() {
        val hit = PenaAiSources.KitabHit(1, 2, "رياض الصالحين", "النووي", 3, "1", "20", "teks")
        assertEquals("(al-Nawawī, Riyāḍ al-Ṣāliḥīn, juz 1, hlm. 20)", hit.readerCitation)
        val other = hit.copy(author = "مجهول")
        assertEquals(other.arabicCitation, other.readerCitation)
    }

    @Test fun nukilTetapPersisWalauEjaanHamzahBerbeda() {
        // AI menulis hamzah/ta marbuthah berbeda; teks yang dipasang tetap persis dari halaman
        val page = "قال العلماء: إنّ الصلاةَ عمادُ الدين، فمن أقامها فقد أقام الدين."
        assertEquals("إنّ الصلاةَ عمادُ الدين", PenaAiSources.locate(page, "ان الصلاه عماد الدين"))
    }

    @Test fun letakRujukanMengikutiAksara() {
        assertEquals("قال\n(الإحياء — الغزالي)\nArtinya: Ia berkata", PenaAiSources.placeCitation("قال", "Ia berkata", "(الإحياء — الغزالي)"))
        assertEquals("قال\nArtinya: Ia berkata\n(al-Ghazālī, Iḥyāʾ)", PenaAiSources.placeCitation("قال", "Ia berkata", "(al-Ghazālī, Iḥyāʾ)"))
    }

    @Test fun penandaKosongDibuang() {
        val r = PenaAiSources.resolveNukil("Pengantar\n\n{{H2}}\nArtinya: Sesungguhnya besarnya pahala\n\nLanjutan", emptyMap())
        assertTrue(r.text, !r.text.contains("{{") && !r.text.contains("Artinya"))
        assertTrue(r.text.contains("Lanjutan"))
        assertEquals(1, r.unresolved.size)
    }

    @Test fun tafakurMembedakanPengutipDariPenilaianSanad() {
        val quote = "وقال ابن عباس رضي الله عنهما تفكر ساعة خير من قيام ليلة"
        val page = PenaEvidence.Page("Ḥusn al-Tanabbuh, juz 2, hlm. 228", quote)
        val claim = "Atsar tafakur ini pasti sahih dari Ibnu Abbas."
        val finding = PenaEvidence.assess(claim, "didukung", page, quote, "")!!
        val result = PenaEvidence.applyFindings("Tentang tafakur.\n$claim\nPenutup.", listOf(finding))
        assertTrue(result.startsWith("Tentang tafakur.\n"))
        assertTrue(result, result.contains("Atsar tafakur ini pasti sahih dari Ibnu Abbas (") && result.contains("nisbat"))
        assertTrue(result.endsWith("\nPenutup."))
    }

    @Test fun pernyataanIjmakMemerlukanBuktiDalamHalaman() {
        val claim = "Semua ulama sepakat."
        val page = PenaEvidence.Page("Kitab", "قال بعض العلماء في هذا الباب")
        assertTrue(PenaEvidence.assess(claim, "didukung", page, page.text, "اتفاق العلماء") != null)
        assertTrue(PenaEvidence.assess(claim, "didukung", page, "أجمع العلماء", "") != null)
        val explicit = PenaEvidence.Page("Kitab", "أجمع العلماء في هذا الباب")
        assertEquals(null, PenaEvidence.assess(claim, "didukung", explicit, explicit.text, ""))
    }

    @Test fun revisiTerbatasMempertahankanBagianLainDanRujukan() {
        val article = "Tafakur\n\nPengantar.\n\nPenutup lama.\n\n" + PenaAi.SOURCES_HEADER + "\n• Rujukan"
        val part = PenaScopedEdit.target("Persingkat penutupnya saja")!!
        val range = PenaScopedEdit.select(PenaAi.withoutSources(article), part)!!
        assertEquals(article.replace("Penutup lama.", "Penutup baru."), article.replaceRange(range, "Penutup baru."))
        assertEquals(PenaScopedEdit.Part.CITATIONS, PenaScopedEdit.target("Perbaiki transliterasinya saja"))
        assertEquals(null, PenaScopedEdit.target("Siapa yang mengatakan ini?"))
    }
    @Test fun pencarianUlangMenggunakanFrasaArabBerbeda() {
        val queries = listOf("", "lihat sumber", "تفكر ساعة", "تفكر ساعة", "قيام ليلة")
        assertEquals(listOf("تفكر ساعة", "قيام ليلة"), PenaEvidence.retryQueries(
            queries.map { PenaEvidence.Finding("Atsar tafakur", it, "") }))
    }

    @Test fun memoriMenjagaUrutanDanRujukanUntukPertanyaanLanjutan() {
        val question = PenaAi.Message("user", "Jelaskan rujukan kedua.")
        val answer = "1. Pengertian\n2. Contoh\n\n" + PenaAi.SOURCES_HEADER +
            "\n• الكتاب — المؤلف, juz 1, hlm. 20 — https://shamela.ws/book/123/20"
        val thread = listOf(PenaAi.Message("user", "Gunakan bahasa Indonesia."), PenaAi.Message("model", answer), question)
        val memory = PenaConversationMemory.from(thread)
        assertEquals(question, memory.messages.last())
        assertEquals(listOf("user", "model", "user"), memory.messages.map { it.role })
        assertTrue(memory.researchContext.contains("2. Contoh"))
        assertTrue(memory.researchContext.contains("https://shamela.ws/book/123/20"))
        assertTrue(memory.researchContext.contains("Gunakan bahasa Indonesia."))
        assertEquals(answer, thread[1].text)
    }

    @Test fun memoriTerpisahUntukObrolanBaruDanMembatasiRiwayatPanjang() {
        val next = PenaAi.Message("user", "Lanjutkan pembahasan tafakur.")
        val thread = (1..32).flatMap { i -> listOf(
            PenaAi.Message("user", "Topik $i"), PenaAi.Message("model", "Tafakur $i\n" + "teks ".repeat(1400))
        ) } + next
        val result = PenaConversationMemory.from(thread)
        assertEquals(next, result.messages.last())
        assertTrue(result.messages.sumOf { it.text.length } < 51000)
        assertTrue(result.researchContext.contains("Topik 32"))
        val fresh = PenaConversationMemory.from(listOf(next))
        assertEquals(listOf(next), fresh.messages)
        assertEquals("", fresh.researchContext)
    }

    @Test fun pemeriksaanKlaimTidakMenyentuhSabdaBiasaDanTeksArab() {
        assertTrue(!PenaEvidence.needsEvidence("Rasulullah shallallahu 'alaihi wasallam bersabda:\nإنما الأعمال بالنيات\nArtinya: Sesungguhnya amal itu tergantung niat."))
        assertTrue(PenaEvidence.needsEvidence("Para ulama sepakat bahwa hal ini wajib."))
        val body = "Pengantar.\nArtinya: para ulama sepakat.\nPara ulama sepakat bahwa hal ini wajib."
        val f = PenaEvidence.Finding("Artinya: para ulama sepakat.", "", "(x)")
        assertEquals(body, PenaEvidence.applyFindings(body, listOf(f)))
        assertEquals(null, PenaScopedEdit.target("Perbaiki kesimpulan hukumnya, sebenarnya boleh atau tidak?"))
        assertEquals(PenaScopedEdit.Part.TITLE, PenaScopedEdit.target("Ganti judulnya"))
    }

    @Test fun penandaKhutbahDiisiTeksBaku() {
        val t = PenaKhutbah.expand("Judul\n\nKHUTBAH PERTAMA\n{{KHUTBAH PEMBUKA I}}\nIsi\n{{KHUTBAH PENUTUP I}}\n\nKHUTBAH KEDUA\n{{KHUTBAH PEMBUKA II}}\nInti\n{{KHUTBAH PENUTUP II}}")
        assertTrue(!PenaKhutbah.hasTags(t))
        assertTrue(t.contains("أُوصِيكُمْ وَنَفْسِي بِتَقْوَى اللهِ") && t.contains("{{AYAT 33:56 TEKS IMLA}}") && t.contains("اَللّٰهُمَّ اغْفِرْ لِلْمُؤْمِنِينَ"))
        assertEquals(listOf("33:56", "16:90"), PenaAiSources.refsIn(t).map { it.key })
    }

    @Test fun jenisTugasDitebakDariPermintaan() {
        assertEquals(PenaAi.Mode.KHUTBAH, PenaAi.guessMode("Buatkan khutbah pertama dan kedua tentang sabar"))
        assertEquals(PenaAi.Mode.KULTUM, PenaAi.guessMode("Buat kultum subuh tentang syukur"))
        assertEquals(PenaAi.Mode.LAPKIN, PenaAi.guessMode("Buatkan uraian kegiatan Lapkin penyuluhan di lapas"))
        assertEquals(PenaAi.Mode.TERJEMAH, PenaAi.guessMode("Terjemahkan: الصبر مفتاح الفرج"))
        assertEquals(PenaAi.Mode.JAWAB, PenaAi.guessMode("Bagaimana hukum bepergian di hari Jumat?"))
        assertEquals(PenaAi.Mode.KULTUM, PenaAi.Mode.of("ceramah"))
    }

    @Test fun pedomanHanyaYangRelevan() {
        val lapkin = PenaAi.systemFor(PenaAi.Mode.LAPKIN)
        assertTrue(!lapkin.contains("DALIL DAN QAUL ULAMA") && !lapkin.contains("GAYA NASKAH") && lapkin.contains("PRINSIP MUTLAK"))
        val khutbah = PenaAi.systemFor(PenaAi.Mode.KHUTBAH)
        assertTrue(khutbah.contains("DALIL DAN QAUL ULAMA") && khutbah.contains("KHUTBAH PERTAMA") && !khutbah.contains("JENIS TUGAS: ARTIKEL"))
        assertTrue(PenaAi.systemFor(PenaAi.Mode.TERJEMAH).contains("PEDOMAN TERJEMAH"))
    }

    @Test fun kitabDitemukanDariJudulDanPengarang() {
        val raw = """{"authors":{"1":{"name":"زين الدين المعبري","death":987},"2":{"name":"البكري الدمياطي","death":1310},
            "3":{"name":"النووي","death":676},"4":{"name":"ابن باز","death":1420},"5":{"name":"عبد المحسن القاسم","death":0}},
            "books":{"11327":{"id":11327,"name":"فتح المعين بشرح قرة العين بمهمات الدين","author_id":1},
            "963":{"id":963,"name":"إعانة الطالبين على حل ألفاظ فتح المعين","author_id":2},
            "1956":{"id":1956,"name":"الأذكار للنووي ت الأرنؤوط","author_id":3},
            "576":{"id":576,"name":"مختصر الأذكار والآداب","author_id":5},
            "820":{"id":820,"name":"المجموع المفيد من كتب ابن باز","author_id":4}}}"""
        val books = PenaAiSources.parseCatalog(raw)
        assertEquals(11327, PenaAiSources.matchBook(books, "فتح المعين", "المليباري")?.id)
        assertEquals(963, PenaAiSources.matchBook(books, "إعانة الطالبين", null)?.id)
        assertEquals(1956, PenaAiSources.matchBook(books, "الأذكار", "النووي")?.id)
        assertEquals(null, PenaAiSources.matchBook(books, "المجموع المفيد", null))
    }

    @Test fun lafazBakuBukanKutipanKitab() {
        assertTrue(PenaAiSources.locate(PenaKhutbah.FORMULAS, "السلام عليكم ورحمة الله وبركاته") != null)
        assertTrue(PenaAiSources.locate(PenaKhutbah.FORMULAS, "بسم الله الرحمن الرحيم") != null)
    }

    @Test fun ujiMutuMenilaiJawaban() {
        val c = PenaUji.CASES.first { it.id == "H1" }
        val good = "Menjaga Lisan\n\nKHUTBAH PERTAMA\n" + PenaKhutbah.expand("{{KHUTBAH PEMBUKA I}}") +
            "\nMa'asyiral muslimin, jagalah lisan dari ghibah.\n{{AYAT 49:12}}\n" + PenaKhutbah.expand("{{KHUTBAH PENUTUP I}}") +
            "\n\nKHUTBAH KEDUA\n" + PenaKhutbah.expand("{{KHUTBAH PEMBUKA II}}\n{{KHUTBAH PENUTUP II}}")
        val r = PenaUji.evaluate(c, good, PenaAi.Mode.KHUTBAH, qaul = 2, pool = 4)
        assertTrue(r.filterNot { it.ok }.toString(), r.all { it.ok })
        val bad = PenaUji.evaluate(c, "# Judul\n**tebal** {{NUKIL K1|قال}}\nقال الإمام ابن تيمية رحمه الله tentang ini sangat penting", PenaAi.Mode.ARTIKEL, 0, 3)
        val failed = bad.filterNot { it.ok }.map { it.name }
        assertTrue(failed.toString(), listOf("Jenis tugas dikenali", "Qaul ulama ≥ 2 kitab", "Tanpa penanda mentah", "Tanpa rujukan Wahabi", "Tanpa markdown", "Dua khutbah").all { it in failed })
        assertEquals(42, PenaUji.CASES.size)
        assertTrue(PenaUji.CASES.all { it.kategori in PenaUji.KATEGORI })
        // Soal umum: tebakan cepat tidak boleh memaksanya menjadi khutbah, artikel, atau Lapkin
        PenaUji.CASES.filter { it.mode == PenaAi.Mode.UMUM }.forEach { assertTrue(it.id, PenaAi.guessMode(it.pertanyaan) in setOf(PenaAi.Mode.JAWAB, PenaAi.Mode.UMUM)) }
        val u = PenaUji.CASES.first { it.id == "U2" }
        assertTrue(PenaUji.evaluate(u, "Totalnya Rp506.250 setelah potongan 10 persen dari Rp562.500.", PenaAi.Mode.UMUM, 0, 0).all { it.ok })
        assertTrue(PenaUji.evaluate(u, "Totalnya Rp506.250.\n\n{{AYAT 2:153}}", PenaAi.Mode.UMUM, 0, 0).any { !it.ok && it.name == "Tidak dipaksa berdalil" })
        assertEquals(PenaUji.CASES.size, PenaUji.CASES.map { it.id }.toSet().size)
    }

    @Test fun perbaikanHasilUjiPertama() {
        // "secara ringkas" bukan perintah merapikan teks
        assertEquals(PenaAi.Mode.JAWAB, PenaAi.guessMode("Sebutkan sifat dua puluh yang wajib bagi Allah secara ringkas beserta dalil naqlinya."))
        assertEquals(PenaAi.Mode.RAPIKAN, PenaAi.guessMode("Rapikan teks berikut: ..."))
        assertEquals(PenaAi.Mode.ARTIKEL, PenaAi.guessMode("Tulis materi bimbingan perkawinan tentang hak dan kewajiban suami istri."))
        // penanda karangan AI dibuang
        val r = PenaAiSources.resolveNukil("Pengantar\n\nNUKILAN 1\n\n{{NUKIL al-Syafiʿī, Al-Umm}}\nNUKIL:ihya-3-109\nLanjutan", emptyMap())
        assertTrue(r.text, !r.text.contains("NUKIL") && r.text.contains("Lanjutan"))
        assertEquals(3, r.unresolved.size)
        // JSON rencana terbungkus atau terpotong tetap terbaca
        assertEquals("jawab", PenaAi.parsePlan("```json\n{\"jenis\": \"jawab\", \"ayat\": [\"2:153\"]}\n```").optString("jenis"))
        assertEquals("fikih", PenaAi.parsePlan("{\"jenis\": \"jawab\", \"bidang\": \"fikih\", \"kitab\": [\"النية\", \"الصلا").optString("bidang"))
        // pengarang Wahabi sebelum 1350 H tetap diblokir
        assertTrue(!PenaAiSources.authorAllowed("سليمان بن سحمان"))
        assertTrue(!PenaAiSources.authorAllowed("ابن أبي العز"))
        assertTrue(PenaAiSources.authorAllowed("الألوسي"))
        // keterangan klaim tidak disisipkan ke baris terjemah
        val body = "Artinya: Para ulama sepakat bahwa ini wajib.\nPara ulama sepakat bahwa itu sunnah."
        val out = PenaEvidence.applyFindings(body, listOf(
            PenaEvidence.Finding("Para ulama sepakat bahwa ini wajib.", "", "(x)"),
            PenaEvidence.Finding("Para ulama sepakat bahwa itu sunnah.", "", "(y)")))
        assertEquals("Artinya: Para ulama sepakat bahwa ini wajib.\nPara ulama sepakat bahwa itu sunnah (y).", out)
    }

    @Test fun jatahPermintaanTurathPerMenit() {
        val pace = PenaAiSources.TurathPace
        assertEquals(0L, pace.waitFor(10_000L, listOf(9_000L), 0L))
        // jatah semenit habis: tunggu sampai permintaan tertua berumur satu menit
        assertEquals(50_000L, pace.waitFor(10_000L, List(pace.PER_MINUTE) { 0L }, 0L))
        // baru saja ditolak: semua permintaan menunggu jeda yang sama
        assertEquals(5_000L, pace.waitFor(10_000L, emptyList(), 15_000L))
    }

    @Test fun kitabWahabiHasilAuditKatalogDiblokir() {
        listOf("عبد العزيز بن محمد بن سعود", "محمد بن علي بن غريب", "عبد العزيز بن حمد آل معمر", "عبد الهادي البكري", "حامد بن محسن",
            "أحمد بن عيسى", "إسماعيل بن عبد الغني الدهلوي", "عبد العزيز المديهش", "العظيم آبادي، شرف الحق").forEach {
            assertTrue(it, !PenaAiSources.authorOk(it, 1300))
        }
        // ulama Aswaja yang namanya mirip tetap boleh
        listOf("أبو السعود", "القاضي عبد الوهاب", "ولي الله الدهلوي", "أبو طاهر السلفي", "ابن كثير", "البيهقي، أبو بكر").forEach {
            assertTrue(it, PenaAiSources.authorOk(it, 900))
        }
        assertTrue(PenaAiSources.authorOk("السبكي، محمود خطاب", 1352))
        // ringkasan karya Ibnu Taimiyyah dibuang dari hasil pencarian walau pengarangnya lain
        fun hit(book: Int) = """{"data":[{"book_id":$book,"author_id":1,"cat_id":1,"text":"${"نص طويل من الكتاب ".repeat(6)}",
            "meta":"{\"author_name\":\"شمس الدين الذهبي\",\"book_name\":\"كتاب\",\"page_id\":1}"}]}"""
        assertEquals(0, PenaAiSources.parseTurath(hit(6531)).size)
        assertEquals(1, PenaAiSources.parseTurath(hit(6848)).size)
        // kitab inti per bidang tidak boleh memuat kitab yang diblokir
        assertTrue(PenaAiSources.CORE_BOOKS.values.flatten().all { PenaAiSources.bookAllowed(it) })
    }

    @Test fun tahunWafatDibacaDariKatalog() {
        val d = PenaAiSources.parseDeaths(org.json.JSONObject("""{"authors":{"1":{"name":"النووي","death":676},"2":{"name":"معاصر","death":null}}}"""))
        assertEquals(676, d[1]); assertEquals(0, d[2]); assertEquals(null, d[3])
    }

    @Test fun pengarangDitolakSesuaiBidang() {
        val S = PenaAiSources
        listOf("الشوكاني", "ابن الوزير", "جمال الدين القاسمي").forEach { assertTrue(it, !S.authorAllowed(it)) }
        // Ibnu Rajab: hadis (7) dan akhlak (23) boleh, akidah (1) tidak
        assertTrue(S.authorAllowedIn("ابن رجب الحنبلي", 7) && S.authorAllowedIn("ابن رجب الحنبلي", 23))
        assertTrue(!S.authorAllowedIn("ابن رجب الحنبلي", 1))
        // Ibnu Hazm: fikih (18) dan ushul (11) tidak, akhlak (23) boleh
        assertTrue(!S.authorAllowedIn("ابن حزم", 18) && !S.authorAllowedIn("ابن حزم", 11) && S.authorAllowedIn("ابن حزم", 23))
        assertTrue(S.authorAllowedIn("النووي", 16))
        // aturan bidang juga berlaku saat AI menyebut judul kitabnya
        val books = S.parseCatalog("""{"authors":{"2":{"name":"ابن حزم","death":456},"184":{"name":"ابن رجب الحنبلي","death":795}},
            "books":{"767":{"id":767,"name":"المحلى بالآثار","author_id":2,"cat_id":18},
            "9":{"id":9,"name":"جامع العلوم والحكم","author_id":184,"cat_id":7},
            "6490":{"id":6490,"name":"كلمة الإخلاص وتحقيق معناها","author_id":184,"cat_id":1}}}""")
        assertEquals(null, S.matchBook(books, "المحلى", "ابن حزم"))
        assertEquals(9, S.matchBook(books, "جامع العلوم والحكم", "ابن رجب")?.id)
        assertEquals(null, S.matchBook(books, "كلمة الإخلاص", "ابن رجب"))
    }

    @Test fun tahapUntukPenggunaTanpaIstilahTeknis() {
        assertEquals("Berpikir…", PenaAi.simpleStage(null))
        assertEquals("Berpikir…", PenaAi.simpleStage("Merencanakan dalil…"))
        assertEquals("Berpikir…", PenaAi.simpleStage("Mengambil ayat, ibarat kitab, dan bahtsul masail NU Online… (untuk Gemini)"))
        assertEquals("Menulis…", PenaAi.simpleStage("Menulis jawaban (Claude)…"))
        assertEquals("Memeriksa jawaban…", PenaAi.simpleStage("Memeriksa klaim dan nisbat terhadap halaman sumber…"))
        assertEquals("Memeriksa jawaban…", PenaAi.simpleStage("Menelusuri rujukan tambahan…"))
        assertEquals("Memeriksa jawaban…", PenaAi.simpleStage("Membetulkan nukilan yang ternyata ayat…"))
        assertEquals("Memeriksa jawaban…", PenaAi.simpleStage("Merapikan rujukan ganda…"))
        assertEquals("Menyunting…", PenaAi.simpleStage("Menyunting bagian yang diminta…"))
    }

    // ---------- perbaikan dari laporan uji ketiga (16 Des 2026, 24/30) ----------

    @Test fun catatanKakiPenyuntingBukanPerkataanPengarang() {
        fun page(book: Int, cat: Int, page: Int, pageId: Int, text: String) = org.json.JSONObject().put("data", org.json.JSONArray().put(org.json.JSONObject()
            .put("book_id", book).put("cat_id", cat).put("author_id", 1).put("text", text)
            .put("meta", org.json.JSONObject().put("book_name", "صحيح مسلم").put("author_name", "مسلم").put("page", page).put("page_id", pageId).put("vol", "3").toString()))).toString()
        val h = PenaAiSources.parseTurath(page(1727, 6, 1515, 4862, "قال رسول الله ﷺ إنما الأعمال بالنية وإنما لامرئ ما نوى فمن كانت هجرته\n<hr>\nأجمع المسلمون على عظم موقع هذا الحديث")).single()
        assertTrue(h.full.contains("إنما الأعمال بالنية")); assertTrue(!h.full.contains("أجمع المسلمون")); assertTrue(h.isHadith)
        // al-Jami' ash-Shaghir: angkanya nomor hadis, bukan halaman
        val j = PenaAiSources.parseTurath(page(21659, 6, 13620, 13620, "لا يحل مال امرئ مسلم إلا بطيب نفس منه عن حنيفة الرقاشي")).single()
        assertTrue(j.arabicCitation, j.arabicCitation.endsWith("، رقم ١٣٦٢٠)")); assertTrue(j.citation.endsWith(", no. 13620"))
        val item = PenaAi.parseSources("x\n\n${PenaAi.SOURCES_HEADER}\n• ${j.citation} — ${j.url}").single()
        assertEquals("No. 13620", item.detail); assertTrue(!item.title.contains("no."))
        // halaman yang tidak tercatat di katalog tidak ditulis "null"
        val n = PenaAiSources.KitabHit(151180, 1, "تذكرة السامع", "البدر ابن جماعة", 1, "1", "null", "x")
        assertEquals("تذكرة السامع — البدر ابن جماعة, juz 1", n.citation)
    }

    @Test fun penandaBertumpukDanMiringDibersihkan() {
        val src = mapOf("T2" to PenaAiSources.Labeled("(Tafsir Ath-Thabari atas QS. An-Nisa' [4]: 34)", "الرجال أهل قيام على نسائهم في تأديبهن والأخذ على أيديهن", null))
        val r = PenaAiSources.resolveNukil("Penjelasannya:\n\n{{NUKIL T2|الرجال أهل{{NUKIL T2|الرجال أهل قيام على نسائهم في تأديبهن}}\nArtinya: Para lelaki adalah penanggung jawab.", src).text
        assertTrue(r, !r.contains("{{") && !r.contains("NUKIL")); assertTrue(r, r.contains("الرجال أهل قيام على نسائهم")); assertTrue(r, r.contains("Artinya: Para lelaki"))
        assertEquals("Keringanan (rukhṣah) dalam Fatḥ al-Qarīb dan masyaqqah.", PenaAi.tidyFormat("Keringanan (*rukhṣah*) dalam *Fatḥ al-Qarīb* dan **masyaqqah**."))
        assertEquals("=A1*B1 lalu 5 * 3 * 2", PenaAi.tidyFormat("=A1*B1 lalu 5 * 3 * 2"))
        assertEquals("{{AYAT 4:34}}", PenaAi.tidyFormat("Per{{AYAT 4:34}}"))
    }

    @Test fun ayatDiTengahKalimatTidakMemutusKalimat() {
        val t = PenaAi.tidyFormat("Ayat {{AYAT 94:5}} dan {{AYAT 94:6}} merupakan janji Allah.")
        assertTrue(t, t.startsWith("Ayat QS. Asy-Syarh (Al-Insyirah) [94]: 5 dan QS.")); assertTrue(t, t.lines().first().endsWith("merupakan janji Allah."))
        assertEquals(listOf("{{AYAT 94:5}}", "{{AYAT 94:6}}"), t.lines().filter { it.startsWith("{{") })
        // penanda di ujung kalimat dan di barisnya sendiri tetap seperti semula
        assertEquals("Allah berfirman: {{AYAT 2:153}}", PenaAi.tidyFormat("Allah berfirman: {{AYAT 2:153}}"))
        assertEquals("{{AYAT 2:153}}", PenaAi.tidyFormat("{{AYAT 2:153}}"))
    }

    @Test fun rencanaTanpaKitabDilengkapi() = kotlinx.coroutines.runBlocking {
        val plan = org.json.JSONObject("""{"jenis":"jawab","bidang":"umum","ayat":["5:6"],"kitab":[]}""")
        PenaAi.completePlan(plan) { """{"bidang":"fikih","ayat":["4:43"],"kitab":["نقض الوضوء","لمس المرأة"]}""" }
        assertEquals(2, plan.getJSONArray("kitab").length()); assertEquals("fikih", plan.getString("bidang")); assertEquals("5:6", plan.getJSONArray("ayat").getString(0))
        PenaAi.completePlan(plan) { throw java.io.IOException("gagal") }
        assertEquals(2, plan.getJSONArray("kitab").length())
    }

    @Test fun qaulTambahanDisisipkanSebelumPenutup() {
        val out = PenaAi.insertAfterQuotes("Jawaban.\n\nقال الإمام الغزالي\n(إحياء علوم الدين — الغزالي)\nArtinya: Imam berkata.\n\nSemoga bermanfaat.", "Al-Muhasibi menjelaskan:\nالحسد\nArtinya: Hasad.")
        assertTrue(out, out.indexOf("Artinya: Imam") < out.indexOf("Al-Muhasibi") && out.indexOf("Al-Muhasibi") < out.indexOf("Semoga"))
    }

    @Test fun artikelUmumTidakDipaksaBerdalil() {
        listOf("Tulis artikel tentang moderasi beragama dalam kehidupan masyarakat desa.", "Tulis materi bimbingan perkawinan tentang hak dan kewajiban suami istri.",
            "Buatkan artikel tentang menjaga lisan menurut Islam", "Artikel hukum zakat fitrah").forEach { assertTrue(it, PenaAi.looksReligious(it)) }
        listOf("Tulis artikel singkat tentang manfaat menanam sayuran di pekarangan rumah.", "Buatkan materi pelatihan membuat kompos").forEach { assertTrue(it, !PenaAi.looksReligious(it)) }
        assertEquals(PenaAi.Mode.NASKAH, PenaAi.Mode.of("artikel_umum"))
        assertTrue(!PenaAi.systemFor(PenaAi.Mode.NASKAH).contains("DALIL DAN QAUL ULAMA"))
        assertTrue(PenaAi.systemFor(PenaAi.Mode.ARTIKEL).contains("DALIL DAN QAUL ULAMA"))
    }

    @Test fun poinKunciMengabaikanTandaTransliterasi() {
        assertTrue(PenaUji.plainLetters("Sikap Tafwīḍ dan Taʾwīl").let { "tafwid" in it && PenaUji.plainLetters("ta'wil") in it })
        val u = PenaUji.CASES.first { it.id == "U7" }
        assertTrue(PenaUji.evaluate(u, "Menanam *sayuran* di rumah", PenaAi.Mode.NASKAH, 0, 0).any { it.name == "Tanpa markdown" && !it.ok })
    }

    @Test fun turathBeristirahatBilaTerusMenolak() {
        val pace = PenaAiSources.TurathPace
        try {
            pace.reopen()
            repeat(5) { pace.record(429, 1, 0) }; assertEquals(0L, pace.restLeft())
            pace.record(200, null, 0); repeat(5) { pace.record(429, 1, 0) }; assertEquals(0L, pace.restLeft())
            pace.record(429, 1, 0); assertTrue(pace.restLeft() > 30_000L)
        } finally { pace.reopen(); pace.reset() }
    }

    @Test fun akidahAtsariTidakUntukAkidah() {
        assertTrue(!PenaAiSources.authorAllowedIn("السفاريني", 1)); assertTrue(PenaAiSources.authorAllowedIn("السفاريني", 23))
        listOf(6446, 14088, 9680, 9118).forEach { assertTrue(!PenaAiSources.bookAllowed(it)) }
    }

    // ---------- perbaikan dari laporan uji keempat (17 Des 2026, 23/37) ----------

    @Test fun terjemahTanpaTeksArabDibuang() {
        val t = PenaAi.dropOrphans("Awal.\n\nRasulullah ﷺ juga telah melarang hasad melalui sabdanya:\n\nArtinya: Janganlah kalian saling mendengki.\n\nPenutup.")
        assertEquals("Awal.\n\nPenutup.", t)
        val ok = "Imam berkata:\n\nقال الإمام الغزالي في الإحياء\n(إحياء علوم الدين — أبو حامد الغزالي، ج ٣، ص ١٨٩)\nArtinya: Imam berkata."
        assertEquals(ok, PenaAi.dropOrphans(ok))
        val tafsir = "قال أبو جعفر يعني جل ثناؤه\nArtinya: Abu Ja'far berkata.\n(Tafsir Ath-Thabari atas QS. Ibrahim [14]: 7)"
        assertEquals(tafsir, PenaAi.dropOrphans(tafsir))
    }

    @Test fun kutipanTanpaRujukanDiberiRujukan() {
        val src = mapOf("H1" to PenaAiSources.Labeled("(صحيح البخاري — البخاري، ج ١، ص ٦)", "يقول إنما الأعمال بالنيات وإنما لكل امرئ ما نوى فمن كانت هجرته", null))
        val out = PenaAi.addCitations("Sabdanya:\n\nإِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى\n\nArtinya: Amal bergantung niat.\n\nLanjut.", src)
        assertTrue(out, out.contains("مَا نَوَى\n(صحيح البخاري — البخاري، ج ١، ص ٦)\nArtinya: Amal")); assertTrue(out.endsWith("Lanjut."))
        assertEquals(out, PenaAi.addCitations(out, src))
    }

    @Test fun qaulDipilihDenganNomorTeksnyaDariKitab() {
        val a = PenaAiSources.Labeled("(الحاوي الكبير — الماوردي، ج ١، ص ١)", "x", null); val b = PenaAiSources.Labeled("(المجموع — النووي، ج ٢، ص ٢)", "y", null)
        val options = listOf(a to "يجب قضاء الفائتة على الفور", a to "كلام آخر", b to "قال أصحابنا يستحب الترتيب")
        val rows = org.json.JSONArray("""[{"no":9,"pengantar":"Tidak ada nomornya:","artinya":"tidak dipakai sama sekali"},
            {"no":1,"awal":"يجب قضاء الفائتة","pengantar":"Imam al-Mawardi menegaskan.","artinya":"Wajib mengqadha salat yang terlewat dengan segera."},
            {"no":2,"awal":"كلام آخر","pengantar":"Al-Mawardi lagi:","artinya":"Sumber yang sama tidak dipakai dua kali."},
            {"no":3,"awal":"قال أصحابنا يستحب","pengantar":"Imam an-Nawawi menjelaskan:","artinya":"Sahabat kami berkata, disunahkan berurutan."}]""")
        val out = PenaAi.insertChosen("Wajib qadha.\n\nPenutup.", options, rows, 2)
        assertTrue(out, out.contains("Imam al-Mawardi menegaskan:\n\nيجب قضاء الفائتة على الفور\n(الحاوي الكبير — الماوردي، ج ١، ص ١)\nArtinya: Wajib mengqadha"))
        assertTrue(out, out.contains("قال أصحابنا يستحب الترتيب")); assertTrue(out, !out.contains("كلام آخر"))
        assertTrue(out, out.startsWith("Wajib qadha.") && out.endsWith("Penutup."))
    }

    @Test fun qaulTetapDipasangBilaPengantarMemuatJudulArabAtauKataKeempatSalah() {
        val a = PenaAiSources.Labeled("(إحياء علوم الدين — الغزالي، ج ٣، ص ١٦٤)", "x", null)
        val options = listOf(a to "اعلم أن الحسد من الأمراض العظيمة للقلوب ولا تداوى إلا بالعلم والعمل")
        val rows = org.json.JSONArray("""[{"no":1,"awal":"اعلم أن الحسد منن","pengantar":"Imam al-Ghazali dalam إحياء علوم الدين menjelaskan:","artinya":"Ketahuilah bahwa hasad termasuk penyakit hati yang besar dan hanya diobati dengan ilmu dan amal."}]""")
        val out = PenaAi.insertChosen("Isi.\n\nPenutup.", options, rows, 1)
        assertTrue(out, out.contains("Imam al-Ghazali dalam menjelaskan:\n\nاعلم أن الحسد"))
        assertTrue(PenaAi.lastInsertReasons.isEmpty())
    }

    @Test fun totalPembukaDisamakanDenganLangkahAkhir() {
        val t = "Total biaya untuk 45 orang adalah Rp562.500.\n\nBerikut rinciannya:\n\n1. Harga kotor: 45 orang dikali Rp12.500 sama dengan Rp562.500.\n\n2. Potongan 10 persen: Rp56.250.\n\n3. Total akhir: Rp562.500 dikurangi Rp56.250 sama dengan Rp506.250."
        val out = PenaAi.fixOpeningTotal(t)
        assertTrue(out, out.startsWith("Total biaya untuk 45 orang adalah Rp506.250."))
        assertTrue(out, out.contains("sama dengan Rp562.500.\n"))
        val ok = "Totalnya Rp506.250.\n\n1. Kotor Rp562.500.\n\n2. Total akhir: Rp506.250."
        assertEquals(ok, PenaAi.fixOpeningTotal(ok))
        val unit = "Harga per orang Rp12.500.\n\nJadi totalnya Rp506.250."
        assertEquals(unit, PenaAi.fixOpeningTotal(unit))
    }

    @Test fun penunjukTanpaIsiDibuang() {
        val t = "Hadis ini sangat agung.\n\nBerikut adalah matan hadis tersebut.\n\nAdapun penjelasan para ulama:\n\nوأما معنى النية فهو القصد"
        val out = PenaNukilan.dropDanglingIntros(t)
        assertTrue(out, !out.contains("Berikut adalah matan") && out.contains("Adapun penjelasan"))
        val kept = "Berikut rinciannya:\n\n1. Satu.\n2. Dua."
        assertEquals(kept, PenaNukilan.dropDanglingIntros(kept))
    }

    @Test fun tokohTerlarangDiDalamKitabLainTidakDinukil() {
        assertTrue(PenaAiSources.bannedVoice("وقال الشوكاني في تحفة الذاكرين وفي الحديث دليل"))
        assertTrue(PenaAiSources.bannedVoice("قَالَ ابْنُ تَيْمِيَّةَ رحمه الله"))
        assertTrue(!PenaAiSources.bannedVoice("قال ابن الجوزي في صيد الخاطر")); assertTrue(!PenaAiSources.bannedVoice("القاسم بن محمد"))
        val page = "والحديث يدل على جواز التوسل في حياته. وقال الشوكاني في تحفة الذاكرين كلاما. والله أعلم بالصواب."
        val cut = PenaAiSources.withoutBannedVoices(page)
        assertTrue(cut, !cut.contains("الشوكاني") && cut.contains("جواز التوسل") && cut.contains("والله أعلم"))
        val r = PenaAiSources.resolveNukil("{{NUKIL K1|وقال الشوكاني في تحفة الذاكرين كلاما}}\nArtinya: x", mapOf("K1" to PenaAiSources.Labeled("(شرح)", page, null)))
        assertEquals(1, r.unresolved.size)
    }

    @Test fun sanadTidakIkutDisalin() {
        val h = "(٢٩٩٩) حَدَّثَنَا هَدَّابُ بْنُ خَالِدٍ الْأَزْدِيُّ، حَدَّثَنَا ثَابِتٌ ، عَنْ صُهَيْبٍ قَالَ: قَالَ رَسُولُ اللهِ ﷺ: «عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ»"
        val m = PenaAiSources.withoutSanad(h)
        assertTrue(m, !m.contains("هَدَّابُ") && !m.contains("ثَابِتٌ")); assertTrue(m, m.contains("قَالَ رَسُولُ اللهِ ﷺ: «عَجَبًا لِأَمْرِ الْمُؤْمِنِ"))
        assertEquals("قال الإمام النووي كلاما", PenaAiSources.withoutSanad("قال الإمام النووي كلاما"))
    }

    @Test fun kalimatKitabUntukDipilih() {
        val page = "باب\nيجب على من ترك الصلاة عمدا أو نسيانا أن يقضي جميع ما فاته من الصلوات المفروضة على الفور. " +
            "وقال ابن تيمية لا يشرع له القضاء ولا يصح منه بل يكثر من التطوع والاستغفار والتوبة النصوح إلى الله تعالى في جميع أوقاته. " +
            "ويستحب له أن يرتب الفوائت فيقضي الأولى ثم الثانية ثم الثالثة وهكذا حتى يفرغ من جميعها إن شاء الله تعالى."
        val s = PenaAiSources.sentences(page)
        assertTrue(s.toString(), s.isNotEmpty() && s.none { it.contains("تيمية") }); assertTrue(s.toString(), s.any { it.contains("ويستحب له أن يرتب الفوائت") })
        s.forEach { assertTrue(it, PenaAiSources.locate(page, it) != null) }
    }

    @Test fun frasaPanjangDilonggarkan() {
        assertEquals(listOf("إهداء ثواب", "القراءة للأموات"), PenaAiSources.looserPhrases("إهداء ثواب القراءة للأموات"))
        assertEquals(emptyList<String>(), PenaAiSources.looserPhrases("ثواب القراءة"))
    }

    @Test fun jawabanTerputusDiPenandaDilanjutkan() {
        assertTrue(PenaAi.looksCut("Ditegaskan dalam firman-Nya.\n\n{{AYAT 2")); assertTrue(!PenaAi.looksCut("Firman-Nya:\n\n{{AYAT 2:228}}"))
        assertEquals("Ditegaskan.", PenaAi.tidyFormat("Ditegaskan.\n\n{{AYAT 2"))
    }

    @Test fun istirahatTurathMemanjangBilaJatahBelumPulih() {
        val pace = PenaAiSources.TurathPace
        try {
            pace.reopen(); assertTrue(!pace.troubled())
            pace.record(429, 1800, 0)
            assertTrue(pace.restLeft() > 1_700_000L && pace.troubled()) // situsnya meminta jeda setengah jam: dituruti
            pace.reopen(); repeat(6) { pace.record(429, null, 0) }
            assertTrue(pace.restLeft() in 30_000L..45_000L)
        } finally { pace.reopen(); pace.reset() }
    }

    @Test fun penilaiMenangkapJawabanMenyerah() {
        val c = PenaUji.CASES.first { it.id == "F6" }
        val bad = PenaUji.evaluate(c, "Pahala sedekah sampai, namun rujukan kitab yang memadai mengenai persoalan ini belum tersedia secara lengkap.", PenaAi.Mode.JAWAB, 2, 2)
        assertTrue(bad.any { it.name == "Rujukan kitab ditemukan" && !it.ok })
        val t = PenaUji.CASES.first { it.id == "T1" }
        val good = PenaUji.evaluate(t, "{{AYAT 94:5-6}}\n\nMakna ayat tersebut adalah setiap satu kesulitan selalu diikuti oleh dua kemudahan.", PenaAi.Mode.JAWAB, 2, 2)
        assertTrue(good.first { it.name.startsWith("Langsung menjawab") }.ok)
    }

    @Test fun rencanaCacatTetapTerbaca() {
        // titik dua hilang dan escape salah, seperti pada laporan uji 16 Des 2026
        val a = PenaAi.parsePlan("""{"jenis": "jawab", "bidang": "tafsir", "hukum" false, "ayat": ["94:5-6"], "tafsir": ["94:5-6"], "rujukan": [{"kitab": "تفسير القرطبي", "pengarang": "القرطبي", "cari": "لن يغلب عسر"}], "kitab": ["النكرة إذا أعيدت"], "hadis": []}""")
        assertEquals("tafsir", a.optString("bidang")); assertEquals("94:5-6", a.optJSONArray("ayat")!!.getString(0))
        assertEquals("تفسير القرطبي", a.optJSONArray("rujukan")!!.getJSONObject(0).optString("kitab"))
        assertEquals("لن يغلب عسر", a.optJSONArray("rujukan")!!.getJSONObject(0).optString("cari"))
        assertEquals("النكرة إذا أعيدت", a.optJSONArray("kitab")!!.getString(0))
        val b = PenaAi.parsePlan("""{"jenis": "khutbah", "ayat": ["2:183"], "kitab": ["فضل رمضان", "استقبال \064"], "hadis": ["من صام رمضان"]}""")
        assertEquals("2:183", b.optJSONArray("ayat")!!.getString(0))
        assertTrue(PenaAi.planIsEmpty(org.json.JSONObject("""{"jenis":"kultum","ayat":[],"kitab":[]}""")))
    }

    @Test fun khutbahTerpotongTetapLengkapRukunnya() {
        val cut = "Menjaga Lisan\n\n{{KHUTBAH PEMBUKA I}}Ma'asyiral muslimin,\n\nLisan adalah nikmat."
        assertTrue(PenaKhutbah.missingParts(cut).size == 2)
        val full = PenaKhutbah.complete(cut)
        assertEquals(emptyList<String>(), PenaKhutbah.missingParts(full))
        assertTrue(full, full.startsWith("Menjaga Lisan\n\nKHUTBAH PERTAMA"))
        val text = PenaKhutbah.expand(full)
        assertTrue(text, !text.contains("الْمُتَّقُونَ.Ma"))
        assertTrue(text.indexOf("Lisan adalah nikmat") < text.indexOf("KHUTBAH KEDUA"))
        assertTrue(text.contains("اغْفِرْ لِلْمُؤْمِنِينَ"))
        val ok = "J\n\nKHUTBAH PERTAMA\n{{KHUTBAH PEMBUKA I}}\na\n{{KHUTBAH PENUTUP I}}\n\nKHUTBAH KEDUA\n{{KHUTBAH PEMBUKA II}}\nb\n{{KHUTBAH PENUTUP II}}"
        // Khutbah kedua selalu teks Arab baku: uraian bahasa lain di dalamnya tidak dipakai
        assertEquals(ok.replace("\nb\n", "\n\n").replace("KEDUA\n", "KEDUA\n\n"), PenaKhutbah.complete(ok))
        val second = PenaKhutbah.expand(PenaKhutbah.complete("J\n\nKHUTBAH PERTAMA\n{{KHUTBAH PEMBUKA I}}\na\n{{KHUTBAH PENUTUP I}}")).substringAfter("KHUTBAH KEDUA")
        assertTrue(second, !Regex("[A-Za-z]{2,}").containsMatchIn(second.replace(Regex("""\{\{[^}]*\}\}"""), "")))
        listOf("اَلْحَمْدُ لِلّٰهِ", "صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ", "اتَّقُوا اللهَ", "اغْفِرْ لِلْمُؤْمِنِينَ").forEach { assertTrue(it, it in second) }
        // Khutbah hari raya: sembilan takbir, lalu tujuh
        val id = PenaKhutbah.complete(ok, PenaKhutbah.isIdKhutbah("Buatkan khutbah Idul Fitri tentang silaturahmi"))
        fun takbir(s: String) = Regex("اَللهُ أَكْبَرُ").findAll(s).count()
        assertEquals(9, takbir(id.substringBefore("KHUTBAH KEDUA"))); assertEquals(7, takbir(id.substringAfter("KHUTBAH KEDUA")))
        assertTrue(!PenaKhutbah.isIdKhutbah("Buatkan khutbah Jumat menyambut Idul Fitri"))
    }

    @Test fun nukilanBerkurungUtuhDanTanpaNomorCatatanKaki() {
        val page = "فصل (وَيُبَادِرُ بِالْفَائِتِ) الَّذِي عَلَيْهِ وُجُوبًا. ويبادر من مر بفائت١ وجوبا إن فات بلا عذر"
        assertEquals("(وَيُبَادِرُ بِالْفَائِتِ) الَّذِي عَلَيْهِ وُجُوبًا", PenaAiSources.exactQuote(page, "ويبادر بالفائت الذي عليه وجوبا"))
        val q = PenaAiSources.exactQuote(page, "ويبادر من مر بفائت وجوبا إن فات")!!
        assertEquals("ويبادر من مر بفائت وجوبا إن فات", q)
        assertTrue(PenaAiSources.locate(page, q) != null) // tetap dikenali saat diperiksa ulang
    }

    @Test fun nukilanBeberapaBarisDanSisaPenanda() {
        val labeled = mapOf("H1" to PenaAiSources.Labeled("(صحيح مسلم — مسلم)", "قال رسول الله عجبا لأمر المؤمن. إن أمره كله خير. وليس ذاك لأحد", null))
        val r = PenaAiSources.resolveNukil("{{NUKIL H1|عجبا لأمر المؤمن.\nإن أمره كله خير}}\nArtinya: Sungguh menakjubkan.", labeled)
        assertTrue(r.text, "}}" !in r.text && r.text.contains("إن أمره كله خير\n(صحيح مسلم — مسلم)\nArtinya: Sungguh menakjubkan."))
        val v = PenaAiSources.resolveNukil("{{AYAT 64:11}}\n\nArtinya: Tidak ada musibah.\n\nPenjelasan", emptyMap())
        assertEquals("{{AYAT 64:11}}\n\nPenjelasan", v.text)
    }

    @Test fun kataRusakDikenaliDanKutipanRusakDibuang() {
        val bad = "Beliau menuturkan:\n\nالتوبة هisِيَ الرجوع عما كat ma'rufan fi asy-syar'i\n\nArtinya: Taubat adalah kembali.\n\nPenutup."
        assertEquals("Beliau menuturkan:\n\nPenutup.", PenaAi.dropBrokenQuotes(bad))
        assertEquals(1, PenaAi.mixedLines("Artinya: adalah ayat محكمة yang menunjukkan makna.\nKalimat biasa.").size)
        assertEquals(0, PenaAi.mixedLines("{{NUKIL K1|قال أهل العلم}}\nHadis \"إنما الأعمال بالنيات\" sangat masyhur.").size)
        assertTrue(PenaAi.looksCut("a".repeat(210))); assertTrue(!PenaAi.looksCut("Wassalamu alaikum warahmatullahi wabarakatuh"))
    }

    @Test fun keteranganKlaimTidakSalahSasaran() {
        assertTrue(!PenaEvidence.needsEvidence("Hal ini ditegaskan dalam riwayat Shahih Al-Bukhari:"))
        assertTrue(!PenaEvidence.needsEvidence("Setiap kesulitan pasti diiringi kemudahan."))
        assertTrue(PenaEvidence.needsEvidence("Hadis ini berstatus sahih."))
        assertTrue(PenaEvidence.quotesConsensus("Ulama sepakat.\nصَدَقَةٌ وَدُعَاءٌ بِالْإِجْمَاعِ وَغَيْرِهِ"))
        assertTrue(!PenaEvidence.quotesConsensus("Ulama sepakat.\nقال بعض العلماء"))
    }

    @Test fun soalLanjutanMemeriksaButirKedua() {
        val c = PenaUji.CASES.first { it.id == "M1" }
        val before = "1. Berada di perkampungan.\n2. Dikerjakan pada waktu zuhur setelah matahari tergelincir.\n3. Berjamaah."
        assertTrue(PenaUji.memoryCheck(c, before, "Shalat Jumat dikerjakan di waktu zuhur, sejak matahari tergelincir.").all { it.ok })
        assertTrue(PenaUji.memoryCheck(c, before, "Jamaahnya harus empat puluh orang.").none { it.ok })
    }

    @Test fun gantiAyatDariPemeriksaanBersamaanTetapTerpasang() {
        val base = "1. Wujud\n{{AYAT 2:255}}\n2. Kalam\n{{AYAT 2:255}}\n«قال الإمام»\nArtinya: x"
        val fixed = "1. Wujud\n{{AYAT 2:255}}\n2. Kalam\n{{AYAT 4:164}}\n«قال الإمام»\nArtinya: x"
        // Pemeriksaan nukilan membuang blok Arab dan menambah satu nukilan baru: baris berubah, penanda ayat tetap
        val target = "1. Wujud\n{{AYAT 2:255}}\n2. Kalam\n{{AYAT 2:255}}\nTambahan nukilan\n«نص»"
        val out = PenaNukilan.carryVerses(base, fixed, target)
        assertTrue(out.contains("2. Kalam\n{{AYAT 4:164}}"))
        assertTrue(out.startsWith("1. Wujud\n{{AYAT 2:255}}"))
        // Penanda ayat di teks terakhir berbeda jumlahnya: tidak dipasang sembarangan
        assertEquals("tanpa ayat", PenaNukilan.carryVerses(base, fixed, "tanpa ayat"))
    }

    @Test fun pencarianAwalDipakaiBilaJudulnyaTepat() = kotlinx.coroutines.runBlocking {
        val q = "hukum ngupil saat shalat"
        val tepat = PenaAiPiss.Article("Hukum Ngupil Saat Shalat", "https://www.piss-ktb.com/a", "isi", emptyList())
        val lain = PenaAiPiss.Article("Hukum Bersin Saat Shalat", "https://www.piss-ktb.com/b", "isi", emptyList())
        var searched = 0
        val search: suspend () -> List<PenaAiPiss.Article> = { searched++; listOf(lain) }
        assertEquals(listOf(tepat), PenaAi.earlyOrSearch(q, kotlinx.coroutines.CompletableDeferred(listOf(tepat)), search))
        assertEquals(0, searched)
        assertEquals(listOf(lain), PenaAi.earlyOrSearch(q, kotlinx.coroutines.CompletableDeferred(listOf(lain)), search))
        assertEquals(listOf(lain), PenaAi.earlyOrSearch(q, null, search))
        assertEquals(2, searched)
    }

    @Test fun soalTemaCampuranDinilaiTiapGiliran() {
        val g = PenaUji.campuran(kotlin.random.Random(7))
        assertEquals(5, g.size)
        assertEquals(4, g.take(4).map { it.tema }.toSet().size)
        assertEquals(g.first().kunci, g.last().kunci)
        val c = PenaUji.CASES.first { it.id == "X1" }
        assertEquals(c.giliran.map { it.tanya }, c.turns)

        val air = PenaUji.TEMA_CAMPURAN.first { it.tema == "air hujan untuk wudu" }
        val ban = PenaUji.TEMA_CAMPURAN.first { it.tema == "ban motor" }
        val modes = listOf(PenaAi.Mode.JAWAB, PenaAi.Mode.UMUM)
        val good = PenaUji.campuranCheck(listOf(air, ban), listOf("Air hujan termasuk air mutlak, suci dan menyucikan.", "Tekanan angin yang kurang membuat ban cepat aus."), modes)
        assertTrue(good.all { it.ok })
        val leak = PenaUji.campuranCheck(listOf(air, ban), listOf("Air hujan suci.", "Tekanan angin kurang. Seperti air hujan tadi, rawat ban."), modes)
        assertTrue(leak.single { !it.ok }.name.contains("tidak terbawa"))
        val wrongMode = PenaUji.campuranCheck(listOf(air, ban), listOf("Air hujan suci.", "Tekanan angin."), listOf(PenaAi.Mode.JAWAB, PenaAi.Mode.JAWAB))
        assertTrue(wrongMode.single { !it.ok }.name.contains("jenis tugas"))
    }

    @Test fun pengantarNukilanYangKosongDibuang() {
        val text = "Abu Hamid al-Ghazali mengingatkan agar memperbanyak amal saleh. Beliau menyatakan dalam kitabnya Bidayah al-Hidayah:\n\n" +
            "Ketiga, persiapan amal nyata.\n\nKandungan ini ditegaskan pula oleh riwayat dalam Muwaththa' Malik:\n\nImam al-Qurthubi menambahkan:\n\n«نص»\n\n" +
            "Adapun perbedaan dengan mazhab lain sebagai berikut:\n\n1. Mazhab Hanafi:\nBerpendapat tidak batal.\n\nRasulullah saw. bersabda:\n\nPenutup."
        val out = PenaNukilan.dropDanglingIntros(text)
        assertTrue(out.startsWith("Abu Hamid al-Ghazali mengingatkan agar memperbanyak amal saleh.\n\nKetiga"))
        assertTrue("Muwaththa'" !in out)
        assertTrue("Imam al-Qurthubi menambahkan:" in out)
        assertTrue("sebagai berikut:" in out && "1. Mazhab Hanafi:" in out)
        // Titik pada "saw." bukan akhir kalimat: seluruh pengantar dibuang, tidak tersisa "Rasulullah saw."
        assertTrue("Rasulullah" !in out)
    }

    @Test fun pembukaKitabDanKoreksiLintasBaris() {
        assertTrue(PenaAiSources.isOpening("قَالَ الشَّيْخ الإِمَام الْعَالم الْعَلامَة بدر الدّين بن جمَاعَة الْحَمد لله الَّذِي حجب الْعُقُول عَن إِدْرَاك ذَاته"))
        assertTrue(!PenaAiSources.isOpening("قال الشيخ: ويجب على المصلي أن يستقبل القبلة"))
        val text = "Kalimat pertama yang cukup panjang di sini.\nLanjutan baris kedua yang juga panjang."
        val (out, n) = PenaNukilan.applyFixes(text, listOf(PenaNukilan.Fix("panjang di sini.\nLanjutan baris", "pendek")))
        assertEquals(text, out); assertEquals(0, n)
    }

    @Test fun dataPenggunaYangTerlewatDikenali() {
        val q = "Buatkan surat undangan rapat RT tentang kerja bakti hari Minggu pukul 07.00 di balai RT."
        assertEquals(listOf("07.00"), PenaAi.missingUserData(q, "Pukul: [waktu rapat]"))
        assertTrue(PenaAi.missingUserData(q, "Pukul: 07:00 WIB").isEmpty())
        assertTrue(PenaAi.missingUserData("Iuran Rp12.500 per orang tanggal 5 Januari", "Iuran Rp12.500, tanggal 5 Januari").isEmpty())
        // Topik ("lomba 17 Agustus") bukan isian surat: jawaban tanpa isian kosong tidak diubah
        assertTrue(PenaAi.missingUserData("Beri lima ide lomba 17 Agustus untuk anak SD", "1. Lomba makan kerupuk.\n2. Balap karung.").isEmpty())
    }

    @Test fun jumlahQaulMinimalNaikSesuaiPanjang() {
        assertEquals(listOf(2, 3, 4, 5), PenaPanjang.entries.map { it.minQaul })
        val rule = PenaPrompt.nukilan(4)
        assertTrue("SEKURANGNYA 4" in rule && "bukan batas atas" in rule)
        assertTrue("satu-dua nukilan" !in PenaAi.systemFor(PenaAi.Mode.KULTUM))
    }
}
