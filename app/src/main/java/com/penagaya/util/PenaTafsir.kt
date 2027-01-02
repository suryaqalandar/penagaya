package com.penagaya.util

/** Penisbatan dan letak nukilan tafsir. */
object PenaTafsir {
    private const val GELAR = """(?:(?:Imam|Syekh|Syaikh|Syeikh)\s+)?(?:Jal[aā]l\s?udd[iī]n\s+)?"""
    private const val MAHALLI = """[Aa]l-Ma[hḥ]all[iī]y?"""
    private const val SUYUTHI = """[Aa][ls]-Suy[uū][tṭ]h?[iī]y?"""
    private const val SERTA = """\s+(?:dan|lan|saha|kaliyan|sareng|serta|and)\s+"""
    private val BERDUA = Regex("""$GELAR$MAHALLI$SERTA$GELAR$SUYUTHI|$GELAR$SUYUTHI$SERTA$GELAR$MAHALLI|\b(?:Imam|Syekh|Syaikh)\s+(?:[Aa]l-)?Jal[aā]lain\b""")
    // Kalimat tentang penyusun kitabnya memang menyebut keduanya
    private val PENYUSUN = Regex("""(?i)(?:karya|karangan|disusun(?: oleh)?|ditulis(?: oleh)?|anggitanipun|anggitan|dipun serat(?: dening)?|penyusun(?:nya)?|pengarang(?:nya)?)[\s:]+$""")
    private val RUJUKAN = Regex("""\[(\d{1,3})\]\s*:\s*(\d{1,3})""")

    /** Jalaluddin al-Mahalli menulis al-Fatihah serta al-Kahfi sampai an-Nas; Jalaluddin as-Suyuthi menulis al-Baqarah sampai al-Isra'. */
    fun penulisJalalain(surah: Int): String = if (surah in 2..17) "Imam as-Suyuthi" else "Imam al-Mahalli"

    private fun surah(baris: String): Int? = PenaAiSources.AYAT_TAG.find(baris)?.let { PenaAiSources.parseRef(it.groupValues[1])?.surah } ?: RUJUKAN.find(baris)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..114 }

    /** "Imam al-Mahalli dan Imam as-Suyuthi" untuk tafsir satu ayat diganti penulis bagian itu, menurut ayat yang sedang dibahas. */
    internal fun betulkanJalalain(text: String): String {
        if (!BERDUA.containsMatchIn(text)) return text
        val lines = text.lines()
        return lines.indices.joinToString("\n") { i ->
            val l = lines[i]
            BERDUA.replace(l) { m ->
                if (PENYUSUN.containsMatchIn(l.substring(0, m.range.first))) return@replace m.value
                // Rujukan di baris itu sendiri, lalu rujukan kitab sesudah nukilannya, lalu ayat terakhir di atasnya
                val sesudah = lines.drop(i + 1).filter { it.isNotBlank() }.take(4).takeWhile { !PenaAiSources.AYAT_TAG.containsMatchIn(it) }.firstOrNull { "alalain" in it || "alālain" in it }
                val s = surah(l) ?: sesudah?.let(::surah) ?: (i - 1 downTo 0).firstNotNullOfOrNull { surah(lines[it]) }
                if (s != null) penulisJalalain(s) else if (Regex("alain$").containsMatchIn(m.value)) "Imam al-Mahalli dan Imam as-Suyuthi" else m.value
            }
        }
    }

    private val TERJEMAH = Regex("""^(?:Artinya|Tegesipun|Tegese|Hartosna|Meaning)\s*:""")

    /**
     * Baris tempat nukilan [citation] dipasang: tepat sesudah ayat yang ditafsirkannya beserta terjemahnya.
     * Null bila sumbernya bukan tafsir ayat atau ayatnya tidak ada di naskah.
     */
    internal fun sesudahAyat(lines: List<String>, citation: String): Int? {
        val r = Regex(""" atas QS\. .*\[(\d+)\]: (\d+)""").find(citation) ?: return null
        val surah = r.groupValues[1].toInt(); val ayat = r.groupValues[2].toInt()
        val i = lines.indexOfFirst { l -> PenaAiSources.AYAT_TAG.matches(l.trim()) && PenaAiSources.parseRef(PenaAiSources.AYAT_TAG.find(l)!!.groupValues[1])?.let { it.surah == surah && ayat in it.from..it.to } == true }
        if (i < 0) return null
        val next = (i + 1 until lines.size).firstOrNull { lines[it].isNotBlank() } ?: return i + 1
        return if (TERJEMAH.containsMatchIn(lines[next].trim())) next + 1 else i + 1
    }
}
