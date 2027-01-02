package com.penagaya.util

import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.math.ln
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Daftar folder di dalam Folder Utama, hanya bila folder itu dibagikan ke siapa saja yang memiliki link.
 * Halamannya dibaca tanpa akun dan tanpa kuki; Penagaya tidak masuk ke Google. Halaman ini bukan jalur resmi untuk
 * aplikasi: bila suatu saat berubah, hasilnya [Hasil.Gagal] dan folder tetap bisa dipilih satu per satu di Drive.
 */
object IsiDrive {
    data class Folder(val nama: String, val url: String) { val nomor get() = Regex("^\\s*(\\d+)").find(nama)?.groupValues?.get(1)?.toIntOrNull() }
    sealed interface Hasil {
        /** [nama]: nama Folder Utama-nya sendiri. */
        data class Ada(val folder: List<Folder>, val nama: String = "") : Hasil
        /** Belum dibagikan lewat link. */
        data object Terkunci : Hasil
        data object TidakAda : Hasil
        data object Gagal : Hasil
    }
    /** Satu berkas di dalam folder. [dariNama]: tanggalnya tertulis di nama berkas atau foldernya, bukan tanggal unggahnya. */
    data class Berkas(val id: String, val tanggal: LocalDate?, val dariNama: Boolean = false)
    private const val BATAS = 3_000_000L
    private val klien by lazy { OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).callTimeout(25, TimeUnit.SECONDS).build() }
    /** Pengambil halaman: kode jawaban dan isinya. Diganti di pengujian. */
    internal var ambil: (String) -> Pair<Int, String> = { alamat ->
        klien.newCall(Request.Builder().url(alamat).header("Accept-Language", "en-US").build()).execute().use { j -> (if (j.request.url.host.startsWith("accounts.")) 401 else j.code) to j.peekBody(BATAS).string() }
    }

    fun alamat(url: String): String? {
        val u = Skp.tautanDrive(url)?.takeIf { "/folders/" in it } ?: return null
        return "https://drive.google.com/embeddedfolderview?id=${Skp.kodeTautan(u)}" + Regex("resourcekey=([\\w-]+)").find(u)?.let { "&resourcekey=${it.groupValues[1]}" }.orEmpty()
    }

    suspend fun baca(url: String): Hasil = withContext(Dispatchers.IO) {
        val a = alamat(url) ?: return@withContext Hasil.TidakAda
        try { ambil(a).let { (kode, isi) -> when (kode) { 200 -> Hasil.Ada(urai(isi), judul(isi)); 401, 403 -> Hasil.Terkunci; 404 -> Hasil.TidakAda; else -> Hasil.Gagal } } }
        // Galat jaringan tidak dicatat beserta alamatnya, karena tautan itu membuka folder pengguna
        catch (e: Exception) { Logger.error("Folder Utama tidak terbaca: ${e.javaClass.simpleName}", null, "PenagayaApp-SKP"); Hasil.Gagal }
    }

    /** Semua berkas, apa pun formatnya (PDF, gambar, video, PPT, Google Docs). Folder dilewati. [tahun]: untuk nama yang hanya menyebut bulan. */
    fun berkas(html: String, tahun: Int, hariIni: LocalDate): List<Berkas> = Regex("<a\\b[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>(.*?)(?=<a\\b|$)", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).findAll(html).mapNotNull { m ->
        val u = teks(m.groupValues[1]); if (!Regex("^https://(?:drive|docs)\\.google\\.com/").containsMatchIn(u)) return@mapNotNull null
        val id = Regex("/d/([\\w-]{6,})").find(u)?.groupValues?.get(1) ?: return@mapNotNull null
        fun polos(s: String) = teks(s.replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()
        val n = TanggalBerkas.nama(polos(m.groupValues[2]), tahun); Berkas(id, n ?: TanggalBerkas.diubah(polos(m.groupValues[3]), hariIni), n != null)
    }.distinctBy { it.id }.toList()

    /** Hanya folder; berkas dilewati. Urut menurut nomornya, lalu namanya. */
    fun urai(html: String): List<Folder> = Regex("<a\\b[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).findAll(html).mapNotNull { m ->
        val u = Skp.tautanDrive(teks(m.groupValues[1]))?.takeIf { "/folders/" in it } ?: return@mapNotNull null
        val n = teks(m.groupValues[2].replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()
        if (n.isBlank()) null else Folder(n, u)
    }.distinctBy { Skp.kodeTautan(it.url) }.sortedWith(compareBy({ it.nomor ?: Int.MAX_VALUE }, { it.nama.lowercase() })).toList()

    internal fun judul(html: String) = teks(Regex("<title>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(html)?.groupValues?.get(1).orEmpty()).trim().take(60)

    private fun teks(s: String) = Regex("&(#x?[0-9a-fA-F]+|\\w+);").replace(s) { m ->
        val x = m.groupValues[1]
        when {
            x.startsWith("#") -> (if (x[1] in "xX") x.drop(2).toIntOrNull(16) else x.drop(1).toIntOrNull())?.takeIf { Character.isValidCodePoint(it) }?.let { String(Character.toChars(it)) } ?: m.value
            else -> mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")[x] ?: m.value
        }
    }
}

/** Tanggal kegiatan dari nama berkas bukti dukung. Cara menulisnya tiap orang berbeda: 01-12-26, 01122026, IMG_20261201, 1 Desember 2026, atau hanya bulannya. */
object TanggalBerkas {
    private fun buat(t: Int, b: Int, h: Int): LocalDate? = if (t !in 2000..2100) null else try { LocalDate.of(t, b, h) } catch (_: java.time.DateTimeException) { null }
    private val BULAN = "januari|january|jan|februari|february|pebruari|feb|peb|maret|march|mar|april|apr|mei|may|juni|june|jun|juli|july|jul|agustus|august|agu|ags|agt|aug|september|sept|sep|oktober|october|okt|oct|november|nopember|nov|nop|desember|december|des|dec"
    private val NOMOR = mapOf("ja" to 1, "fe" to 2, "pe" to 2, "ap" to 4, "me" to 5, "ag" to 8, "au" to 8, "se" to 9, "ok" to 10, "oc" to 10, "no" to 11, "de" to 12)
    private fun bulan(s: String): Int = s.lowercase().let { x -> NOMOR[x.take(2)] ?: when { x.startsWith("mar") -> 3; x.startsWith("may") -> 5; x.startsWith("jun") -> 6; else -> 7 } }

    fun nama(nama: String, tahun: Int): LocalDate? {
        val s = nama.replace('_', ' ').replace(Regex("\\s+"), " ")
        NamaPdfEpa.tanggal(s)?.let { return it }
        Regex("(?<!\\d)\\d{8}(?!\\d)").findAll(s).forEach { m -> val x = m.value; (buat(x.take(4).toInt(), x.substring(4, 6).toInt(), x.drop(6).toInt()) ?: buat(x.drop(4).toInt(), x.substring(2, 4).toInt(), x.take(2).toInt()))?.let { return it } }
        Regex("(?<!\\d)(\\d{1,2})[-./ ](\\d{1,2})[-./ ](\\d{2})(?!\\d)").find(s)?.destructured?.let { (h, b, t) -> buat(2000 + t.toInt(), b.toInt(), h.toInt()) }?.let { return it }
        Regex("(?i)(?<![\\p{L}\\d])(?:(\\d{1,2})[-. ]*)?($BULAN)(?!\\p{L})(?:[-., ]*(\\d{4}|\\d{2})(?!\\d))?").findAll(s).forEach { m -> val (h, b, t) = m.destructured
            val y = if (t.isEmpty()) tahun else if (t.length == 2) 2000 + t.toInt() else t.toInt(); buat(y, bulan(b), h.toIntOrNull() ?: 1)?.let { return it } }
        return null
    }
    /** Folder "Triwulan 2", "TW II", atau "Februari 2027": berlaku untuk isinya yang namanya tanpa tanggal. */
    fun folder(nama: String, tahun: Int): LocalDate? = Regex("(?i)\\b(?:triwulan|tri wulan|tw)[ ._-]*(?:ke[ ._-]*)?([1-4]|iv|i{1,3})\\b").find(nama)?.groupValues?.get(1)?.lowercase()?.let { x -> mapOf("i" to 1, "ii" to 2, "iii" to 3, "iv" to 4)[x] ?: x.toInt() }
        ?.let { LocalDate.of(Regex("\\b20\\d{2}\\b").find(nama)?.value?.toInt() ?: tahun, it * 3 - 2, 1) } ?: nama(nama, tahun)
    /** Kolom "Last modified" berbahasa Inggris: 4/13/26, Apr 13, atau jamnya saja bila hari ini. */
    fun diubah(s: String, hariIni: LocalDate): LocalDate? = Regex("(\\d{1,2})/(\\d{1,2})/(\\d{2,4})").find(s)?.destructured?.let { (a, b, t) -> val y = t.toInt().let { if (it < 100) 2000 + it else it }; buat(y, a.toInt(), b.toInt()) ?: buat(y, b.toInt(), a.toInt()) }
        ?: Regex("(?i)\\b([a-z]{3}) (\\d{1,2})\\b").find(s)?.takeIf { Regex("(?i)$BULAN").matches(it.groupValues[1]) }?.let { buat(hariIni.year, bulan(it.groupValues[1]), it.groupValues[2].toInt()) }?.let { if (it > hariIni.plusDays(1)) it.minusYears(1) else it }
        ?: if (Regex("\\d{1,2}[:.]\\d{2}").containsMatchIn(s)) hariIni else null
}

/** Jumlah berkas bukti dukung di satu folder Drive, termasuk di subfoldernya. Cara membacanya sama dengan [IsiDrive]: hanya lewat link, tanpa akun. */
object HitungBukti {
    /** [terbuka] false: foldernya tidak bisa dibuka lewat link. */
    data class Isi(val terbuka: Boolean, val berkas: List<IsiDrive.Berkas>, val dibaca: Long)
    private const val DALAM = 3; private const val HALAMAN = 30

    /** Null bila gagal karena jaringan: hitungan lama lebih baik daripada hitungan separuh. */
    suspend fun hitung(url: String, tahun: Int, hariIni: LocalDate = LocalDate.now()): Isi? = withContext(Dispatchers.IO) {
        val l = mutableListOf<IsiDrive.Berkas>(); var antre = listOf(url to null as LocalDate?); val sudah = mutableSetOf<String>(); var n = 0
        for (tingkat in 1..DALAM) {
            val berikut = mutableListOf<Pair<String, LocalDate?>>()
            for ((u, dari) in antre) {
                val a = IsiDrive.alamat(u) ?: continue; if (!sudah.add(Skp.kodeTautan(u)) || n++ >= HALAMAN) continue
                val (kode, isi) = try { IsiDrive.ambil("$a&hl=en") } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { Logger.error("Isi folder bukti tidak terbaca: ${e.javaClass.simpleName}", null, "PenagayaApp-SKP"); return@withContext null }
                when (kode) {
                    200 -> { l += IsiDrive.berkas(isi, tahun, hariIni).map { if (it.dariNama || dari == null) it else it.copy(tanggal = dari, dariNama = true) }; berikut += IsiDrive.urai(isi).map { it.url to (TanggalBerkas.folder(it.nama, tahun) ?: dari) } }
                    401, 403, 404 -> if (tingkat == 1) return@withContext Isi(false, emptyList(), System.currentTimeMillis())
                    else -> return@withContext null
                }
            }
            antre = berikut
        }
        Isi(true, l.distinctBy { it.id }, System.currentTimeMillis())
    }

    private fun berkas(c: android.content.Context) = java.io.File(c.noBackupFilesDir, "bukti_drive.json")
    fun baca(c: android.content.Context): Map<String, Isi> = try { berkas(c).takeIf { it.exists() }?.readText()?.let { org.json.JSONObject(it) }?.let { o -> o.keys().asSequence().associateWith { k -> o.getJSONObject(k).let { x -> val a = x.getJSONArray("b")
        Isi(x.getBoolean("t"), List(a.length()) { i -> a.getJSONArray(i).let { b -> IsiDrive.Berkas(b.getString(0), b.getString(1).ifBlank { null }?.let(LocalDate::parse), b.getBoolean(2)) } }, x.getLong("w")) } } }.orEmpty() } catch (_: Exception) { emptyMap() }
    fun simpan(c: android.content.Context, x: Map<String, Isi>) { try { if (x.isEmpty()) berkas(c).delete() else berkas(c).writeText(org.json.JSONObject(x.mapValues { (_, i) -> org.json.JSONObject().put("t", i.terbuka).put("w", i.dibaca).put("b", org.json.JSONArray(i.berkas.map { org.json.JSONArray(listOf(it.id, it.tanggal?.toString().orEmpty(), it.dariNama)) })) }).toString()) } catch (e: Exception) { Logger.error("Jumlah berkas bukti tidak tersimpan: ${e.javaClass.simpleName}", null, "PenagayaApp-SKP") } }
}

/**
 * Mencocokkan RHK dengan folder Drive. Kata-katanya didahulukan; sisanya lewat nomor, bila nomor folder pengguna memang
 * mengikuti nomor RHK-nya: terbukti dari pasangan yang sudah yakin, atau folder bernomor sama itu juga yang paling mirip.
 */
object CocokFolder {
    /** [folder] terisi bila yakin. [calon]: yang mirip, untuk dipilih pengguna; bisa kosong. */
    data class Usul(val folder: IsiDrive.Folder?, val calon: List<IsiDrive.Folder>)

    private const val YAKIN = 0.55; private const val SELISIH = 0.1; private const val MIRIP = 0.35
    private val PADANAN = listOf(
        "rencana kerja tahunan" to "rkt", "rencana kerja operasional" to "rko", "monitoring dan evaluasi" to "monev", "monitoring/evaluasi" to "monev", "pemantauan dan evaluasi" to "monev",
        "bimbingan perkawinan" to "bimwin", "calon pengantin" to "catin", "bimbingan remaja usia sekolah" to "brus", "karya tulis ilmiah" to "kti", "kerja sama" to "kerjasama"
    )
    private val BUANG = ("pada di ke bagi kepada untuk dalam melalui dengan yang oleh sesuai secara tentang terhadap dari berdasarkan sebagai guna terkait mengenai antar dan atau serta " +
        "kegiatan pelaksanaan hasil suatu para berbagai setiap folder rhk skp bukti dukung tahun triwulan tw").split(' ').toSet()
    private val PEMBUKA = Regex("ter\\p{L}+nya|terlaksana|tersusun|tercapai|meningkatnya|adanya|jumlah|persentase|me\\p{L}+kan|mendukung|menyusun|membuat|penyusunan|pembuatan")

    internal fun kata(s: String): Set<String> {
        var x = s.lowercase().replace(Regex("^\\s*(?:rhk\\s*)?\\d+\\s*[.)_-]?\\s*"), "").replace(Regex("\\s+"), " ")
        PADANAN.forEach { (a, b) -> x = x.replace(a, b) }
        return x.split(Regex("[^\\p{L}]+")).filter { it.length >= 2 && it !in BUANG && !PEMBUKA.matches(it) }.toSet()
    }
    /** "pelayanan" dan "layanan", "penilaian" dan "penilaiannya". */
    private fun sama(a: String, b: String): Boolean {
        if (a == b) return true
        val (p, q) = if (a.length > b.length) a to b else b to a
        return q.length >= 6 && (p.endsWith(q) || (p.startsWith(q) && p.removePrefix(q) in setOf("nya", "an", "kan", "i")))
    }
    private fun Set<String>.punya(x: String) = any { sama(it, x) }

    /** [pasti]: RHK yang foldernya sudah diketahui dari tautannya; foldernya tidak ditawarkan ke RHK lain, dan nomornya ikut menjadi bukti. */
    fun cocokkan(rhk: List<SkpRhk>, folder: List<IsiDrive.Folder>, pasti: Map<String, IsiDrive.Folder> = emptyMap()): Map<String, Usul> {
        val kf = folder.map { kata(it.nama) }
        val bobot = HashMap<String, Double>()
        // Kata yang ada di banyak folder ("bimbingan") kurang menentukan daripada yang hanya ada di satu folder ("konsultasi")
        fun b(x: String) = bobot.getOrPut(x) { kf.count { it.punya(x) }.let { n -> if (n == 0) 0.6 else ln(1.0 + folder.size / (1.0 + n)) } }
        val skor = rhk.map { r ->
            val kr = kata(r.rhk); val no = Regex("\\d+").find(r.no)?.value?.toIntOrNull()
            kf.mapIndexed { j, k ->
                if (k.isEmpty() || kr.isEmpty()) 0.0 else {
                    val f = k.filter { kr.punya(it) }.sumOf(::b) / k.sumOf(::b); val s = kr.filter { k.punya(it) }.sumOf(::b) / kr.sumOf(::b)
                    0.6 * f + 0.4 * s + if (f > 0 && no != null && folder[j].nomor == no) 0.04 else 0.0
                }
            }
        }
        // Yang paling meyakinkan dipasangkan lebih dulu; foldernya lalu tidak lagi menjadi saingan bagi RHK lain
        val hasil = mutableMapOf<Int, Int>()
        rhk.forEachIndexed { i, r -> pasti[r.kunci]?.let { f -> folder.indexOf(f).takeIf { it >= 0 }?.let { hasil[i] = it } } }
        while (true) {
            val (i, j, _) = skor.indices.filter { it !in hasil }.mapNotNull { i ->
                val urut = folder.indices.filter { it !in hasil.values }.sortedByDescending { skor[i][it] }; val j = urut.firstOrNull() ?: return@mapNotNull null
                val beda = skor[i][j] - (urut.getOrNull(1)?.let { skor[i][it] } ?: 0.0)
                if (skor[i][j] >= YAKIN && beda >= SELISIH) Triple(i, j, skor[i][j] + beda) else null
            }.maxByOrNull { it.third } ?: break
            hasil[i] = j
        }
        fun nomor(i: Int) = Regex("\\d+").find(rhk[i].no)?.value?.toIntOrNull()
        val bernomor = hasil.filter { (i, j) -> nomor(i) != null && folder[j].nomor != null }; val sama = bernomor.count { (i, j) -> nomor(i) == folder[j].nomor }
        val seirama = sama >= 3 && sama * 5 >= bernomor.size * 4
        rhk.indices.filter { it !in hasil }.forEach { i ->
            val no = nomor(i) ?: return@forEach; val j = folder.indices.singleOrNull { folder[it].nomor == no }?.takeIf { it !in hasil.values } ?: return@forEach
            if (seirama || (skor[i][j] >= MIRIP && skor[i][j] >= skor[i].max())) hasil[i] = j
        }
        return rhk.indices.associate { i -> rhk[i].kunci to Usul(hasil[i]?.let { folder[it] }, folder.indices.filter { skor[i][it] >= MIRIP }.sortedByDescending { skor[i][it] }.take(3).map { folder[it] }) }
    }
}
