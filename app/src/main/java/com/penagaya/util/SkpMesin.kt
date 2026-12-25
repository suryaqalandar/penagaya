package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Satu kolom e-Kinerja yang akan diisi. [jenis]: "bukti" (nama, tautan) atau "realisasi" (realisasi, sumber data). */
data class SkpLangkah(
    val no: String, val rhk: String, val aspek: String, val jenis: String, val satu: String, val dua: String, val ganti: Boolean = false
) {
    val judul get() = (if (aspek.isBlank()) "" else "$aspek: ") + (if (jenis == "bukti") "bukti dukung" else "realisasi")
    /** Isian ini sudah tersimpan di e-Kinerja? */
    fun tersimpan(l: List<SkpRhk>): Boolean {
        val a = l.firstOrNull { it.rhk == rhk && it.no == no }?.aspek?.firstOrNull { it.aspek == aspek } ?: return false
        return if (jenis == "bukti") a.bukti.any { b -> if (b.url.isBlank()) b.nama.trim() == satu.trim() else Skp.kodeTautan(b.url) == Skp.kodeTautan(dua) }
        else a.realisasi.trim().equals(satu.trim(), true) && (dua.isBlank() || a.sumber.trim().equals(dua.trim(), true))
    }
}

sealed interface SkpTugas {
    /** Baca semua periode dari SKP tahun [awal]; null berarti SKP yang sedang berjalan. */
    data class Baca(val awal: LocalDate? = null) : SkpTugas
    data class Isi(val tahunAwal: LocalDate, val tahunAkhir: LocalDate, val awal: LocalDate, val akhir: LocalDate, val langkah: List<SkpLangkah>) : SkpTugas
    data class BuatPeriode(val tahunAwal: LocalDate, val tahunAkhir: LocalDate, val awal: LocalDate, val akhir: LocalDate) : SkpTugas
}

/** Yang harus dijalankan di halaman. [js] dipanggil pada __pgSkp dari skp.js. */
sealed interface SkpPerintah {
    data object Tunggu : SkpPerintah
    data object Mundur : SkpPerintah
    data class Js(val js: String) : SkpPerintah
}

/** Halaman yang sedang terbuka, hasil __pgSkp.baca(). */
class SkpHalaman(val jenis: String, val sibuk: Boolean, val skp: List<Pair<LocalDate, LocalDate>>, val periode: List<SkpPeriode>, val rhk: List<SkpRhk>?,
    val rentang: List<Pair<LocalDate, LocalDate>>, val form: String?, val pengumuman: String) {
    companion object {
        fun dari(s: String?): SkpHalaman? = try {
            val o = JSONObject(s ?: "")
            fun pasangan(n: String) = (o.optJSONArray(n) ?: JSONArray()).daftar { x -> Skp.tgl(x.optString("a"))?.let { a -> Skp.tgl(x.optString("z"))?.let { a to it } } }.filterNotNull()
            SkpHalaman(o.getString("jenis"), o.optBoolean("sibuk"), pasangan("skp"),
                (o.optJSONArray("periode") ?: JSONArray()).daftar { x -> Skp.tgl(x.optString("a"))?.let { a -> Skp.tgl(x.optString("z"))?.let { z -> SkpPeriode(a, z, Skp.tgl(x.optString("batas")), x.optString("nilai"), null) } } }.filterNotNull(),
                o.optJSONArray("rhk")?.let(Skp::rhkDari), pasangan("rentang"), o.optJSONObject("form")?.optString("jenis"), o.optString("pengumuman"))
        } catch (_: Exception) { null }
    }
}

/**
 * Penuntun di halaman e-Kinerja: dari halaman mana pun menuju halaman yang dibutuhkan, membaca periode, dan mengisi formulir.
 * Hanya hitungan, tanpa kelas Android. Dipanggil berkala dengan [terima]; perintahnya dijalankan pemanggil, jawabannya ke [jawaban].
 *
 * Aturan tetap: tidak pernah menekan OK, Hapus, Kirim, atau Ajukan. Menyimpan selalu dilakukan pengguna.
 */
class SkpMesin(val tugas: SkpTugas, private val hariIni: LocalDate, private val terbaca: (SkpTahun, String) -> Unit) {
    enum class Tahap { MASUK, JALAN, SIAP, MEMBUKA, TERISI, MEMASTIKAN, ARAHKAN, SELESAI, GAGAL }

    var tahap = Tahap.JALAN; private set
    var pesan = "Menyiapkan"; private set
    var indeks = 0; private set
    val tersimpan = mutableSetOf<Int>()
    val langkah get() = (tugas as? SkpTugas.Isi)?.langkah.orEmpty()
    val kini get() = langkah.getOrNull(indeks)
    /** Pengisian otomatis gagal di langkah ini: tawarkan salin manual. */
    var manual = false; private set

    private var tahun: Pair<LocalDate, LocalDate>? = null
    private var periodeTerbuka: Pair<LocalDate, LocalDate>? = null
    private var daftar: List<SkpPeriode> = emptyList()
    private val isi = linkedMapOf<Pair<LocalDate, LocalDate>, List<SkpRhk>>()
    private var pengumuman = ""
    var daftarTahun: List<Pair<LocalDate, LocalDate>> = emptyList(); private set

    private var aksiJenis: String? = null; private var aksiPada = 0L; private var ulang = 0; private var tunda = 0L
    private var sidik = ""; private var sidikPada = 0L
    private var disorot = -1; private var mintaBuka = false; private var tahapPada = 0L; private var menunggu = false

    val jumlahPeriode get() = daftar.size
    val jumlahTerbaca get() = isi.size

    /** Formulir berikutnya dibuka sendiri sesudah pengguna menekan OK. Berhenti bila dijeda, atau bila satu isian gagal. */
    var jeda = false; private set

    fun buka() { if (tahap == Tahap.SIAP) { jeda = false; mintaBuka = true } }
    fun jeda() { jeda = true }
    fun lewati() { if (tugas is SkpTugas.Isi && tahap != Tahap.SELESAI) maju() }
    /** Pengguna sudah menyalin dan menyimpan sendiri, atau mencoba lagi sesudah gagal. */
    fun cobaLagi() { if (tahap == Tahap.GAGAL) { tahap = Tahap.JALAN; ulang = 0; aksiJenis = null; sidik = ""; dibuka.clear() } }

    private fun maju() { indeks++; manual = false; mintaBuka = false; disorot = -1; tahap = if (indeks >= langkah.size) Tahap.SELESAI else Tahap.JALAN; pesan = "" }

    /** Pilih SKP yang berjalan hari ini; bila tidak ada, yang paling baru. */
    private fun pilihTahun(l: List<Pair<LocalDate, LocalDate>>): Pair<LocalDate, LocalDate>? = when (tugas) {
        is SkpTugas.Isi -> l.firstOrNull { it.first == tugas.tahunAwal && it.second == tugas.tahunAkhir }
        is SkpTugas.BuatPeriode -> l.firstOrNull { it.first == tugas.tahunAwal && it.second == tugas.tahunAkhir }
        is SkpTugas.Baca -> if (tugas.awal != null) l.firstOrNull { it.first == tugas.awal }
            else l.firstOrNull { hariIni in it.first..it.second } ?: l.maxByOrNull { it.second }
    }

    fun terima(h: SkpHalaman, pada: Long): SkpPerintah {
        if (tahap == Tahap.SELESAI || tahap == Tahap.GAGAL) return SkpPerintah.Tunggu
        if (h.pengumuman.isNotBlank()) pengumuman = h.pengumuman
        // Halaman harus tenang dulu (dua kali baca sama), karena isinya sering menyusul sesudah kerangkanya tampil
        val s = "${h.jenis}|${h.sibuk}|${h.skp.size}|${h.periode.map { it.awal }}|${h.rhk?.hashCode()}|${h.form}"
        if (s != sidik) { sidik = s; sidikPada = pada; return SkpPerintah.Tunggu }
        if (h.sibuk && pada - sidikPada < 8_000) return SkpPerintah.Tunggu
        // Saat memuat, halaman sempat kosong atau hanya berisi menu: jangan buru-buru dianggap halaman lain
        if (h.jenis in setOf("LUAR", "LAIN") && pada - sidikPada < 3_500) return SkpPerintah.Tunggu
        if (h.jenis != "BUKTI" && !(aksiJenis == "PENILAIAN" && h.jenis == "PENILAIAN")) periodeTerbuka = null

        // Sebuah tombol baru ditekan: tunggu halamannya berganti
        aksiJenis?.let { a ->
            if (h.jenis != a) { aksiJenis = null; ulang = 0 }
            else if (pada - aksiPada < 12_000L) return SkpPerintah.Tunggu
            else { aksiJenis = null; if (++ulang > 2) return gagal("Halaman e-Kinerja tidak berpindah. Coba muat ulang halamannya.") }
        }
        if (pada < tunda) return SkpPerintah.Tunggu

        when (h.jenis) {
            "MASUK", "LUAR" -> { tahap = Tahap.MASUK; pesan = if (h.jenis == "MASUK") "Masuk dulu dengan akun Anda" else "Buka layanan e-Kinerja seperti biasa"; return SkpPerintah.Tunggu }
        }
        if (tahap == Tahap.MASUK) tahap = Tahap.JALAN
        return when (tugas) { is SkpTugas.Baca -> membaca(h, pada); is SkpTugas.Isi -> mengisi(tugas, h, pada); is SkpTugas.BuatPeriode -> mengarahkan(tugas, h, pada) }
    }

    private fun aksi(h: SkpHalaman, pada: Long, p: SkpPerintah): SkpPerintah { aksiJenis = h.jenis; aksiPada = pada; sidik = ""; return p }
    private fun gagal(s: String): SkpPerintah { tahap = Tahap.GAGAL; pesan = s; return SkpPerintah.Tunggu }
    private fun q(s: String) = JSONObject.quote(s)

    /** Menuju halaman Penilaian SKP yang benar. Null bila sudah di sana. */
    private fun kePenilaian(h: SkpHalaman, pada: Long): SkpPerintah? = when (h.jenis) {
        "LAIN" -> { pesan = "Membuka menu SKP"; aksi(h, pada, SkpPerintah.Js("menu()")) }
        "DAFTAR" -> {
            if (h.skp.isNotEmpty()) daftarTahun = h.skp
            val t = pilihTahun(h.skp)
            if (t == null) { if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("SKP yang dicari tidak ada di daftar.") }
            else { tahun = t; pesan = "Membuka penilaian ${t.second.year}"; aksi(h, pada, SkpPerintah.Js("bukaSkp('${t.first}','${t.second}')")) }
        }
        "BUKTI" -> { pesan = pesan.ifBlank { "Kembali ke daftar periode" }; aksi(h, pada, mundur()) }
        "PENILAIAN" -> {
            val di = h.skp.firstOrNull()
            if (tahun == null && di != null && pilihTahun(listOf(di)) == di && (tugas != SkpTugas.Baca() || hariIni in di.first..di.second)) tahun = di
            if (tahun != null && (di == null || di == tahun)) null
            else { pesan = "Membuka menu SKP"; aksi(h, pada, SkpPerintah.Js("menu()")) }
        }
        else -> SkpPerintah.Tunggu
    }
    // Percobaan pertama memakai tombol Kembali milik e-Kinerja, berikutnya riwayat halaman
    private fun mundur() = if (ulang == 0) SkpPerintah.Js("kembali()") else SkpPerintah.Mundur

    private fun simpanBacaan() {
        val t = tahun ?: return
        terbaca(SkpTahun(t.first, t.second, daftar.map { p -> p.copy(rhk = isi[p.awal to p.akhir]?.takeIf { it.isNotEmpty() }) }.sortedBy { it.awal }, System.currentTimeMillis()), pengumuman)
    }

    private fun membaca(h: SkpHalaman, pada: Long): SkpPerintah {
        tahap = Tahap.JALAN
        if (h.jenis == "BUKTI") {
            val p = periodeTerbuka
            if (p != null && p !in isi && daftar.isNotEmpty()) {
                if (salahPeriode(h, p)) return gagal("Periode yang terbuka tidak sesuai. Coba baca ulang.")
                val r = h.rhk.orEmpty()
                if (r.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
                isi[p] = r; simpanBacaan()
            }
            pesan = "Terbaca ${isi.size} dari ${daftar.size} periode"
        } else kePenilaian(h, pada)?.let { return it }
        if (h.jenis == "PENILAIAN") {
            if (h.periode.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
            daftar = h.periode
            if (isi.isEmpty()) simpanBacaan()
        }
        val sisa = daftar.firstOrNull { (it.awal to it.akhir) !in isi && !it.awal.isAfter(hariIni) }
        if (sisa == null) { simpanBacaan(); tahap = Tahap.SELESAI; pesan = "Selesai dibaca"; return SkpPerintah.Tunggu }
        if (h.jenis == "BUKTI") return aksi(h, pada, mundur())
        pesan = "Membaca ${sisa.nama}"
        // Halamannya tidak pernah menampilkan tabel: lewati, ditandai belum terbaca
        if (terlaluSering(sisa.awal to sisa.akhir)) { isi[sisa.awal to sisa.akhir] = emptyList(); return SkpPerintah.Tunggu }
        return bukaPeriode(h, pada, sisa.awal, sisa.akhir)
    }

    private val dibuka = mutableMapOf<Pair<LocalDate, LocalDate>, Int>()
    private fun terlaluSering(p: Pair<LocalDate, LocalDate>): Boolean { dibuka[p] = (dibuka[p] ?: 0) + 1; return dibuka.getValue(p) > 3 }

    private fun bukaPeriode(h: SkpHalaman, pada: Long, a: LocalDate, z: LocalDate): SkpPerintah { periodeTerbuka = a to z; return aksi(h, pada, SkpPerintah.Js("bukaPeriode('$a','$z')")) }

    /** Halaman menyebut periode lain (bukan rentang setahun, bukan yang dibuka): jangan dibaca atau diisi. */
    private fun salahPeriode(h: SkpHalaman, p: Pair<LocalDate, LocalDate>): Boolean {
        val lain = h.rentang.filter { r -> r != p && daftar.any { it.sama(r.first, r.second) } }
        return lain.isNotEmpty() && p !in h.rentang
    }

    private fun mengisi(t: SkpTugas.Isi, h: SkpHalaman, pada: Long): SkpPerintah {
        val p = t.awal to t.akhir
        if (h.jenis == "BUKTI" && periodeTerbuka == null && p in h.rentang) periodeTerbuka = p
        if (h.jenis != "BUKTI" || periodeTerbuka != p) {
            if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1 }
            kePenilaian(h, pada)?.let { return it }
            daftar = h.periode
            if (h.periode.none { it.sama(t.awal, t.akhir) }) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("${Skp.namaPeriode(t.awal, t.akhir)} tidak ada di halaman penilaian.")
            if (terlaluSering(p)) return gagal("Tabel bukti dukung tidak terbuka.")
            pesan = "Membuka ${Skp.namaPeriode(t.awal, t.akhir)}"
            return bukaPeriode(h, pada, t.awal, t.akhir)
        }
        if (salahPeriode(h, p)) return gagal("Periode yang terbuka tidak sesuai. Pengisian dihentikan.")
        val r = h.rhk.orEmpty()
        if (r.isEmpty()) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("Tabel bukti dukung belum terbaca.")
        val l = kini ?: run { tahap = Tahap.SELESAI; return SkpPerintah.Tunggu }

        when (tahap) {
            Tahap.TERISI -> {
                if (h.form != null) return SkpPerintah.Tunggu
                tahap = Tahap.MEMASTIKAN; tahapPada = pada; pesan = "Memastikan tersimpan"
            }
            Tahap.MEMBUKA -> {
                if (menunggu) return SkpPerintah.Tunggu
                if (h.form == null) return if (pada - tahapPada < 7_000) SkpPerintah.Tunggu else { kembaliSiap("Formulirnya tidak terbuka. Coba lagi, atau salin isiannya."); SkpPerintah.Tunggu }
                menunggu = true
                return SkpPerintah.Js(if (l.jenis == "bukti") "isi('bukti',{nama:${q(l.satu)},url:${q(l.dua)}})" else "isi('realisasi',{realisasi:${q(l.satu)},sumber:${q(l.dua)}})")
            }
            else -> {}
        }
        // Angkanya boleh diubah pengguna di formulir: yang penting isinya sudah berubah dari sebelum dibuka
        val berubah = tahap == Tahap.MEMASTIKAN && sebelumDibuka != null && aspek(r, l).let { it != null && isian(it, l) != sebelumDibuka }
        if (h.form == null && (l.tersimpan(r) || berubah)) {
            dibuka.clear(); tersimpan += indeks; periodeBaru(t, r); maju(); return SkpPerintah.Tunggu
        }
        if (tahap == Tahap.MEMASTIKAN) {
            if (pada - tahapPada < 7_000) return SkpPerintah.Tunggu
            kembaliSiap("Belum tersimpan di e-Kinerja")
        }
        if (tahap != Tahap.SIAP) { tahap = Tahap.SIAP; if (!manual) pesan = "" }
        if (mintaBuka) {
            if (h.form != null) { mintaBuka = false; pesan = "Tutup dulu formulir yang terbuka"; return SkpPerintah.Tunggu }
            sebelumDibuka = aspek(r, l)?.let { isian(it, l) }
            mintaBuka = false; tahap = Tahap.MEMBUKA; tahapPada = pada; menunggu = true; pesan = "Membuka formulir"
            return SkpPerintah.Js("bukaForm(${q(l.no)},${q(l.rhk)},${q(l.aspek)},'${l.jenis}',${l.ganti})")
        }
        if (disorot != indeks && h.form == null) { disorot = indeks; tahapPada = pada; return SkpPerintah.Js("sorot(${q(l.no)},${q(l.rhk)},${q(l.aspek)},'${l.jenis}')") }
        // Jeda singkat supaya pengguna sempat melihat baris yang akan diisi
        if (!jeda && h.form == null && pada - tahapPada > 500) mintaBuka = true
        return SkpPerintah.Tunggu
    }

    private var sebelumDibuka: String? = null
    private fun aspek(r: List<SkpRhk>, l: SkpLangkah) = r.firstOrNull { it.rhk == l.rhk && it.no == l.no }?.aspek?.firstOrNull { it.aspek == l.aspek }
    private fun isian(a: SkpAspek, l: SkpLangkah) = if (l.jenis == "bukti") a.bukti.toString() else a.realisasi + "|" + a.sumber

    private fun kembaliSiap(s: String) { jeda = true; tahap = Tahap.SIAP; pesan = s; manual = true; menunggu = false }

    /** Isi periode yang baru diubah langsung masuk ringkasan, tanpa membaca ulang semuanya. */
    private fun periodeBaru(t: SkpTugas.Isi, r: List<SkpRhk>) {
        val th = tahun ?: (t.tahunAwal to t.tahunAkhir)
        val p = daftar.firstOrNull { it.sama(t.awal, t.akhir) } ?: SkpPeriode(t.awal, t.akhir, null, "", null)
        terbaca(SkpTahun(th.first, th.second, listOf(p.copy(rhk = r)), 0L), pengumuman)
    }

    private fun mengarahkan(t: SkpTugas.BuatPeriode, h: SkpHalaman, pada: Long): SkpPerintah {
        kePenilaian(h, pada)?.let { tahap = Tahap.JALAN; return it }
        if (h.periode.any { it.sama(t.awal, t.akhir) }) { tahap = Tahap.SELESAI; pesan = "${Skp.namaPeriode(t.awal, t.akhir)} sudah ada"; return SkpPerintah.Tunggu }
        val baru = tahap != Tahap.ARAHKAN
        tahap = Tahap.ARAHKAN; pesan = "Ketuk Tambah Periode Penilaian, pilih ${Skp.namaPeriode(t.awal, t.akhir)}, lalu OK"
        return if (baru) SkpPerintah.Js("sorotTambahPeriode()") else SkpPerintah.Tunggu
    }

    /** Jawaban halaman atas perintah terakhir. */
    fun jawaban(p: SkpPerintah.Js, jawab: String, pada: Long) {
        val ok = jawab.trim('"') == "ok"
        when {
            p.js.startsWith("isi(") -> { menunggu = false; if (ok) { tahap = Tahap.TERISI; pesan = "Sudah terisi. Periksa, lalu tekan OK" } else kembaliSiap("Kolomnya tidak bisa diisi otomatis. Salin isiannya.") }
            p.js.startsWith("bukaForm(") -> { menunggu = false; if (!ok) kembaliSiap("Tombolnya tidak ditemukan. Buka formulirnya sendiri, lalu salin isiannya.") }
            p.js.startsWith("sorot") -> {}
            // Tombol tidak ada: langsung coba cara lain, tidak perlu menunggu halaman berpindah
            !ok -> { aksiPada = pada - 60_000; tunda = pada + 700 }
        }
    }
}

/** Gabungkan bacaan baru ke ringkasan. [SkpTahun.dibaca] 0 berarti hanya periode yang ada di [t] yang diganti. */
fun SkpSemua.gabung(t: SkpTahun, p: String): SkpSemua {
    val lama = tahun.firstOrNull { it.awal == t.awal && it.akhir == t.akhir }
    val baru = if (t.dibaca != 0L) t.copy(periode = t.periode.map { x -> if (x.rhk != null) x else x.copy(rhk = lama?.periode?.firstOrNull { it.sama(x.awal, x.akhir) }?.rhk) })
    else (lama ?: t).let { l -> l.copy(periode = (l.periode.filter { x -> t.periode.none { it.sama(x.awal, x.akhir) } } + t.periode.map { x ->
        val d = l.periode.firstOrNull { it.sama(x.awal, x.akhir) }; x.copy(batas = x.batas ?: d?.batas, nilai = x.nilai.ifBlank { d?.nilai.orEmpty() }) }).sortedBy { it.awal }) }
    return copy(tahun = (tahun.filter { it !== lama } + baru).sortedByDescending { it.akhir }, pengumuman = p)
}
