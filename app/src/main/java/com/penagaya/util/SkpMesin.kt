package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Satu formulir e-Kinerja yang akan diisi. [jenis]: "bukti" (nama, tautan), "realisasi" (realisasi, sumber data), "aksi" (rencana aksi, target), "periode" (nama periode), "rhk" (bunyi RHK, jenisnya), "indikator" (indikator, target), atau "lampiran" (isi; [aspek] memuat nama bagiannya). */
data class SkpLangkah(
    val no: String, val rhk: String, val aspek: String, val jenis: String, val satu: String, val dua: String, val ganti: Boolean = false, val ulang: Int = 0
) {
    val judul get() = when (jenis) { "periode", "skp" -> "membuat $satu"; "aksi" -> "Rencana Aksi"; "rhk" -> "Tambah RHK"; "indikator" -> "Indikator $aspek"; "lampiran" -> "Lampiran, $aspek"; else -> (if (aspek.isBlank()) "" else "$aspek: ") + (if (jenis == "bukti") "Bukti Dukung" else "Realisasi") }
    /** Isian ini sudah tersimpan di e-Kinerja? */
    fun tersimpan(l: List<SkpRhk>): Boolean {
        if (jenis == "aksi") return barisAksi(l)?.rencana?.any { Skp.kunciTulisan(it.aksi) == Skp.kunciTulisan(satu) } == true
        val a = l.firstOrNull { it.rhk == rhk && it.no == no }?.aspek?.firstOrNull { it.aspek == aspek } ?: return false
        return if (jenis == "bukti") a.bukti.any { b -> if (b.url.isBlank()) b.nama.trim() == satu.trim() else Skp.kodeTautan(b.url) == Skp.kodeTautan(dua) }
        else a.realisasi.trim().equals(satu.trim(), true) && (dua.isBlank() || a.sumber.trim().equals(dua.trim(), true))
    }
    val milik get() = SkpRhk(no, "", rhk, "", false, emptyList(), emptyList(), ulang = ulang)
    /** Baris RHK ini di halaman Rencana Aksi. */
    fun barisAksi(l: List<SkpRhk>) = milik.let { m -> l.firstOrNull { it.kunci == m.kunci } ?: l.firstOrNull { it.dasar == m.dasar } }
}

sealed interface SkpTugas {
    /** Baca semua periode dari SKP tahun [awal]; null berarti SKP yang sedang berjalan. */
    data class Baca(val awal: LocalDate? = null) : SkpTugas
    data class Isi(val tahunAwal: LocalDate, val tahunAkhir: LocalDate, val awal: LocalDate, val akhir: LocalDate, val langkah: List<SkpLangkah>) : SkpTugas
    data class BuatPeriode(val tahunAwal: LocalDate, val tahunAkhir: LocalDate, val awal: LocalDate, val akhir: LocalDate, val langkah: List<SkpLangkah>) : SkpTugas
    /** SKP tahun baru. OK-nya selalu ditekan pengguna. */
    data class BuatSkp(val awal: LocalDate, val akhir: LocalDate, val pendekatan: String) : SkpTugas
    /** Susunan RHK di Penagaya diisikan ke Detil SKP yang masih Draf. RHK atasan dipilih pengguna, dan Ajukan SKP tidak pernah ditekan. */
    data class Susun(val awal: LocalDate, val akhir: LocalDate, val langkah: List<SkpLangkah>) : SkpTugas
    /** Hanya mengantar ke satu halaman e-Kinerja: Detil SKP, atau Profil bila [awal] null. */
    data class Buka(val awal: LocalDate?, val akhir: LocalDate?) : SkpTugas
}

/** Yang harus dijalankan di halaman. [js] dipanggil pada __pgSkp dari skp.js. */
sealed interface SkpPerintah {
    data object Tunggu : SkpPerintah
    data object Mundur : SkpPerintah
    data class Js(val js: String) : SkpPerintah
}

/** Halaman yang sedang terbuka, hasil __pgSkp.baca(). */
class SkpHalaman(val jenis: String, val sibuk: Boolean, val skp: List<Pair<LocalDate, LocalDate>>, val periode: List<SkpPeriode>, val rhk: List<SkpRhk>?,
    val rentang: List<Pair<LocalDate, LocalDate>>, val form: String?, val pengumuman: String,
    /** Isi halaman Rencana Aksi; hanya nomor, RHK, dan rencananya yang terisi. */ val aksi: List<SkpRhk>? = null,
    /** Semua SKP di daftar, termasuk yang masih disusun. */ val induk: List<SkpInduk> = emptyList(),
    /** Semua RHK di halaman Detil SKP. */ val susunan: List<SkpRhk>? = null,
    /** RHK atasan tiap RHK di [susunan], urutannya sama. */ val atasan: List<String> = emptyList(),
    /** Isi Lampiran di Detil SKP per bagian; null bila bagiannya belum tampil. */ val lampiran: Map<String, List<String>>? = null,
    /** Masa SKP yang tertulis di Detil SKP. */ val masa: Pair<LocalDate, LocalDate>? = null,
    /** RHK atasan yang terpilih di formulir Tambah RHK; kosong bila belum dipilih, null bila bukan formulir itu. */ val formAtasan: String? = null) {
    companion object {
        fun dari(s: String?): SkpHalaman? = try {
            val o = JSONObject(s ?: "")
            fun pasangan(n: String) = (o.optJSONArray(n) ?: JSONArray()).daftar { x -> Skp.tgl(x.optString("a"))?.let { a -> Skp.tgl(x.optString("z"))?.let { a to it } } }.filterNotNull()
            SkpHalaman(o.getString("jenis"), o.optBoolean("sibuk"), pasangan("skp"),
                (o.optJSONArray("periode") ?: JSONArray()).daftar { x -> Skp.tgl(x.optString("a"))?.let { a -> Skp.tgl(x.optString("z"))?.let { z -> SkpPeriode(a, z, Skp.tgl(x.optString("batas")), x.optString("nilai"), null) } } }.filterNotNull(),
                o.optJSONArray("rhk")?.let(Skp::rhkDari), pasangan("rentang"), o.optJSONObject("form")?.optString("jenis"), o.optString("pengumuman"), o.optJSONArray("aksi")?.let(Skp::rhkDari), Skp.indukDari(o), o.optJSONArray("susunan")?.let(Skp::rhkDari),
                o.optJSONArray("atasan")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty(),
                o.optJSONArray("lampiran")?.daftar { x -> Skp.kunciTulisan(x.optString("bagian")) to x.getJSONArray("isi").let { a -> List(a.length()) { a.optString(it) } } }?.toMap(),
                o.optJSONObject("masa")?.let { x -> Skp.tgl(x.optString("a"))?.let { a -> Skp.tgl(x.optString("z"))?.let { a to it } } },
                o.optJSONObject("form")?.takeIf { it.optString("jenis") == "rhk" }?.optString("atasan"))
        } catch (_: Exception) { null }
    }
}

/**
 * Penuntun di halaman e-Kinerja: dari halaman mana pun menuju halaman yang dibutuhkan, membaca periode, dan mengisi formulir.
 * Hanya hitungan, tanpa kelas Android. Dipanggil berkala dengan [terima]; perintahnya dijalankan pemanggil, jawabannya ke [jawaban].
 *
 * Aturan tetap: tidak pernah menekan Hapus, Kirim, atau Ajukan. OK ditekan pengguna, kecuali [otomatis] dinyalakannya sendiri;
 * itu pun hanya sekali per formulir, bila isinya persis yang disiapkan, dan tidak untuk membuat SKP, periode, atau RHK.
 */
class SkpMesin(val tugas: SkpTugas, private val hariIni: LocalDate, private val otomatis: Boolean = false, private val terbaca: (SkpTahun, String) -> Unit) {
    enum class Tahap { MASUK, JALAN, SIAP, MEMBUKA, TERISI, MEMASTIKAN, SELESAI, GAGAL }

    var tahap = Tahap.JALAN; private set
    var pesan = "Menyiapkan"; private set
    var indeks = 0; private set
    val tersimpan = mutableSetOf<Int>()
    val langkah get() = when (tugas) { is SkpTugas.Isi -> tugas.langkah; is SkpTugas.BuatPeriode -> tugas.langkah; is SkpTugas.Susun -> tugas.langkah; is SkpTugas.BuatSkp -> listOf(SkpLangkah("", "", "", "skp", Skp.namaSkp(tugas.awal, tugas.akhir), tugas.pendekatan)); is SkpTugas.Baca, is SkpTugas.Buka -> emptyList() }
    val kini get() = langkah.getOrNull(indeks)
    /** Pengisian otomatis gagal di langkah ini: tawarkan salin manual. */
    var manual = false; private set

    private var tahun: Pair<LocalDate, LocalDate>? = null
    private var periodeTerbuka: Pair<LocalDate, LocalDate>? = null
    private var daftar: List<SkpPeriode> = emptyList()
    private val isi = linkedMapOf<Pair<LocalDate, LocalDate>, List<SkpRhk>>()
    private var pengumuman = ""
    var daftarTahun: List<Pair<LocalDate, LocalDate>> = emptyList(); private set
    var induk: List<SkpInduk> = emptyList(); private set

    /** Berhenti karena sesi masuk e-Kinerja sepertinya habis: yang ditawarkan masuk ulang. */
    var sesiHabis = false; private set
    /** Sempat bekerja, lalu diminta masuk lagi di tengah jalan. */
    var terputus = false; private set
    private var pernahMasuk = false; private var terlempar = 0; private var gagalBuka = 0
    /** Berapa kali tujuan yang sama dibuka sejak kemajuan terakhir. */
    private val dituju = mutableMapOf<String, Int>()
    private fun adaKemajuan() { dituju.clear(); terlempar = 0; gagalBuka = 0 }
    private fun gagalSesi(s: String = "Halaman terus kembali dan tidak sampai ke tujuan. Sesi masuk Anda sepertinya habis."): SkpPerintah { sesiHabis = detilSejak < 0; return gagal(s) }

    private var aksiJenis: String? = null; private var aksiPada = 0L; private var ulang = 0; private var tunda = 0L
    private var sidik = ""; private var sidikPada = 0L; private var sibukPada = -10_000L
    /** Baru saja dikeluarkan e-Kinerja; halaman berikutnya adalah ASN Digital. */
    private var dikeluarkan = false
    private var disorot = -1; private var mintaBuka = false; private var tahapPada = 0L; private var menunggu = false

    val jumlahPeriode get() = daftar.size
    val jumlahTerbaca get() = isi.size

    /** Formulir berikutnya dibuka sendiri sesudah pengguna menekan OK. Berhenti bila dijeda, atau bila satu isian gagal. */
    var jeda = false; private set

    fun buka() { if (tahap == Tahap.SIAP) { jeda = false; mintaBuka = true; cariSejak = 0L } }
    fun jeda() { jeda = true }

    /** Langkah yang tombolnya tidak ada di halaman: dilewati, supaya yang lain tetap terisi. Tidak ada yang ditulis untuk langkah ini. */
    val tanpaTombol = linkedSetOf<Int>()
    private var cariSejak = 0L; private val beruntun = mutableListOf<Int>()
    private fun tombolTidakAda(tersembunyi: Boolean, pada: Long) {
        // Tombolnya bisa menyusul sesudah tabelnya tampil: cari lagi beberapa kali sebelum menyerah
        if (cariSejak == 0L) cariSejak = pada
        if (pada - cariSejak < if (beruntun.isEmpty()) 5_000L else 1_500L) { tahap = Tahap.SIAP; tahapPada = pada + 300; pesan = ""; return }
        // Di Detil SKP tombolnya hilang sekaligus begitu SKP-nya diajukan
        if (tugas is SkpTugas.Susun) { cariSejak = 0L; disorot = -1; gagal("Tombol isiannya tidak ada di Detil SKP. SKP ini mungkin sudah diajukan."); return }
        tanpaTombol += indeks; beruntun += indeks
        if (beruntun.map { langkah[it].rhk }.distinct().size >= 3) {
            // Berturut-turut di tiga RHK: bukan RHK-nya, melainkan periodenya yang belum bisa diisi
            val awal = beruntun.first(); tanpaTombol -= beruntun.toSet(); beruntun.clear(); indeks = awal; cariSejak = 0L; disorot = -1
            gagal(if (tersembunyi) "Tombol isiannya disembunyikan e-Kinerja di ukuran layar ini. Coba putar layar, lalu Coba Lagi." else "e-Kinerja tidak menampilkan tombol isian di periode ini. Coba muat ulang halamannya, atau periksa Rencana Aksi-nya.")
        } else maju()
    }

    /** Hasil pengisian sampai saat ini. Null bila bukan pengisian, atau berhenti sebelum ada yang tersimpan. */
    fun laporan(): SkpLaporan? = tugas.takeIf { it is SkpTugas.Isi || it is SkpTugas.Susun }?.takeIf { tahap == Tahap.SELESAI || tersimpan.isNotEmpty() }
        ?.let { SkpLaporan(it, tersimpan.toSet(), tanpaTombol.toSet(), indeks.coerceAtMost(langkah.size), if (tahap == Tahap.GAGAL) pesan.replace("Coba Lagi", "Lanjutkan") else "") }

    private var okDitekan = false; private var okSendiri = false
    /** Formulir yang terbuka ini akan (atau sedang) disimpan Penagaya; bila tidak, pengguna yang menekan OK. */
    val akanMenekan get() = otomatis && !okSendiri && (okDitekan || !jeda) && kini?.jenis !in setOf("periode", "skp", "rhk")
    /** Formulir Tambah RHK menunggu pengguna memilih RHK atasannya. */
    var perluAtasan = false; private set
    fun lewati() { if (tugas !is SkpTugas.Baca && tugas !is SkpTugas.Buka && tahap != Tahap.SELESAI) maju() }
    /** Pengguna sudah menyalin dan menyimpan sendiri, atau mencoba lagi sesudah gagal. */
    fun cobaLagi() { if (tahap == Tahap.GAGAL) { tahap = Tahap.JALAN; ulang = 0; aksiJenis = null; sidik = ""; dibuka.clear(); adaKemajuan(); sesiHabis = false } }

    private fun maju() { indeks++; okDitekan = false; okSendiri = false; manual = false; mintaBuka = false; perluAtasan = false; cobaAtasan = 0; cariSejak = 0L; disorot = -1; tahap = if (indeks >= langkah.size) Tahap.SELESAI else Tahap.JALAN; pesan = "" }

    /** Pilih SKP yang berjalan hari ini; bila tidak ada, yang paling baru. */
    private fun pilihTahun(l: List<Pair<LocalDate, LocalDate>>): Pair<LocalDate, LocalDate>? = when (tugas) {
        is SkpTugas.Isi -> l.firstOrNull { it.first == tugas.tahunAwal && it.second == tugas.tahunAkhir }
        is SkpTugas.BuatPeriode -> l.firstOrNull { it.first == tugas.tahunAwal && it.second == tugas.tahunAkhir }
        is SkpTugas.Baca -> if (tugas.awal != null) l.firstOrNull { it.first == tugas.awal }
            else l.firstOrNull { hariIni in it.first..it.second } ?: l.maxByOrNull { it.second }
        is SkpTugas.BuatSkp, is SkpTugas.Susun, is SkpTugas.Buka -> null
    }

    fun terima(h: SkpHalaman, pada: Long): SkpPerintah {
        if (tahap == Tahap.SELESAI || tahap == Tahap.GAGAL) return SkpPerintah.Tunggu
        if (detilSejak >= 0 && pada - detilSejak > 45_000) return selesaiBaca()
        if (h.pengumuman.isNotBlank()) pengumuman = h.pengumuman
        if (h.induk.isNotEmpty()) induk = h.induk
        // Halaman harus tenang dulu (dua kali baca sama), karena isinya sering menyusul sesudah kerangkanya tampil
        if (h.sibuk) sibukPada = pada
        val s = "${h.jenis}|${h.skp.size}|${h.induk.hashCode()}|${h.periode.map { it.awal }}|${h.rhk?.hashCode()}|${h.aksi?.hashCode()}|${h.susunan?.hashCode()}|${h.lampiran?.hashCode()}|${h.form}"
        if (s != sidik) { sidik = s; sidikPada = pada; return SkpPerintah.Tunggu }
        if (h.sibuk && pada - sidikPada < 12_000) return SkpPerintah.Tunggu
        // Saat memuat, halaman sempat kosong atau hanya berisi menu: jangan buru-buru dianggap halaman lain
        if (h.jenis in setOf("LUAR", "LAIN") && (pada - sidikPada < 3_500 || pada - sidikPada < 10_000 && pada - sibukPada < 1_500)) return SkpPerintah.Tunggu
        if (h.jenis != "BUKTI" && h.jenis != "AKSI" && !(aksiJenis == "PENILAIAN" && h.jenis == "PENILAIAN")) periodeTerbuka = null

        // Sebuah tombol baru ditekan: tunggu halamannya berganti
        aksiJenis?.let { a ->
            if (h.jenis != a) { aksiJenis = null; ulang = 0 }
            else if (pada - aksiPada < 12_000L) return SkpPerintah.Tunggu
            else { aksiJenis = null; if (++ulang > 2) return gagalSesi("Halaman e-Kinerja tidak berpindah. Sesi masuk Anda mungkin habis.") }
        }
        if (pada < tunda) return SkpPerintah.Tunggu

        // Semua periodenya sudah tersimpan: jangan minta masuk lagi hanya untuk Detil SKP
        if (detilSejak >= 0 && h.jenis in setOf("SESI", "KELUAR", "MASUK", "LUAR")) return selesaiBaca()
        when (h.jenis) {
            "SESI" -> return gagalSesi("Sesi masuk e-Kinerja sudah habis.")
            "KELUAR" -> {
                if (tahap != Tahap.MASUK && pernahMasuk && ++terlempar > 2) return gagalSesi()
                dikeluarkan = true; terputus = pernahMasuk; tahap = Tahap.MASUK; pesan = "Memeriksa sesi e-Kinerja"; return SkpPerintah.Tunggu
            }
            "MASUK", "LUAR" -> {
                // Layanan Kinerja hanya bisa dibuka dari ASN Digital yang sudah masuk. Kalau tetap ditolak, sesinya tinggal separuh: jangan dibiarkan berputar
                if (dikeluarkan) { dikeluarkan = false; if (h.jenis == "LUAR" && !pernahMasuk) return gagalSesi("e-Kinerja menolak sesi yang lama. Masuk ulang sekali, lalu Penagaya melanjutkan sendiri.") }
                if (tahap != Tahap.MASUK && pernahMasuk && ++terlempar > 2) return gagalSesi()
                terputus = pernahMasuk
                tahap = Tahap.MASUK; pesan = (if (terputus) "Sesi masuk habis. " else "") + if (h.jenis == "MASUK") (if (terputus) "Masuk lagi dengan akun Anda" else "Masuk dulu dengan akun Anda") else if (terputus) "Buka lagi Layanan Individu ASN, lalu Kinerja" else "Buka Layanan Individu ASN, lalu Kinerja"; return SkpPerintah.Tunggu
            }
        }
        if (tahap == Tahap.MASUK) tahap = Tahap.JALAN
        terputus = false; dikeluarkan = false; if (h.jenis != "LAIN") pernahMasuk = true
        return when (tugas) { is SkpTugas.Baca -> membaca(h, pada); is SkpTugas.Isi -> mengisi(tugas, h, pada); is SkpTugas.BuatPeriode -> membuat(tugas, h, pada); is SkpTugas.BuatSkp -> membuatSkp(tugas, h, pada); is SkpTugas.Susun -> menyusun(tugas, h, pada); is SkpTugas.Buka -> membuka(tugas, h, pada) }
    }

    private fun aksi(h: SkpHalaman, pada: Long, p: SkpPerintah): SkpPerintah {
        // Tujuan yang sama terus dibuka tanpa hasil: halamannya berputar-putar. Halaman periode punya batasnya sendiri
        val tuju = (p as? SkpPerintah.Js)?.js ?: "mundur"
        if (!tuju.startsWith("bukaPeriode(")) { dituju[tuju] = (dituju[tuju] ?: 0) + 1; if (dituju.getValue(tuju) > 3) return gagalSesi() }
        aksiJenis = h.jenis; aksiPada = pada; sidik = ""; return p
    }
    private fun gagal(s: String): SkpPerintah { if (detilSejak >= 0) return selesaiBaca(); tahap = Tahap.GAGAL; pesan = s; return SkpPerintah.Tunggu }
    private fun q(s: String) = JSONObject.quote(s)

    /** Menuju halaman Penilaian SKP yang benar. Null bila sudah di sana. */
    private fun kePenilaian(h: SkpHalaman, pada: Long): SkpPerintah? = when (h.jenis) {
        "LAIN", "DETIL" -> { pesan = "Membuka menu SKP"; aksi(h, pada, SkpPerintah.Js("menu()")) }
        "DAFTAR" -> {
            if (h.skp.isNotEmpty()) daftarTahun = h.skp
            val t = pilihTahun(h.skp)
            if (t == null) { if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("SKP yang dicari tidak ada di daftar.") }
            else { tahun = t; pesan = "Membuka penilaian ${t.second.year}"; aksi(h, pada, SkpPerintah.Js("bukaSkp('${t.first}','${t.second}')")) }
        }
        "BUKTI", "AKSI" -> { pesan = pesan.ifBlank { "Kembali ke daftar periode" }; aksi(h, pada, mundur()) }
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
        terbaca(SkpTahun(t.first, t.second, daftar.map { p -> p.copy(rhk = isi[p.awal to p.akhir]?.takeIf { it.isNotEmpty() }) }.sortedBy { it.awal }, System.currentTimeMillis(), susunan), pengumuman)
    }

    // Detil SKP dibaca paling akhir, sesudah semua periode tersimpan: bila halamannya tidak terbuka, bacaannya tetap utuh
    private var susunan = emptyList<SkpRhk>(); private var detilSejak = -1L; private var detilDibuka = 0
    private fun selesaiBaca(): SkpPerintah { detilSejak = -1; tahap = Tahap.SELESAI; pesan = "Selesai dibaca"; return SkpPerintah.Tunggu }
    private fun membacaDetil(h: SkpHalaman, pada: Long): SkpPerintah {
        val t = tahun ?: return selesaiBaca(); pesan = "Membaca semua RHK"
        if (h.jenis == "DETIL") {
            val r = Skp.samakan(h.susunan.orEmpty(), isi.values.flatten()); if (r.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
            // RHK di periodenya harus dikenali di sini; bila tidak, halamannya bukan milik SKP ini
            val ada = isi.values.flatten().map { it.kunci }.toSet(); val kenal = r.map { it.kunci }.toSet()
            if (r.isNotEmpty() && ada.count { it in kenal } * 2 >= ada.size) { susunan = r; simpanBacaan() }
            return selesaiBaca()
        }
        if (h.jenis != "DAFTAR") return aksi(h, pada, SkpPerintah.Js("menu()"))
        return if (++detilDibuka > 2) selesaiBaca() else aksi(h, pada, SkpPerintah.Js("bukaDetil('${t.first}','${t.second}')"))
    }

    private fun membaca(h: SkpHalaman, pada: Long): SkpPerintah {
        tahap = Tahap.JALAN
        if (detilSejak >= 0) return membacaDetil(h, pada)
        // SKP yang masih disusun belum punya penilaian: cukup statusnya yang dicatat
        if (h.jenis == "DAFTAR") h.induk.firstOrNull { !it.nilai && ((tugas as SkpTugas.Baca).awal == it.awal || (tugas.awal == null && h.skp.isEmpty())) }?.let {
            tahun = it.awal to it.akhir; daftarTahun = h.skp; daftar = emptyList(); simpanBacaan(); tahap = Tahap.SELESAI; pesan = "Selesai dibaca"; return SkpPerintah.Tunggu
        }
        // Mulai dari halaman bukti yang masih terbuka (mis. sesudah mengisi): ke daftar periode dulu, jangan dianggap sudah selesai
        if (h.jenis == "BUKTI" && daftar.isEmpty()) { pesan = "Kembali ke daftar periode"; return aksi(h, pada, mundur()) }
        if (h.jenis == "BUKTI") {
            val p = periodeTerbuka
            if (p != null && p !in isi && daftar.isNotEmpty()) {
                if (salahPeriode(h, p)) return gagal("Periode yang terbuka tidak sesuai. Coba baca ulang.")
                val r = h.rhk.orEmpty()
                if (r.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
                // Tombol isiannya bisa menyusul sesudah tabelnya: tunggu sebentar sebelum dicatat tidak ada
                if (r.any { x -> x.aspek.any { !it.tombol } } && pada - sidikPada < 2_500) return SkpPerintah.Tunggu
                isi[p] = r; adaKemajuan(); simpanBacaan()
            }
            pesan = "Terbaca ${isi.size} dari ${daftar.size} periode"
        } else kePenilaian(h, pada)?.let { return it }
        if (h.jenis == "PENILAIAN") {
            if (h.periode.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
            daftar = h.periode
            if (isi.isEmpty()) simpanBacaan()
        }
        val sisa = daftar.firstOrNull { (it.awal to it.akhir) !in isi && !it.awal.isAfter(hariIni) }
        if (sisa == null) { simpanBacaan(); adaKemajuan(); detilSejak = pada; return membacaDetil(h, pada) }
        if (h.jenis == "BUKTI") return aksi(h, pada, mundur())
        pesan = "Membaca ${sisa.nama}"
        // Halamannya tidak pernah menampilkan tabel: lewati, ditandai belum terbaca
        if (terlaluSering(sisa.awal to sisa.akhir)) { if (++gagalBuka > 1) return gagalSesi(); isi[sisa.awal to sisa.akhir] = emptyList(); return SkpPerintah.Tunggu }
        return bukaPeriode(h, pada, sisa.awal, sisa.akhir)
    }

    private val dibuka = mutableMapOf<Pair<LocalDate, LocalDate>, Int>()
    private fun terlaluSering(p: Pair<LocalDate, LocalDate>): Boolean { dibuka[p] = (dibuka[p] ?: 0) + 1; return dibuka.getValue(p) > 3 }

    private fun bukaPeriode(h: SkpHalaman, pada: Long, a: LocalDate, z: LocalDate): SkpPerintah { periodeTerbuka = a to z; return aksi(h, pada, SkpPerintah.Js("bukaPeriode('$a','$z')")) }

    /**
     * Halaman menyebut periode lain: jangan dibaca atau diisi. Rentang setahun tidak dihitung sebagai periode lain, karena
     * masa SKP-nya sendiri juga ditulis di halaman tiap triwulan.
     */
    private fun salahPeriode(h: SkpHalaman, p: Pair<LocalDate, LocalDate>): Boolean {
        val lain = h.rentang.filter { r -> r != p && !tahunan(r.first, r.second) && daftar.any { it.sama(r.first, r.second) } }
        return lain.isNotEmpty() && (tahunan(p.first, p.second) || p !in h.rentang)
    }

    private fun mengisi(t: SkpTugas.Isi, h: SkpHalaman, pada: Long): SkpPerintah {
        val p = t.awal to t.akhir
        if (h.jenis == "BUKTI" && periodeTerbuka == null && p in h.rentang && !tahunan(p.first, p.second)) periodeTerbuka = p
        if (h.jenis != "BUKTI" || periodeTerbuka != p) {
            if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1; manual = false }
            kePenilaian(h, pada)?.let { return it }
            daftar = h.periode
            if (h.periode.none { it.sama(t.awal, t.akhir) }) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("${Skp.namaPeriode(t.awal, t.akhir)} tidak ada di halaman penilaian.")
            if (terlaluSering(p)) return gagal("Tabel Bukti Dukung tidak terbuka.")
            pesan = "Membuka ${Skp.namaPeriode(t.awal, t.akhir)}"
            return bukaPeriode(h, pada, t.awal, t.akhir)
        }
        if (salahPeriode(h, p)) return gagal("Periode yang terbuka tidak sesuai. Pengisian dihentikan.")
        val r = h.rhk.orEmpty()
        if (r.isEmpty()) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("Tabel Bukti Dukung belum terbaca.")
        val l = kini ?: run { tahap = Tahap.SELESAI; return SkpPerintah.Tunggu }
        return isiLangkah(h, pada, l.tersimpan(r), aspek(r, l)?.let { isian(it, l) },
            sorot = "sorot(${q(l.no)},${q(l.rhk)},${q(l.aspek)},'${l.jenis}')", buka = "bukaForm(${q(l.no)},${q(l.rhk)},${q(l.aspek)},'${l.jenis}',${l.ganti})",
            isi = if (l.jenis == "bukti") "isi('bukti',{nama:${q(l.satu)},url:${q(l.dua)}})" else "isi('realisasi',{realisasi:${q(l.satu)},sumber:${q(l.dua)}})") { periodeBaru(t, r) }
    }

    /** SKP tahun baru, dari halaman Daftar SKP. Penagaya mengisi tanggal dan pendekatannya, pengguna yang menekan OK. */
    private fun membuatSkp(t: SkpTugas.BuatSkp, h: SkpHalaman, pada: Long): SkpPerintah {
        if (kini == null) { tahap = Tahap.SELESAI; return SkpPerintah.Tunggu }
        if (h.jenis != "DAFTAR") { if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1; manual = false; pesan = "Membuka daftar SKP" }; return aksi(h, pada, SkpPerintah.Js("menu()")) }
        // Daftar yang belum selesai dimuat jangan dianggap "belum ada", nanti SKP-nya jadi dobel
        if (h.induk.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
        val nama = Skp.namaSkp(t.awal, t.akhir)
        // Rentang yang sebagian sama berarti sudah ada SKP di tahun itu, mungkin dibuat pengguna sendiri
        if (h.form == null) h.induk.firstOrNull { !it.awal.isAfter(t.akhir) && !it.akhir.isBefore(t.awal) && (it.awal != t.awal || it.akhir != t.akhir) }?.let {
            return gagal("Sudah ada ${Skp.namaSkp(it.awal, it.akhir)} di daftar e-Kinerja, jadi $nama tidak dibuat.")
        }
        return isiLangkah(h, pada, h.induk.any { it.awal == t.awal && it.akhir == t.akhir }, null, "sorotTambahSkp()", "formSkp()",
            "isi('skp',{awal:'${t.awal}',akhir:'${t.akhir}',pendekatan:${q(t.pendekatan)}})", tungguSimpan = 15_000, gagalSimpan = "$nama belum terlihat di daftar") {
            daftarTahun = h.skp; terbaca(SkpTahun(t.awal, t.akhir, emptyList(), 0L), pengumuman)
        }
    }

    // Detil SKP yang terbuka ini dibuka mesin dari Daftar SKP, jadi pasti milik SKP yang dituju
    private var diantar = false; private var sejakDetil = -1L
    /** Bunyi RHK di halaman, bila pengguna mengubahnya di formulir sebelum menekan OK. */
    private val alih = mutableMapOf<String, String>(); private var rhkSebelum = emptySet<String>()
    private var cobaAtasan = 0; private var tujuAtasan = ""

    /** Susunan RHK ke Detil SKP: semua RHK dulu, lalu indikator dan targetnya, lalu Lampiran. Yang sudah ada dilewati, tidak ada yang diubah atau dihapus. */
    private fun menyusun(t: SkpTugas.Susun, h: SkpHalaman, pada: Long): SkpPerintah {
        val l = kini ?: run { tahap = Tahap.SELESAI; return SkpPerintah.Tunggu }
        val nama = Skp.namaSkp(t.awal, t.akhir); val cocok = h.masa == t.awal to t.akhir
        if (h.jenis != "DETIL" || !(cocok || diantar && h.masa == null)) {
            if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1; manual = false }
            sejakDetil = -1L
            if (h.jenis == "DETIL" && diantar) return gagal("Detil SKP yang terbuka bukan $nama. Pengisian dihentikan.")
            diantar = false
            if (h.jenis != "DAFTAR") { pesan = "Membuka daftar SKP"; return aksi(h, pada, SkpPerintah.Js("menu()")) }
            val x = h.induk.firstOrNull { it.awal == t.awal && it.akhir == t.akhir }
                ?: return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("$nama belum ada di e-Kinerja. Buat SKP-nya dulu.")
            if (x.tahap != SkpInduk.Tahap.DRAF) return gagal("$nama ${if (x.tahap == SkpInduk.Tahap.PENGAJUAN) "sudah diajukan" else "sudah disetujui"}, jadi tidak bisa diisi lagi.")
            diantar = true; pesan = "Membuka Detil SKP"; return aksi(h, pada, SkpPerintah.Js("bukaDetil('${t.awal}','${t.akhir}')"))
        }
        // Tabel yang belum selesai dimuat jangan dianggap kosong, nanti RHK-nya jadi dobel
        if (sejakDetil < 0) sejakDetil = pada
        val r = h.susunan.orEmpty()
        if (h.form == null && (h.lampiran == null || r.isEmpty()) && pada - maxOf(sejakDetil, sidikPada) < (if (h.lampiran == null) 8_000 else 2_500)) return SkpPerintah.Tunggu
        fun milik(x: SkpLangkah): SkpRhk? { val k = Skp.kunciTulisan(alih[x.no] ?: x.rhk); return r.filter { Skp.kunciTulisan(it.rhk) == k }.getOrNull(if (x.no in alih) 0 else x.ulang) }
        return when (l.jenis) {
            "rhk" -> {
                // RHK atasan disamakan dengan RHK sebelumnya; pengguna tetap yang memeriksa dan menekan OK
                val dulu = t.langkah.take(indeks).lastOrNull { it.jenis == "rhk" && milik(it) != null }?.let { h.atasan.getOrNull(r.indexOf(milik(it))) }
                tujuAtasan = dulu?.ifBlank { null } ?: h.atasan.lastOrNull { it.isNotBlank() }.orEmpty()
                isiLangkah(h, pada, milik(l) != null, "${r.size}", "sorotRhkBaru()", "formRhk()", "isi('rhk',{rhk:${q(l.satu)},jenis:${q(l.dua)}})", tungguSimpan = 12_000) {
                    if (milik(l) == null) r.firstOrNull { Skp.kunciTulisan(it.rhk) !in rhkSebelum }?.let { alih[l.no] = it.rhk }
                }.also { if (h.form == null && tahap == Tahap.MEMBUKA) rhkSebelum = r.map { x -> Skp.kunciTulisan(x.rhk) }.toSet() }
            }
            "indikator" -> {
                // RHK-nya dilewati pengguna: indikatornya ikut dilewati
                val x = milik(l) ?: run { if (h.form == null) maju(); return SkpPerintah.Tunggu }
                val s = "${q(x.rhk)},${r.take(r.indexOf(x)).count { Skp.kunciTulisan(it.rhk) == Skp.kunciTulisan(x.rhk) }}"
                isiLangkah(h, pada, x.aspek.any { it.aspek.equals(l.aspek, true) }, x.aspek.toString(), "sorotDetil($s)", "formIndikator($s)",
                    "isi('indikator',{aspek:${q(l.aspek)},indikator:${q(l.satu)},target:${q(l.dua)}})", tungguSimpan = 12_000) {}
            }
            else -> {
                val isi = h.lampiran?.get(Skp.kunciTulisan(l.aspek)) ?: return gagal("Bagian Lampiran belum terbaca di Detil SKP.")
                isiLangkah(h, pada, isi.isNotEmpty(), null, "sorotLampiran(${q(l.aspek)})", "formLampiran(${q(l.aspek)})", "isi('lampiran',{bagian:${q(l.aspek)},isi:${q(l.satu)}})", tungguSimpan = 12_000) {}
            }
        }
    }

    /** Di formulir Tambah RHK: mencoba menyamakan RHK atasan, lalu menyerahkannya ke pengguna bila tidak bisa. */
    private fun memilihAtasan(h: SkpHalaman): SkpPerintah? {
        if (!h.formAtasan.isNullOrBlank()) {
            perluAtasan = false
            pesan = if (cobaAtasan > 0 && Skp.kunciTulisan(tujuAtasan) == Skp.kunciTulisan(h.formAtasan)) "RHK atasan disamakan dengan RHK sebelumnya. Periksa, lalu tekan OK" else "Sudah terisi. Periksa, lalu tekan OK"
            return null
        }
        if (tujuAtasan.isNotBlank() && cobaAtasan in 0..11) { cobaAtasan++; return SkpPerintah.Js("pilihAtasan(${q(tujuAtasan)})") }
        perluAtasan = true; pesan = if (jenisSendiri) "Pilih RHK atasan dan Jenis RHK ${kini?.dua}, lalu tekan OK" else "Pilih RHK atasan yang sesuai, lalu tekan OK"
        return null
    }
    private var jenisSendiri = false

    private fun membuka(t: SkpTugas.Buka, h: SkpHalaman, pada: Long): SkpPerintah {
        tahap = Tahap.JALAN
        if (t.awal == null) { pesan = "Membuka Profil"; return aksi(h, pada, SkpPerintah.Js("bukaProfil()")) }
        if (h.jenis != "DAFTAR") { pesan = "Membuka daftar SKP"; return aksi(h, pada, SkpPerintah.Js("menu()")) }
        if (h.induk.none { it.awal == t.awal && it.akhir == t.akhir }) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("SKP yang dicari tidak ada di daftar.")
        pesan = "Membuka Detil SKP"; return aksi(h, pada, SkpPerintah.Js("bukaDetil('${t.awal}','${t.akhir}')"))
    }

    /** Buat periodenya, lalu isi rencana aksi tiap RHK. Yang sudah ada dilewati, supaya tidak dobel. */
    private fun membuat(t: SkpTugas.BuatPeriode, h: SkpHalaman, pada: Long): SkpPerintah {
        val p = t.awal to t.akhir; val nama = Skp.namaPeriode(t.awal, t.akhir)
        val l = kini ?: run { tahap = Tahap.SELESAI; return SkpPerintah.Tunggu }
        if (l.jenis == "periode") {
            kePenilaian(h, pada)?.let { if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1; manual = false }; return it }
            // Daftar yang belum selesai dimuat jangan dianggap "belum ada", nanti periodenya jadi dobel
            if (h.periode.isEmpty() && pada - sidikPada < 6_000) return SkpPerintah.Tunggu
            daftar = h.periode
            return isiLangkah(h, pada, h.periode.any { it.sama(t.awal, t.akhir) }, null, "sorotTambahPeriode()", "formPeriode()",
                "isi('periode',{cari:${q(Skp.polaPeriode(t.awal, t.akhir))},tahun:${t.akhir.year}})", tungguSimpan = 15_000, gagalSimpan = "$nama belum terlihat di daftar") {}
        }
        if (h.jenis != "AKSI" || periodeTerbuka != p) {
            if (tahap != Tahap.MEMASTIKAN) { tahap = Tahap.JALAN; disorot = -1; manual = false }
            kePenilaian(h, pada)?.let { return it }
            daftar = h.periode
            if (h.periode.none { it.sama(t.awal, t.akhir) }) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("$nama belum ada di halaman penilaian.")
            if (terlaluSering(p)) return gagal("Halaman Rencana Aksi tidak terbuka.")
            pesan = "Membuka Rencana Aksi $nama"; periodeTerbuka = p
            return aksi(h, pada, SkpPerintah.Js("bukaAksi('${t.awal}','${t.akhir}')"))
        }
        if (salahPeriode(h, p)) return gagal("Periode yang terbuka tidak sesuai. Pengisian dihentikan.")
        val r = h.aksi.orEmpty()
        if (r.isEmpty()) return if (pada - sidikPada < 6_000) SkpPerintah.Tunggu else gagal("Tabel Rencana Aksi belum terbaca.")
        val kini = l.barisAksi(r)?.rencana?.toString()
        val ke = if (l.ulang > 0) ",${l.ulang}" else ""
        return isiLangkah(h, pada, l.tersimpan(r), kini, "sorotAksi(${q(l.rhk)}$ke)", "formAksi(${q(l.rhk)}$ke)", "isi('aksi',{aksi:${q(l.satu)},target:${q(l.dua)}})") {}
    }

    /**
     * Satu formulir dari awal sampai terbukti tersimpan. Dipakai semua jenis isian, supaya aturannya sama:
     * OK ditekan pengguna, dan berhenti bila ditutup atau belum tersimpan.
     */
    private fun isiLangkah(
        h: SkpHalaman, pada: Long, sudah: Boolean, sidikIsi: String?, sorot: String, buka: String, isi: String,
        tungguSimpan: Long = 7_000, gagalSimpan: String = "Belum tersimpan di e-Kinerja", sesudah: () -> Unit
    ): SkpPerintah {
        when (tahap) {
            Tahap.TERISI -> {
                if (h.form != null) {
                    if (kini?.jenis == "rhk" && h.form == "rhk") return memilihAtasan(h) ?: SkpPerintah.Tunggu
                    if (akanMenekan) {
                        // Isinya sempat terlihat dulu, dan pengguna sempat menekan Jeda
                        if (!okDitekan) { if (pada - tahapPada > 1_500) { okDitekan = true; tahapPada = pada; return SkpPerintah.Js(isi.replaceFirst("isi(", "tekanOk(")) } }
                        else if (pada - tahapPada > 10_000) sendiri("Formulirnya belum tertutup. Periksa, lalu tekan OK sendiri")
                    }
                    return SkpPerintah.Tunggu
                }
                tahap = Tahap.MEMASTIKAN; tahapPada = pada; pesan = "Memastikan tersimpan"
            }
            Tahap.MEMBUKA -> {
                if (menunggu) return SkpPerintah.Tunggu
                if (h.form == null) return if (pada - tahapPada < 7_000) SkpPerintah.Tunggu else { kembaliSiap("Formulirnya tidak terbuka. Coba lagi, atau salin isiannya."); SkpPerintah.Tunggu }
                menunggu = true
                return SkpPerintah.Js(isi)
            }
            else -> {}
        }
        // Angkanya boleh diubah pengguna di formulir: yang penting isinya sudah berubah dari sebelum dibuka
        // OK otomatis lebih ketat: yang tersimpan harus persis yang disiapkan, kalau tidak pengisian berhenti
        val berubah = !okDitekan && tahap == Tahap.MEMASTIKAN && sebelumDibuka != null && sidikIsi != null && sidikIsi != sebelumDibuka
        if (h.form == null && (sudah || berubah)) {
            dibuka.clear(); beruntun.clear(); tersimpan += indeks; adaKemajuan(); sesudah(); maju(); return SkpPerintah.Tunggu
        }
        if (tahap == Tahap.MEMASTIKAN) {
            if (pada - tahapPada < tungguSimpan) return SkpPerintah.Tunggu
            kembaliSiap(gagalSimpan)
        }
        if (tahap != Tahap.SIAP) { tahap = Tahap.SIAP; if (!manual) pesan = "" }
        if (mintaBuka) {
            // Formulir periode hanya satu, jadi yang sudah terbuka boleh langsung diisi
            if (h.form in setOf("periode", "skp") && kini?.jenis == h.form) { mintaBuka = false; tahap = Tahap.MEMBUKA; tahapPada = pada; menunggu = true; return SkpPerintah.Js(isi) }
            if (h.form != null) { mintaBuka = false; pesan = "Tutup dulu formulir yang terbuka"; return SkpPerintah.Tunggu }
            sebelumDibuka = sidikIsi
            mintaBuka = false; tahap = Tahap.MEMBUKA; tahapPada = pada; menunggu = true; pesan = "Membuka formulir"
            return SkpPerintah.Js(buka)
        }
        if (disorot != indeks && h.form == null) { disorot = indeks; tahapPada = pada; return SkpPerintah.Js(sorot) }
        // Jeda singkat supaya pengguna sempat melihat baris yang akan diisi
        if (!jeda && h.form == null && pada - tahapPada > 500) mintaBuka = true
        return SkpPerintah.Tunggu
    }

    private var sebelumDibuka: String? = null
    private fun aspek(r: List<SkpRhk>, l: SkpLangkah) = r.firstOrNull { it.rhk == l.rhk && it.no == l.no }?.aspek?.firstOrNull { it.aspek == l.aspek }
    private fun isian(a: SkpAspek, l: SkpLangkah) = if (l.jenis == "bukti") a.bukti.toString() else a.realisasi + "|" + a.sumber

    /** Formulir ini diserahkan ke pengguna; formulir berikutnya kembali otomatis. */
    private fun sendiri(s: String) { okSendiri = true; okDitekan = false; pesan = s }
    private fun kembaliSiap(s: String) { jeda = true; tahap = Tahap.SIAP; pesan = s; manual = true; menunggu = false }

    /** Isi periode yang baru diubah langsung masuk ringkasan, tanpa membaca ulang semuanya. */
    private fun periodeBaru(t: SkpTugas.Isi, r: List<SkpRhk>) {
        val th = tahun ?: (t.tahunAwal to t.tahunAkhir)
        val p = daftar.firstOrNull { it.sama(t.awal, t.akhir) } ?: SkpPeriode(t.awal, t.akhir, null, "", null)
        terbaca(SkpTahun(th.first, th.second, listOf(p.copy(rhk = r)), 0L), pengumuman)
    }

    /** Jawaban halaman atas perintah terakhir. */
    fun jawaban(p: SkpPerintah.Js, jawab: String, pada: Long) {
        val ok = jawab.trim('"') == "ok"
        when {
            p.js.startsWith("tekanOk(") -> if (!ok) sendiri(if ("isian berubah" in jawab) "Isiannya berbeda dari yang disiapkan. Periksa, lalu tekan OK sendiri" else "Tombol OK-nya meragukan. Periksa, lalu tekan OK sendiri")
            p.js.startsWith("isi(") && "pilih sendiri" in jawab -> { menunggu = false; okDitekan = false; okSendiri = true; tahapPada = pada; tahap = Tahap.TERISI; jenisSendiri = true
                pesan = if (kini?.jenis == "indikator") "Pilih Aspek ${kini?.aspek} sendiri, lalu tekan OK" else "Tanggalnya sudah terisi. Pilih Pendekatan ${kini?.dua} sendiri, lalu tekan OK" }
            p.js.startsWith("pilihAtasan(") -> if (!ok && "tunggu" !in jawab && "sudah dipilih" !in jawab) cobaAtasan = 99
            p.js.startsWith("isi(") -> { menunggu = false; if (ok) { okDitekan = false; okSendiri = false; jenisSendiri = false; tahapPada = pada; tahap = Tahap.TERISI; pesan = "Sudah terisi. Periksa, lalu tekan OK" } else kembaliSiap(if ("sudah berisi" in jawab) "Bagian ini sudah berisi di e-Kinerja, jadi tidak ditimpa." else if ("pilihan tidak ada" in jawab) "${if (kini?.jenis == "skp") "Pendekatan ${kini?.dua}" else kini?.satu} tidak ada di pilihan. Mungkin belum dibuka admin instansi Anda." else "Kolomnya tidak bisa diisi otomatis. Salin isiannya.") }
            p.js.startsWith("bukaForm(") || p.js.startsWith("form") -> { menunggu = false; if ("tombol" in jawab) tombolTidakAda("tersembunyi" in jawab, pada) else if (!ok) kembaliSiap("Tombolnya tidak ditemukan. Buka formulirnya sendiri, lalu salin isiannya.") }
            p.js.startsWith("sorot") -> {}
            tugas is SkpTugas.Buka && (p.js.startsWith("bukaProfil(") || p.js.startsWith("bukaDetil(")) && ok -> { tahap = Tahap.SELESAI; pesan = "" }
            // Tombol tidak ada: langsung coba cara lain, tidak perlu menunggu halaman berpindah
            !ok -> { aksiPada = pada - 60_000; tunda = pada + 700 }
        }
    }
}

/**
 * Hasil satu pengisian, ditampilkan sekali sesudah selesai atau dihentikan. [sampai]: langkah yang belum sempat dikerjakan mulai dari sini.
 * [sebab]: keterangan kegagalan yang menghentikannya, bila ada.
 */
data class SkpLaporan(val tugas: SkpTugas, val tersimpan: Set<Int>, val tanpaTombol: Set<Int>, val sampai: Int, val sebab: String = "") {
    /** Satu RHK yang belum terisi seluruhnya padahal sudah dilalui. */
    data class Belum(val no: String, val rhk: String, val keterangan: String, val ulang: Int = 0)
    val langkah get() = when (tugas) { is SkpTugas.Isi -> tugas.langkah; is SkpTugas.Susun -> tugas.langkah; else -> emptyList() }
    private val perRhk get() = langkah.indices.groupBy { langkah[it].no to langkah[it].rhk }
    val jumlah get() = langkah.size
    val berhenti get() = sampai < jumlah
    val semua get() = tersimpan.size == jumlah
    val jumlahRhk get() = perRhk.keys.count { it.second.isNotBlank() }
    val rhkSelesai get() = perRhk.count { (r, l) -> r.second.isNotBlank() && l.all { it in tersimpan } }
    /** Yang belum dicoba tidak disebut di sini; cukup dihitung, karena bisa dilanjutkan. */
    val belum: List<Belum> get() = perRhk.mapNotNull { (r, l) ->
        val lewat = l.filter { it < sampai && it !in tersimpan }.ifEmpty { return@mapNotNull null }
        fun apa(x: List<Int>) = Skp.gabung(x.map { langkah[it].aspek.ifBlank { "Realisasi" } }.distinct())
        // RHK yang belum masuk tidak punya indikator; cukup disebut sekali
        if (tugas is SkpTugas.Susun) return@mapNotNull Belum(r.first, r.second, if (lewat.any { langkah[it].jenis == "rhk" }) "RHK-nya belum masuk" else "${apa(lewat)} belum terisi", langkah[l.first()].ulang)
        val (tanpa, lain) = lewat.partition { it in tanpaTombol }
        Belum(r.first, r.second, ulang = langkah[l.first()].ulang, keterangan = listOfNotNull(if (tanpa.isEmpty()) null else "${apa(tanpa)}, tombolnya tidak ada di e-Kinerja", if (lain.isEmpty()) null else "${apa(lain)}, dilewati").joinToString(". "))
    }
    /**
     * Sisa pekerjaan bila dilanjutkan. Yang tersimpan, tidak punya tombol, atau dilewati pengguna tidak diulang. Susunan RHK diperiksa
     * lagi dari awal: yang sudah ada di halaman langsung terlewati, termasuk yang diisi pengguna sendiri.
     */
    val sisa: SkpTugas get() = langkah.drop(sampai).filterIndexed { i, _ -> sampai + i !in tersimpan }.let { l -> when (tugas) { is SkpTugas.Isi -> tugas.copy(langkah = l); else -> tugas } }
}

/**
 * Periode yang baru terlihat di daftar e-Kinerja (misalnya dibuat pengguna sendiri) dicatat sebagai belum dibaca, tanpa mengubah
 * yang sudah ada. Hanya untuk SKP yang sudah pernah dibaca. Hasil kedua: periode barunya.
 */
fun SkpSemua.tambahPeriode(skp: Pair<LocalDate, LocalDate>?, daftar: List<SkpPeriode>): Pair<SkpSemua, List<SkpPeriode>> {
    // Halamannya tidak selalu menulis masa SKP: kenali dari periode yang sudah pernah dibaca
    val t = tahun.firstOrNull { if (skp != null) it.awal == skp.first && it.akhir == skp.second else it.periode.any { p -> daftar.any { d -> d.sama(p.awal, p.akhir) } } } ?: return this to emptyList()
    val baru = daftar.filter { x -> t.periode.none { it.sama(x.awal, x.akhir) } && !x.awal.isBefore(t.awal.withDayOfYear(1)) && !x.akhir.isAfter(t.akhir) }.map { it.copy(rhk = null) }
    if (baru.isEmpty()) return this to baru
    return copy(tahun = tahun.map { if (it === t) t.copy(periode = (t.periode + baru).sortedBy { p -> p.awal }) else it }) to baru
}

/** SKP yang masih disusun ikut punya halamannya, walau belum ada penilaian yang bisa dibaca. */
fun SkpSemua.denganInduk(l: List<SkpInduk>): SkpSemua {
    if (l.isEmpty()) return this
    val baru = l.filter { x -> x.tahap != SkpInduk.Tahap.SETUJU && tahun.none { it.awal == x.awal && it.akhir == x.akhir } }.map { SkpTahun(it.awal, it.akhir, emptyList(), System.currentTimeMillis()) }
    return copy(induk = l, tahun = if (baru.isEmpty()) tahun else (tahun + baru).sortedByDescending { it.akhir })
}

/** Gabungkan bacaan baru ke ringkasan. [SkpTahun.dibaca] 0 berarti hanya periode yang ada di [t] yang diganti. */
fun SkpSemua.gabung(t: SkpTahun, p: String): SkpSemua {
    val lama = tahun.firstOrNull { it.awal == t.awal && it.akhir == t.akhir }
    val baru = if (t.dibaca != 0L) t.copy(susunan = t.susunan.ifEmpty { lama?.susunan.orEmpty() }, periode = t.periode.map { x -> if (x.rhk != null) x else x.copy(rhk = lama?.periode?.firstOrNull { it.sama(x.awal, x.akhir) }?.rhk) })
    else (lama ?: t.copy(dibaca = System.currentTimeMillis())).let { l -> l.copy(periode = (l.periode.filter { x -> t.periode.none { it.sama(x.awal, x.akhir) } } + t.periode.map { x ->
        val d = l.periode.firstOrNull { it.sama(x.awal, x.akhir) }; x.copy(batas = x.batas ?: d?.batas, nilai = x.nilai.ifBlank { d?.nilai.orEmpty() }) }).sortedBy { it.awal }) }
    val lurus = baru.copy(periode = baru.periode.map { x -> x.copy(rhk = x.rhk?.let { Skp.luruskanUlang(it, baru.susunan) }) })
    return copy(tahun = (tahun.filter { it !== lama } + lurus).sortedByDescending { it.akhir }, pengumuman = p)
}
