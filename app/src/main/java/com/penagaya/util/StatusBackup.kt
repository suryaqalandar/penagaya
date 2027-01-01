package com.penagaya.util

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class KeadaanBackup { BELUM, NYALA, TERHENTI }

/**
 * Keadaan backup otomatis. Satu kegagalan tidak mematikannya: lokasinya tetap diingat dan dicoba lagi di perubahan berikutnya,
 * sementara pengguna diberi tahu di menu. Disimpan terpisah dari `penagaya_prefs`, supaya tidak ikut ke berkas backup.
 */
data class StatusBackup(
    val uri: String? = null, val terakhir: Long = 0, val gagalSejak: Long = 0,
    /** Berkasnya sendiri tidak bisa dibuka (dihapus, dipindah, atau izinnya dicabut), jadi lokasinya perlu dipilih lagi. */
    val lokasiHilang: Boolean = false, val aktivitas: Int = 0, val catatan: Int = 0
) {
    val keadaan get() = if (uri == null) KeadaanBackup.BELUM else if (gagalSejak > 0) KeadaanBackup.TERHENTI else KeadaanBackup.NYALA
    val judul get() = when (keadaan) { KeadaanBackup.BELUM -> "Backup Otomatis Belum Nyala"; KeadaanBackup.NYALA -> "Backup Otomatis Nyala"; KeadaanBackup.TERHENTI -> "Backup Terhenti" }

    fun berhasil(kini: Long, aktivitas: Int, catatan: Int) = copy(terakhir = kini, gagalSejak = 0, lokasiHilang = false, aktivitas = aktivitas, catatan = catatan)
    fun gagal(kini: Long, sebab: Throwable) = copy(gagalSejak = if (gagalSejak > 0) gagalSejak else kini, lokasiHilang = sebab is SecurityException || sebab is java.io.FileNotFoundException)

    fun keterangan(kini: Long): String = when (keadaan) {
        KeadaanBackup.BELUM -> "Pilih lokasinya sekali, selanjutnya berjalan sendiri"
        KeadaanBackup.NYALA -> if (terakhir > 0) "Terakhir ${kapan(terakhir, kini)}" else "Menunggu backup pertama"
        KeadaanBackup.TERHENTI -> (if (terakhir > 0) "Terakhir ${kapan(terakhir, kini)}, " else "Belum pernah berhasil, ") + if (lokasiHilang) "pilih lokasi lagi" else "akan dicoba lagi"
    }

    fun simpan(c: Context) = c.getSharedPreferences(NAMA, Context.MODE_PRIVATE).edit().putLong("terakhir", terakhir).putLong("gagal", gagalSejak).putBoolean("hilang", lokasiHilang)
        .putInt("aktivitas", aktivitas).putInt("catatan", catatan).apply()

    companion object {
        private const val NAMA = "status_backup"
        /** Satu backup pada satu waktu, juga saat layar diputar. */
        val antre = kotlinx.coroutines.sync.Mutex()
        fun baca(c: Context, uri: String?): StatusBackup = c.getSharedPreferences(NAMA, Context.MODE_PRIVATE).let {
            if (uri == null) StatusBackup() else StatusBackup(uri, it.getLong("terakhir", 0), it.getLong("gagal", 0), it.getBoolean("hilang", false), it.getInt("aktivitas", 0), it.getInt("catatan", 0))
        }

        fun kapan(ms: Long, kini: Long, zona: ZoneId = ZoneId.systemDefault()): String {
            val z = Instant.ofEpochMilli(ms).atZone(zona); val hari: LocalDate = Instant.ofEpochMilli(kini).atZone(zona).toLocalDate(); val n = ChronoUnit.DAYS.between(z.toLocalDate(), hari)
            val jam = "%02d.%02d".format(Locale.US, z.hour, z.minute)
            return when { n <= 0 -> "hari ini, $jam"; n == 1L -> "kemarin, $jam"; n < 7 -> "$n hari lalu"; else -> z.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))) }
        }

        /** Nama tempat yang dikenali pengguna, bukan alamat berkasnya. */
        fun namaLokasi(uri: String?): String = uri.orEmpty().let { when {
            "com.google.android.apps.docs" in it -> "Google Drive"
            "skydrive" in it || "onedrive" in it -> "OneDrive"
            "dropbox" in it -> "Dropbox"
            "com.android.externalstorage" in it || "providers.downloads" in it || "providers.media" in it -> "Penyimpanan HP"
            else -> "Berkas pilihan Anda"
        } }
    }
}

/** Isi sebuah berkas backup. [data] null berarti berkasnya kosong, jadi boleh dipakai. */
class IsiBackup(val data: Map<String, Any>?, val aktivitas: Int, val catatan: Int) {
    /** Memakai berkas ini sebagai lokasi backup akan menghapus data yang tidak ada di HP. */
    fun lebihLengkap(aktivitasHp: Int, catatanHp: Int) = aktivitas > aktivitasHp || catatan > catatanHp

    companion object {
        /** Null bila bukan berkas backup Penagaya. */
        fun dari(teks: String): IsiBackup? {
            if (teks.isBlank()) return IsiBackup(null, 0, 0)
            val d: Map<String, Any> = try { Gson().fromJson(JsonReader(teks.reader()).apply { isLenient = true }, object : TypeToken<Map<String, Any>>() {}.type) } catch (_: Exception) { null } ?: return null
            if (!d.containsKey("userProfile") || !d.containsKey("activities") || !d.containsKey("notes")) return null
            return IsiBackup(d, (d["activities"] as? List<*>)?.size ?: 0, (d["notes"] as? List<*>)?.size ?: 0)
        }
        fun baca(c: Context, uri: Uri): IsiBackup? = try { c.contentResolver.openInputStream(uri)?.use { dari(it.readBytes().toString(Charsets.UTF_8)) } } catch (_: Exception) { null }
    }
}
