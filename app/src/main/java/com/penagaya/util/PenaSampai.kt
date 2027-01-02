package com.penagaya.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Catatan naskah yang sudah disampaikan: tema, ayat, tempat, tanggal. Hanya diisi oleh pengguna, tersimpan di HP dan ikut Backup. */
internal object PenaSampai {
    /** [kunci]: kalimat permintaan naskahnya, supaya judul berbahasa Jawa tetap dikenali dari tema berbahasa Indonesia. */
    data class Butir(val id: String, val tema: String, val ayat: String, val tempat: String, val tanggal: Long, val kunci: String = "")

    var daftar by mutableStateOf<List<Butir>>(emptyList()); private set
    private const val MAKS = 500
    private fun prefs(c: Context) = c.getSharedPreferences("pena_sampai", Context.MODE_PRIVATE)
    fun muat(c: Context) { daftar = dariJson(cadangkan(c)) }
    fun simpan(c: Context, b: Butir) = tulis(c, listOf(b) + daftar.filter { it.id != b.id })
    fun hapus(c: Context, id: String) = tulis(c, daftar.filter { it.id != id })
    private fun tulis(c: Context, l: List<Butir>) { daftar = l.sortedByDescending { it.tanggal }.take(MAKS); prefs(c).edit().putString("daftar", keJson(daftar)).apply() }
    fun cadangkan(c: Context): String = prefs(c).getString("daftar", null).orEmpty()
    fun pulihkan(c: Context, isi: String) { if (daftar.isEmpty()) muat(c); dariJson(isi).takeIf { it.isNotEmpty() }?.let { tulis(c, (daftar + it).distinctBy { b -> b.id }) } }
    private fun keJson(l: List<Butir>) = JSONArray(l.map { JSONObject().put("id", it.id).put("tema", it.tema).put("ayat", it.ayat).put("tempat", it.tempat).put("tanggal", it.tanggal).put("kunci", it.kunci) }).toString()
    private fun dariJson(s: String): List<Butir> = try { JSONArray(s.ifBlank { "[]" }).let { a -> List(a.length()) { i -> a.getJSONObject(i).let { Butir(it.getString("id"), it.getString("tema"), it.optString("ayat"), it.getString("tempat"), it.getLong("tanggal"), it.optString("kunci")) } } } } catch (_: Exception) { emptyList() }

    /** Isian awal dari naskah; tempatnya selalu diisi pengguna. */
    fun dari(naskah: String, permintaan: String, hari: LocalDate = LocalDate.now()): Butir {
        val badan = PenaAi.withoutSources(PenaAiSources.expand(naskah)); val b = PenaRevisi.baris(badan)
        val tema = b.firstOrNull()?.takeIf { it.jenis == PenaRevisi.Jenis.JUDUL }?.teks ?: permintaan.take(80)
        return Butir(java.util.UUID.randomUUID().toString(), tema, PenaJadikan.blok(badan).mapNotNull { PenaPeriksa.rujukanAyat(it.rujukan.ifEmpty { it.isi }) }.distinctBy { it.key }.joinToString(", ") { pendek(it) }, "", hari.toEpochDay(), permintaan.take(200))
    }
    private fun pendek(r: PenaAiSources.Ref) = r.label.replace(Regex(""" \[\d+\]"""), "")
    fun tempat(): List<String> = daftar.map { it.tempat }.distinctBy { it.lowercase() }

    // ---------- Pernah disampaikan di sini? ----------

    private val UMUM = setOf("masjid", "mushalla", "mushola", "musholla", "musala", "jami", "jamik", "majelis", "taklim", "desa", "dusun", "kecamatan", "langgar")
    private val BUKAN_TEMA = setOf("khutbah", "kultum", "ceramah", "materi", "naskah", "buatkan", "buat", "tolong", "tentang", "dengan", "untuk", "yang", "dari", "pada", "dalam", "bahasa", "jawa", "indonesia", "krama", "alus", "jumat", "jum'at", "singkat", "panjang", "menit", "judul", "tema", "ayat", "gunakan", "selain", "hari", "tahun", "kita", "ingkang", "saha", "kanthi", "wonten", "kangge", "menika", "menjaga", "njagi", "menyambut", "nyambut", "agar", "supaya", "mengisi", "disertai", "rujukan", "kitab", "ulama", "orang", "hidup", "gesang")
    private fun kata(s: String) = s.lowercase().split(Regex("""[^\p{L}'’]+""")).filter { it.isNotEmpty() }
    private fun tema(s: String) = kata(s).filter { it.length >= 4 && it !in BUKAN_TEMA && it !in UMUM }.toSet()
    private fun ciri(tempat: String) = kata(tempat.replace('-', ' ')).filter { it !in UMUM && it.length >= 3 }.ifEmpty { kata(tempat) }

    /** Catatan terbaru di tempat yang disebut [pesan] dengan tema yang sama; null bila tempat atau temanya tidak disebut. */
    fun pernah(pesan: String): Butir? {
        if (daftar.isEmpty() || PenaAi.guessMode(pesan) !in setOf(PenaAi.Mode.KHUTBAH, PenaAi.Mode.KULTUM, PenaAi.Mode.ARTIKEL) || dihindari(pesan).isNotEmpty()) return null
        val p = kata(pesan.replace('-', ' ')).toSet()
        return daftar.sortedByDescending { it.tanggal }.firstOrNull { b ->
            val t = ciri(b.tempat); if (t.isEmpty() || !p.containsAll(t)) return@firstOrNull false
            val minta = tema(pesan) - t.toSet(); (tema(b.tema) + tema(b.kunci) - t.toSet()).any { it in minta }
        }
    }
    fun ayatLain(pesan: String, b: Butir) = if (b.ayat.isEmpty()) "$pesan. Gunakan ayat lain dari yang biasa dipakai untuk tema ini." else pesan.trim().trimEnd('.') + ". Gunakan ayat selain ${b.ayat}."

    /** Ayat yang diminta tidak dipakai: "selain QS. Ibrahim: 7, QS. Al-Hasyr: 18". */
    fun dihindari(pesan: String): Set<String> = Regex("""(?i)\b(?:ayat|ayat utama) selain (.+)$""").find(pesan.replace('\n', ' '))?.groupValues?.get(1)?.split(Regex("""(?i)(?=\bQ\.?S\.?\s)"""))?.mapNotNull { PenaPeriksa.rujukanAyat(it)?.key }?.toSet().orEmpty()
}
