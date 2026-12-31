package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import org.json.JSONArray
import org.json.JSONObject

/**
 * Penyelesaian naskah lisan (khutbah, kultum), menurut suntingan pemilik atas khutbah bahasa Jawa:
 * nukilan kitab diberi harakat, bait syair ditulis per larik, ayat memakai ejaan imla'i, dan krama Jawa dibaca ulang.
 */
object PenaNaskah {
    private const val HARAKAT = "\u064B-\u0652"
    private val TANDA = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u0640\u06D6-\u06ED]")
    private fun huruf(s: String) = TANDA.replace(s, "").filter { it in '\u0621'..'\u064A' || it == '\u0671' }
    private fun arab(t: String) = t.count { it in '\u0621'..'\u064A' }.let { a -> a > 0 && a * 2 > t.count(Char::isLetter) }
    private fun rujukan(t: String) = t.startsWith("(") && t.endsWith(")") && t.length > 12

    // ---------- Harakat ----------

    /** Baris Arab yang masih gundul atau berharakat sebagian; teks baku khutbah dan ayat tidak termasuk (keduanya dipasang aplikasi). */
    internal fun gundul(text: String): List<String> = PenaAi.withoutSources(text).lines().map { it.trim('\u2060', '\u2063', ' ') }
        .filter { arab(it) && !rujukan(it) && "{{" !in it && it.length in 8..1500 }
        .filter { b -> b.count { it in '\u064B'..'\u0652' } * 100 < b.count { it in '\u0621'..'\u064A' } * 60 }.distinct().take(12)

    /** Harakat dari AI dipasang kata demi kata, hanya bila hurufnya sama persis; kata yang hurufnya berubah tetap seperti di kitab. */
    internal fun pasangHarakat(asli: String, usulan: String): String {
        val a = asli.trim().split(Regex("\\s+")); val b = usulan.trim().split(Regex("\\s+"))
        if (a.size != b.size) return asli
        return a.zip(b).joinToString(" ") { (x, y) ->
            val sah = huruf(x) == huruf(y) && huruf(x).isNotEmpty() && !Regex("[$HARAKAT]{3,}|[\u064E-\u0650]{2,}").containsMatchIn(y)
            if (!sah) x else {
                // Tanda baca mengikuti kitab; dari usulan hanya diambil huruf dan harakatnya
                val depan = x.takeWhile { it !in '\u0621'..'\u064A' && it != '\u0671' }; val belakang = x.takeLastWhile { it !in '\u0621'..'\u0652' && it != '\u0671' }
                depan + y.trim { it !in '\u0621'..'\u0652' && it != '\u0671' && it != '\u0670' } + belakang
            }
        }
    }

    /** Pasangan (baris asli, baris berharakat) untuk nukilan yang masih gundul. */
    internal suspend fun harakat(context: Context, keys: PenaAi.Keys, text: String): List<Pair<String, String>> {
        val baris = gundul(text); if (baris.isEmpty()) return emptyList()
        return try {
            val raw = PenaAi.generate(context, keys, "Beri harakat lengkap pada setiap teks Arab di bawah menurut nahwu dan sharaf yang benar, agar khatib tidak salah baca. " +
                "Jangan mengubah, menambah, atau mengurangi satu huruf pun, tanda baca, maupun jumlah katanya. Kata yang i'rabnya tidak kamu yakini dibiarkan tanpa harakat akhir. " +
                "Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + JSONObject().put("baris", JSONArray(baris)), json = true)
            val hasil = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
            if (hasil.length() != baris.size) emptyList()
            else baris.indices.map { baris[it] to pasangHarakat(baris[it], hasil.optString(it)) }.filter { it.first != it.second }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
    }

    // ---------- Bentuk naskah ----------

    /** Bait syair "sadr ... ajuz" dipecah menjadi dua larik supaya jedanya terbaca. */
    internal fun larik(text: String): String = text.lines().joinToString("\n") { l ->
        val m = Regex("""^(.*?\S)\s*(?:\.{3}|…)\s*(\S.*)$""").find(l)
        if (m == null || !arab(l) || rujukan(l.trim())) return@joinToString l
        val (a, b) = m.destructured; val x = a.split(' ').size; val y = b.split(' ').size
        if (x in 2..9 && y in 2..9 && x <= y * 2 && y <= x * 2) "$a ...\n$b" else l
    }

    /** Rujukan kitab tidak dibacakan khatib: nama kitab sudah disebut di kalimatnya, jilid dan halamannya tetap ada di daftar sumber. */
    internal fun tanpaRujukanKitab(text: String, diSumber: List<String>): String {
        fun kunci(s: String) = s.filter(Char::isLetterOrDigit)
        val ada = diSumber.map(::kunci).filter { it.isNotEmpty() }
        val out = mutableListOf<String>()
        for (l in text.lines()) {
            val t = l.trim('\u2060', '\u2063', ' ')
            if (rujukan(t) && kunci(t) in ada) continue
            out += l
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n")
    }

    // ---------- Krama Jawa ----------

    /** Pelajaran dari suntingan pemilik (31 Desember 2026): kiri yang ditulis AI, kanan yang benar. */
    val PELAJARAN_JAWA = """
        - Judul langsung menyebut pokok bahasannya, tanpa kata pembuka yang tidak bermakna (keliru: "Nyuwun Ngaso Nyiapaken Mental …"; benar: "Nyiapaken Mental lan Amal Sae Wiwit Sasi Rajab Kagem Nyambut Ramadhan").
        - Kata yang sering keliru → yang dipakai: saiki → sakniki; biyen → rumiyin; besuk → benjing; kanggo/kangge → kagem; menawa → menawi; bakal → badhe; wis → sampun; ora → boten; bisa → saged; maneh → malih; dadi → dados; sing → ingkang; bali → wangsul; ngarep-arep → ngajeng-ajeng; bekal → sangu; kemuliaan → kamulyan (imbuhan Jawa ka-an, bukan ke-an); bertaubat → taubat; ngrontokaken noda → ngresikaken kotoran.
        - Untuk jamaah pakai "kersa", bukan "purun". "Dawuhipun" (sabda), bukan "dawahipun" (jatuhnya). "Nggayuh kauripan akhirat", bukan "mimpangaken". "Tameng rohani", bukan "tamer". "Nindakaken ibadah kanthi tekun", bukan "nggilut ngibadah".
        - Terjemah AYAT yang berisi firman Allah kepada hamba-Nya memakai ngoko luhur: "sira" untuk manusia dan "-Ku" untuk Allah, bukan "panjenengan". Contoh: "Satuhune menawa sira padha syukur, temen Gusti Allah bakal nambahi nikmat marang sira, ananging menawa sira mbantah nikmat-Ku, temen siksa-Ku iku abot banget."
        - Terjemah qaul ulama dan syair memakai krama, sama dengan kalimat di sekitarnya, jangan tiba-tiba ngoko.
        - Pujian ditulis utuh: "Allah Subhanahu wa Ta'ala", "Allah Ta'ala". Huruf besar hanya untuk nama dan awal kalimat.
        - Setiap kata harus bermakna di kalimatnya. Dilarang kata yang terulang tanpa arti ("selawe selawe"; maksudnya "winates") dan ungkapan karangan.
        Contoh rasa bahasa yang dikehendaki: "Awit saking takwa menika dados tameng rohani saha sangu ingkang paling utami nalika sowan dhumateng ngarsa dalem Allah Subhanahu wa Ta'ala." "Wekdal gesang ing dunya menika winates, mila saben dinten enggal tansah nggawa paseksi." "Sasi Rajab menika wekdal ingkang paling sae kagem taubat dhumateng Allah, ngresikaken kotoran maksiat, saha nyiapaken raga saha jiwa supados resik nalika mlebet ing sasi Ramadhan."
    """.trimIndent()

    private val KRAMA = listOf(
        "saiki" to "sakniki", "biyen" to "rumiyin", "besuk" to "benjing", "kanggo" to "kagem", "kangge" to "kagem", "menawa" to "menawi", "bakal" to "badhe", "wis" to "sampun",
        "ora" to "boten", "bisa" to "saged", "maneh" to "malih", "dadi" to "dados", "sing" to "ingkang", "ngarep-arep" to "ngajeng-ajeng", "kemuliaan" to "kamulyan", "bertaubat" to "taubat",
        "karana" to "krana", "dawahipun" to "dawuhipun"
    ).map { (a, b) -> Regex("""(?i)(?<![\p{L}-])$a(?![\p{L}-])""") to b }
    private val PUJIAN = listOf(Regex("""\bSubhanahuma\b""") to "Subhanahu", Regex("""(?<=\bAllah )Taala\b|(?<=\bwa )Taala\b""") to "Ta’ala", Regex("""(?i)(?<=\bjamaah )jumah\b""") to "Jumat")
    private val PETIK = Regex("""[“"][^”"\n]*[”"]""")
    private val LABEL = Regex("""^(?:Artinya|Tegesipun|Tegese):""")

    internal fun ngoko(permintaan: String) = Regex("""(?i)\bngoko\b""").containsMatchIn(permintaan)

    /** Kata ngoko atau Indonesia yang masih tertinggal di kalimat krama; petikan langsung dan terjemah ayat (ngoko luhur) tidak disentuh. */
    internal fun rapikanJawa(text: String): String {
        val lines = text.lines(); var sebelum = ""
        return lines.joinToString("\n") { l ->
            val t = l.trim()
            val ayat = LABEL.containsMatchIn(t) && ("{{" in sebelum && "AYAT" in sebelum || sebelum.startsWith("(QS"))
            if (t.isNotEmpty()) sebelum = t
            if (t.isEmpty() || arab(t) || "{{" in t || rujukan(t)) return@joinToString l
            val rapi = PUJIAN.fold(l) { s, (a, b) -> a.replace(s, b) }
            if (ayat) return@joinToString rapi
            val petik = PETIK.findAll(rapi).map { it.range }.toList()
            KRAMA.fold(rapi to petik) { (s, _), (a, b) ->
                val r = PETIK.findAll(s).map { it.range }.toList()
                a.replace(s) { m -> if (r.any { m.range.first in it }) m.value else if (m.value[0].isUpperCase()) b.replaceFirstChar(Char::uppercase) else b } to r
            }.first
        }
    }

    internal class Butir(val teks: String, val jenis: String)

    /** Kalimat berhuruf Latin yang dibaca ulang: judul, isi, serta terjemah ayat dan nukilan. */
    internal fun butirJawa(text: String): List<Butir> {
        val out = mutableListOf<Butir>(); var sebelum = ""
        for (raw in PenaAi.withoutSources(text).lines()) {
            val t = raw.trim(); if (t.isEmpty()) continue
            val lalu = sebelum; sebelum = t
            if (arab(t) || "{{" in t || rujukan(t) || Regex("""(?i)^KHUTBAH (PERTAMA|KEDUA)\W*$""").matches(t) || t.length < 12) continue
            out += Butir(t, if (LABEL.containsMatchIn(t)) if ("AYAT" in lalu || lalu.startsWith("(QS")) "terjemah ayat" else "terjemah nukilan" else if (out.isEmpty() && t.length <= 140 && t.last() !in ".!?") "judul" else "isi")
        }
        return out
    }

    /** Hasil baca ulang satu butir diterima hanya bila isinya masih sama: panjang, nama berejaan ilmiah, dan angkanya. */
    internal fun terimaJawa(lama: String, baru: String): Boolean {
        val b = baru.trim()
        if (b.isEmpty() || '\n' in b || b == lama || b.length * 100 !in lama.length * 60..lama.length * 150) return false
        if (b.any { it in '\u0621'..'\u064A' } != lama.any { it in '\u0621'..'\u064A' } || PenaBahasa.looksIndonesian(b)) return false
        if (LABEL.find(lama)?.value != LABEL.find(b)?.value) return false
        val tetap = Regex("""[\p{L}’'ʿʾ-]*[āīūḥṣḍṭẓĀĪŪḤṢḌṬẒʿʾ][\p{L}’'ʿʾ-]*|\d+""").findAll(lama).map { it.value }.toSet()
        return tetap.all { it in b }
    }

    /** Baca ulang naskah Jawa oleh AI dengan pelajaran di atas; kembali pasangan (lama, baru) yang lolos pemeriksaan. */
    internal suspend fun bacaUlangJawa(context: Context, keys: PenaAi.Keys, text: String): List<Pair<String, String>> {
        val semua = butirJawa(text); if (semua.isEmpty()) return emptyList()
        val bagian = mutableListOf<MutableList<Butir>>(mutableListOf()); var n = 0
        for (b in semua) { if (n > 5000) { bagian += mutableListOf<Butir>(); n = 0 }; bagian.last() += b; n += b.teks.length }
        return kotlinx.coroutines.coroutineScope {
            bagian.map { daftar ->
                async {
                    try {
                        val isi = JSONArray(daftar.map { JSONObject().put("jenis", it.jenis).put("teks", it.teks) })
                        val raw = PenaAi.generate(context, keys, "Kamu penyunting naskah khutbah bahasa Jawa krama alus. Baca ulang setiap butir di bawah: betulkan kata yang salah, tidak bermakna, atau rancu; " +
                            "ngoko dan Indonesia yang tercampur; unggah-ungguh; serta ejaan. Maknanya tetap, jangan menambah atau membuang gagasan, dan butir yang sudah benar disalin apa adanya. " +
                            "Awalan \"Artinya:\", nama orang, dan nama kitab jangan diubah.\nPEDOMAN:\n$PELAJARAN_JAWA\n\n" +
                            "Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + JSONObject().put("butir", isi), json = true)
                        val hasil = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
                        if (hasil.length() != daftar.size) emptyList() else daftar.indices.map { daftar[it].teks to hasil.optString(it).trim() }.filter { terimaJawa(it.first, it.second) }
                    } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
                }
            }.awaitAll().flatten()
        }
    }

    /** Pasang pengganti baris utuh; baris lain tidak tersentuh. */
    internal fun pasang(text: String, ganti: List<Pair<String, String>>): String {
        if (ganti.isEmpty()) return text
        val peta = ganti.toMap()
        return text.lines().joinToString("\n") { l -> val t = l.trim('\u2060', '\u2063', ' '); peta[t]?.let { l.replace(t, it) } ?: l }
    }
}
