package com.penagaya.util

/**
 * Rukun khutbah Jumat (mazhab Syafi'i) yang berbahasa Arab dipasang aplikasi dari teks baku,
 * bukan ditulis AI: hamdalah, syahadat, shalawat, wasiat takwa, ayat, dan doa untuk kaum mukminin.
 * AI cukup menulis penanda {{KHUTBAH PEMBUKA I}} dan seterusnya; isi khutbah berbahasa Indonesia ditulis AI.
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
        {{AYAT 33:56}}
        اَللّٰهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ، وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ، فِي الْعَالَمِينَ إِنَّكَ حَمِيدٌ مَجِيدٌ.
        وَارْضَ اللّٰهُمَّ عَنِ الْخُلَفَاءِ الرَّاشِدِينَ، سَادَاتِنَا أَبِي بَكْرٍ وَعُمَرَ وَعُثْمَانَ وَعَلِيٍّ، وَعَنْ سَائِرِ الصَّحَابَةِ وَالتَّابِعِينَ وَتَابِعِي التَّابِعِينَ لَهُمْ بِإِحْسَانٍ إِلَى يَوْمِ الدِّينِ.
        اَللّٰهُمَّ اغْفِرْ لِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ، وَالْمُسْلِمِينَ وَالْمُسْلِمَاتِ، الْأَحْيَاءِ مِنْهُمْ وَالْأَمْوَاتِ، إِنَّكَ سَمِيعٌ قَرِيبٌ مُجِيبُ الدَّعَوَاتِ.
        اَللّٰهُمَّ ادْفَعْ عَنَّا الْبَلَاءَ وَالْوَبَاءَ وَالزَّلَازِلَ وَالْمِحَنَ، وَسُوءَ الْفِتْنَةِ مَا ظَهَرَ مِنْهَا وَمَا بَطَنَ، عَنْ بَلَدِنَا إِنْدُونِيسِيَّا خَاصَّةً وَعَنْ سَائِرِ بُلْدَانِ الْمُسْلِمِينَ عَامَّةً، يَا رَبَّ الْعَالَمِينَ.
        رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.
        عِبَادَ اللهِ،
        {{AYAT 16:90}}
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

    /** Label dan penanda rukun yang belum ada di naskah. */
    internal fun missingParts(text: String): List<String> = buildList {
        if (!has(text, "KHUTBAH PERTAMA")) add("label KHUTBAH PERTAMA")
        if (!hasTag(text, "PEMBUKA", false)) add("{{KHUTBAH PEMBUKA I}}")
        if (!hasTag(text, "PENUTUP", false)) add("{{KHUTBAH PENUTUP I}}")
        if (!has(text, "KHUTBAH KEDUA")) add("label KHUTBAH KEDUA")
        if (!hasTag(text, "PEMBUKA", true)) add("{{KHUTBAH PEMBUKA II}}")
        if (!hasTag(text, "PENUTUP", true)) add("{{KHUTBAH PENUTUP II}}")
    }

    /** Pengaman terakhir: rukun yang tetap tidak ditulis AI dipasang aplikasi, sehingga khutbah selalu sah dibawakan. */
    internal fun complete(text: String): String {
        if (missingParts(text).isEmpty()) return text
        val secondLabel = Regex("""(?im)^[ \t]*KHUTBAH KEDUA[ \t]*:?[ \t]*$""")
        val at = secondLabel.find(text)
        var first = (if (at == null) text else text.substring(0, at.range.first)).trim()
        var second = if (at == null) "" else text.substring(at.range.last + 1).trim()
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
        if (second.isEmpty() || (TAG.replace(second, "").isBlank())) second = second.ifEmpty { "{{KHUTBAH PEMBUKA II}}" } +
            "\n\nMa'asyiral muslimin rahimakumullah,\n\nMarilah kita tingkatkan ketakwaan kepada Allah Subhanahu wa Ta'ala, dan kita amalkan pesan khutbah tadi dalam kehidupan kita."
        if (!hasTag(second, "PEMBUKA", true)) second = "{{KHUTBAH PEMBUKA II}}\n\n$second"
        if (!hasTag(second, "PENUTUP", true)) second += "\n\n{{KHUTBAH PENUTUP II}}"
        return first.trim() + "\n\nKHUTBAH KEDUA\n\n" + second.trim()
    }

    const val RULE = """KHUTBAH JUMAT (WAJIB diikuti bila diminta khutbah Jumat, atau "khutbah pertama dan kedua"):
- Ini NASKAH KHUTBAH yang dibacakan khatib di mimbar, BUKAN artikel. Jangan memakai struktur artikel (judul bagian seperti "Pendahuluan", "Pendapat Para Ulama", "Kesimpulan"), jangan menulis seperti esai.
- Baris pertama: judul khutbah. Lalu dua bagian berlabel persis: "KHUTBAH PERTAMA" dan "KHUTBAH KEDUA".
- Rukun khutbah (mazhab Syafi'i): hamdalah, shalawat, dan wasiat takwa di kedua khutbah; membaca ayat di salah satunya (letakkan di khutbah pertama); doa untuk kaum mukminin di khutbah kedua. Bagian Arab rukun ini DIPASANG APLIKASI, jadi JANGAN menulis sendiri teks Arab mukadimah, shalawat, atau doa penutup. Tulis penanda pada barisnya sendiri:
  KHUTBAH PERTAMA: {{KHUTBAH PEMBUKA I}} → isi khutbah → {{KHUTBAH PENUTUP I}}
  KHUTBAH KEDUA: {{KHUTBAH PEMBUKA II}} → isi singkat → {{KHUTBAH PENUTUP II}}
- Khutbah pertama: sapaan jamaah ("Ma'asyiral muslimin rahimakumullah," / "Jamaah Jumat yang dirahmati Allah,"), ajakan takwa, lalu satu gagasan utama yang runtut dengan dalil ({{AYAT}}, hadis, dan nukilan qaul ulama sesuai aturan penanda), kalimat lisan yang mudah didengar, contoh nyata, dan ajakan amal. Panjang wajar dibaca 10–15 menit.
- Khutbah kedua: singkat (1–2 paragraf), mengulang inti pesan dan wasiat takwa dalam bahasa Indonesia, lalu penanda penutup kedua (shalawat dan doa).
- Untuk kultum atau ceramah: tetap naskah lisan dengan sapaan jamaah, bukan artikel."""
}
