package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import org.json.JSONArray
import org.json.JSONObject

/**
 * Permintaan lanjutan untuk membetulkan naskah yang sudah ditulis di obrolan yang sama.
 * Naskahnya dibagi per baris dan AI hanya boleh mengirim baris yang berubah. Teks Arab, ayat, dan rujukan terkunci;
 * tidak ada pencarian sumber, jadi tidak mungkin muncul khutbah atau referensi baru.
 */
internal object PenaRevisi {
    enum class Niat { YA, TIDAK, RAGU }

    private val SUNTING = Regex("""(?i)\b(?:(?:di)?(?:betulkan|benarkan|benahi|perbaiki|koreksi|ralat|revisi|ubah|ganti|rapikan|sederhanakan|permudah|persingkat|perpendek|ringkas(?:kan)?|hapus|hilangkan|buang|sunting|edit|luruskan|haluskan)|perbaikan|membetulkan|memperbaiki|mengganti|benakna|dandani|leresaken|betulin|benerin|gantikan)\b""")
    private val KELUHAN = Regex("""(?i)\b(?:salah|keliru|kurang (?:tepat|pas|enak|jelas)|tidak (?:tepat|pas|jelas|saya mengerti|dimengerti|dipahami|saya pahami|mudah)|tak (?:saya mengerti|dimengerti)|sulit (?:dimengerti|dipahami|saya mengerti)|susah (?:dimengerti|dipahami)|(?:terlalu|kurang) (?:panjang|pendek|kaku|berat|sulit|rumit|formal|halus)|lebih (?:mudah|sederhana|singkat|pendek|halus|santun|jelas)|jangan (?:pakai|memakai|gunakan))\b""")
    /** Meminta tulisan lain, atau bahan baru yang memang perlu dicari di kitab. */
    private val BARU = Regex("""(?i)^\s*(?:tolong\s+|mohon\s+|coba\s+)?(?:buat(?:kan)?|tulis(?:kan)?|susun(?:kan)?|carikan|cari)\b|\b(?:tambah(?:kan|i)?|carikan|sertakan)\b[^.\n]{0,40}\b(?:dalil|ayat|hadi[st]s?|qaul|nukilan|rujukan|referensi|sumber|kitab)\b|\b(?:jadi(?:kan)?|menjadi|ke dalam bentuk)\s+(?:kultum|artikel|khutbah|ceramah|poin|ringkasan)\b|\bterjemahkan\b|\btema (?:baru|lain)\b|\btopik (?:baru|lain)\b""")
    private val TANYA = Regex("""(?i)^\s*(?:apa|apakah|bagaimana|bolehkah|mengapa|kenapa|siapa|berapa|kapan|di ?mana|jelaskan|sebutkan)\b|\bhukum(?:nya)?\b""")
    private val BASA_BASI = Regex("""(?i)^\W*(?:terima ?kasih|makasih|matur ?nuwun|suwun|ok(?:e|ay)?|baik|siap|mantap|bagus|sip|alhamdulillah|ya|iya)\W*(?:pena ai|banyak|sekali|kak|min)?\W*$""")

    /** Apakah [pesan] meminta naskah sebelumnya dibetulkan? */
    fun niat(pesan: String): Niat {
        val p = pesan.trim()
        if (p.isEmpty() || BASA_BASI.matches(p) || BARU.containsMatchIn(p)) return Niat.TIDAK
        // Teks panjang yang ditempel di pesan ini = teks lain yang hendak dirapikan, bukan naskah sebelumnya
        if (p.length > 1500 || p.lines().any { it.length > 500 }) return Niat.TIDAK
        val tanya = TANYA.containsMatchIn(p)
        if (SUNTING.containsMatchIn(p)) return if (tanya && '?' in p) Niat.TIDAK else Niat.YA
        if (tanya) return Niat.TIDAK
        return if (KELUHAN.containsMatchIn(p)) Niat.YA else Niat.RAGU
    }

    /** Naskah yang dimaksud: jawaban terakhir, atau yang terakhir berjenis khutbah/kultum bila pesannya menyebut itu. */
    fun naskah(thread: List<PenaAi.Message>, pesan: String): String? {
        val jawaban = thread.filter { it.role == "model" && PenaAi.withoutSources(it.text).length >= 200 }.map { it.text }
        val lisan = Regex("""(?i)\b(?:khutbah|kultum|ceramah|naskah)\b""").containsMatchIn(pesan)
        return (if (lisan) jawaban.lastOrNull { com.penagaya.ui.isPulpitText(it) } else null) ?: jawaban.lastOrNull()
    }

    /** Pesan yang tidak jelas ("bahasanya kok begitu") ditanyakan ke AI, hanya bila jawaban sebelumnya memang sebuah naskah. */
    suspend fun diminta(context: Context, keys: PenaAi.Keys, pesan: String, naskah: String): Boolean = when (niat(pesan)) {
        Niat.YA -> true
        Niat.TIDAK -> false
        Niat.RAGU -> naskah.length >= 1200 && pesan.length <= 400 && try {
            val raw = PenaAi.generate(context, keys, "Pengguna baru saja menerima sebuah tulisan (awalnya: \"${PenaAi.withoutSources(naskah).take(300)}\"), lalu mengirim pesan ini: \"$pesan\". " +
                "Apakah pesan itu meminta tulisan yang SAMA dibetulkan atau diubah (bukan bertanya, bukan meminta tulisan lain, bukan meminta dalil baru)? Balas HANYA JSON {\"revisi\": true} atau {\"revisi\": false}.", json = true)
            JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).optBoolean("revisi")
        } catch (e: CancellationException) { throw e } catch (_: Exception) { false }
    }

    // ---------- Naskah per baris ----------

    enum class Jenis { JUDUL, ISI, TERJEMAH, ARAB, RUJUKAN, LABEL }
    class Baris(val no: Int, val letak: Int, val teks: String, val jenis: Jenis) { val terkunci get() = jenis == Jenis.ARAB || jenis == Jenis.RUJUKAN || jenis == Jenis.LABEL }

    private val AWALAN = Regex("""^(?:Artinya|Tegesipun|Tegese|Meaning|Hartosna|Maksudnya):""")
    private fun arab(t: String) = t.count { it in '\u0621'..'\u064A' } * 2 > t.count(Char::isLetter)
    private fun bersih(t: String) = t.trim('\u2060', '\u2063', ' ', '\t')

    fun baris(badan: String): List<Baris> {
        val out = mutableListOf<Baris>()
        badan.lines().forEachIndexed { i, l ->
            val t = bersih(l); if (t.isEmpty()) return@forEachIndexed
            val j = when {
                "{{" in t || arab(t) && !AWALAN.containsMatchIn(t) && !(t.startsWith("(") && t.endsWith(")")) -> Jenis.ARAB
                t.startsWith("(") && t.endsWith(")") && t.length > 8 -> Jenis.RUJUKAN
                Regex("""(?i)^KHUTBAH (?:PERTAMA|KEDUA)\W*$""").matches(t) -> Jenis.LABEL
                AWALAN.containsMatchIn(t) -> Jenis.TERJEMAH
                out.isEmpty() && t.length <= 140 && t.last() !in ".!?:" -> Jenis.JUDUL
                else -> Jenis.ISI
            }
            out += Baris(out.size + 1, i, t, j)
        }
        return out
    }

    private val DALIL_BARU = Regex("""(?i)\(?\bQ\.?S\.?\b|\bHR\.|\bjuz\s+\d|\bhlm\.|https?://""")

    /** Perubahan satu baris yang aman: tidak menyelipkan teks Arab, ayat, hadis, atau rujukan yang sebelumnya tidak ada. */
    fun terima(b: Baris, baru: String, pesan: String): Boolean {
        val n = baru.trim()
        if (n.isEmpty() || n == b.teks || '\n' in n || "{{" in n || PenaAi.SOURCES_HEADER in n || PenaAiPiss.bannedLatin(n)) return false
        if (b.jenis == Jenis.ARAB) {
            // Teks Arab hanya boleh berganti harakat, atau berganti kata yang ditulis pengguna sendiri di pesannya
            if ("{{" in b.teks) return false
            val dari = huruf(pesan).split(' ').toSet(); val lama = huruf(b.teks).split(' ').toSet()
            return arab(n) && huruf(n).split(' ').all { it in lama || it in dari }
        }
        if (b.terkunci) return false
        if (AWALAN.find(b.teks)?.value != AWALAN.find(n)?.value) return false
        if (DALIL_BARU.findAll(n).map { it.value.lowercase() }.any { it !in b.teks.lowercase() }) return false
        val arabBaru = Regex("[\u0621-\u0652]+").findAll(n).map { it.value }.filter { it !in b.teks && it !in pesan }
        return arabBaru.none() && n.length <= b.teks.length * 3 + 300
    }
    private fun huruf(t: String) = t.replace(Regex("[\u0610-\u061A\u064B-\u065F\u0670\u0640\u06D6-\u06ED]"), "").replace(Regex("[^\u0621-\u064A\u0671]+"), " ").trim()

    class Usul(val ubah: Map<Int, String> = emptyMap(), val hapus: Set<Int> = emptySet(), val sisip: Map<Int, String> = emptyMap())

    /** Baris yang tidak disebut di [u] tetap sama persis. */
    fun pasang(badan: String, u: Usul, pesan: String): String {
        val daftar = baris(badan); val perNo = daftar.associateBy { it.no }
        val hapus = u.hapus.mapNotNull { perNo[it] }.filter { it.jenis == Jenis.ISI || it.jenis == Jenis.ARAB }.toMutableSet()
        // Nukilan dihapus utuh bersama rujukan dan terjemahnya; rukun khutbah berbahasa Arab (tanpa terjemah) tidak bisa dihapus
        for (b in hapus.filter { it.jenis == Jenis.ARAB }) {
            val ekor = daftar.drop(b.no).takeWhile { it.jenis == Jenis.RUJUKAN || it.jenis == Jenis.TERJEMAH }
            if (ekor.none { it.jenis == Jenis.TERJEMAH }) hapus -= b else hapus += ekor
        }
        if (hapus.count { it.jenis == Jenis.ISI } >= daftar.count { it.jenis == Jenis.ISI }) hapus.clear()
        val buang = hapus.map { it.letak }.toSet()
        val ganti = u.ubah.mapNotNull { (n, t) -> perNo[n]?.takeIf { it !in hapus && terima(it, t, pesan) }?.let { it.letak to t.trim() } }.toMap()
        val sisip = u.sisip.mapNotNull { (n, t) -> perNo[n]?.takeIf { terima(Baris(0, 0, "", Jenis.ISI), t, pesan) }?.let { it.letak to t.trim() } }.toMap()
        val asal = badan.lines(); val out = mutableListOf<String>()
        asal.forEachIndexed { i, l ->
            if (i !in buang) out += ganti[i]?.let { l.replace(bersih(l), it) } ?: l
            sisip[i]?.let { out += ""; out += it }
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun parse(raw: String): Usul {
        val o = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1))
        fun peta(k: String, n: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.associate { it.optInt(n) to it.optString("teks") } }.orEmpty()
        return Usul(peta("ubah", "no"), o.optJSONArray("hapus")?.let { a -> (0 until a.length()).map { a.optInt(it) }.toSet() }.orEmpty(), peta("sisip", "sesudah"))
    }

    private suspend fun usul(context: Context, keys: PenaAi.Keys, pesan: String, sebelumnya: List<String>, judul: String, bagian: List<Baris>, jawa: Boolean, ulang: Boolean): Usul {
        val isi = JSONArray(bagian.map { JSONObject().put("no", it.no).put("jenis", if (it.terkunci) "terkunci" else it.jenis.name.lowercase()).put("teks", if (it.jenis == Jenis.ARAB && it.teks.length > 160) it.teks.take(160) + "…" else it.teks) })
        val prompt = buildString {
            append("Kamu menyunting naskah yang SUDAH ADA sesuai permintaan penggunanya. JANGAN menulis naskah baru, jangan mengganti tema, dan jangan menambah ayat, hadis, nukilan, atau rujukan.\n")
            append("Ubah hanya baris yang perlu berubah menurut permintaan. Bila permintaannya berlaku umum (misalnya bahasanya sulit dimengerti, ada kata yang salah), periksa SEMUA baris dan betulkan setiap baris yang bermasalah, bukan hanya contoh yang disebut pengguna. ")
            append("Makna dan bahasa naskah tetap, kecuali diminta lain. Baris berjenis \"terkunci\" (teks Arab, ayat, rujukan, label) jangan diubah kecuali permintaannya memang tentang harakat atau tulisan Arab itu. Awalan seperti \"Tegesipun:\" dan \"Artinya:\" dipertahankan. Setiap teks satu baris.\n")
            if (jawa) append("\nPEDOMAN BAHASA JAWA:\n").append(PenaNaskah.JAWA_GAMPANG).append("\n").append(PenaNaskah.PELAJARAN_JAWA).append("\n")
            if (ulang) append("\nPercobaan sebelumnya tidak mengubah apa pun. Cari baris yang dimaksud pengguna dan betulkan.\n")
            append("\nBalas HANYA JSON {\"ubah\": [{\"no\": 3, \"teks\": \"baris lengkap yang baru\"}], \"hapus\": [5], \"sisip\": [{\"sesudah\": 7, \"teks\": \"…\"}]}. Kosongkan yang tidak perlu.\n\n")
            append(JSONObject().put("permintaan", pesan).put("permintaanSebelumnya", JSONArray(sebelumnya)).put("judul", judul).put("naskah", isi))
        }
        return parse(PenaAi.generate(context, keys, prompt, json = true, task = PenaAi.Task.ANSWER))
    }

    private val SOAL_BAHASA = Regex("""(?i)\b(?:bahasa\w*|kata\w*|istilah\w*|mengerti|dimengerti|dipahami|paham\w*|sulit|susah|mudah|gampang|sederhana\w*|krama|kosakata)\b""")

    /** Naskah yang sudah dibetulkan, lengkap dengan daftar sumbernya semula; null bila tidak ada yang berubah. */
    suspend fun kerjakan(context: Context, keys: PenaAi.Keys, thread: List<PenaAi.Message>, naskah: String, onStage: (String) -> Unit): String? {
        val pesan = thread.last().text; val badan = PenaAi.withoutSources(naskah); val sumber = naskah.removePrefix(badan)
        val semua = baris(badan); if (semua.none { !it.terkunci }) return null
        val latin = semua.filter { !it.terkunci }.joinToString("\n") { it.teks }
        val jawa = PenaUji.inLanguage(latin, PenaBahasa.JAWA) && latin.split(Regex("\\s+")).size >= 25
        val sebelumnya = thread.dropLast(1).filter { it.role == "user" }.map { it.text.take(300) }.takeLast(4)
        onStage("Membetulkan naskah…")
        // Naskah panjang dibagi supaya setiap baris sungguh-sungguh dibaca
        val bagian = mutableListOf(mutableListOf<Baris>()); var n = 0
        for (b in semua) { if (n > 6000 && !b.terkunci) { bagian += mutableListOf<Baris>(); n = 0 }; bagian.last() += b; n += if (b.jenis == Jenis.ARAB) minOf(160, b.teks.length) else b.teks.length }
        var hasil = badan; var galat: Exception? = null
        for (coba in 0..1) {
            val u = kotlinx.coroutines.coroutineScope {
                bagian.map { g -> async { try { usul(context, keys, pesan, sebelumnya, semua.first().teks, g, jawa, coba > 0) } catch (e: CancellationException) { throw e } catch (e: Exception) { galat = e; Usul() } } }.awaitAll()
            }
            hasil = pasang(badan, Usul(u.flatMap { it.ubah.entries }.associate { it.key to it.value }, u.flatMap { it.hapus }.toSet(), u.flatMap { it.sisip.entries }.associate { it.key to it.value }), pesan)
            if (hasil != badan) break
        }
        if (jawa && !PenaNaskah.ngoko(pesan + " " + sebelumnya.joinToString(" ")) && SOAL_BAHASA.containsMatchIn(pesan)) {
            onStage("Mengganti kata yang sulit…")
            hasil = PenaNaskah.rapikanJawa(hasil)
            hasil = PenaNaskah.gantiSulit(hasil, PenaNaskah.kataSulit(context, keys, hasil))
        }
        if (hasil == badan) { galat?.let { throw it }; return null }
        return hasil + (if (sumber.isBlank()) "" else "\n\n" + sumber.trimStart())
    }

    const val TIDAK_BERUBAH = "Naskahnya belum saya ubah karena bagian yang dimaksud belum ketemu. Sebutkan kata atau kalimat yang ingin dibetulkan, nanti hanya bagian itu yang saya ganti."
}
