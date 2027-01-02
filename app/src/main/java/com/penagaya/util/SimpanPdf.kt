package com.penagaya.util

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PembuatPdfWeb
import android.print.PrintAttributes
import android.provider.OpenableColumns
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.time.LocalDate

/** Satu PDF di lembar Simpan PDF. [tanggal]: tanggal kegiatannya bila diketahui. */
class SatuPdf(val isi: File, nama: String, private val tanggal: LocalDate?) {
    /** Tanpa akhiran .pdf; akhirannya selalu dipasang Penagaya. */
    var nama by mutableStateOf(SimpanPdf.rapikan(nama))
    val namaBerkas get() = SimpanPdf.rapikan(nama).ifBlank { "Berkas" } + ".pdf"
    /** Tanggal di namanya didahulukan, karena bisa dibetulkan pengguna. */
    val tanggalBukti get() = NamaPdfEpa.tanggal(nama) ?: tanggal
    /** Nama berkasnya di Drive sesudah terkirim. */
    var hasil by mutableStateOf("")
    val terkirim get() = hasil.isNotBlank()
    /** Folder tujuan dan nomor pengenal yang disiapkan untuknya. */
    internal var nomor = "" to ""
}

/**
 * Satu atau beberapa PDF yang akan disimpan bersama, dari e-PA, Bukti Dukung, atau dibagikan dari aplikasi lain.
 * [dilihat]: isinya sudah dilihat pengguna di pratinjau. [cetak]: jalan lama lewat layar cetak Android.
 * [selesai]: true bila berkasnya sudah disimpan atau dibawa ke aplikasi lain.
 */
class BerkasPdf(isi: List<SatuPdf>, val asal: String, val dilihat: Boolean = false, val cetak: (() -> Unit)? = null, val selesai: (Boolean) -> Unit = {}) {
    constructor(isi: File, nama: String, asal: String, tanggal: LocalDate?, dilihat: Boolean = false, cetak: (() -> Unit)? = null, selesai: (Boolean) -> Unit = {}) : this(listOf(SatuPdf(isi, nama, tanggal)), asal, dilihat, cetak, selesai)
    enum class Tahap { PILIH, RHK, TERKIRIM, DIBAWA }
    val daftar = mutableStateListOf<SatuPdf>().apply { addAll(isi) }
    val banyak get() = daftar.size > 1
    var tahap by mutableStateOf(Tahap.PILIH)
    var jalan by mutableStateOf(false)
    var gagal by mutableStateOf("")
    val terkirim get() = daftar.count { it.terkirim }
    /** Yang dipakai untuk memilih SKP: tanggal kegiatan paling akhir. */
    val tanggal get() = daftar.mapNotNull { it.tanggalBukti }.maxOrNull()

    /**
     * Kirim ke folder buatan Penagaya, satu per satu; yang sudah masuk tidak dikirim lagi. Nomor pengenalnya disiapkan dulu per folder, jadi mencoba
     * lagi sesudah sambungan putus tidak membuat berkas dobel. [catat] dipanggil tiap satu berkas masuk.
     */
    suspend fun kirim(kunci: String, folder: String, ciri: (SatuPdf) -> Map<String, String> = { emptyMap() }, catat: (SatuPdf) -> Unit = {}) {
        if (!FolderDrive.masihAda(kunci, folder)) throw FolderDrive.Galat("Folder RHK ini tidak ditemukan di Drive. Mungkin sudah dihapus, atau akun Google-nya berbeda.")
        val ada = FolderDrive.isi(kunci, folder); val nama = ada.map { it.nama }.toMutableList()
        daftar.filter { !it.terkirim && it.nomor.first != folder }.let { l -> if (l.isNotEmpty()) FolderDrive.siapkanId(kunci, l.size).forEachIndexed { i, id -> l[i].nomor = folder to id } }
        daftar.toList().filter { !it.terkirim }.forEach { x ->
            val lama = ada.firstOrNull { it.id == x.nomor.second }
            x.hasil = lama?.nama ?: SimpanPdf.takSama(x.namaBerkas, nama).also { n -> FolderDrive.unggah(kunci, x.nomor.second, x.isi, n, folder, ciri(x)); nama += n }
            catat(x)
        }
        tahap = Tahap.TERKIRIM
    }
}

object SimpanPdf {
    /** Lembar Simpan PDF terbuka untuk berkas ini. */
    var berkas by mutableStateOf<BerkasPdf?>(null)

    fun rapikan(s: String) = s.trim().replace(Regex("(?i)(\\.pdf)+$"), "").replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+"), " ").replace(Regex("\\s+"), " ").trim().take(120)
    /** "05 Januari 2027 (2).pdf" bila nama itu sudah ada: sehari bisa lebih dari satu kegiatan. */
    fun takSama(nama: String, ada: List<String>): String {
        val s = ada.map { it.lowercase() }.toSet(); if (nama.lowercase() !in s) return nama
        return generateSequence(2) { it + 1 }.map { "${nama.removeSuffix(".pdf")} ($it).pdf" }.first { it.lowercase() !in s }
    }
    fun adaRhk(c: Context) = SkpSimpanan.baca(c).tahun.any { Skp.rhkSetahun(it).isNotEmpty() }
    /** SKP yang memuat [tanggal]; bila belum punya RHK, SKP terbaru yang punya. */
    fun tahun(s: SkpSemua, tanggal: LocalDate): SkpTahun? = s.tahun.filter { Skp.rhkSetahun(it).isNotEmpty() }.let { l -> l.firstOrNull { tanggal in it.awal..it.akhir } ?: l.maxByOrNull { it.akhir } }

    /** Tempat sementara; berkas lama dibuang begitu ada yang baru. */
    fun tempat(c: Context, nama: String): File = File(c.cacheDir, "simpan_pdf").let { d -> d.mkdirs(); d.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3_600_000 }?.forEach { it.delete() }; File(d, nama) }

    /** PDF yang dibagikan dari aplikasi lain, disalin dulu karena izin membacanya hanya sementara. Yang bukan PDF dilewati; null bila tidak ada satu pun. */
    fun terima(c: Context, uri: List<Uri>): BerkasPdf? = uri.distinct().mapIndexedNotNull { i, u -> satu(c, u, i) }.takeIf { it.isNotEmpty() }?.let { BerkasPdf(it, "Dibagikan ke Penagaya") }
    private fun satu(c: Context, uri: Uri, urut: Int): SatuPdf? = try {
        val nama = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Berkas"
        val f = tempat(c, "dibagikan_${System.currentTimeMillis()}_$urut.pdf"); c.contentResolver.openInputStream(uri)?.use { a -> f.outputStream().use { a.copyTo(it) } }
        if (pdf(f)) SatuPdf(f, nama, null) else { f.delete(); null }
    } catch (e: Exception) { Logger.error("PDF yang dibagikan tidak terbaca: ${e.javaClass.simpleName}", null, "PenagayaApp-Share"); null }
    fun pdf(f: File) = f.length() > 20 && f.inputStream().use { i -> ByteArray(5).also { i.read(it) } }.toString(Charsets.ISO_8859_1) == "%PDF-"

    /** Halaman web menjadi PDF A4, sama dengan "Simpan sebagai PDF" di layar cetak. [hasil] null bila tidak berhasil; pemanggil kembali ke cara lama. */
    fun dariWeb(w: WebView, nama: String, hasil: (File?) -> Unit) {
        val f = tempat(w.context, "web_${System.currentTimeMillis()}.pdf"); val utas = Handler(Looper.getMainLooper()); val batal = CancellationSignal(); var sudah = false; var p: ParcelFileDescriptor? = null
        fun akhir(ok: Boolean) { utas.post { if (!sudah) { sudah = true; utas.removeCallbacksAndMessages(null); try { p?.close() } catch (_: Exception) {}; hasil(f.takeIf { ok && pdf(it) }) } } }
        try {
            p = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
            utas.postDelayed({ if (!sudah) { Logger.error("PDF halaman web terlalu lama", null, "PenagayaApp-UI"); try { batal.cancel() } catch (_: Exception) {}; akhir(false) } }, 20_000)
            PembuatPdfWeb.tulis(w.createPrintDocumentAdapter(nama), UKURAN, p, batal) { akhir(it) }
        } catch (e: Throwable) { Logger.error("PDF halaman web gagal: ${e.javaClass.simpleName}", null, "PenagayaApp-UI"); akhir(false) }
    }
    val UKURAN: PrintAttributes by lazy { PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setResolution(PrintAttributes.Resolution("pdf_res", "PDF Resolution", 300, 300)).setColorMode(PrintAttributes.COLOR_MODE_COLOR).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build() }
}
