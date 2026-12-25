package com.penagaya.util

import android.content.Context
import com.penagaya.data.database.PenagayaDatabase
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ln

data class SkpAktivitas(val nama: String, val uraian: String, val tanggal: LocalDate)

/** Sekumpulan aktivitas sejenis, mis. "Bimbingan Majelis Taklim" di beberapa tempat. [nama]: nama lengkap dan jumlahnya. */
data class SkpJenis(val kunci: String, val judul: String, val nama: List<Pair<String, Int>>, val jumlah: Int, val terakhir: LocalDate, val contohUraian: String)

/** Kemajuan satu RHK di periode berjalan, dihitung dari aktivitas yang dicatat. */
data class SkpMaju(val rhk: SkpRhk, val target: Double, val ada: Int) { val kurang get() = (target - ada).coerceAtLeast(0.0) }

/**
 * Pasangan aktivitas ke RHK yang sudah dipastikan pengguna. Kunci "g:" untuk sejenis, "n:" untuk satu nama saja (mengalahkan "g:").
 * Nilainya [SkpRhk.kunci], atau [BUKAN] bila memang bukan bagian SKP. Yang belum dipastikan tidak pernah ikut dihitung.
 */
typealias SkpPasangan = Map<String, String>

object SkpCocok {
    const val BUKAN = "-"
    private val AWALAN = setOf("melaksanakan", "melakukan", "mengikuti", "menghadiri", "memberikan", "mengisi", "menjadi", "kegiatan", "pelaksanaan", "giat")
    private val SAMBUNG = setOf("dan", "atau", "di", "ke", "pada", "dengan", "untuk", "dari", "yang", "oleh", "serta", "kepada", "secara", "dalam", "sebagai", "terkait", "tentang")

    fun kataNama(s: String): List<String> = s.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotBlank() }
    fun kunciNama(s: String) = "n:" + kataNama(s).joinToString(" ")
    fun kunciJenis(s: String): String {
        val k = kataNama(s).filter { it !in SAMBUNG }
        return "g:" + k.dropWhile { it in AWALAN }.ifEmpty { k }.take(3).joinToString(" ")
    }

    /** Akar kata seadanya, cukup supaya "melaksanakan" bertemu "terlaksananya". */
    internal fun akar(s: String): String {
        var x = s
        for (b in listOf("nya", "kan", "an")) if (x.endsWith(b) && x.length - b.length >= 4) { x = x.removeSuffix(b) }
        for (a in listOf("peny", "peng", "pem", "pen", "per", "meny", "meng", "mem", "men", "ter", "ber", "me", "pe", "di")) if (x.startsWith(a) && x.length - a.length >= 4) return x.removePrefix(a)
        return x
    }
    private fun akarSemua(s: String) = kataNama(s).filter { it.length > 3 && it !in SAMBUNG }.map(::akar).toSet()

    fun jenis(l: List<SkpAktivitas>): List<SkpJenis> = l.groupBy { kunciJenis(it.nama) }.map { (k, a) ->
        val nama = a.groupBy { kunciNama(it.nama) }.map { (_, x) -> x.last().nama.trim() to x.size }.sortedByDescending { it.second }
        val judul = if (nama.size == 1) nama[0].first else k.removePrefix("g:").split(" ").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
        SkpJenis(k, judul, nama, a.size, a.maxOf { it.tanggal }, a.takeLast(5).joinToString(" ") { it.uraian })
    }.sortedByDescending { it.jumlah }

    fun rhkUntuk(p: SkpPasangan, nama: String): String? = p[kunciNama(nama)] ?: p[kunciJenis(nama)]

    /** Usulan RHK dari kemiripan kata. Kata yang ada di hampir semua RHK ("bimbingan", "kelompok") hampir tidak berpengaruh. Null bila tidak cukup yakin. */
    fun usul(j: SkpJenis, rhk: List<SkpRhk>): SkpRhk? {
        if (rhk.isEmpty()) return null
        val kata = rhk.map { akarSemua(it.rhk + " " + it.aksi) }
        fun bobot(k: String) = ln((rhk.size + 1.0) / kata.count { k in it }.coerceAtLeast(1))
        val nama = akarSemua(j.nama.joinToString(" ") { it.first }); val uraian = akarSemua(j.contohUraian) - nama
        val nilai = kata.map { w -> nama.filter { it in w }.sumOf { bobot(it) } * 2 + uraian.filter { it in w }.sumOf { bobot(it) } }
        val urut = nilai.indices.sortedByDescending { nilai[it] }
        val satu = nilai[urut[0]]; val dua = urut.getOrNull(1)?.let { nilai[it] } ?: 0.0
        return if (satu >= 1.2 && satu >= dua * 1.25) rhk[urut[0]] else null
    }

    /** Aktivitas milik satu RHK dalam satu periode. */
    fun milik(l: List<SkpAktivitas>, p: SkpPasangan, r: SkpRhk, a: LocalDate, z: LocalDate): List<SkpAktivitas> = l.filter { !it.tanggal.isBefore(a) && !it.tanggal.isAfter(z) && rhkUntuk(p, it.nama) == r.kunci }

    fun belumDicocokkan(l: List<SkpAktivitas>, p: SkpPasangan): List<SkpJenis> = jenis(l.filter { rhkUntuk(p, it.nama) == null })

    /** Periode yang sedang berjalan: target tiap RHK dan yang sudah tercatat. Hanya RHK yang sudah punya pasangan aktivitas. */
    fun kemajuan(t: SkpTahun, l: List<SkpAktivitas>, p: SkpPasangan, hariIni: LocalDate): Pair<SkpKotak, List<SkpMaju>>? {
        val q = Skp.setahun(t, hariIni).firstOrNull { hariIni in it.awal..it.akhir && Skp.lama(it.awal, it.akhir) in 1..6 } ?: return null
        // Periodenya belum dibuat: targetnya sisa target setahun
        val sisa = Skp.targetSetahun(t, hariIni)?.takeIf { it.untuk?.awal == q.awal }?.isi.orEmpty()
        val target = q.periode?.rhk?.mapNotNull { r -> Skp.jumlahTarget(r)?.let { r to it } }?.ifEmpty { null } ?: sisa.map { it.rhk to it.sisa }
        val m = target.filter { (r, _) -> p.containsValue(r.kunci) }.map { (r, n) -> SkpMaju(r, n, milik(l, p, r, q.awal, q.akhir).size) }
        return if (m.isEmpty()) null else q to m
    }

    /** Hari kerja dari [a] sampai [z], keduanya ikut dihitung. */
    fun hariKerja(a: LocalDate, z: LocalDate): Int { var n = 0; var d = a; while (!d.isAfter(z)) { if (PresensiReminder.isWorkday(d)) n++; d = d.plusDays(1) }; return n }

    // ---------- Penyimpanan ----------

    fun baca(c: Context): SkpPasangan = try {
        val o = JSONObject(c.getSharedPreferences("skp", Context.MODE_PRIVATE).getString("pasangan", "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getString(it) }
    } catch (_: Exception) { emptyMap() }
    fun simpan(c: Context, p: SkpPasangan) { c.getSharedPreferences("skp", Context.MODE_PRIVATE).edit().putString("pasangan", JSONObject(p).toString()).apply() }

    suspend fun aktivitas(c: Context): List<SkpAktivitas> = try {
        PenagayaDatabase.getDatabase(c).activityDao().getAllActivities().first().map { SkpAktivitas(it.activityName, it.workDescription, Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate()) }
    } catch (e: Exception) { Logger.error("Gagal membaca aktivitas untuk SKP", e, "PenagayaApp-SKP"); emptyList() }
}
