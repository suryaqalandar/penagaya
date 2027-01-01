package com.penagaya.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kata yang dikoreksi pengguna dan diminta diingat. Tersimpan di HP, ikut Backup, dan dipakai di semua naskah berbahasa sama:
 * disebut di perintah AI, lalu dipastikan lagi oleh aplikasi sesudah naskahnya jadi.
 */
object PenaKoreksi {
    /** [selalu]: aplikasi memastikan katanya diganti. Selain itu hanya pertimbangan bagi AI, dengan [contoh] kalimat tempat koreksinya terjadi. */
    data class Butir(val lama: String, val baru: String, val jawa: Boolean, val selalu: Boolean = true, val contoh: String = "")

    var daftar by mutableStateOf<List<Butir>>(emptyList()); private set
    private const val MAKS = 200
    private fun prefs(c: Context) = c.getSharedPreferences("pena_koreksi", Context.MODE_PRIVATE)

    fun muat(c: Context) { daftar = dariJson(cadangkan(c)) }
    fun ingat(c: Context, b: List<Butir>) = simpan(c, (b.filter(::sah) + daftar).distinctBy { it.lama.lowercase() to it.jawa }.take(MAKS))
    fun hapus(c: Context, b: Butir) = simpan(c, daftar - b)
    private fun simpan(c: Context, l: List<Butir>) { daftar = l; prefs(c).edit().putString("daftar", keJson(l)).apply() }

    fun cadangkan(c: Context): String = prefs(c).getString("daftar", null).orEmpty()
    fun pulihkan(c: Context, isi: String) { if (daftar.isEmpty()) muat(c); dariJson(isi).takeIf { it.isNotEmpty() }?.let { simpan(c, (daftar + it).distinctBy { b -> b.lama.lowercase() to b.jawa }.take(MAKS)) } }
    private fun keJson(l: List<Butir>) = JSONArray(l.map { JSONObject().put("lama", it.lama).put("baru", it.baru).put("jawa", it.jawa).put("selalu", it.selalu).put("contoh", it.contoh) }).toString()
    private fun dariJson(s: String): List<Butir> = try { JSONArray(s.ifBlank { "[]" }).let { a -> List(a.length()) { i -> a.getJSONObject(i).let { Butir(it.optString("lama"), it.optString("baru"), it.optBoolean("jawa"), it.optBoolean("selalu", true), it.optString("contoh")) } } }.filter(::sah) } catch (_: Exception) { emptyList() }

    private val KATA = Regex("""[\p{L}’'-]+(?: [\p{L}’'-]+){0,3}""")
    private fun arab(s: String) = s.any { it in '\u0600'..'\u06FF' }
    /** Nama Allah dan Nabi tidak bisa dijadikan kata yang diganti. */
    fun sah(b: Butir) = KATA.matches(b.lama) && KATA.matches(b.baru) && b.lama.length in 2..40 && b.baru.length in 2..60 && !arab(b.lama + b.baru) && !b.lama.equals(b.baru, true) && !Regex("""(?i)\b(?:Allah|Gusti|Pangeran|Rasulullah|Nabi|Muhammad)\b""").containsMatchIn(b.lama)

    // ---------- Mengenali permintaan "ganti kata A dengan B" ----------

    private const val W = """["“”'‘’]?([\p{L}’'-]+(?: [\p{L}’'-]+){0,3}?)["“”'‘’]?"""
    private const val SOPAN = """^(?:tolong |mohon |coba )?"""
    private const val K = """(?:kata |istilah |tembung )?"""
    private val POLA = listOf(
        Regex("""(?i)$SOPAN$K$W (?:di)?(?:ganti|ubah)(?:kan|en)?(?: dengan| menjadi| jadi| ke| sama| nganggo)? $K$W$"""),
        Regex("""(?i)$SOPAN(?:ganti|ubah)(?:kan)? $K$W (?:dengan|menjadi|jadi|ke|sama) $K$W$"""),
        Regex("""(?i)${SOPAN}jangan (?:pakai|memakai|gunakan) $K$W,? (?:pakai|ganti|gunakan|tapi|tetapi)(?: dengan)? $K$W$"""),
        Regex("""(?i)$SOPAN$K$W (?:→|->|=>) $W$""")
    )
    private val BUKAN_KATA = Regex("""(?i)^(?:tema\w*|judul\w*|ayat\w*|dalil\w*|bahasa\w*|paragraf\w*|kalimat\w*|isi\w*|naskah\w*|khutbah\w*|kultum\w*|ceramah\w*|pembuka\w*|penutup\w*|doa\w*|semua\w*|itu|ini|yang|bagian\w*|nukilan\w*|hadi[st]s?\w*|sumber\w*|rujukan\w*|terjemah\w*)\b""")
    private val BUKAN_GANTI = Regex("""(?i)^(?:yang|lebih|bahasa|lain\w*|semua|tema|ayat|dalil)\b""")

    /** Pasangan (kata lama, kata baru) bila SELURUH pesannya berupa permintaan mengganti kata; selain itu null. */
    fun dari(pesan: String): List<Pair<String, String>>? {
        val bagian = pesan.trim().trimEnd('.', '!', ' ').split(Regex("""\s*[\n;,]\s*""")).map { it.trim().trimEnd('.', '!').replace(Regex("""\s+"""), " ") }.filter { it.isNotEmpty() }
        if (bagian.isEmpty() || bagian.size > 20) return null
        // "jangan pakai A, pakai B" memuat koma, jadi dicoba utuh lebih dulu
        satu(pesan.trim().trimEnd('.', '!').replace(Regex("""\s+"""), " "))?.let { return listOf(it) }
        return bagian.map { satu(it) ?: return null }
    }
    private fun satu(s: String): Pair<String, String>? = POLA.firstNotNullOfOrNull { p -> p.find(s)?.let { it.groupValues[1].trim() to it.groupValues[2].trim() } }
        ?.takeIf { (a, b) -> !BUKAN_KATA.containsMatchIn(a) && !BUKAN_GANTI.containsMatchIn(b) && sah(Butir(a, b, false)) }

    // ---------- Pemakaian ----------

    private fun aturan(l: List<Pair<String, String>>) = l.map { (a, b) -> Regex("(?i)(?<![\\p{L}’'-])" + Regex.escape(a) + "(?![\\p{L}’'-])") to b }

    /** Ganti kata di kalimat naskah; teks Arab, ayat, rujukan, dan petikan langsung tidak disentuh. */
    fun ganti(naskah: String, l: List<Pair<String, String>>): String = if (l.isEmpty()) naskah else PenaNaskah.gantiProsa(naskah, aturan(l))

    fun jawa(teks: String): Boolean = PenaNaskah.latin(teks).let { it.split(Regex("\\s+")).size >= 25 && PenaUji.inLanguage(it, PenaBahasa.JAWA) }

    fun terapkan(naskah: String): String {
        if (daftar.isEmpty()) return naskah
        val jawa = jawa(naskah); val l = daftar.filter { it.jawa == jawa && it.selalu }
        if (l.isEmpty() || !jawa && !PenaUji.inLanguage(PenaNaskah.latin(naskah), PenaBahasa.ID)) return naskah
        return ganti(naskah, l.map { it.lama to it.baru })
    }

    /** Tambahan perintah untuk AI; kosong bila belum ada koreksi. */
    fun perintah(): String = listOf(perintahSelalu(), pertimbangan()).filter { it.isNotEmpty() }.joinToString("\n\n")

    private fun perintahSelalu(): String = daftar.filter { it.selalu }.let { d -> if (d.isEmpty()) "" else buildString {
        append("KATA YANG DIKOREKSI PENGGUNA. Jangan memakai kata di kiri; pakai yang di kanan, dengan imbuhan yang sesuai:")
        d.groupBy { it.jawa }.forEach { (j, l) -> append("\n- Dalam tulisan bahasa ").append(if (j) "Jawa" else "Indonesia").append(": ").append(l.take(80).joinToString("; ") { "${it.lama} → ${it.baru}" }).append(".") }
    } }

    /** Koreksi yang bergantung pada kalimatnya. [jawa] null berarti kedua bahasa. */
    fun pertimbangan(jawa: Boolean? = null): String = daftar.filter { !it.selalu && (jawa == null || it.jawa == jawa) }.let { d -> if (d.isEmpty()) "" else buildString {
        append("KOREKSI PENGGUNA YANG BERGANTUNG PADA KALIMATNYA. Ini pertimbangan, bukan aturan umum: pakai hanya bila makna, ragam bahasa, dan susunan kalimatmu sama dengan contohnya. Bila kata lamanya sudah tepat di kalimatmu, biarkan.")
        d.take(40).forEach { b -> append("\n- Bahasa ").append(if (b.jawa) "Jawa" else "Indonesia").append(": ").append(b.lama).append(" → ").append(b.baru); if (b.contoh.isNotEmpty()) append(", seperti di kalimat \"").append(b.contoh.replace('"', '\'')).append("\"") }
    } }
}
