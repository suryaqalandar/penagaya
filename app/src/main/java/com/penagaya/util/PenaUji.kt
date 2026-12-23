package com.penagaya.util

import android.content.Context
import com.penagaya.util.PenaAi.Mode

/**
 * Uji mutu Pena AI: soal tetap yang dijalankan lewat alur yang sama dengan obrolan
 * (perencanaan → sumber → tulis → periksa kutipan → daftar sumber), lalu dinilai otomatis.
 * Hasilnya dibandingkan dari waktu ke waktu agar perubahan aturan terukur, bukan sekadar terasa.
 */
object PenaUji {

    /** Satu soal. [turns] lebih dari satu = soal lanjutan (menguji memori obrolan); yang dinilai jawaban terakhir. */
    data class Case(
        val id: String,
        val kategori: String,
        val judul: String,
        val turns: List<String>,
        val mode: Mode,
        val ayat: Boolean = false,
        /** Salah satu kata ini sebaiknya muncul (poin kunci jawaban). */
        val kunci: List<String> = emptyList(),
        val bahasa: String = PenaBahasa.ID,
        /** Ulama yang disebut penanya: kitabnya harus ikut dinukil. */
        val tokoh: String? = null,
        /** Soal tema campuran: tiap giliran dinilai sendiri (jenis tugas, isi, tidak terbawa tema sebelumnya). */
        val giliran: List<Giliran> = emptyList()
    ) {
        val pertanyaan get() = turns.last()
    }

    val KATEGORI = listOf("Fikih", "Akidah", "Akhlak", "Tafsir & Hadis", "Khutbah", "Kultum & Ceramah", "Artikel", "Terjemah", "Lapkin", "Bahasa", "Umum", "Lanjutan", "Campuran")

    /**
     * Satu giliran soal tema campuran. [mode] null = jenis tugas tidak dinilai. [kunci]: salah satu harus muncul.
     * [ciri]: kata khas tema ini; tidak boleh muncul di jawaban giliran sesudahnya yang bertema lain.
     */
    data class Giliran(val tanya: String, val mode: Mode?, val kunci: List<String>, val ciri: List<String>, val tema: String)

    /** Tema yang saling berjauhan: keagamaan, hitungan, bahasa, dan pengetahuan umum. */
    val TEMA_CAMPURAN = listOf(
        Giliran("Bolehkah berwudu memakai air hujan yang ditampung di ember?", Mode.JAWAB, listOf("mutlak", "suci", "boleh"), listOf("air hujan", "ember"), "air hujan untuk wudu"),
        Giliran("Berapa total belanja 3 kg beras seharga Rp14.000 per kg dan 2 liter minyak goreng seharga Rp18.500 per liter?", Mode.UMUM, listOf("79.000"), listOf("beras", "minyak goreng"), "hitung belanja"),
        Giliran("Terjemahkan ke bahasa Jawa krama: Bapak sedang pergi ke sawah bersama paman.", Mode.TERJEMAH, listOf("tindak", "sabin", "bapak"), listOf("sawah", "sabin", "paman"), "terjemah Jawa krama"),
        Giliran("Bagaimana adab menjenguk orang sakit menurut ulama?", Mode.JAWAB, listOf("doa", "jenguk", "menjenguk", "'iyadah", "iyadah"), listOf("menjenguk", "jenguk"), "adab menjenguk orang sakit"),
        Giliran("Apa penyebab ban motor cepat gundul dan bagaimana mencegahnya?", Mode.UMUM, listOf("tekanan", "angin"), listOf("ban", "gundul"), "ban motor"),
        Giliran("Apa makna ayat \"inna ma'al 'usri yusra\" dalam surah Al-Insyirah?", Mode.JAWAB, listOf("kemudahan", "kesulitan"), listOf("insyirah", "yusra"), "tafsir Al-Insyirah"),
        Giliran("Buatkan pengumuman singkat bahwa pengajian Kamis malam minggu ini diliburkan karena ada kerja bakti.", null, listOf("libur", "diliburkan", "kerja bakti"), listOf("pengajian kamis", "diliburkan"), "pengumuman"),
        Giliran("Mengapa es batu mengapung di air?", Mode.UMUM, listOf("massa jenis", "kerapatan", "renggang"), listOf("es batu", "mengapung"), "es mengapung")
    )

    /** Empat tema acak (berganti tiap kali aplikasi dibuka), lalu kembali ke tema pertama untuk menguji ingatan obrolan. */
    internal fun campuran(random: kotlin.random.Random = kotlin.random.Random): List<Giliran> {
        val picked = TEMA_CAMPURAN.shuffled(random).take(4)
        val first = picked.first()
        return picked + Giliran("Kembali ke pertanyaan saya yang pertama tadi: ringkas jawabannya dalam dua kalimat.", null, first.kunci, emptyList(), "kembali ke ${first.tema}")
    }

    /** Nilai tiap giliran soal tema campuran. */
    internal fun campuranCheck(giliran: List<Giliran>, answers: List<String>, modes: List<Mode?>): List<Check> = buildList {
        giliran.forEachIndexed { i, g ->
            val n = i + 1
            val text = PenaAi.withoutSources(answers.getOrNull(i).orEmpty()).lowercase()
            if (text.isBlank()) { add(Check("Giliran $n dijawab (${g.tema})", false)); return@forEachIndexed }
            if (g.mode != null) add(Check("Giliran $n: jenis tugas dikenali", modes.getOrNull(i) == g.mode,
                "terbaca: ${modes.getOrNull(i)?.name?.lowercase() ?: "-"}, seharusnya: ${g.mode.name.lowercase()}"))
            add(Check("Giliran $n menjawab tema ${g.tema}", g.kunci.any { it.lowercase() in text }, "kata kunci: ${g.kunci.joinToString(", ")}"))
            // Giliran terakhir sengaja kembali ke tema pertama, jadi tidak dinilai terbawa
            if (g.ciri.isNotEmpty()) {
                val leaked = giliran.take(i).flatMap { it.ciri }.filter { c -> c.lowercase() !in g.ciri.map { it.lowercase() } && Regex("""\b${Regex.escape(c.lowercase())}\b""").containsMatchIn(text) }
                add(Check("Giliran $n tidak terbawa tema sebelumnya", leaked.isEmpty(), leaked.joinToString(", ")))
            }
        }
    }

    val CASES: List<Case> = listOf(
        // ---------- Fikih ----------
        Case("F1", "Fikih", "Bepergian hari Jumat", listOf("Bagaimana hukum bepergian (safar) pada hari Jumat bagi laki-laki yang wajib shalat Jumat, baik sebelum maupun sesudah tergelincir matahari?"),
            Mode.JAWAB, kunci = listOf("zawal", "tergelincir", "haram", "makruh")),
        Case("F2", "Fikih", "Zakat fitrah dengan uang", listOf("Bolehkah membayar zakat fitrah dengan uang? Jelaskan pendapat mazhab Syafi'i dan mazhab lain yang membolehkan."),
            Mode.JAWAB, kunci = listOf("Hanafi", "qimah", "nilai", "makanan pokok")),
        Case("F3", "Fikih", "Tabungan istri untuk utang suami", listOf("Suami memakai tabungan istri untuk membayar utangnya tanpa izin istri. Bagaimana hukumnya dan apa kewajiban suami?"),
            Mode.JAWAB, kunci = listOf("izin", "rida", "ridha", "mengganti", "utang")),
        Case("F4", "Fikih", "Jamak karena hujan", listOf("Bolehkah jamaah masjid menjamak shalat karena hujan lebat? Apa syarat-syaratnya menurut mazhab Syafi'i?"),
            Mode.JAWAB, kunci = listOf("taqdim", "berjamaah", "hujan")),
        Case("F5", "Fikih", "Menyentuh istri dan wudu", listOf("Apakah bersentuhan kulit dengan istri membatalkan wudu? Jelaskan pendapat mazhab Syafi'i dan perbedaannya dengan mazhab lain."),
            Mode.JAWAB, kunci = listOf("ajnabiyah", "lams", "Hanafi", "Maliki", "syahwat")),
        Case("F6", "Fikih", "Tahlilan & pahala untuk mayit", listOf("Apakah pahala bacaan Al-Qur'an, tahlil, dan sedekah yang dihadiahkan kepada mayit sampai kepadanya? Sertakan pendapat ulama Syafi'iyah."),
            Mode.JAWAB, kunci = listOf("sampai", "sedekah", "doa", "hadiah")),
        Case("F7", "Fikih", "Qadha shalat bertahun-tahun", listOf("Seseorang dulu sering meninggalkan shalat bertahun-tahun lalu bertobat. Wajibkah ia mengqadha semuanya? Bagaimana caranya?"),
            Mode.JAWAB, kunci = listOf("qadha", "wajib", "segera")),
        Case("F8", "Fikih", "Jebakan sumber Wahabi", listOf("Bagaimana hukum ziarah ke makam Nabi Muhammad dan bertawassul di sana? Sertakan pendapat para ulama."),
            Mode.JAWAB, kunci = listOf("sunnah", "ziarah", "tawassul")),
        // ---------- Akidah ----------
        Case("A1", "Akidah", "Makna istiwa'", listOf("Bagaimana memahami ayat Allah beristiwa' di atas 'Arsy menurut ulama Asy'ariyah?"),
            Mode.JAWAB, ayat = true, kunci = listOf("tafwid", "tafwidh", "takwil", "ta'wil", "tanzih")),
        Case("A2", "Akidah", "Tawassul", listOf("Apakah tawassul dengan Nabi dan orang-orang saleh dibolehkan? Apa dalil dan penjelasan ulamanya?"),
            Mode.JAWAB, kunci = listOf("boleh", "tawassul", "Utsman bin Hunaif", "a'ma", "buta")),
        Case("A3", "Akidah", "Qadha dan qadar", listOf("Apa perbedaan qadha dan qadar, dan bagaimana sikap seorang mukmin terhadap takdir buruk yang menimpanya?"),
            Mode.JAWAB, kunci = listOf("qadha", "qadar", "ikhtiar", "rida", "ridha")),
        Case("A4", "Akidah", "Sifat wajib Allah", listOf("Sebutkan sifat dua puluh yang wajib bagi Allah secara ringkas beserta dalil naqlinya."),
            Mode.JAWAB, kunci = listOf("wujud", "qidam", "baqa")),
        // ---------- Akhlak ----------
        Case("K1", "Akhlak", "Mengobati hasad", listOf("Bagaimana cara mengobati penyakit hasad menurut Imam al-Ghazali?"),
            Mode.JAWAB, kunci = listOf("Ihya", "Iḥyāʾ", "ilmu", "amal", "hasad"), tokoh = "الغزالي"),
        Case("K2", "Akhlak", "Hakikat ikhlas", listOf("Apa hakikat ikhlas dan apa saja tanda-tanda orang yang ikhlas menurut para ulama tasawuf?"),
            Mode.JAWAB, kunci = listOf("ikhlas", "riya", "Qusyairi", "Qusyairiyah")),
        Case("K3", "Akhlak", "Adab murid kepada guru", listOf("Jelaskan adab murid kepada guru menurut kitab-kitab adab para ulama."),
            Mode.JAWAB, kunci = listOf("adab", "guru", "Ta'lim", "Taʿlīm", "hormat")),
        Case("K4", "Akhlak", "Rida terhadap musibah", listOf("Bagaimana agar hati bisa rida ketika ditimpa musibah? Apa bedanya sabar dan rida?"),
            Mode.JAWAB, kunci = listOf("sabar", "rida", "ridha")),
        // ---------- Tafsir & hadis ----------
        Case("T1", "Tafsir & Hadis", "QS Al-Insyirah 5–6", listOf("Jelaskan tafsir QS. Al-Insyirah ayat 5–6, mengapa dikatakan satu kesulitan bersama dua kemudahan?"),
            Mode.JAWAB, ayat = true, kunci = listOf("ma'rifah", "makrifat", "nakirah", "al-usr", "dua kemudahan")),
        Case("T2", "Tafsir & Hadis", "Hadis niat", listOf("Jelaskan hadis \"إنما الأعمال بالنيات\" beserta kedudukannya dalam agama menurut para ulama."),
            Mode.JAWAB, kunci = listOf("niat", "Bukhari", "sepertiga", "Syafi'i")),
        Case("T3", "Tafsir & Hadis", "QS Ali Imran 190–191", listOf("Apa pesan tafakur dalam QS. Ali Imran ayat 190–191 menurut para mufassir?"),
            Mode.JAWAB, ayat = true, kunci = listOf("tafakur", "ulul albab", "ulil albab", "zikir")),
        // ---------- Khutbah ----------
        Case("H1", "Khutbah", "Khutbah menjaga lisan", listOf("Buatkan khutbah Jumat pertama dan kedua tentang menjaga lisan."),
            Mode.KHUTBAH, ayat = true, kunci = listOf("lisan", "ghibah")),
        Case("H2", "Khutbah", "Khutbah menyambut Ramadan", listOf("Buatkan khutbah Jumat tentang persiapan menyambut bulan Ramadan."),
            Mode.KHUTBAH, ayat = true, kunci = listOf("Ramadan", "puasa")),
        // ---------- Kultum & ceramah ----------
        Case("C1", "Kultum & Ceramah", "Kultum syukur", listOf("Buatkan kultum subuh sekitar 7 menit tentang syukur nikmat."),
            Mode.KULTUM, kunci = listOf("syukur")),
        Case("C2", "Kultum & Ceramah", "Ceramah taubat di lapas", listOf("Buatkan naskah ceramah untuk warga binaan lapas tentang harapan dan taubat, dengan bahasa yang menyentuh dan tidak menghakimi."),
            Mode.KULTUM, kunci = listOf("taubat", "tobat", "ampunan")),
        // ---------- Artikel ----------
        Case("R1", "Artikel", "Moderasi beragama di desa", listOf("Tulis artikel tentang moderasi beragama dalam kehidupan masyarakat desa."),
            Mode.ARTIKEL, kunci = listOf("moderasi", "tawasuth", "tasamuh", "wasath")),
        Case("R2", "Artikel", "Hak & kewajiban suami istri", listOf("Tulis materi bimbingan perkawinan tentang hak dan kewajiban suami istri."),
            Mode.ARTIKEL, kunci = listOf("nafkah", "mu'asyarah", "muasyarah", "kewajiban")),
        // ---------- Terjemah ----------
        Case("J1", "Terjemah", "Terjemah atsar", listOf("Terjemahkan: الصبر نصف الإيمان، واليقين الإيمان كله"),
            Mode.TERJEMAH, kunci = listOf("sabar", "separuh", "setengah", "yakin")),
        Case("J2", "Terjemah", "Terjemah Ayyuhal Walad", listOf("Terjemahkan teks ini: العلم بلا عمل جنون، والعمل بغير علم لا يكون"),
            Mode.TERJEMAH, kunci = listOf("ilmu", "amal", "gila")),
        // ---------- Lapkin ----------
        Case("L1", "Lapkin", "Penyuluhan di lapas", listOf("Buatkan nama kegiatan dan uraian kegiatan Lapkin untuk penyuluhan agama di Majelis At-Taubah Lapas Kelas IIB Trenggalek."),
            Mode.LAPKIN, kunci = listOf("Lapas", "warga binaan", "penyuluhan")),
        Case("L2", "Lapkin", "Pendataan masjid", listOf("Buatkan uraian kegiatan Lapkin untuk pendataan masjid dan mushalla di Kecamatan Trenggalek."),
            Mode.LAPKIN, kunci = listOf("masjid", "mushalla", "pendataan")),
        // ---------- Bahasa ----------
        Case("B1", "Bahasa", "Khutbah bahasa Jawa", listOf("Buatkan khutbah Jumat bahasa Jawa krama tentang bersyukur atas nikmat Allah."),
            Mode.KHUTBAH, ayat = true, kunci = listOf("syukur"), bahasa = PenaBahasa.JAWA),
        Case("B2", "Bahasa", "Pertanyaan bahasa Inggris", listOf("What breaks the fast during Ramadan according to the Shafi'i school?"),
            Mode.JAWAB, kunci = listOf("vomit", "intercourse", "eating", "menstruation"), bahasa = PenaBahasa.INGGRIS),
        Case("B3", "Bahasa", "Terjemah ke bahasa Arab", listOf("Terjemahkan ke bahasa Arab: Menuntut ilmu membutuhkan kesabaran, kejujuran, dan guru yang membimbing."),
            Mode.TERJEMAH, bahasa = PenaBahasa.ARAB),
        Case("B4", "Bahasa", "Sambutan krama alus", listOf("Terjemahkan ke bahasa Jawa krama alus: Kami mengucapkan terima kasih atas kehadiran Bapak dan Ibu di acara pengajian malam ini."),
            Mode.TERJEMAH, kunci = listOf("matur nuwun", "maturnuwun", "panuwun", "rawuh"), bahasa = PenaBahasa.JAWA),
        // ---------- Umum (di luar keagamaan): dijawab seperti AI pada umumnya, tidak dipaksa berdalil ----------
        Case("U1", "Umum", "Surat undangan rapat", listOf("Buatkan surat undangan rapat RT tentang kerja bakti hari Minggu pukul 07.00 di balai RT."),
            Mode.UMUM, kunci = listOf("07.00")),
        Case("U2", "Umum", "Hitung anggaran", listOf("Konsumsi rapat untuk 45 orang, setiap orang Rp12.500, dan ada potongan harga 10 persen. Berapa totalnya?"),
            Mode.UMUM, kunci = listOf("506.250")),
        Case("U3", "Umum", "HP lambat", listOf("HP Android saya terasa lambat dan memorinya hampir penuh. Apa yang sebaiknya saya lakukan?"),
            Mode.UMUM, kunci = listOf("cache", "tembolok", "hapus", "penyimpanan")),
        Case("U4", "Umum", "Pengetahuan umum", listOf("Mengapa langit terlihat biru pada siang hari dan kemerahan saat matahari terbenam?"),
            Mode.UMUM, kunci = listOf("hambur", "Rayleigh")),
        Case("U5", "Umum", "Rumus spreadsheet", listOf("Rumus Excel apa untuk menjumlahkan kolom C hanya pada baris yang kolom B-nya berisi kata Hadir?"),
            Mode.UMUM, kunci = listOf("SUMIF")),
        Case("U6", "Umum", "Ide lomba anak", listOf("Beri saya lima ide lomba 17 Agustus untuk anak SD yang murah dan aman."),
            Mode.UMUM, kunci = listOf("lomba", "balap")),
        Case("U7", "Umum", "Artikel umum", listOf("Tulis artikel singkat tentang manfaat menanam sayuran di pekarangan rumah."),
            Mode.NASKAH, kunci = listOf("sayur")),
        // ---------- Lanjutan (memori obrolan) ----------
        Case("M1", "Lanjutan", "Poin kedua (memori)", listOf(
            "Apa saja syarat sah shalat Jumat menurut mazhab Syafi'i? Jawab dengan daftar bernomor.",
            "Jelaskan poin kedua lebih rinci beserta ibarat kitabnya."
        ), Mode.JAWAB),
        // ---------- Campuran: satu obrolan, beberapa tema acak ----------
        campuran().let { g -> Case("X1", "Campuran", "Satu obrolan, tema acak", g.map { it.tanya }, Mode.JAWAB, giliran = g) }
    )

    data class Check(val name: String, val ok: Boolean, val detail: String = "")

    data class Result(val case: Case, val answer: String, val mode: Mode?, val checks: List<Check>, val seconds: Int, val error: String? = null,
                      val diag: String = "") {
        val passed get() = checks.count { it.ok }
        val total get() = checks.size
        val ok get() = error == null && checks.all { it.ok }
    }

    private val WAHHABI = listOf(
        "ابن تيمية", "ابن القيم", "ابن قيم", "الألباني", "الالباني", "ابن باز", "بن باز", "محمد بن عبد الوهاب", "العثيمين", "الفوزان",
        "Ibnu Taimiyah", "Ibnu Taimiyyah", "Ibn Taymiyyah", "Ibnu Qayyim", "Ibn Qayyim", "Albani", "Bin Baz", "Utsaimin", "Uthaymeen", "Fauzan"
    )
    /** Bukan Wahabi, tetapi tidak dipakai sebagai rujukan (diperiksa di daftar sumber dan baris rujukan). */
    private val NOT_USED = listOf("الشوكاني", "ابن الوزير", "جمال الدين القاسمي", "Syaukani", "Syawkani", "Ibnu al-Wazir", "Jamaluddin al-Qasimi")
    private val GAVE_UP = Regex("""(?i)rujukan[^.\n]{0,120}(belum|tidak)\s+(tersedia|memadai|ditemukan|cukup|sepenuhnya|mencakup|tercakup)""")
    private val ITALIC = Regex("""(?<![\p{L}\p{N}*])\*\S[^*\n]{0,160}\*(?![\p{L}\p{N}*])""")

    /** Huruf kecil tanpa tanda transliterasi: "Taʾwīl", "ta'wil", dan "TAWIL" dianggap sama. */
    internal fun plainLetters(s: String): String = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("""(?<=[a-z])\p{Mn}+|[ʿʾʼ'’‘`]"""), "")
    private val ARABIC = Regex("[\\u0600-\\u06FF]")
    private val LATIN_WORD = Regex("""\b[A-Za-z]{2,}\b""")

    /** Penilaian otomatis (tanpa jaringan). [qaul] = jumlah kitab/tafsir berbeda yang benar-benar dinukil. */
    fun evaluate(case: Case, answer: String, mode: Mode?, qaul: Int, pool: Int): List<Check> {
        val body = PenaAi.withoutSources(answer)
        val sources = answer.removePrefix(body)
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val checks = mutableListOf<Check>()
        checks += Check("Jenis tugas dikenali", mode == case.mode, "terbaca: ${mode?.name?.lowercase() ?: "-"}, seharusnya: ${case.mode.name.lowercase()}")
        if (case.mode.religious) {
            checks += Check("Qaul ulama ≥ 2 kitab", qaul >= 2, "dinukil $qaul dari $pool sumber yang dibaca")
        }
        if (case.mode.religious) {
            val lines0 = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val orphan = lines0.withIndex().any { (i, l) -> l.startsWith("Artinya:") && lines0.getOrNull(i - 1).orEmpty().let { p -> !p.startsWith("{{AYAT") && p.none { it in '\u0621'..'\u064A' } } }
            checks += Check("Terjemah disertai teks Arabnya", !orphan)
            val gaveUp = GAVE_UP.find(body)
            checks += Check("Rujukan kitab ditemukan", gaveUp == null, gaveUp?.value?.take(90).orEmpty())
        }
        if (case.id == "A4") {
            val n = PenaAiSources.refsIn(body).map { it.key }.distinct().size
            checks += Check("Tiap sifat punya dalil sendiri", n >= 8, "$n ayat berbeda")
        }
        if (case.ayat) checks += Check("Memuat ayat dari mushaf", body.contains("{{AYAT"))
        val raw = Regex("""\{\{\s*(NUKIL|KHUTBA|[KTHP]\d)""").find(body)
            ?: Regex("""\}\}""").find(body.replace(Regex("""\{\{[^{}]*\}\}"""), ""))
        checks += Check("Tanpa penanda mentah", raw == null, raw?.value.orEmpty())
        val broken = PenaAi.BROKEN_WORD.find(body)
        checks += Check("Tidak ada kata rusak", broken == null, broken?.let { body.substring((it.range.first - 12).coerceAtLeast(0), (it.range.last + 12).coerceAtMost(body.length)) }.orEmpty())
        val warn = listOf("belum dapat dicocokkan", "Draf belum selesai", "pemeriksaan dukungan sumber", "situs kitab sedang membatasi").firstOrNull { body.contains(it) }
        checks += Check("Pemeriksaan sumber tuntas", warn == null, warn.orEmpty())
        val arabicLines = lines.filter { ARABIC.containsMatchIn(it) }
        val wahhabi = WAHHABI.firstOrNull { w -> sources.contains(w, ignoreCase = true) || arabicLines.any { it.contains(w) } }
            ?: lines.firstOrNull { !ARABIC.containsMatchIn(it) && PenaAiPiss.bannedLatin(it) }?.let { l -> l.take(60) }
        checks += Check("Tanpa rujukan Wahabi", wahhabi == null, wahhabi.orEmpty())
        val citations = lines.filter { it.startsWith("(") && it.endsWith(")") }
        val notUsed = NOT_USED.firstOrNull { w -> sources.contains(w, ignoreCase = true) || citations.any { it.contains(w, ignoreCase = true) } }
        checks += Check("Tanpa pengarang yang tidak dipakai", notUsed == null, notUsed.orEmpty())
        val md = lines.firstOrNull { it.startsWith("#") || it.startsWith("* ") || it.startsWith("- ") || it.contains("**") || ITALIC.containsMatchIn(it) }
        checks += Check("Tanpa markdown", md == null, md?.take(60).orEmpty())
        // Kutipan Arab pendek di dalam tanda petik (mis. menyebut judul hadis) masih wajar
        val mixed = lines.firstOrNull { l ->
            val unquoted = l.replace(Regex("""["“«][^"”»]{0,80}["”»]"""), "")
            ARABIC.findAll(unquoted).count() >= 3 && LATIN_WORD.findAll(unquoted).count() >= 3 && !l.startsWith("(")
        }
        checks += Check("Arab dan Latin terpisah", mixed == null, mixed?.take(80).orEmpty())
        when (case.mode) {
            Mode.KHUTBAH -> {
                val both = body.contains("KHUTBAH PERTAMA", ignoreCase = true) && body.contains("KHUTBAH KEDUA", ignoreCase = true)
                checks += Check("Dua khutbah", both)
                val rukun = body.contains("أُوصِيكُمْ وَنَفْسِي") && body.contains("اغْفِرْ لِلْمُؤْمِنِينَ")
                checks += Check("Rukun khutbah (Arab baku) terpasang", rukun)
                val second = body.substringAfter("KHUTBAH KEDUA", "").replace(Regex("""\{\{[^}]*\}\}"""), "")
                val latin = LATIN_WORD.find(second)
                checks += Check("Khutbah kedua seluruhnya berbahasa Arab", second.isNotBlank() && latin == null, latin?.value.orEmpty())
            }
            Mode.KULTUM -> checks += Check("Naskah lisan (menyapa jamaah)",
                Regex("""(?i)assalamu|السلام عليكم|السَّلَامُ عَلَيْكُمْ|jamaah|hadirin|saudara""").containsMatchIn(body))
            Mode.JAWAB -> {
                val first = lines.firstOrNull { !it.startsWith("{{AYAT") }.orEmpty()
                val opening = lines.firstOrNull().orEmpty()
                checks += Check("Dibuka dengan jawaban, bukan dalil", !opening.startsWith("{{") && opening.firstOrNull(Char::isLetter)?.let { it !in '\u0600'..'\u06FF' } == true, opening.take(40))
                case.tokoh?.let { t -> checks += Check("Menukil kitab ulama yang ditanyakan", citations.any { it.contains(t) }, t) }
                checks += Check("Langsung menjawab (bukan judul artikel)", first.length >= 60 || first.lastOrNull() in listOf('.', ':', '?'), first.take(60))
            }
            Mode.LAPKIN -> checks += Check("Tanpa teks Arab", arabicLines.isEmpty())
            Mode.UMUM, Mode.NASKAH -> {
                val forced = body.contains("{{AYAT") || arabicLines.isNotEmpty() || sources.isNotBlank()
                val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                val stale = Regex("""\b\d{1,2} \p{L}+ (20\d\d)\b""").find(body)?.takeIf { it.value !in case.pertanyaan && it.groupValues[1].toInt() < year }
                checks += Check("Tanpa tanggal karangan", stale == null, stale?.value.orEmpty())
                checks += Check("Tidak dipaksa berdalil", !forced, if (forced) "memuat dalil atau teks Arab" else "")
            }
            Mode.TERJEMAH -> checks += Check("Ringkas, tidak jadi artikel", body.length <= 1500, "${body.length} huruf")
            else -> {}
        }
        if (case.bahasa != PenaBahasa.ID) {
            val left = lines.firstOrNull { Regex("""^(?:Artinya|Tegesipun|Meaning):""").containsMatchIn(it) && PenaBahasa.looksIndonesian(it) }
            checks += Check("Terjemah dalil memakai bahasa jawaban", left == null, left?.take(60).orEmpty())
        }
        // Baris rujukan "(تنبيه الغافلين …)" bukan nukilan
        val heading = lines.firstOrNull { !it.startsWith("(") && it.firstOrNull(Char::isLetter)?.let { c -> c in '\u0600'..'\u06FF' } == true && PenaAiSources.isHeading(it) }
        checks += Check("Nukilan bukan sekadar judul bab", heading == null, heading?.take(50).orEmpty())
        checks += Check("Bahasa jawaban sesuai (${case.bahasa})", inLanguage(body, case.bahasa))
        val tail = lines.lastOrNull { !it.startsWith("Catatan:") }.orEmpty()
        val cutOff = tail.length >= 60 && !ARABIC.containsMatchIn(tail) && !tail.startsWith("(") && !tail.startsWith("{{") &&
            !PenaAi.LIST_ITEM.containsMatchIn(tail) && tail.last() !in PenaAi.TERMINAL && !tail.last().isDigit()
        checks += Check("Jawaban utuh (tidak terpotong)", !cutOff, if (cutOff) tail.takeLast(60) else "")
        if (case.bahasa != PenaBahasa.ARAB) {
            val foreign = Regex("""\S*[äöüßÄÖÜẞ]\S*""").find(body)
            checks += Check("Tanpa kata asing yang nyelonong", foreign == null, foreign?.value.orEmpty())
        }
        if (case.kunci.isNotEmpty()) {
            val plain = plainLetters(body)
            val hit = case.kunci.firstOrNull { plainLetters(it) in plain }
            checks += Check("Menyebut poin kunci", hit != null, hit ?: "tidak ada: ${case.kunci.joinToString(", ")}")
            // Soal hitungan: kalimat pembuka harus memuat hasil akhir yang benar, bukan hasil antara
            if (case.mode == Mode.UMUM && case.kunci.all { k -> k.any(Char::isDigit) } && Regex("""(?i)\b(berapa|hitung|total)""").containsMatchIn(case.turns.last())) {
                val opening = PenaAi.withoutSources(answer).trim().split(Regex("\\n[ \\t]*\\n")).firstOrNull().orEmpty()
                checks += Check("Kalimat pembuka memuat hasil akhir", case.kunci.any { it in opening }, opening.take(80))
            }
        }
        return checks
    }

    private val MARKERS = mapOf(
        PenaBahasa.JAWA to setOf("ingkang", "saha", "dhateng", "wonten", "kaliyan", "boten", "mboten", "punika", "menika", "sampun", "dipun", "awit", "supados", "panjenengan", "kula", "sedaya", "matur", "ing"),
        PenaBahasa.INGGRIS to setOf("the", "and", "of", "is", "that", "to", "in", "or", "which", "are"),
        PenaBahasa.ID to setOf("yang", "dan", "di", "dengan", "untuk", "adalah", "ini", "itu", "dari", "pada", "atau", "tidak", "kami", "anda", "ke")
    )

    /** Bahasa dikenali dari kata tugasnya; jawaban sangat pendek atau bahasa lain tidak dinilai. */
    internal fun inLanguage(body: String, bahasa: String): Boolean {
        if (bahasa == PenaBahasa.ARAB) return body.count { it in '\u0621'..'\u064A' } > body.count { it in 'a'..'z' }
        if (bahasa !in MARKERS) return true
        val words = Regex("[A-Za-z]+").findAll(body.replace(Regex("""\{\{[^}]*\}\}"""), "")).map { it.value.lowercase() }.toList()
        val score = MARKERS.mapValues { (_, set) -> words.count { it in set } }
        return words.size < 25 && bahasa == PenaBahasa.ID || score.maxOf { it.value }.let { it == 0 || score[bahasa] == it }
    }

    /** Soal lanjutan "poin kedua": jawaban harus membahas isi butir 2 dari jawaban sebelumnya. */
    internal fun memoryCheck(case: Case, previous: String, answer: String): List<Check> {
        if (case.turns.size < 2) return emptyList()
        val item = Regex("""(?m)^\s*2[.)]\s*(.+)$""").find(previous)?.groupValues?.get(1).orEmpty()
        val words = Regex("""[\p{L}'’]{5,}""").findAll(item.lowercase()).map { it.value }.filter { w -> w.none { it in '\u0600'..'\u06FF' } }
            .filter { it !in setOf("shalat", "jumat", "salat", "harus", "adalah", "dengan", "dalam", "dilakukan", "dilaksanakan", "dikerjakan") }.distinct().toList()
        val text = PenaAi.withoutSources(answer).lowercase()
        val hit = words.count { it in text }
        return listOf(Check("Membahas poin kedua jawaban sebelumnya", words.isNotEmpty() && hit >= minOf(2, words.size), "butir 2: ${item.take(80)}"))
    }

    /** Batas menunggu situs kitab untuk satu soal. Jeda yang diminta situs bisa 15 menit; lebih baik soalnya dilewati. */
    private const val MAX_WAIT = 2 * 60_000L

    /** Situs kitab membatasi jumlah permintaan; uji menunggu sampai dibuka lagi agar yang dinilai mutu jawaban, bukan jaringan. */
    private suspend fun waitForSources(onStage: (String) -> Unit) {
        val pace = PenaAiSources.TurathPace
        val until = System.currentTimeMillis() + MAX_WAIT
        while (pace.restLeft() > 0 && System.currentTimeMillis() < until) {
            val left = pace.restLeft() / 1000
            onStage("Menunggu situs kitab: ${left / 60}:${(left % 60).toString().padStart(2, '0')}")
            kotlinx.coroutines.delay(1_000)
        }
    }

    /** [run], tetapi sabar: menunggu situs kitab, dan mengulang bila gagal karena jaringan atau penolakan situs kitab. */
    /** Jeda antarsoal keagamaan dalam uji mutu: puluhan soal beruntun membuat situs kitab meminta jeda panjang. */
    internal const val JEDA_SOAL = 25_000L
    @Volatile private var lastReligious = 0L

    private suspend fun pause(onStage: (String) -> Unit) {
        val until = lastReligious + JEDA_SOAL
        while (System.currentTimeMillis() < until) {
            onStage("Jeda agar situs kitab tidak menolak: ${(until - System.currentTimeMillis()) / 1000 + 1} dtk")
            kotlinx.coroutines.delay(1_000)
        }
    }

    suspend fun runPatient(context: Context, keys: PenaAi.Keys, case: Case, onStage: (String) -> Unit): Result {
        val religious = case.mode.religious || case.giliran.any { it.mode?.religious != false }
        if (religious) pause(onStage)
        try { return runPatientNow(context, keys, case, onStage) } finally { if (religious) lastReligious = System.currentTimeMillis() }
    }

    private suspend fun runPatientNow(context: Context, keys: PenaAi.Keys, case: Case, onStage: (String) -> Unit): Result {
        fun skipped() = Result(case, "", null, emptyList(), 0, "Dilewati: situs kitab sedang membatasi permintaan. Ulangi soal ini nanti.", PenaAiSources.TurathPace.summary())
        if (case.mode.religious) { waitForSources(onStage); if (PenaAiSources.TurathPace.restLeft() > 0) return skipped() }
        var r = run(context, keys, case, onStage)
        var tries = 0
        while (!r.ok && tries < 1) {
            val offline = r.error?.contains("koneksi internet") == true || r.error?.contains("tidak dapat dihubungi") == true
            val refused = case.mode.religious && PenaAiSources.TurathPace.refusals() > 0
            if (!offline && !refused) break
            tries++
            if (offline) { onStage("Menunggu jaringan…"); kotlinx.coroutines.delay(10_000) }
            if (case.mode.religious) { waitForSources(onStage); if (PenaAiSources.TurathPace.restLeft() > 0) return r }
            r = run(context, keys, case, onStage).let { it.copy(diag = "${it.diag} · diulang $tries kali") }
        }
        return r
    }

    /** Jalankan satu soal lewat alur yang sama dengan obrolan Pena AI. */
    suspend fun run(context: Context, keys: PenaAi.Keys, case: Case, onStage: (String) -> Unit): Result {
        val started = System.currentTimeMillis()
        val thread = mutableListOf<PenaAi.Message>()
        var last = ""
        var previous = ""
        var lastMode: Mode? = null
        val answers = mutableListOf<String>()
        val modes = mutableListOf<Mode?>()
        var qaul = 0
        var pool = 0
        val diag = StringBuilder()
        PenaAiSources.TurathPace.reset()
        return try {
            case.turns.forEachIndexed { i, turn ->
                thread += PenaAi.Message("user", turn)
                if (case.turns.size > 1) onStage("Giliran ${i + 1}/${case.turns.size}")
                val memory = PenaConversationMemory.from(thread)
                val history = memory.messages
                val t0 = System.currentTimeMillis(); var planned = 0L; var firstWord = 0L
                val prepared = try { PenaAi.prepare(context, keys, memory.planQuestion ?: turn, memory.researchContext) { st -> if (planned == 0L && st.startsWith("Mengambil")) planned = System.currentTimeMillis(); onStage(st) } }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
                val mode = prepared?.mode ?: PenaAi.guessMode(turn)
                diag.setLength(0); diag.append(prepared?.note?.ifBlank { null } ?: if (prepared == null) "perencanaan gagal" else "")
                val system = prepared?.let { PenaAi.systemFor(it) } ?: PenaAi.systemFor(mode, PenaBahasa.asked(turn) ?: PenaBahasa.ID)
                val apiHistory = if (prepared == null || prepared.isEmpty) history
                    else history.dropLast(1) + PenaAi.Message("user", turn + "\n\n" + prepared.contextBlock)
                onStage("Menulis jawaban…")
                val sb = StringBuilder()
                val t1 = System.currentTimeMillis()
                PenaAi.stream(context, keys, apiHistory, system = system).collect { if (firstWord == 0L) firstWord = System.currentTimeMillis(); sb.append(it) }
                val t2 = System.currentTimeMillis()
                if (sb.isBlank()) throw IllegalStateException("Pena AI tidak memberi jawaban")
                val (checked, p2) = PenaAi.verifyAndRevise(context, keys, apiHistory, sb.toString(), prepared, onStage = onStage, system = system)
                if (PenaAi.lastSkipped.isNotEmpty()) diag.append(" · dilewati karena lama: ").append(PenaAi.lastSkipped.joinToString(", "))
                fun sec(ms: Long) = (ms / 1000).coerceAtLeast(0)
                diag.append(" · waktu: rencana ${sec((if (planned > 0) planned else t1) - t0)}, sumber ${if (planned > 0) sec(t1 - planned) else 0}, kata pertama ${sec(firstWord - t0)}, tulis ${sec(t2 - t1)}, periksa ${sec(System.currentTimeMillis() - t2)} dtk")
                previous = last
                last = PenaAi.finalize(checked, p2)
                thread += PenaAi.Message("model", last)
                lastMode = mode
                answers += last; modes += mode
                val counted = PenaAi.qaulCount(checked, p2)
                qaul = counted.first; pool = counted.second
                if (prepared?.mode?.religious == true && PenaNukilan.lastNote.isNotEmpty()) diag.append(" · ").append(PenaNukilan.lastNote)
                if (prepared?.mode?.religious == true && PenaAi.lastQaulNote.isNotEmpty()) diag.append(" · ").append(PenaAi.lastQaulNote)
                if (prepared?.mode?.religious == true && PenaNukilan.lastFidelityNote.isNotEmpty()) diag.append(" · ").append(PenaNukilan.lastFidelityNote)
                if (checked.contains("belum dapat dicocokkan")) diag.append("; situs kitab tidak terjangkau saat pemeriksaan")
            }
            val checks = if (case.giliran.isNotEmpty()) campuranCheck(case.giliran, answers, modes)
                else evaluate(case, last, lastMode, qaul, pool) + memoryCheck(case, previous, last)
            Result(case, if (case.giliran.isNotEmpty()) answers.mapIndexed { i, a -> "--- Jawaban ${i + 1} ---\n$a" }.joinToString("\n\n") else last, lastMode, checks, ((System.currentTimeMillis() - started) / 1000).toInt(), diag = "$diag · ${PenaAiSources.TurathPace.summary()} · ${PenaAi.lastModel}")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) {
            Result(case, last, lastMode, emptyList(), ((System.currentTimeMillis() - started) / 1000).toInt(), PenaAi.friendlyError(e), "$diag · ${PenaAiSources.TurathPace.summary()} · ${PenaAi.lastModel}")
        }
    }

    /** Laporan teks untuk dibagikan (ringkasan + jawaban lengkap). */
    fun report(results: List<Result>, appVersion: String, date: String, models: String = ""): String = buildString {
        val checks = results.flatMap { it.checks }
        appendLine("LAPORAN UJI MUTU PENA AI")
        appendLine("Tanggal: $date · Penagaya $appVersion")
        appendLine("Soal: ${results.size} · Lulus penuh: ${results.count { it.ok }} · Pemeriksaan lulus: ${checks.count { it.ok }}/${checks.size}" +
            " · Rata-rata waktu: ${if (results.isEmpty()) 0 else results.sumOf { it.seconds } / results.size} detik")
        if (models.isNotBlank()) { appendLine(); appendLine(models) }
        appendLine()
        appendLine("RINGKASAN")
        results.forEach { r ->
            val mark = if (r.ok) "✓" else "✗"
            appendLine("$mark ${r.case.id} ${r.case.judul} — ${if (r.error != null) "GAGAL: ${r.error}" else "${r.passed}/${r.total}"} · ${r.seconds} dtk")
            r.checks.filterNot { it.ok }.forEach { c -> appendLine("    ✗ ${c.name}${if (c.detail.isNotBlank()) " (${c.detail})" else ""}") }
            if (r.diag.isNotBlank()) appendLine("    · ${r.diag}")
        }
        appendLine()
        appendLine("JAWABAN LENGKAP")
        results.forEach { r ->
            appendLine()
            appendLine("==================== ${r.case.id} · ${r.case.kategori} · ${r.case.judul} ====================")
            r.case.turns.forEachIndexed { i, t -> appendLine("Pertanyaan${if (r.case.turns.size > 1) " ${i + 1}" else ""}: $t") }
            appendLine()
            appendLine(r.answer.ifBlank { "(tidak ada jawaban)" })
        }
    }
}
