package com.penagaya.util

/**
 * Rukun khutbah Jumat (mazhab Syafi'i) yang berbahasa Arab dipasang aplikasi dari teks baku,
 * bukan ditulis AI: hamdalah, syahadat, shalawat, wasiat takwa, ayat, dan doa untuk kaum mukminin.
 * AI hanya menulis isi khutbah pertama (dalam bahasa yang diminta); khutbah kedua seluruhnya berbahasa Arab dan dipasang aplikasi.
 */
object PenaKhutbah {
    private val TAG = Regex("""\{\{\s*KHUTBAH\s+(PEMBUKA|PENUTUP)\s+(II|I|2|1)\s*\}\}""", RegexOption.IGNORE_CASE)

    private val PEMBUKA_1 = """
        اَلْحَمْدُ لِلّٰهِ نَحْمَدُهُ وَنَسْتَعِينُهُ وَنَسْتَغْفِرُهُ، وَنَعُوذُ بِاللهِ مِنْ شُرُورِ أَنْفُسِنَا وَمِنْ سَيِّئَاتِ أَعْمَالِنَا، مَنْ يَهْدِهِ اللهُ فَلَا مُضِلَّ لَهُ، وَمَنْ يُضْلِلْ فَلَا هَادِيَ لَهُ.
        أَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ سَيِّدَنَا مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ.
        اَللّٰهُمَّ صَلِّ وَسَلِّمْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ.
        أَمَّا بَعْدُ، فَيَا عِبَادَ اللهِ، أُوصِيكُمْ وَنَفْسِي بِتَقْوَى اللهِ، فَقَدْ فَازَ الْمُتَّقُونَ.
    """.trimIndent()

    private val PENUTUP_1 = """
        بَارَكَ اللهُ لِي وَلَكُمْ فِي الْقُرْآنِ الْعَظِيمِ، وَنَفَعَنِي وَإِيَّاكُمْ بِمَا فِيهِ مِنَ الْآيَاتِ وَالذِّكْرِ الْحَكِيمِ، وَتَقَبَّلَ مِنِّي وَمِنْكُمْ تِلَاوَتَهُ، إِنَّهُ هُوَ السَّمِيعُ الْعَلِيمُ.
        أَقُولُ قَوْلِي هٰذَا وَأَسْتَغْفِرُ اللهَ الْعَظِيمَ لِي وَلَكُمْ وَلِسَائِرِ الْمُسْلِمِينَ وَالْمُسْلِمَاتِ، فَاسْتَغْفِرُوهُ إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ.
    """.trimIndent()

    private val PEMBUKA_2 = """
        اَلْحَمْدُ لِلّٰهِ عَلَى إِحْسَانِهِ، وَالشُّكْرُ لَهُ عَلَى تَوْفِيقِهِ وَامْتِنَانِهِ، وَأَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ تَعْظِيمًا لِشَأْنِهِ، وَأَشْهَدُ أَنَّ سَيِّدَنَا مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ الدَّاعِي إِلَى رِضْوَانِهِ.
        اَللّٰهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَأَصْحَابِهِ وَسَلِّمْ تَسْلِيمًا كَثِيرًا.
        أَمَّا بَعْدُ، فَيَا أَيُّهَا النَّاسُ، اتَّقُوا اللهَ فِيمَا أَمَرَ، وَانْتَهُوا عَمَّا نَهَى عَنْهُ وَزَجَرَ.
    """.trimIndent()

    private val PENUTUP_2 = """
        وَاعْلَمُوا أَنَّ اللهَ أَمَرَكُمْ بِأَمْرٍ بَدَأَ فِيهِ بِنَفْسِهِ، وَثَنَّى بِمَلَائِكَتِهِ الْمُسَبِّحَةِ بِقُدْسِهِ، فَقَالَ تَعَالَى:
        {{AYAT 33:56 TEKS}}
        اَللّٰهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ، وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ، فِي الْعَالَمِينَ إِنَّكَ حَمِيدٌ مَجِيدٌ.
        وَارْضَ اللّٰهُمَّ عَنِ الْخُلَفَاءِ الرَّاشِدِينَ، سَادَاتِنَا أَبِي بَكْرٍ وَعُمَرَ وَعُثْمَانَ وَعَلِيٍّ، وَعَنْ سَائِرِ الصَّحَابَةِ وَالتَّابِعِينَ وَتَابِعِي التَّابِعِينَ لَهُمْ بِإِحْسَانٍ إِلَى يَوْمِ الدِّينِ.
        اَللّٰهُمَّ اغْفِرْ لِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ، وَالْمُسْلِمِينَ وَالْمُسْلِمَاتِ، الْأَحْيَاءِ مِنْهُمْ وَالْأَمْوَاتِ، إِنَّكَ سَمِيعٌ قَرِيبٌ مُجِيبُ الدَّعَوَاتِ.
        اَللّٰهُمَّ ادْفَعْ عَنَّا الْبَلَاءَ وَالْوَبَاءَ وَالزَّلَازِلَ وَالْمِحَنَ، وَسُوءَ الْفِتْنَةِ مَا ظَهَرَ مِنْهَا وَمَا بَطَنَ، عَنْ بَلَدِنَا إِنْدُونِيسِيَّا خَاصَّةً وَعَنْ سَائِرِ بُلْدَانِ الْمُسْلِمِينَ عَامَّةً، يَا رَبَّ الْعَالَمِينَ.
        رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.
        عِبَادَ اللهِ،
        {{AYAT 16:90 TEKS}}
        فَاذْكُرُوا اللهَ الْعَظِيمَ يَذْكُرْكُمْ، وَاشْكُرُوهُ عَلَى نِعَمِهِ يَزِدْكُمْ، وَلَذِكْرُ اللهِ أَكْبَرُ.
    """.trimIndent()

    /** Lafaz baku yang lazim ditulis di naskah (tidak diperiksa sebagai kutipan kitab). */
    val FORMULAS: String = listOf(
        "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ",
        "وَعَلَيْكُمُ السَّلَامُ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ",
        "بِسْمِ اللهِ الرَّحْمٰنِ الرَّحِيمِ",
        "أَعُوذُ بِاللهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
        "اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ، وَالصَّلَاةُ وَالسَّلَامُ عَلَى أَشْرَفِ الْأَنْبِيَاءِ وَالْمُرْسَلِينَ، سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ، أَمَّا بَعْدُ",
        "مَعَاشِرَ الْمُسْلِمِينَ رَحِمَكُمُ اللهُ",
        "اَللهُ أَكْبَرُ، اَللهُ أَكْبَرُ، اَللهُ أَكْبَرُ",
        "وَاللهُ أَعْلَمُ بِالصَّوَابِ",
        "وَبِاللهِ التَّوْفِيقُ وَالْهِدَايَةُ",
        "سُبْحَانَكَ اللّٰهُمَّ وَبِحَمْدِكَ أَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا أَنْتَ أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ"
    ).joinToString("\n") + "\n" + listOf(PEMBUKA_1, PENUTUP_1, PEMBUKA_2, PENUTUP_2).joinToString("\n")

    fun hasTags(text: String) = TAG.containsMatchIn(text)

    /** Ganti penanda khutbah dengan teks Arab bakunya (penanda ayat di dalamnya diisi dari mushaf seperti biasa). */
    fun expand(text: String): String = TAG.replace(ownLines(text)) { m ->
        val second = m.groupValues[2] == "II" || m.groupValues[2] == "2"
        when (m.groupValues[1].uppercase()) {
            "PEMBUKA" -> if (second) PEMBUKA_2 else PEMBUKA_1
            else -> if (second) PENUTUP_2 else PENUTUP_1
        }
    }

    /** Penanda yang menempel pada kalimat dipindah ke barisnya sendiri, agar Arab dan Latin tidak sebaris. */
    private fun ownLines(text: String): String {
        if (!hasTags(text)) return text
        return text.replace(Regex("""(?<=[^\n\s])[ \t]*(\{\{\s*KHUTBAH[^}]*\}\})""", RegexOption.IGNORE_CASE), "\n$1")
            .replace(Regex("""(\{\{\s*KHUTBAH[^}]*\}\})[ \t]*(?=[^\n\s])""", RegexOption.IGNORE_CASE), "$1\n\n")
    }

    private fun has(text: String, label: String) = text.contains(label, ignoreCase = true)
    private fun hasTag(text: String, part: String, second: Boolean) = TAG.findAll(text).any {
        it.groupValues[1].equals(part, true) && (it.groupValues[2] in setOf("II", "ii", "2")) == second
    }

    /** Label dan penanda rukun yang belum ditulis AI. Khutbah kedua tidak diminta: seluruhnya dipasang aplikasi. */
    internal fun missingParts(text: String): List<String> = buildList {
        if (!has(text, "KHUTBAH PERTAMA")) add("label KHUTBAH PERTAMA")
        if (!hasTag(text, "PEMBUKA", false)) add("{{KHUTBAH PEMBUKA I}}")
        if (!hasTag(text, "PENUTUP", false)) add("{{KHUTBAH PENUTUP I}}")
    }

    private const val TAKBIR = "اَللهُ أَكْبَرُ"
    private val TAKBIR_3 = List(3) { TAKBIR }.joinToString("، ")
    private val HARI_RAYA = Regex("""(?i)\b(?:idul|iedul|eid|'?id(?:ain|ul)?)\s*(?:al-?)?(?:fitri|fithri|fitr|adha|adlha|qurban)\b|\bhari raya\b|\briyaya\b""")

    internal fun isIdKhutbah(request: String) = HARI_RAYA.containsMatchIn(request.take(400)) && !Regex("""(?i)\bjum'?at\b""").containsMatchIn(request.take(400))

    /**
     * Pengaman terakhir: rukun khutbah pertama yang tidak ditulis AI dipasang, dan khutbah kedua SELURUHNYA memakai
     * teks Arab baku (hamdalah, syahadat, shalawat, wasiat takwa, ayat, dan doa), tanpa uraian bahasa lain.
     * [id] = khutbah hari raya: dibuka sembilan takbir, khutbah kedua tujuh takbir.
     */
    internal fun complete(text: String, id: Boolean = false): String {
        val second = Regex("""(?im)^[ \t]*KHUTBAH (?:KEDUA|KAPING KALIH|KAPINDHO)[ \t]*:?[ \t]*$|\{\{\s*KHUTBAH\s+PEMBUKA\s+(?:II|2)\s*\}\}""")
        var first = second.find(text)?.let { text.substring(0, it.range.first) }?.trim() ?: text.trim()
        if (!has(first, "KHUTBAH PERTAMA")) {
            val tag = TAG.find(first)?.range?.first
            val cut = tag ?: first.indexOf('\n').let { if (it < 0) 0 else it }
            first = first.substring(0, cut).trim() + "\n\nKHUTBAH PERTAMA\n\n" + first.substring(cut).trim()
        }
        if (!hasTag(first, "PEMBUKA", false)) {
            val i = first.indexOf("KHUTBAH PERTAMA", ignoreCase = true) + "KHUTBAH PERTAMA".length
            first = first.substring(0, i) + "\n\n{{KHUTBAH PEMBUKA I}}\n\n" + first.substring(i).trim()
        }
        if (!hasTag(first, "PENUTUP", false)) first += "\n\n{{KHUTBAH PENUTUP I}}"
        if (id) TAG.find(first)?.range?.first?.let { at ->
            if (first.substring(0, at).none { it in '\u0621'..'\u064A' }) first = first.substring(0, at) + List(3) { TAKBIR_3 }.joinToString("\n") + "\n\n" + first.substring(at)
        }
        val opening = if (id) "$TAKBIR_3\n$TAKBIR_3\n$TAKBIR\n\n" else ""
        return first.trim() + "\n\nKHUTBAH KEDUA\n\n" + opening + SECOND
    }

    private const val SECOND = "{{KHUTBAH PEMBUKA II}}\n\n{{KHUTBAH PENUTUP II}}"

    /** Teks khutbah kedua untuk aplikasi Gemini (tanpa penanda). */
    internal fun secondForGemini(): String = PenaAiSources.AYAT_TAG.replace(expand(SECOND)) { "(tulis teks Arab QS ${it.groupValues[1].trim()} sesuai mushaf, tanpa terjemahan)" }

    const val RULE = """JENIS TUGAS: KHUTBAH (naskah yang dibacakan khatib di mimbar, BUKAN artikel).
- Baris pertama: judul khutbah. Lalu label "KHUTBAH PERTAMA" pada barisnya sendiri (label ini tidak diterjemahkan).
- Rukun khutbah yang berbahasa Arab DIPASANG APLIKASI. Jangan menulis sendiri mukadimah, shalawat, atau doa penutup; tulis penandanya pada baris sendiri:
  KHUTBAH PERTAMA → {{KHUTBAH PEMBUKA I}} → isi khutbah → {{KHUTBAH PENUTUP I}}
- Berhentilah sesudah {{KHUTBAH PENUTUP I}}. KHUTBAH KEDUA seluruhnya berbahasa Arab dan dipasang lengkap oleh aplikasi; jangan menulisnya, jangan merangkumnya, dan jangan menyebutkan hal ini kepada pengguna.
- Isi khutbah pertama: sapaan jamaah, ajakan takwa, lalu satu gagasan utama yang runtut dengan ayat, hadis, dan satu-dua nukilan qaul ulama yang langsung dijelaskan, contoh nyata yang dekat dengan jamaah, dan ajakan amal yang konkret. Kalimatnya kalimat lisan: pendek, jelas, dan enak didengar.
- Tanpa judul bagian seperti "Pendahuluan" atau "Kesimpulan". Ajakan kepada jamaah ("Marilah kita …") wajar dalam khutbah.
- Panjangnya wajar dibaca 10 sampai 15 menit, kecuali diminta lain."""
}
