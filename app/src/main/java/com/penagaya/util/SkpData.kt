package com.penagaya.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Isi SKP yang dibaca dari e-Kinerja. Disimpan di perangkat saja; nama dan NIP tidak ikut dibaca. */
data class SkpBukti(val nama: String, val url: String)

/** [tombol]: yang masih kosong di aspek ini punya tombol isian di e-Kinerja. */
data class SkpAspek(val aspek: String, val target: String, val bukti: List<SkpBukti>, val realisasi: String, val sumber: String, val catatan: String = "", val tombol: Boolean = true) {
    val kosong get() = bukti.isEmpty() && realisasi.isBlank()
}

/** Satu rencana aksi beserta targetnya; satu RHK bisa punya beberapa. */
data class SkpAksi(val aksi: String, val target: String)

data class SkpRhk(
    val no: String, val bagian: String, val rhk: String, val aksi: String, val adaAksi: Boolean, val target: List<String>, val aspek: List<SkpAspek>, val rencana: List<SkpAksi> = emptyList(),
    /** Urutan di antara RHK yang bunyinya sama persis di satu SKP; 0 untuk yang pertama. */ val ulang: Int = 0
) {
    val daftarAksi get() = rencana.ifEmpty { if (aksi.isNotBlank() && target.size == 1) listOf(SkpAksi(aksi, target[0])) else emptyList() }
    /** RHK yang sama di periode lain dikenali dari tulisannya, bukan nomornya. */
    val kunci get() = Skp.kunciTulisan(rhk) + if (ulang > 0) "#${ulang + 1}" else ""
    /** Tanpa jenis RHK di ujungnya, yang di sebagian halaman ikut tertulis. */
    val dasar get() = Skp.kunciTulisan(rhk.trim().replace(JENIS, "")) + if (ulang > 0) "#${ulang + 1}" else ""
    private companion object { val JENIS = Regex("\\s+(individu|tim kerja|bersama)$", RegexOption.IGNORE_CASE) }
}

/** [rhk] null berarti periodenya sudah terlihat di daftar, tetapi isinya belum dibaca. */
data class SkpPeriode(val awal: LocalDate, val akhir: LocalDate, val batas: LocalDate?, val nilai: String, val rhk: List<SkpRhk>?) {
    val nama get() = Skp.namaPeriode(awal, akhir)
    fun sama(a: LocalDate, z: LocalDate) = awal == a && akhir == z
}

data class SkpTahun(val awal: LocalDate, val akhir: LocalDate, val periode: List<SkpPeriode>, val dibaca: Long,
    /** Semua RHK di Detil SKP dengan nomor aslinya, termasuk yang belum diambil di triwulan mana pun. Kosong bila belum terbaca. */ val susunan: List<SkpRhk> = emptyList()) {
    val nama get() = if (awal.dayOfYear == 1 && akhir.monthValue == 12 && akhir.dayOfMonth == 31) "${awal.year}" else "${Skp.bulan(awal)} sampai ${Skp.bulan(akhir)} ${akhir.year}"
    /** Untuk baris yang sempit, mis. di menu: "Sep–Des 2023". */
    val namaRingkas get() = if (nama == "${awal.year}") nama else listOf(awal, akhir).map { Skp.bulan(it).take(3) }.distinct().joinToString("–") + " ${akhir.year}"
}

/** [ada]: semua SKP di daftar e-Kinerja, termasuk tahun yang belum dibaca isinya. */
/** [khas]: nama RHK yang diganti pengguna, kuncinya [SkpRhk.kunci]. */
data class SkpSemua(val tahun: List<SkpTahun> = emptyList(), val pengumuman: String = "", val ada: List<Pair<LocalDate, LocalDate>> = emptyList(), val khas: Map<String, SkpKhas> = emptyMap(), val induk: List<SkpInduk> = emptyList()) {
    /** Ada SKP yang mencakup tanggal ini di daftar e-Kinerja, sudah dibaca isinya atau belum. */
    fun mencakup(t: LocalDate) = (tahun.map { it.awal to it.akhir } + ada + induk.map { it.awal to it.akhir }).any { t in it.first..it.second }
    fun induk(t: SkpTahun) = induk.firstOrNull { it.awal == t.awal && it.akhir == t.akhir }
}
/** Satu SKP di daftar e-Kinerja: statusnya (Draf, Pengajuan, Persetujuan) dan pendekatannya. [nilai]: penilaiannya sudah bisa dibuka. */
data class SkpInduk(val awal: LocalDate, val akhir: LocalDate, val status: String, val pendekatan: String, val nilai: Boolean = true) {
    enum class Tahap { DRAF, PENGAJUAN, SETUJU }
    val tahap get() = status.lowercase().let { if ("setuju" in it) Tahap.SETUJU else if ("ajuan" in it) Tahap.PENGAJUAN else if (it.isBlank() && nilai) Tahap.SETUJU else Tahap.DRAF }
}
/** Pilihan pengguna untuk satu RHK; kosong berarti memakai bawaan Penagaya. */
data class SkpKhas(val nama: String = "")

/** Hasil pemeriksaan satu RHK. [kurang] harus dilengkapi; [periksa] hanya perlu dilihat. */
data class SkpHasil(val rhk: SkpRhk, val kurang: List<String>, val periksa: List<String>,
    /** Target setahunnya sudah terpenuhi di periode lain, jadi tidak perlu diisi di periode ini. */ val cukup: Boolean = false)

/** Isian satu RHK. [ganti]: aspek yang bukti lamanya memang diminta diganti pengguna. */
data class SkpIsian(
    val nama: String, val url: String, val sumber: String, val realisasi: Map<String, String>, val ganti: Set<String> = emptySet(),
    val tautanLama: Boolean = false, val realisasiLama: Set<String> = emptySet()
)

fun tahunan(a: LocalDate, z: LocalDate) = Skp.lama(a, z) == 12

enum class SkpStatus { LENGKAP, KURANG, BELUM_TERBACA, BELUM_ADA, NANTI }
data class SkpKotak(val awal: LocalDate, val akhir: LocalDate, val periode: SkpPeriode?, val kurang: Int, val status: SkpStatus) {
    val tahunan get() = tahunan(awal, akhir)
    val nama get() = Skp.namaPeriode(awal, akhir)
    /** Tenggatnya: tanggal batas dari e-Kinerja, atau akhir periode bila belum dibuat. */
    val batas: LocalDate get() = periode?.batas ?: if (periode == null && !tahunan(awal, akhir)) akhir else LocalDate.MAX
}
/** Usulan satu rencana aksi untuk periode baru. [sisa]: hitungan target setahunnya, bila ada. [lewat]: tidak dibuat. [cukup]: target setahunnya sudah habis dibagi atau dicapai. */
data class SkpUsulAksi(val rhk: SkpRhk, val urut: Int, val aksi: String, val target: String, val sisa: SkpSisaTarget?, val lewat: Boolean = false, val cukup: Boolean = false)
data class SkpSisaTarget(val rhk: SkpRhk, val setahun: Double, val sudah: Double) { val sisa get() = setahun - sudah }
/** [untuk]: satu-satunya periode yang belum punya target; null berarti semua sudah ada tetapi jumlahnya tidak pas. */
data class SkpTargetSetahun(val untuk: SkpKotak?, val isi: List<SkpSisaTarget>)

object Skp {
    val BULAN = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    fun bulan(t: LocalDate) = BULAN[t.monthValue - 1]
    fun tanggal(t: LocalDate) = "${t.dayOfMonth} ${bulan(t)} ${t.year}"

    /** Lama periode dalam bulan penuh, atau 0 bila tidak tepat awal sampai akhir bulan. */
    internal fun lama(a: LocalDate, z: LocalDate): Int =
        if (a.dayOfMonth != 1 || z.plusDays(1).dayOfMonth != 1) 0 else ChronoUnit.MONTHS.between(a, z.plusDays(1)).toInt()

    fun namaPeriode(a: LocalDate, z: LocalDate): String = when (lama(a, z)) {
        1 -> bulan(a)
        3 -> if (a.monthValue % 3 == 1) "Triwulan ${(a.monthValue + 2) / 3}" else "${bulan(a)} sampai ${bulan(z)}"
        6 -> if (a.monthValue % 6 == 1) "Semester ${(a.monthValue + 5) / 6}" else "${bulan(a)} sampai ${bulan(z)}"
        12 -> "Periode Tahunan (Final)"
        else -> "${a.dayOfMonth} ${bulan(a)} sampai ${z.dayOfMonth} ${bulan(z)}"
    }

    private fun irama(t: SkpTahun) = t.periode.map { lama(it.awal, it.akhir) }.filter { it in setOf(1, 3, 6) }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 3

    /** Nama pendek untuk kotak setahun: "TW 3", "Agu". */
    fun namaPendek(a: LocalDate, z: LocalDate) = when (lama(a, z)) { 1 -> bulan(a).take(3); 3 -> "TW ${(a.monthValue + 2) / 3}"; 6 -> "Smt ${(a.monthValue + 5) / 6}"; 12 -> "Tahunan"; else -> namaPeriode(a, z) }

    /** Setahun dalam kotak-kotak, termasuk periode yang belum dibuat dan yang belum mulai. */
    fun setahun(t: SkpTahun, hariIni: LocalDate): List<SkpKotak> {
        val n = irama(t).toLong(); val hasil = mutableListOf<SkpKotak>(); var a = LocalDate.of(t.awal.year, 1, 1)
        while (!a.isAfter(t.akhir)) {
            val z = a.plusMonths(n).minusDays(1)
            if (!z.isBefore(t.awal)) {
                val p = t.periode.firstOrNull { it.sama(a, z) }; val k = p?.let { x -> periksa(x, t.periode).count { it.kurang.isNotEmpty() } } ?: 0
                hasil += SkpKotak(a, z, p, k, if (p == null) (if (a.isAfter(hariIni)) SkpStatus.NANTI else SkpStatus.BELUM_ADA) else if (p.rhk == null) SkpStatus.BELUM_TERBACA else if (k > 0) SkpStatus.KURANG else SkpStatus.LENGKAP)
            }
            a = a.plusMonths(n)
        }
        // Periode di luar irama (bulan tunggal, tahunan) tetap ditampilkan
        val lain = t.periode.filter { p -> hasil.none { it.awal == p.awal && it.akhir == p.akhir } }.map { p ->
            val k = periksa(p, t.periode).count { it.kurang.isNotEmpty() }
            SkpKotak(p.awal, p.akhir, p, k, if (p.rhk == null) SkpStatus.BELUM_TERBACA else if (k > 0) SkpStatus.KURANG else SkpStatus.LENGKAP)
        }.sortedBy { it.tahunan }
        // Periode tahunan (final) penutup setahun. e-Kinerja hanya menerimanya pada SKP yang berakhir 31 Desember.
        if (lain.any { it.tahunan } || t.akhir.monthValue != 12 || t.akhir.dayOfMonth != 31) return hasil + lain
        val akhir = hasil.lastOrNull(); val lengkapAda = hasil.isNotEmpty() && hasil.all { it.periode != null }
        // Baru ditagih sesudah semua triwulan ada, dan triwulan terakhir sudah lengkap atau tahunnya hampir habis
        val waktunya = lengkapAda && (akhir!!.status == SkpStatus.LENGKAP || !hariIni.isBefore(t.akhir.minusDays(14)))
        return hasil + lain + SkpKotak(LocalDate.of(t.akhir.year, 1, 1), t.akhir, null, 0, if (waktunya) SkpStatus.BELUM_ADA else SkpStatus.NANTI)
    }

    /** Tulisan pilihan periode di formulir Tambah Periode Penilaian, sebagai pola pencarian. */
    fun polaPeriode(a: LocalDate, z: LocalDate): String = when (lama(a, z)) {
        1 -> "^${bulan(a)}\\b"
        3 -> ((a.monthValue + 2) / 3).let { "^(triwulan|tw)\\s*($it|${listOf("I", "II", "III", "IV")[it - 1]})\\b" }
        6 -> ((a.monthValue + 5) / 6).let { "^semester\\s*($it|${listOf("I", "II")[it - 1]})\\b" }
        else -> "\\b(tahunan|final|akhir)\\b"
    }

    /** Target Kuantitas satu periode. Periode tahunan memakai target setahun, bukan target rencana aksi. */
    fun targetPeriode(p: SkpPeriode, r: SkpRhk): Double? =
        if (!tahunan(p.awal, p.akhir)) jumlahTarget(r) else r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }?.target?.takeIf { "%" !in it }?.let(::angka)

    private fun setahunKuantitas(r: SkpRhk): Double? = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }?.target?.takeIf { "%" !in it }?.let(::angka)?.takeIf { it > 0 }
    private fun lainnya(semua: List<SkpPeriode>, a: LocalDate, z: LocalDate, r: SkpRhk) = semua.filter { !it.sama(a, z) && !tahunan(it.awal, it.akhir) }.mapNotNull { p -> p.rhk?.firstOrNull { it.kunci == r.kunci } }
    /** Kuantitas yang sudah dicapai di periode selain [a]..[z] memenuhi target setahun. */
    private fun tercapai(semua: List<SkpPeriode>, a: LocalDate, z: LocalDate, r: SkpRhk): Boolean {
        val target = setahunKuantitas(r) ?: return false
        return dicapai(semua, a, z, r) >= target
    }
    private fun dicapai(semua: List<SkpPeriode>, a: LocalDate, z: LocalDate, r: SkpRhk): Double =
        lainnya(semua, a, z, r).sumOf { x -> x.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }?.realisasi?.takeIf { "%" !in it }?.let(::angka) ?: 0.0 }
    /** Target rencana aksi di periode selain [a]..[z] sudah menghabiskan target setahun. */
    private fun terbagi(semua: List<SkpPeriode>, a: LocalDate, z: LocalDate, r: SkpRhk): Boolean {
        val target = setahunKuantitas(r) ?: return false
        return lainnya(semua, a, z, r).sumOf { jumlahTarget(it) ?: 0.0 } >= target
    }
    /** Realisasi Kuantitas semua triwulan dibandingkan target setahun, untuk RHK yang targetnya berupa angka. */
    fun capaian(t: SkpTahun): List<SkpSisaTarget> = (t.susunan + t.periode.filter { !tahunan(it.awal, it.akhir) }.flatMap { it.rhk.orEmpty() }).distinctBy { it.kunci }.mapNotNull { r ->
        SkpSisaTarget(r, setahunKuantitas(r) ?: return@mapNotNull null, dicapai(t.periode, LocalDate.MIN, LocalDate.MIN, r))
    }
    /** RHK di SKP yang belum diambil di triwulan mana pun. Baru diketahui bila Detil SKP dan semua triwulannya sudah terbaca. */
    fun belumDiambil(t: SkpTahun): List<SkpRhk> {
        val bagian = t.periode.filter { !tahunan(it.awal, it.akhir) }; if (bagian.any { it.rhk == null }) return emptyList()
        val sudah = bagian.flatMap { it.rhk.orEmpty() }.map { it.kunci }.toSet(); return t.susunan.filter { it.kunci !in sudah }
    }
    /** Yang harus diingatkan: semua triwulan sudah ada, tetapi masih ada RHK yang belum pernah diambil. */
    fun terlewat(t: SkpTahun, hariIni: LocalDate): List<SkpRhk> = if (setahun(t, hariIni).any { !it.tahunan && it.periode == null }) emptyList() else belumDiambil(t)
    /** RHK yang belum ada di [p] dan target setahunnya belum terpenuhi, jadi masih bisa diambil di sana. */
    fun bisaDiambil(t: SkpTahun, p: SkpPeriode): List<SkpRhk> = if (p.rhk == null || tahunan(p.awal, p.akhir)) emptyList()
        else rhkSetahun(t).filter { r -> p.rhk.none { it.kunci == r.kunci } && !tercapai(t.periode, p.awal, p.akhir, r) && !terbagi(t.periode, p.awal, p.akhir, r) }

    /**
     * RHK ini tidak perlu diisi lagi di [p]: target setahunnya sudah tercapai di periode lain (atau sudah habis dibagi, bila di
     * sini memang tidak ada rencana aksinya). Yang sudah mulai diisi di [p] tetap harus dilengkapi, dan periode tahunan selalu diisi.
     */
    fun cukup(semua: List<SkpPeriode>, p: SkpPeriode, r: SkpRhk): Boolean =
        !tahunan(p.awal, p.akhir) && r.aspek.all { it.bukti.isEmpty() && it.realisasi.isBlank() } &&
            (tercapai(semua, p.awal, p.akhir, r) || (r.adaAksi && r.aksi.isBlank() && terbagi(semua, p.awal, p.akhir, r)))

    /**
     * Realisasi Waktu adalah lama pengerjaan di periodenya (Permenpan RB 6/2022), jadi tidak mungkin melebihi panjang periodenya:
     * "12 bulan" yang tertulis di satu triwulan dihitung 3 bulan. Yang lebih singkat, atau yang bukan bulan, tidak berubah.
     */
    fun waktuWajar(s: String, a: LocalDate, z: LocalDate): String {
        val batas = lama(a, z); val m = Regex("^\\s*(\\d+(?:[.,]\\d+)?)(\\s*bulan\\b.*)$", RegexOption.IGNORE_CASE).find(s) ?: return s
        return if (batas > 0 && (angka(m.groupValues[1]) ?: 0.0) > batas) "$batas${m.groupValues[2]}" else s
    }

    /** Jumlah realisasi [aspek] dari semua triwulan (atau bulan) untuk periode tahunan. Null bila ada periode yang belum dibaca atau belum terisi angkanya. Tiap triwulan boleh mengambil sebagian RHK saja, jadi triwulan yang tidak memuat RHK ini dilewati. */
    fun jumlahSetahun(t: SkpTahun, r: SkpRhk, aspek: String): String? {
        val bagian = t.periode.filter { !tahunan(it.awal, it.akhir) }.sortedBy { it.awal }; if (bagian.isEmpty()) return null
        if (bagian.zipWithNext().any { (a, b) -> a.akhir.plusDays(1) != b.awal } || bagian.first().awal != maxOf(t.awal, LocalDate.of(t.akhir.year, 1, 1)) || bagian.last().akhir != t.akhir) return null
        val nilai = bagian.mapNotNull { p ->
            val x = (p.rhk ?: return null).firstOrNull { it.kunci == r.kunci } ?: return@mapNotNull null
            x.aspek.firstOrNull { it.aspek.equals(aspek, true) }?.realisasi?.takeIf { it.isNotBlank() && "%" !in it }?.let { if (aspek.equals("Waktu", true)) waktuWajar(it, p.awal, p.akhir) else it } ?: if (cukup(t.periode, p, x)) null else return null
        }.ifEmpty { return null }
        val satuan = nilai.last().replace(Regex("^[\\d.,\\s]+"), "").trim()
        return "${rapi(nilai.sumOf { angka(it) ?: return null })} $satuan".trim()
    }

    // ---------- SKP tahun berikutnya ----------

    const val KUANTITATIF = "Kuantitatif"; const val KUALITATIF = "Kualitatif"
    /** Tahun yang SKP-nya belum ada sampai akhir tahun: tahun ini, atau tahun depan bila tahun ini sudah ada. */
    fun tahunBuat(s: SkpSemua, hariIni: LocalDate): Int { var y = hariIni.year; while (s.mencakup(LocalDate.of(y, 12, 31)) && y < hariIni.year + 5) y++; return y }
    /** Awal yang wajar: 1 Januari, atau sehari sesudah SKP terakhir di tahun itu (pindah tugas di tengah tahun). */
    fun awalBuat(s: SkpSemua, y: Int): LocalDate = (s.tahun.map { it.akhir } + s.ada.map { it.second } + s.induk.map { it.akhir }).filter { it.year == y }.maxOrNull()?.plusDays(1) ?: LocalDate.of(y, 1, 1)
    /** Tahun berjalan yang belum punya SKP, padahal tahun sebelumnya ada. Hanya untuk pengguna yang SKP-nya sudah pernah dibaca. */
    fun tahunKosong(s: SkpSemua, hariIni: LocalDate): Int? = if (s.tahun.isEmpty() || s.mencakup(hariIni) || s.tahun.none { it.akhir.isBefore(hariIni) }) null else hariIni.year
    /** e-Kinerja baru membuka SKP suatu tahun sesudah tahunnya dimulai, jadi tahun depan tidak ditawarkan. */
    fun bisaBuat(s: SkpSemua, hariIni: LocalDate) = tahunBuat(s, hariIni) == hariIni.year
    /** SKP yang belum disetujui dan belum punya periode penilaian. */
    fun disiapkan(s: SkpSemua, t: SkpTahun): SkpInduk? = s.induk(t)?.takeIf { it.tahap != SkpInduk.Tahap.SETUJU && t.periode.isEmpty() }
    /** Pendekatan SKP terakhir, bila diketahui. */
    fun pendekatanTerakhir(s: SkpSemua): SkpInduk? = s.induk.filter { it.pendekatan.isNotBlank() }.maxByOrNull { it.akhir }
    /** Mengapa periode ini belum bisa dibuat, atau null bila sudah benar. */
    fun salahPeriodeSkp(s: SkpSemua, a: LocalDate, z: LocalDate): String? = when {
        a.year != z.year -> "Awal dan akhirnya harus di tahun yang sama."
        !z.isAfter(a) -> "Tanggal akhir harus sesudah tanggal awal."
        (s.tahun.map { it.awal to it.akhir } + s.ada + s.induk.map { it.awal to it.akhir }).any { !it.first.isAfter(z) && !it.second.isBefore(a) } -> "Sudah ada SKP di rentang tanggal ini."
        else -> null
    }
    fun namaSkp(a: LocalDate, z: LocalDate) = "SKP " + SkpTahun(a, z, emptyList(), 0L).nama
    /** Pendekatan kualitatif: hasilnya berupa uraian, tidak ada Kuantitas. */
    fun kualitatif(r: SkpRhk) = r.aspek.isNotEmpty() && r.aspek.none { a -> listOf("Kuantitas", "Kualitas", "Waktu", "Biaya").any { it.equals(a.aspek, true) } }

    // ---------- Membuat periode ----------

    /**
     * Rencana aksi yang diusulkan untuk periode baru: tulisannya dari periode terakhir, targetnya sisa target setahun bila bisa
     * dihitung. RHK yang di periode itu sudah punya rencana aksi tidak diusulkan lagi.
     */
    /** [lalu]: SKP tahun sebelumnya, tempat mengambil Rencana Aksi bila tahun ini belum punya. */
    fun usulAksi(t: SkpTahun, a: LocalDate, z: LocalDate, hariIni: LocalDate, lalu: SkpTahun? = null): List<SkpUsulAksi> {
        if (tahunan(a, z)) return emptyList()
        val ini = t.periode.firstOrNull { it.sama(a, z) }?.rhk
        val dulu = t.periode.filter { it.akhir.isBefore(a) && !tahunan(it.awal, it.akhir) }.sortedByDescending { it.awal }
        // Semua RHK di SKP selalu ditawarkan, berapa pun yang diambil di triwulan lain; pengguna yang memilih (diminta pemilik)
        val semua = rhkSetahun(t); val lain = if (ini == null) emptyList() else semua.filter { r -> ini.none { it.kunci == r.kunci } }
        val rhk = (ini?.filter { it.daftarAksi.isEmpty() && it.aksi.isBlank() } ?: semua) + lain; if (rhk.isEmpty()) return emptyList()
        // Di periode yang sudah berisi, tambahannya baru ikut bila dipilih
        val berisi = ini.orEmpty().any { it.aksi.isNotBlank() || it.daftarAksi.isNotEmpty() }
        val tersisa = setahun(t, hariIni).count { !it.tahunan && !it.awal.isBefore(a) && (it.awal == a || it.periode?.rhk.isNullOrEmpty()) }.coerceAtLeast(1)
        val tahunLalu = lalu?.periode.orEmpty().filter { !tahunan(it.awal, it.akhir) }.sortedWith(compareBy({ it.awal.dayOfYear != a.dayOfYear && it.awal.monthValue != a.monthValue }, { -it.awal.toEpochDay() }))
        val sisa = targetSetahun(t, hariIni)?.takeIf { it.untuk?.awal == a && it.untuk.akhir == z }?.isi.orEmpty()
        return rhk.flatMap { r ->
            val lama = (dulu + tahunLalu).firstNotNullOfOrNull { p -> p.rhk?.firstOrNull { it.kunci == r.kunci }?.daftarAksi?.takeIf { it.isNotEmpty() } }.orEmpty().ifEmpty { listOf(SkpAksi(r.rhk, "")) }
            val tambahan = berisi && lain.any { it.kunci == r.kunci }
            // Belum pernah punya target triwulan: sisa setahunnya dibagi rata ke triwulan yang tersisa
            val rata = setahunKuantitas(r)?.takeIf { lama.size == 1 && (lama[0].target.isBlank() || tambahan) }?.let { n -> SkpSisaTarget(r, n, lainnya(t.periode, a, z, r).sumOf { jumlahTarget(it) ?: 0.0 }) }?.takeIf { it.sisa > 0 }
            val s = sisa.firstOrNull { it.rhk.kunci == r.kunci } ?: rata?.let { it.copy(sudah = it.setahun - kotlin.math.ceil(it.sisa / tersisa)) }
            // Targetnya sudah habis: tetap bisa diikutkan pengguna, tetapi tidak ditawarkan
            val cukup = tercapai(t.periode, a, z, r) || terbagi(t.periode, a, z, r)
            lama.mapIndexed { i, x ->
                // Sisa setahun hanya bisa dibagikan bila rencana aksinya satu
                val target = if (s != null && lama.size == 1) (if (angka(x.target) == null) rapi(s.sisa) else x.target.replace(Regex("\\d+(?:[.,]\\d+)?"), rapi(s.sisa))) else x.target
                SkpUsulAksi(r, i, x.aksi, target, (rata ?: s).takeIf { lama.size == 1 }, lewat = cukup || tambahan, cukup = cukup)
            }
        }
    }

    /** Langkah membuat periode: periodenya dulu, lalu rencana aksi tiap RHK. */
    fun langkahBuat(a: LocalDate, z: LocalDate, aksi: List<SkpUsulAksi>): List<SkpLangkah> =
        listOf(SkpLangkah("", "", "", "periode", namaPeriode(a, z), "")) + aksi.filter { !it.lewat && it.aksi.isNotBlank() && it.target.isNotBlank() }.map { SkpLangkah(it.rhk.no, it.rhk.rhk, "", "aksi", it.aksi.trim(), it.target.trim(), ulang = it.rhk.ulang) }

    /** Yang perlu dikerjakan, yang paling mendesak lebih dulu. Periode yang sudah dinilai di belakang, karena mungkin sudah terkunci. */
    fun pekerjaan(t: SkpTahun, hariIni: LocalDate): List<SkpKotak> = setahun(t, hariIni)
        .filter { it.status == SkpStatus.KURANG || it.status == SkpStatus.BELUM_ADA || (it.status == SkpStatus.BELUM_TERBACA && !it.awal.isAfter(hariIni)) }
        .sortedWith(compareBy({ !it.periode?.nilai.isNullOrBlank() }, { it.tahunan }, { it.batas }, { it.status == SkpStatus.BELUM_ADA }, { it.awal }))

    /**
     * Target triwulan dibandingkan target setahun, per RHK. Hanya untuk target berupa angka tunggal.
     * Bila tinggal satu periode yang belum punya target, sisanya menjadi usulan target periode itu.
     */
    fun targetSetahun(t: SkpTahun, hariIni: LocalDate): SkpTargetSetahun? {
        val kotak = setahun(t, hariIni).filter { lama(it.awal, it.akhir) != 12 }
        if (t.awal.dayOfYear != 1 || kotak.any { it.status == SkpStatus.BELUM_TERBACA }) return null
        // RHK yang tidak diambil di satu triwulan berarti targetnya di situ nol, bukan tidak diketahui
        fun target(p: SkpPeriode?, k: String) = if (p?.rhk != null && p.rhk.none { it.kunci == k }) 0.0 else p?.rhk?.firstOrNull { it.kunci == k }?.let { if (it.target.isEmpty() && it.aksi.isBlank()) 0.0 else if (it.target.size == 1) jumlahTarget(it) else null }
        val semua = (t.susunan + kotak.flatMap { it.periode?.rhk.orEmpty() }).distinctBy { it.kunci }
        val kosong = kotak.filter { q -> q.periode?.rhk.orEmpty().none { jumlahTarget(it) != null } }
        if (kosong.size > 1) return null
        val isi = semua.mapNotNull { r ->
            val tahun = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }?.target?.takeIf { "%" !in it }?.let(::angka) ?: return@mapNotNull null
            val ada = kotak.filter { it !in kosong }.map { target(it.periode, r.kunci) ?: return@mapNotNull null }.sum()
            if (ada < tahun && kosong.size < 2 && tercapai(t.periode, LocalDate.MIN, LocalDate.MIN, r)) return@mapNotNull null // sudah tercapai walau targetnya dibagi lebih kecil
            SkpSisaTarget(r, tahun, ada)
        }
        val hasil = if (kosong.size == 1) isi.filter { it.sisa > 0 } else isi.filter { it.sisa != 0.0 }
        return if (hasil.isEmpty()) null else SkpTargetSetahun(kosong.singleOrNull(), hasil)
    }

    /** Catatan atasan per RHK; kalimat yang sama di beberapa aspek ditulis sekali. */
    fun catatanAtasan(p: SkpPeriode): List<Pair<SkpRhk, String>> = p.rhk.orEmpty().mapNotNull { r -> r.aspek.map { it.catatan.trim() }.filter { it.isNotBlank() }.distinct().joinToString("; ").takeIf { it.isNotBlank() }?.let { r to it } }

    /**
     * Periode yang sudah mulai tetapi belum ada di e-Kinerja. Iramanya (bulanan atau triwulanan) mengikuti periode yang
     * sudah pernah dibuat. Bila belum ada satu pun, dianggap triwulanan.
     */
    fun belumDibuat(t: SkpTahun, hariIni: LocalDate): List<Pair<LocalDate, LocalDate>> {
        val irama = irama(t)
        val hasil = mutableListOf<Pair<LocalDate, LocalDate>>()
        var a = LocalDate.of(t.awal.year, 1, 1)
        while (!a.isAfter(t.akhir) && !a.isAfter(hariIni)) {
            val z = a.plusMonths(irama.toLong()).minusDays(1)
            // Mutasi di tengah tahun: periode sebelum SKP ini mulai bukan tanggungan SKP ini
            if (!z.isBefore(t.awal) && t.periode.none { !it.awal.isAfter(z) && !it.akhir.isBefore(a) && !tahunan(it.awal, it.akhir) }) hasil += a to z
            a = a.plusMonths(irama.toLong())
        }
        return hasil
    }

    // ---------- Sebutan RHK ----------

    private val SINGKATAN = listOf("rencana kerja tahunan" to "RKT", "rencana kerja operasional" to "RKO", "rencana kerja dan anggaran" to "RKA", "rencana kerja anggaran" to "RKA", "kantor urusan agama" to "KUA", "sasaran kinerja pegawai" to "SKP", "barang milik negara" to "BMN", "barang milik daerah" to "BMD")
    /** Pasangan kata yang lazim disingkat di kalangan penyuluh. */
    private val LAZIM = listOf(Regex("\\b(?:bimbingan/penyuluhan|penyuluhan/bimbingan)\\b", RegexOption.IGNORE_CASE) to "Bimluh", Regex("\\b(?:monitoring/evaluasi|pemantauan/evaluasi)\\b", RegexOption.IGNORE_CASE) to "Monev",
        // Dua kata yang maksudnya sama cukup sekali, dan "pengembangan pelaksanaan tugas model/metode" adalah pengembangan modelnya
        Regex("\\b(?:bimbingan\\s+)?pembentukan/membentuk\\b", RegexOption.IGNORE_CASE) to "Pembentukan", Regex("\\bpengembangan\\s+pelaksanaan\\s+tugas\\s+(?=\\p{L}+/)", RegexOption.IGNORE_CASE) to "pengembangan ",
        Regex("\\btim penilai/tim uji kompetensi\\b", RegexOption.IGNORE_CASE) to "Tim Penilai")
    private const val PANJANG = 26
    private val SAMBUNG = setOf("pada", "di", "ke", "bagi", "kepada", "untuk", "dalam", "melalui", "dengan", "yang", "oleh", "sesuai", "secara", "tentang", "terhadap", "dari", "berdasarkan", "sebagai", "guna", "terkait", "mengenai", "antar")
    private val PEMBUKA = Regex("ter\\p{L}+(?:nya|yna)|menjadi|terlaksana|tersusun|tercapai|meningkatnya|adanya|jumlah|persentase|me\\p{L}+kan|mendukung|menyusun|membuat|penyusunan|pelaksanaan|pembuatan|kegiatan")
    /** Kata yang terasa terputus bila menjadi kata terakhir sebutan: "Pemeriksaan Berkas Calon". */
    private val GANTUNG = setOf("calon", "peserta", "milik", "tingkat", "jenis", "tim", "pihak", "bidang", "sebagai", "wali", "tepat", "lintas")
    private val BILANGAN = Regex("[\\d.,/]+%?|%|persen")
    private val PENGISI = setOf("kegiatan", "pelaksanaan", "hasil", "suatu", "para", "berbagai", "setiap")

    /** Kata-kata penting sebuah RHK; tiap kelompok adalah satu bagian kalimat ("materi bimbingan" | "kelompok sasaran"). */
    private fun kataPenting(teks: String): List<List<String>> {
        var x = teks
        SINGKATAN.forEach { (a, b) -> x = x.replace(Regex(a.replace(" ", "\\s+"), RegexOption.IGNORE_CASE), b) }
        // Kepanjangan yang diikuti singkatannya cukup ditulis singkatannya: "Bimbingan Perkawinan (BIMWIN)"
        Regex("\\(([A-Z]{2,8})\\)").findAll(x).map { it.groupValues[1] }.toList().forEach { s ->
            val depan = x.substringBefore("($s)").trimEnd(); val kata = depan.split(Regex("\\s+"))
            fun termuat(l: List<String>): Boolean { var i = 0; l.joinToString("").forEach { c -> if (i < s.length && c.equals(s[i], true)) i++ }; return i == s.length && l[0].startsWith(s[0], true) }
            (2..minOf(s.length, kata.size)).firstOrNull { termuat(kata.takeLast(it)) }?.let { n -> x = (kata.dropLast(n) + s).joinToString(" ") + x.substringAfter("($s)") }
        }
        x = x.replace(Regex("\\([^)]*\\)"), " ").replace(Regex("[\"“”'‘’<>.:;]"), " ").replace(Regex("\\s*,\\s*(?:dan|atau|serta)?\\s*", RegexOption.IGNORE_CASE), "/")
            .replace(Regex("\\s+(?:dan\\s*/\\s*atau|dan|atau|serta|&)\\s+", RegexOption.IGNORE_CASE), "/").replace(Regex("\\s*/\\s*"), "/").trim(' ', '/')
        LAZIM.forEach { (a, b) -> x = x.replace(a, b) }
        // "Surat Masuk/Surat Keluar" cukup "Surat Masuk/Keluar"
        x = x.replace(Regex("(?<![\\p{L}])(\\p{L}{3,}) (\\p{L}+)/\\1 (?=\\p{L})", RegexOption.IGNORE_CASE), "$1 $2/")
        var kata = x.split(Regex("\\s+")).filter { it.isNotBlank() }
        while (kata.size > 1 && kata[0].lowercase().let { PEMBUKA.matches(it) || BILANGAN.matches(it) }) kata = kata.drop(1)
        val hasil = mutableListOf(mutableListOf<String>())
        kata.forEach { k -> if (k.lowercase() in SAMBUNG) hasil += mutableListOf<String>() else if (k.lowercase() !in PENGISI) hasil.last() += k.split('/').filter { it.isNotBlank() }.distinctBy { it.lowercase() }.joinToString("/") { b -> if (b.any(Char::isUpperCase)) b else b.replaceFirstChar(Char::uppercase) } }
        return hasil.filter { it.isNotEmpty() }
    }

    /** "Kelompok Sasaran" tidak dipenggal. */
    private fun utuh(k: List<String>, n: Int) = k[n - 1].equals("kelompok", true) && k[n].equals("sasaran", true)

    /** Berapa kata yang dipakai lebih dulu: singkatan cukup sendiri, selebihnya paling banyak tiga kata dan muat satu baris. */
    private fun kataAwal(k: List<List<String>>): Int {
        val satu = k.firstOrNull() ?: return 0
        if (satu[0].split('/').all { it.length >= 2 && it.none(Char::isLowerCase) }) return 1
        val calon = if (satu.size == 1 && '/' !in satu[0]) satu + k.getOrNull(1).orEmpty().take(2) else satu
        var n = 1; while (n < calon.size && n < 3 && calon.take(n + 1).joinToString(" ").length <= PANJANG + if (utuh(calon, n)) 2 else 0) n++
        while (n > 1 && n < calon.size && calon[n - 1].lowercase() in GANTUNG) n--
        return n
    }
    /** Nama yang tinggal satu kata karena kata berikutnya terlalu panjang dilengkapi sebagiannya: "Pelayanan Konseling" dari "Pelayanan Konseling/Informasi". */
    private fun namaAwal(k: List<List<String>>): String {
        val n = kataAwal(k); val awal = k.flatten().take(n).joinToString(" "); val lanjut = k.firstOrNull()?.getOrNull(1)?.split('/') ?: return awal
        if (n != 1 || lanjut.size < 2 || awal.split('/').all { it.length >= 2 && it.none(Char::isLowerCase) }) return awal
        return (lanjut.size - 1 downTo 1).map { "$awal ${lanjut.take(it).joinToString("/")}" }.firstOrNull { it.length <= PANJANG } ?: awal
    }
    /** Sambungkan kata pembeda selama masih pendek; "Keagamaan/Pembangunan" boleh menjadi "Keagamaan" saja. */
    private fun sambungPendek(awal: String, tambah: List<String>): String {
        var h = awal
        tambah.forEachIndexed { i, x ->
            val pilihan = listOf(x, x.substringBefore('/')).firstOrNull { "$h $it".length <= PANJANG } ?: if (i == 0) x.substringBefore('/') else return h
            h += " $pilihan"; if (pilihan != x) return h
        }
        return h
    }

    /**
     * Sebutan pendek tiap RHK supaya langsung dikenali tanpa menghafal nomornya: "RKT/RKO", "Data/Bahan Bimbingan". Kuncinya [SkpRhk.kunci].
     * Bila dua RHK bermula sama, sebutannya ditambah kata pembedanya; kalau tetap sama barulah nomornya disertakan.
     */
    fun sebutan(rhk: List<SkpRhk>): Map<String, String> {
        val l = rhk.distinctBy { it.kunci }; val kata = l.map { kataPenting(it.rhk) }; val nama = kata.map(::namaAwal).toMutableList()
        fun kembar() = l.indices.filter { nama[it].isNotBlank() }.groupBy { nama[it].lowercase() }.values.filter { it.size > 1 }
        // Tambahkan kata yang hanya ada di RHK itu: "Bimbingan/Penyuluhan Tatap Muka" dan "Bimbingan/Penyuluhan Media Sosial"
        val awal = nama.map { it.lowercase() }
        l.indices.forEach { i ->
            val mirip = l.indices.filter { it != i && awal[i].isNotBlank() && (awal[it] == awal[i] || awal[it].startsWith(awal[i] + " ")) }
            if (mirip.isNotEmpty()) nama[i] = sambungPendek(nama[i], kata[i].flatten().drop(kataAwal(kata[i])).filter { x -> mirip.none { kata[it].flatten().any { y -> y.equals(x, true) } } }.take(2))
        }
        kembar().forEach { g -> g.forEach { i -> nama[i] += " (${l[i].no.trimEnd('.')})" } }
        return l.indices.associate { i -> l[i].kunci to nama[i].ifBlank { l[i].no.trimEnd('.') } }
    }
    /** Tautan bukti RHK ini di periode terbaru yang memilikinya. */
    fun tautanTerbaru(t: SkpTahun, r: SkpRhk): String = t.periode.sortedByDescending { it.awal }.firstNotNullOfOrNull { p -> p.rhk?.firstOrNull { it.kunci == r.kunci }?.aspek?.flatMap { it.bukti }?.firstOrNull { it.url.isNotBlank() }?.url }.orEmpty()
    /** Semua RHK setahun: dari Detil SKP bila sudah terbaca, ditambah yang ada di periodenya. */
    fun rhkSetahun(t: SkpTahun) = (t.susunan + t.periode.sortedBy { it.awal }.flatMap { it.rhk.orEmpty() }).distinctBy { it.kunci }
    /** Sebutan seluruh RHK setahun; [khas]: nama yang ditulis pengguna sendiri selalu didahulukan. */
    fun sebutan(t: SkpTahun, khas: Map<String, SkpKhas> = emptyMap()) = sebutan(rhkSetahun(t)).mapValues { (k, v) -> khas[k]?.nama.orEmpty().ifBlank { v } }
    /** Nomor warna tiap RHK: mengikuti nomornya di SKP, dan tidak pernah kembar dalam setahun (nomor bisa berulang di Utama dan Tambahan). */
    fun warna(t: SkpTahun): Map<String, Int> {
        val pakai = mutableSetOf<Int>()
        return rhkSetahun(t).associate { r ->
            var n = (Regex("\\d+").find(r.no)?.value?.toIntOrNull() ?: 1).coerceIn(1, 999) - 1
            while (!pakai.add(n)) n++
            r.kunci to n
        }
    }

    /** RHK yang masih harus dilengkapi di satu periode. */
    fun rhkKurang(t: SkpTahun, p: SkpPeriode?): List<SkpRhk> = p?.let { periksa(it, t.periode) }.orEmpty().filter { it.kurang.isNotEmpty() }.map { it.rhk }

    fun sisaHari(z: LocalDate, hariIni: LocalDate): Long = ChronoUnit.DAYS.between(hariIni, z)

    /** Keterangan SKP di menu utama. Tenggat baru disebut bila tinggal seminggu atau sudah lewat. */
    fun ringkasMenu(d: SkpSemua, hariIni: LocalDate): String {
        tahunKosong(d, hariIni)?.let { return "SKP $it belum dibuat" }
        val t = d.tahun.firstOrNull { hariIni in it.awal..it.akhir } ?: return "Periksa dan Lengkapi SKP"
        disiapkan(d, t)?.let { return if (it.tahap == SkpInduk.Tahap.PENGAJUAN) "SKP ${t.nama} menunggu persetujuan atasan" else "SKP ${t.nama} masih disusun" }
        val q = pekerjaan(t, hariIni).firstOrNull() ?: return "Semua periode lengkap"
        val sisa = if (q.batas == LocalDate.MAX) Long.MAX_VALUE else sisaHari(q.batas, hariIni)
        val hari = if (sisa == 0L) "hari ini" else if (sisa == 1L) "besok" else "$sisa hari lagi"
        return when (q.status) {
            SkpStatus.BELUM_ADA -> "${q.nama} belum dibuat" + if (sisa > 7) "" else if (sisa < 0) ", periodenya sudah berakhir" else ", berakhir $hari"
            SkpStatus.BELUM_TERBACA -> "${q.nama} perlu dibaca"
            else -> "${q.nama} perlu dilengkapi" + if (sisa > 7) "" else if (sisa < 0) ", batasnya sudah lewat" else ", batas $hari"
        }
    }

    /** Angka pertama pada "12 berkas" atau "100%". */
    fun angka(s: String): Double? = Regex("\\d+(?:[.,]\\d+)?").find(s)?.value?.replace(',', '.')?.toDoubleOrNull()

    /** Alamat yang sama walau berbeda buntut (?hl=ID, ?usp=sharing): untuk Drive dibandingkan kode berkas atau foldernya. */
    /** Sisa jarak dari huruf tebal di halamannya: "2027 , setiap", "harinya .", dan "16.00 – 19.00" */
    fun rapikanPengumuman(s: String) = s.lines().joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").replace(Regex(" +([,.;:!?)])"), "$1").replace(Regex("(?<=\\d) ?– ?(?=\\d)"), "–").trim() }.trim()

    fun kodeTautan(url: String): String {
        val u = url.trim()
        Regex("(?:drive|docs)\\.google\\.com/.*?(?:folders/|/d/|[?&]id=)([\\w-]{6,})").find(u)?.let { return it.groupValues[1] }
        return u.substringBefore('#').substringBefore('?').removeSuffix("/").removePrefix("https://").removePrefix("http://").lowercase()
    }

    /** Tautan folder atau berkas Drive dalam bentuk baku. Null bila bukan keduanya, misalnya beranda Drive atau halaman masuk. */
    fun tautanDrive(url: String): String? {
        val (situs, sisa) = Regex("^https?://(drive|docs)\\.google\\.com/(.+)$", RegexOption.IGNORE_CASE).find(url.trim())?.destructured ?: return null
        val jalur = sisa.substringBefore('#').substringBefore('?'); val kode = "[\\w-]{6,}"
        val kunci = Regex("[?&]resourcekey=([\\w-]+)").find(url)?.let { "?resourcekey=${it.groupValues[1]}" }.orEmpty()
        // Di HP, alamatnya bisa memuat jejak folder yang dilalui: yang terbuka adalah yang terakhir
        Regex("(?:^|/)folders/([\\w/-]+)").find(jalur)?.let { return it.groupValues[1].split('/').lastOrNull { x -> Regex(kode).matches(x) }?.let { k -> "https://drive.google.com/drive/folders/$k$kunci" } }
        Regex("^(file|document|spreadsheets|presentation|forms)/(?:u/\\d+/)?d/($kode)").find(jalur)?.let { m -> val (jenis, k) = m.destructured; return if (jenis == "file") "https://drive.google.com/file/d/$k/view$kunci" else "https://docs.google.com/$jenis/d/$k/edit" }
        return if (situs.equals("drive", true)) Regex("[?&]id=($kode)").find(url)?.let { "https://drive.google.com/open?id=${it.groupValues[1]}" } else null
    }

    /** Tautan yang dipakai RHK ini di tiap periode sebelum [p], yang terbaru lebih dulu; periode tanpa tautan dilewati. */
    private fun riwayatFolder(t: SkpTahun?, p: SkpPeriode, r: SkpRhk): List<Pair<SkpPeriode, List<String>>> = sebelum(t, p).mapNotNull { q ->
        q.rhk?.firstOrNull { it.kunci == r.kunci }?.aspek?.flatMap { it.bukti }?.map { it.url }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { q to it }
    }
    /** Dua periode terakhir memakai folder yang berbeda: folder lama jangan dipasang sendiri. */
    fun folderBerganti(t: SkpTahun?, p: SkpPeriode, r: SkpRhk): Boolean = riwayatFolder(t, p, r).take(2).let { l ->
        l.size == 2 && l.map { (_, u) -> u.map(::kodeTautan).toSet() }.let { (a, b) -> (a intersect b).isEmpty() }
    }
    /** Folder terakhir RHK ini, beserta periodenya. */
    fun folderTerakhir(t: SkpTahun?, p: SkpPeriode, r: SkpRhk): Pair<SkpPeriode, String>? = riwayatFolder(t, p, r).firstOrNull()?.let { (q, u) -> q to u.first() }
    /** RHK lain di [p] yang di periode terakhir memakai folder yang sama dengan [r]. */
    fun sefolder(t: SkpTahun?, p: SkpPeriode, r: SkpRhk): List<SkpRhk> {
        val (q, u) = riwayatFolder(t, p, r).firstOrNull() ?: return emptyList(); val kode = u.map(::kodeTautan).toSet()
        val sama = q.rhk.orEmpty().filter { x -> x.kunci != r.kunci && x.aspek.any { a -> a.bukti.any { it.url.isNotBlank() && kodeTautan(it.url) in kode } } }.map { it.kunci }.toSet()
        return p.rhk.orEmpty().filter { it.kunci in sama }
    }

    fun tautanWajar(url: String) = Regex("^https?://[^\\s/]+\\.[^\\s/]+(/\\S*)?$", RegexOption.IGNORE_CASE).matches(url.trim())

    internal fun gabung(l: List<String>) = when (l.size) { 0 -> ""; 1 -> l[0]; 2 -> "${l[0]} dan ${l[1]}"; else -> l.dropLast(1).joinToString(", ") + ", dan " + l.last() }

    /** Yang belum dan yang kurang pada tiap RHK di [p]. [sebelum]: periode sebelumnya, untuk mengenali tautan yang tertinggal. */
    fun periksa(p: SkpPeriode, sebelum: List<SkpPeriode> = emptyList(), folderTetap: Boolean = true): List<SkpHasil> = p.rhk.orEmpty().map { r ->
        val kurang = mutableListOf<String>(); val periksa = mutableListOf<String>()
        // Rencana aksi disusun per triwulan; periode tahunan hanya merangkumnya
        if (r.adaAksi && r.aksi.isBlank() && !tahunan(p.awal, p.akhir)) kurang += "Rencana Aksi belum diisi"
        val beraspek = r.aspek.size > 1
        if (r.aspek.isEmpty() || r.aspek.all { it.kosong }) kurang += "Bukti Dukung dan Realisasi belum diisi"
        else {
            val b = r.aspek.filter { it.bukti.isEmpty() }.map { it.aspek }
            if (b.isNotEmpty()) kurang += if (beraspek && b.size < r.aspek.size) "Bukti Dukung ${gabung(b)} belum ada" else "Bukti Dukung belum ada"
            val k = r.aspek.filter { it.realisasi.isBlank() }.map { it.aspek }
            if (k.isNotEmpty()) kurang += if (beraspek && k.size < r.aspek.size) "Realisasi ${gabung(k)} masih kosong" else "Realisasi masih kosong"
            val kuantitas = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }
            val ada = kuantitas?.realisasi?.let(::angka); val target = targetPeriode(p, r)
            if (ada != null && target != null && ada < target) kurang += "Realisasi ${kuantitas.realisasi}, target ${rapi(target)}"
            val tautan = r.aspek.flatMap { a -> a.bukti.map { a.aspek to it.url } }.filter { it.second.isNotBlank() }
            if (tautan.any { !tautanWajar(it.second) }) periksa += "Ada tautan yang tidak lengkap"
            if (r.aspek.count { a -> a.bukti.any { it.url.isNotBlank() } } > 1) {
                val per = r.aspek.filter { a -> a.bukti.any { it.url.isNotBlank() } }.map { a -> a.bukti.map { kodeTautan(it.url) }.toSet() }
                if (per.reduce { x, y -> x intersect y }.isEmpty()) periksa += "Tautan antaraspek tidak sama"
            }
            if (!folderTetap && !tahunan(p.awal, p.akhir)) {
                val lama = sebelum.filter { it.akhir.isBefore(p.awal) }.mapNotNull { q -> q.rhk?.firstOrNull { it.kunci == r.kunci } }
                    .flatMap { it.aspek }.flatMap { it.bukti }.map { kodeTautan(it.url) }.toSet()
                if (tautan.any { kodeTautan(it.second) in lama }) periksa += "Tautannya masih milik periode sebelumnya"
            }
        }
        if (cukup(sebelum, p, r)) SkpHasil(r, emptyList(), listOf("Target setahun sudah terpenuhi"), cukup = true) else SkpHasil(r, kurang, periksa)
    }

    /** Jumlah target rencana aksi. Null bila tidak ada, atau berupa persentase (tidak dijumlahkan). */
    fun jumlahTarget(r: SkpRhk): Double? {
        if (r.target.isEmpty() || r.target.any { "%" in it }) return null
        val a = r.target.map { angka(it) ?: return null }
        return a.sum()
    }

    fun rapi(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString().replace('.', ',')

    /** Tebakan kebiasaan: folder yang sama dipakai di lebih dari satu periode. Null bila belum cukup bahan. */
    fun tebakFolderTetap(t: SkpTahun): Boolean? {
        val per = t.periode.mapNotNull { p -> p.rhk?.flatMap { r -> r.aspek.flatMap { a -> a.bukti.map { r.kunci to kodeTautan(it.url) } } }?.filter { it.second.isNotBlank() }?.toSet()?.takeIf { it.isNotEmpty() } }
        if (per.size < 2) return null
        val sama = per.zipWithNext().count { (a, b) -> (a intersect b).isNotEmpty() }
        return sama * 2 >= per.size - 1
    }

    // ---------- Menyiapkan isian ----------

    const val SUMBER = "bukti dukung yang diunggah"

    /**
     * Isian awal satu RHK: yang sudah ada di periode ini, lalu yang pernah dipakai di periode sebelumnya.
     * Kuantitas tidak pernah diisikan dari periode lain, karena itu capaian yang harus dinyatakan sendiri oleh pengguna.
     */
    fun isianAwal(t: SkpTahun?, p: SkpPeriode, r: SkpRhk, folderTetap: Boolean): SkpIsian {
        val lama = sebelum(t, p).mapNotNull { q -> q.rhk?.firstOrNull { it.kunci == r.kunci } }
        val punya = r.aspek.flatMap { it.bukti }.firstOrNull { it.url.isNotBlank() } ?: r.aspek.flatMap { it.bukti }.firstOrNull()
        val dulu = lama.flatMap { it.aspek }.flatMap { it.bukti }.firstOrNull { it.url.isNotBlank() }
        val dariLama = mutableSetOf<String>()
        val nilai = r.aspek.associate { a ->
            a.aspek to a.realisasi.ifBlank {
                val waktu = a.aspek.equals("Waktu", true)
                // Waktu setahun adalah jumlah waktu tiap triwulan, bukan waktu triwulan terakhir
                val x = if (waktu && tahunan(p.awal, p.akhir)) t?.let { jumlahSetahun(it, r, a.aspek) } else if (a.aspek.equals("Kualitas", true) || waktu) lama.firstNotNullOfOrNull { l -> l.aspek.firstOrNull { it.aspek == a.aspek }?.realisasi?.takeIf { it.isNotBlank() } }?.let { if (waktu) waktuWajar(it, p.awal, p.akhir) else it } else null
                if (x != null) dariLama += a.aspek
                x.orEmpty()
            }
        }
        return SkpIsian(
            nama = punya?.nama ?: dulu?.nama ?: r.rhk, url = punya?.url?.takeIf { it.isNotBlank() } ?: dulu?.url?.takeIf { folderTetap }.orEmpty(),
            sumber = (r.aspek + lama.flatMap { it.aspek }).firstOrNull { it.sumber.isNotBlank() }?.sumber ?: SUMBER,
            realisasi = nilai, tautanLama = punya?.url.isNullOrBlank() && folderTetap && dulu != null, realisasiLama = dariLama
        )
    }

    /** Periode pembanding, yang terbaru lebih dulu: triwulan sebelumnya, atau seluruh triwulan bila [p] periode tahunan. */
    fun sebelum(t: SkpTahun?, p: SkpPeriode): List<SkpPeriode> =
        t?.periode.orEmpty().filter { !tahunan(it.awal, it.akhir) && (tahunan(p.awal, p.akhir) || it.akhir.isBefore(p.awal)) }.sortedByDescending { it.awal }

    /** Usulan Kuantitas sesuai target, dengan satuan yang biasa dipakai ("12 berkas"). Hanya terisi bila pengguna mengetuknya. */
    fun usulKuantitas(t: SkpTahun?, p: SkpPeriode, r: SkpRhk): String? {
        val n = targetPeriode(p, r) ?: return null
        val satuan = (r.aspek + t?.periode.orEmpty().sortedByDescending { it.awal }.flatMap { it.rhk.orEmpty() }.filter { it.kunci == r.kunci }.flatMap { it.aspek })
            .filter { it.aspek.equals("Kuantitas", true) }.firstNotNullOfOrNull { a -> a.realisasi.replace(Regex("^[\\d.,\\s]+"), "").trim().takeIf { it.isNotBlank() } }
            ?: r.target.firstOrNull().orEmpty().replace(Regex("^[\\d.,\\s]+"), "").trim().ifBlank { "berkas" }
        return "${rapi(n)} $satuan"
    }

    /**
     * Usulan satu aspek, juga hanya bila diketuk: Kualitas sesuai target setahun, Waktu sepanjang periodenya
     * (di periode tahunan: jumlah waktu triwulan yang terisi, jadi pekerjaan sekali jadi tidak menjadi 12 bulan). Kuantitas periode
     * tahunan adalah jumlah realisasi triwulannya, bukan target setahun; tidak diusulkan selama ada triwulan yang masih kosong.
     */
    fun usul(t: SkpTahun?, p: SkpPeriode, r: SkpRhk, a: SkpAspek): String? = when {
        a.aspek.equals("Kuantitas", true) -> if (tahunan(p.awal, p.akhir)) t?.let { jumlahSetahun(it, r, a.aspek) } else usulKuantitas(t, p, r)
        a.aspek.equals("Kualitas", true) -> a.target.takeIf { it.isNotBlank() }
        a.aspek.equals("Waktu", true) -> (if (tahunan(p.awal, p.akhir)) t?.let { jumlahSetahun(it, r, a.aspek) } else null) ?: lama(p.awal, p.akhir).takeIf { it > 0 }?.let { "$it bulan" }
        else -> null
    }

    /** "12 berkas" menjadi "13 berkas" atau "11 berkas". */
    fun ubahAngka(s: String, tambah: Int): String = Regex("\\d+").find(s)?.let { m -> s.replaceRange(m.range, ((m.value.toIntOrNull() ?: return s) + tambah).coerceAtLeast(0).toString()) } ?: s

    /** Angkanya diganti dengan yang diketik, satuannya tetap: "12 berkas" menjadi "46 berkas". Bukan angka: tidak berubah. */
    fun gantiAngka(s: String, ketik: String): String {
        val n = ketik.trim().takeIf { Regex("\\d+(?:[.,]\\d+)?").matches(it) }?.replace(Regex("^0+(?=\\d)"), "") ?: return s
        return Regex("\\d+(?:[.,]\\d+)?").find(s)?.let { s.replaceRange(it.range, n) } ?: "$n $s".trim()
    }

    /** Kalimat di bawah tombol: RHK mana yang belum bisa diisikan, dan apa yang ditunggu. [l]: nama RHK beserta hasil [menunggu]. */
    fun kalimatMenunggu(l: List<Pair<String, List<String>>>): String {
        if (l.isEmpty()) return ""
        val nama = if (l.size > 2) "${l[0].first} dan ${l.size - 1} lainnya" else gabung(l.map { it.first })
        val apa = l.map { it.second }.distinct().singleOrNull()?.map { when (it) { "jumlah" -> "jumlahnya"; "tautan Bukti Dukung" -> "tautan Drive"; else -> it } }
        return if (apa == null) "$nama belum siap diisi." else "$nama menunggu ${gabung(apa)}."
    }

    /** Yang masih ditunggu dari pengguna sebelum RHK ini bisa diisikan. Kosong berarti siap. */
    fun menunggu(p: SkpPeriode, r: SkpRhk, i: SkpIsian): List<String> = buildList {
        if (r.adaAksi && r.aksi.isBlank() && !tahunan(p.awal, p.akhir)) { add("Rencana Aksi"); return@buildList }
        if (r.aspek.any { it.bukti.isEmpty() } && !tautanWajar(i.url)) add("tautan Bukti Dukung")
        // Tanpa nama atau sumber data, formulirnya tidak bisa disimpan: jangan dilewati diam-diam
        if (r.aspek.any { it.bukti.isEmpty() || it.aspek in i.ganti } && i.nama.isBlank()) add("Nama Bukti Dukung")
        if (i.sumber.isBlank() && r.aspek.any { a -> i.realisasi[a.aspek].orEmpty().let { it.isNotBlank() && !it.trim().equals(a.realisasi.trim(), true) } }) add("Sumber Data")
        r.aspek.forEach { a -> if (i.realisasi[a.aspek].isNullOrBlank()) add(if (a.aspek.equals("Kuantitas", true)) "jumlah" else a.aspek.ifBlank { "realisasi" }) }
    }

    /** Langkah pengisian di e-Kinerja. Yang sudah ada dan tidak diubah pengguna dilewati, supaya tidak terisi ganda. */
    fun langkah(r: SkpRhk, awal: SkpIsian, i: SkpIsian): List<SkpLangkah> = r.aspek.flatMap { a ->
        val l = mutableListOf<SkpLangkah>()
        val url = i.url.trim(); val nama = i.nama.trim()
        val sama = a.bukti.any { it.url.isNotBlank() && kodeTautan(it.url) == kodeTautan(url) }
        if (url.isNotBlank() && nama.isNotBlank() && !sama && (a.bukti.isEmpty() || a.aspek in i.ganti)) l += SkpLangkah(r.no, r.rhk, a.aspek, "bukti", nama, url, ganti = a.bukti.isNotEmpty(), ulang = r.ulang)
        val v = i.realisasi[a.aspek].orEmpty().trim()
        if (v.isNotBlank() && (!v.equals(a.realisasi.trim(), true) || i.sumber.trim() != awal.sumber.trim())) l += SkpLangkah(r.no, r.rhk, a.aspek, "realisasi", v, i.sumber.trim(), ulang = r.ulang)
        l
    }

    /** Aspek yang sudah punya bukti, tetapi tautannya berbeda dari yang disiapkan. */
    fun berbeda(r: SkpRhk, url: String): List<String> =
        if (url.isBlank()) emptyList() else r.aspek.filter { a -> a.bukti.isNotEmpty() && a.bukti.none { kodeTautan(it.url) == kodeTautan(url) } }.map { it.aspek }

    /** Data contoh untuk "Lihat contoh hasilnya". Bukan milik siapa pun. */
    fun contoh(hariIni: LocalDate): SkpSemua {
        val thn = hariIni.year; val kini = (hariIni.monthValue + 2) / 3; val akhirAda = maxOf(1, kini - 1)
        val url = "https://drive.google.com/drive/folders/contoh-folder"
        fun rhk(no: Int, s: String, target: Int, setahun: Int, isi: Int, satuan: String, catatan: String = "") = SkpRhk("$no", "Utama", s, "Melaksanakan $s".lowercase(), true, listOf("$target"), listOf("Kuantitas" to "$target $satuan", "Kualitas" to "100%", "Waktu" to "3 bulan").mapIndexed { i, (n, v) ->
            SkpAspek(n, listOf("$setahun", "100%", "12 Bulan")[i], if (i < isi) listOf(SkpBukti(s, url)) else emptyList(), if (i < isi) v else "", if (i < isi) SUMBER else "", if (i == 0) catatan else "") })
        val p = (1..akhirAda).map { q ->
            val a = LocalDate.of(thn, q * 3 - 2, 1); val z = a.plusMonths(3).minusDays(1); val k = q == akhirAda
            SkpPeriode(a, z, z.plusDays(20).let { if (it.isBefore(hariIni)) hariIni.plusDays(5) else it }, if (k) "" else "Baik", listOf(
                rhk(1, "Penyuluhan pada kelompok binaan", 12, 49, if (k) 0 else 3, "berkas"),
                rhk(2, "Penyusunan materi penyuluhan", 3, 12, if (k) 1 else 3, "berkas", if (k) "Lengkapi buktinya" else ""),
                rhk(3, "Konsultasi keagamaan masyarakat", 6, 24, 3, "berkas")))
        }
        return SkpSemua(listOf(SkpTahun(LocalDate.of(thn, 1, 1), LocalDate.of(thn, 12, 31), p, System.currentTimeMillis())))
    }

    // ---------- Bacaan dari skp.js ----------

    fun kunciTulisan(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    /** Dua RHK dalam satu SKP boleh berbunyi sama (misalnya untuk RHK atasan yang berbeda): dibedakan dari urutannya. */
    private fun List<SkpRhk>.denganUlang(): List<SkpRhk> { val n = mutableMapOf<String, Int>(); return map { r -> val x = kunciTulisan(r.rhk); val i = n[x] ?: 0; n[x] = i + 1; if (r.ulang >= 0) r else r.copy(ulang = i) } }
    /** RHK kembar di satu periode dipasangkan dengan yang di Detil SKP lewat target setahunnya, karena yang diambil bisa hanya yang kedua. */
    fun luruskanUlang(l: List<SkpRhk>, susunan: List<SkpRhk>): List<SkpRhk> {
        val kembar = susunan.groupBy { kunciTulisan(it.rhk) }.filterValues { it.size > 1 }; if (kembar.isEmpty()) return l
        fun sasaran(r: SkpRhk) = r.aspek.map { kunciTulisan(it.target) }
        val pakai = mutableSetOf<Pair<String, Int>>(); val hasil = arrayOfNulls<SkpRhk>(l.size)
        fun pasang(i: Int, x: SkpRhk) { pakai += kunciTulisan(x.rhk) to x.ulang; hasil[i] = l[i].copy(ulang = x.ulang) }
        // Yang targetnya cocok didahulukan, sisanya menurut urutan
        listOf(true, false).forEach { pas -> l.forEachIndexed { i, r -> if (hasil[i] == null) kembar[kunciTulisan(r.rhk)]?.firstOrNull { x -> (kunciTulisan(x.rhk) to x.ulang) !in pakai && (!pas || sasaran(x) == sasaran(r)) }?.let { pasang(i, it) } } }
        return l.mapIndexed { i, r -> hasil[i] ?: r }
    }
    /** Tulisan RHK di Detil SKP disamakan dengan yang di halaman periode, bila bedanya hanya jenis RHK di ujungnya. */
    fun samakan(susunan: List<SkpRhk>, periode: List<SkpRhk>): List<SkpRhk> {
        val ada = periode.map { it.kunci }.toSet()
        return susunan.map { r -> if (r.kunci in ada) r else periode.firstOrNull { it.dasar == r.dasar && susunan.none { x -> x.kunci == it.kunci } }?.let { r.copy(rhk = it.rhk) } ?: r }
    }

    fun rhkDari(a: JSONArray): List<SkpRhk> = a.daftar { o ->
        SkpRhk(o.optString("no"), o.optString("bagian"), o.optString("rhk"), o.optString("aksi"), o.optBoolean("adaAksi"),
            o.optJSONArray("target")?.let { t -> List(t.length()) { t.optString(it) } }.orEmpty(),
            (o.optJSONArray("aspek") ?: JSONArray()).daftar { s ->
                SkpAspek(s.optString("aspek"), s.optString("target"), (s.optJSONArray("bukti") ?: JSONArray()).daftar { b -> SkpBukti(b.optString("nama"), b.optString("url")) },
                    s.optString("realisasi"), s.optString("sumber"), s.optString("catatan"), s.optBoolean("tombol", true))
            }, (o.optJSONArray("rencana") ?: JSONArray()).daftar { x -> SkpAksi(x.optString("aksi"), x.optString("target")) }, o.optInt("ulang", -1))
    }.denganUlang()

    private fun rhkKe(l: List<SkpRhk>) = JSONArray(l.map { r ->
        JSONObject().put("no", r.no).put("ulang", r.ulang).put("bagian", r.bagian).put("rhk", r.rhk).put("aksi", r.aksi).put("adaAksi", r.adaAksi).put("target", JSONArray(r.target)).put("rencana", JSONArray(r.rencana.map { JSONObject().put("aksi", it.aksi).put("target", it.target) }))
            .put("aspek", JSONArray(r.aspek.map { a ->
                JSONObject().put("aspek", a.aspek).put("target", a.target).put("realisasi", a.realisasi).put("sumber", a.sumber).put("catatan", a.catatan).also { if (!a.tombol) it.put("tombol", false) }
                    .put("bukti", JSONArray(a.bukti.map { JSONObject().put("nama", it.nama).put("url", it.url) }))
            }))
    })

    internal fun tgl(s: String?): LocalDate? = try { if (s.isNullOrBlank()) null else LocalDate.parse(s) } catch (_: Exception) { null }

    fun keJson(s: SkpSemua): String = JSONObject().put("v", 1).put("pengumuman", s.pengumuman).put("ada", JSONArray(s.ada.map { JSONObject().put("a", "${it.first}").put("z", "${it.second}") }))
        .put("induk", JSONArray(s.induk.map { JSONObject().put("a", "${it.awal}").put("z", "${it.akhir}").put("status", it.status).put("pendekatan", it.pendekatan).put("nilai", it.nilai) })).put("khas", JSONObject().also { o -> s.khas.forEach { (k, v) -> o.put(k, JSONObject().put("nama", v.nama)) } }).put("tahun", JSONArray(s.tahun.map { t ->
        JSONObject().put("a", "${t.awal}").put("z", "${t.akhir}").put("dibaca", t.dibaca).put("periode", JSONArray(t.periode.map { p ->
            JSONObject().put("a", "${p.awal}").put("z", "${p.akhir}").put("batas", p.batas?.toString() ?: "").put("nilai", p.nilai).also { o -> p.rhk?.let { o.put("rhk", rhkKe(it)) } }
        })).also { if (t.susunan.isNotEmpty()) it.put("susunan", rhkKe(t.susunan)) }
    })).toString()

    internal fun indukDari(o: JSONObject) = (o.optJSONArray("induk") ?: JSONArray()).daftar { x -> tgl(x.optString("a"))?.let { a -> tgl(x.optString("z"))?.let { z -> SkpInduk(a, z, x.optString("status"), x.optString("pendekatan").lowercase().replaceFirstChar(Char::uppercase), x.optBoolean("nilai", true)) } } }.filterNotNull()

    fun dariJson(s: String?): SkpSemua = try {
        val o = JSONObject(s ?: "{}")
        SkpSemua((o.optJSONArray("tahun") ?: JSONArray()).daftar { t ->
            SkpTahun(LocalDate.parse(t.getString("a")), LocalDate.parse(t.getString("z")), (t.optJSONArray("periode") ?: JSONArray()).daftar { p ->
                SkpPeriode(LocalDate.parse(p.getString("a")), LocalDate.parse(p.getString("z")), tgl(p.optString("batas")), p.optString("nilai"), p.optJSONArray("rhk")?.let(::rhkDari))
            }, t.optLong("dibaca"), t.optJSONArray("susunan")?.let(::rhkDari).orEmpty())
        }, o.optString("pengumuman"), (o.optJSONArray("ada") ?: JSONArray()).daftar { LocalDate.parse(it.getString("a")) to LocalDate.parse(it.getString("z")) },
            o.optJSONObject("khas")?.let { x -> x.keys().asSequence().associateWith { k -> SkpKhas(x.getJSONObject(k).optString("nama")) }.filterValues { it.nama.isNotBlank() } }.orEmpty(), indukDari(o))
    } catch (_: Exception) { SkpSemua() }
}

internal fun <T> JSONArray.daftar(f: (JSONObject) -> T): List<T> = (0 until length()).mapNotNull { i -> optJSONObject(i)?.let(f) }

/** Ringkasan SKP terakhir di perangkat. Berkasnya di noBackupFilesDir: tidak ikut cadangan Android maupun berkas backup Penagaya. */
object SkpSimpanan {
    private fun berkas(c: Context) = java.io.File(c.noBackupFilesDir, "skp.json")
    fun baca(c: Context): SkpSemua = try { berkas(c).takeIf { it.exists() }?.readText()?.let(Skp::dariJson) ?: SkpSemua() } catch (_: Exception) { SkpSemua() }
    fun simpan(c: Context, s: SkpSemua) { try { berkas(c).writeText(Skp.keJson(s)); SkpPengingat.jadwalkan(c, s) } catch (e: Exception) { Logger.error("Gagal menyimpan ringkasan SKP", e, "PenagayaApp-SKP") } }
    fun hapus(c: Context) { berkas(c).delete(); SkpPengingat.jadwalkan(c, SkpSemua()) }
}
