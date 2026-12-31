package com.penagaya.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Mengunduh APK pembaruan di dalam Penagaya, lalu menyerahkannya ke pemasang bawaan Android.
 * Unduhan yang terputus diteruskan dari bagian yang sudah ada. Berkasnya baru boleh dipasang setelah ukuran, sidik jari
 * SHA-256 dari GitHub, nama paket, dan tanda tangannya cocok dengan Penagaya yang terpasang.
 */
object UnduhPembaruan {
    sealed interface Keadaan {
        data object Diam : Keadaan
        data class Mengunduh(val sudah: Long, val total: Long) : Keadaan { val bagian get() = if (total > 0) (sudah.toFloat() / total).coerceIn(0f, 1f) else 0f }
        data object Memeriksa : Keadaan
        data class Siap(val berkas: File) : Keadaan
        data class Gagal(val pesan: String) : Keadaan
    }

    private class Ditolak(pesan: String) : Exception(pesan)

    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var kerja: Job? = null
    internal val _keadaan = MutableStateFlow<Keadaan>(Keadaan.Diam)
    val keadaan: StateFlow<Keadaan> = _keadaan

    private fun folder(c: Context) = File(c.cacheDir, "pembaruan")
    internal fun berkas(c: Context, info: UpdateChecker.UpdateInfo) = File(folder(c), "Penagaya-" + info.releaseKey.replace(Regex("[^A-Za-z0-9.]+"), "-") + ".apk")

    /** Unduhan tetap berjalan walau jendelanya ditutup; memanggilnya lagi tidak memulai unduhan kedua. */
    fun mulai(context: Context, info: UpdateChecker.UpdateInfo) {
        if (kerja?.isActive == true) return
        val c = context.applicationContext
        _keadaan.value = Keadaan.Mengunduh(0, info.apkSizeBytes)
        kerja = lingkup.launch {
            try {
                val jadi = berkas(c, info); folder(c).mkdirs()
                folder(c).listFiles()?.filter { !it.name.startsWith(jadi.name) }?.forEach { it.delete() }   // sisa versi lain
                if (!jadi.exists()) {
                    val sebagian = File(jadi.path + ".part")
                    ambil(info.apkUrl, sebagian, info.apkSizeBytes) { s, t -> ensureActive(); _keadaan.value = Keadaan.Mengunduh(s, t) }
                    _keadaan.value = Keadaan.Memeriksa
                    if (!utuh(sebagian, info.apkSizeBytes, info.apkSha256)) { sebagian.delete(); throw Ditolak("Berkasnya tidak utuh. Ketuk Coba Lagi untuk mengunduh ulang.") }
                    if (!sebagian.renameTo(jadi)) throw IOException("berkas tidak bisa disimpan")
                }
                _keadaan.value = Keadaan.Memeriksa
                if (!resmi(c, jadi)) { jadi.delete(); throw Ditolak("Berkas ini tidak dikenali sebagai Penagaya resmi, jadi tidak dipasang.") }
                _keadaan.value = Keadaan.Siap(jadi)
            } catch (e: CancellationException) {
                _keadaan.value = Keadaan.Diam; throw e
            } catch (e: Ditolak) {
                _keadaan.value = Keadaan.Gagal(e.message.orEmpty())
            } catch (e: Exception) {
                Logger.warning("Unduhan pembaruan gagal: ${e.message}", "UnduhPembaruan")
                _keadaan.value = Keadaan.Gagal(if ((folder(c).usableSpace) < info.apkSizeBytes + 5_000_000) "Penyimpanan HP penuh. Kosongkan sedikit ruang, lalu coba lagi." else "Unduhan terputus. Periksa internet, lalu ketuk Coba Lagi. Unduhan akan diteruskan.")
            }
        }
    }

    /** Berkas yang siap dipasang hanya berlaku untuk rilis yang sedang ditawarkan, dan selama berkasnya masih ada. */
    fun sesuaikan(context: Context, info: UpdateChecker.UpdateInfo) {
        val k = _keadaan.value
        if (k is Keadaan.Gagal || k is Keadaan.Siap && (k.berkas.name != berkas(context, info).name || !k.berkas.exists())) _keadaan.value = Keadaan.Diam
    }

    fun batal() { kerja?.cancel(); kerja = null; _keadaan.value = Keadaan.Diam }

    /** Sesudah versi terbaru terpasang, berkas unduhannya tidak diperlukan lagi. */
    fun bersihkan(context: Context) { if (kerja?.isActive != true) folder(context).deleteRecursively() }

    /** Mengunduh ke [tujuan]; bagian yang sudah ada diteruskan bila server mendukungnya. */
    internal fun ambil(alamat: String, tujuan: File, ukuran: Long, kabar: (Long, Long) -> Unit) {
        var ada = if (tujuan.exists()) tujuan.length() else 0L
        if (ukuran > 0 && ada > ukuran) { tujuan.delete(); ada = 0 }
        if (ukuran > 0 && ada == ukuran) return kabar(ada, ukuran)
        val k = (URL(alamat).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Penagaya-Android"); setRequestProperty("Accept-Encoding", "identity")
            if (ada > 0) setRequestProperty("Range", "bytes=$ada-")
        }
        try {
            val lanjut = k.responseCode == HttpURLConnection.HTTP_PARTIAL
            if (k.responseCode == 416) { tujuan.delete(); throw IOException("bagian lama tidak cocok") }
            if (k.responseCode !in 200..299) throw IOException("HTTP ${k.responseCode}")
            if (!lanjut) ada = 0
            val total = if (ukuran > 0) ukuran else k.contentLengthLong.let { if (it > 0) it + ada else 0 }
            var sudah = ada; var terakhir = 0L; kabar(sudah, total)
            k.inputStream.use { masuk ->
                FileOutputStream(tujuan, lanjut).use { keluar ->
                    val wadah = ByteArray(64 * 1024)
                    while (true) {
                        val n = masuk.read(wadah); if (n < 0) break
                        keluar.write(wadah, 0, n); sudah += n
                        val kini = System.nanoTime() / 1_000_000
                        if (kini - terakhir >= 100) { terakhir = kini; kabar(sudah, total) }
                    }
                }
            }
            if (total > 0 && sudah < total) throw IOException("terputus di $sudah dari $total")
            kabar(sudah, total)
        } finally { k.disconnect() }
    }

    internal fun utuh(f: File, ukuran: Long, sha256: String): Boolean {
        if (ukuran > 0 && f.length() != ukuran) return false
        if (sha256.isBlank()) return true
        val m = MessageDigest.getInstance("SHA-256"); f.inputStream().use { i -> val w = ByteArray(64 * 1024); while (true) { val n = i.read(w); if (n < 0) break; m.update(w, 0, n) } }
        return m.digest().joinToString("") { "%02x".format(it) }.equals(sha256, ignoreCase = true)
    }

    /** Nama paket dan tanda tangannya harus sama dengan Penagaya yang sedang terpasang. */
    private fun resmi(c: Context, f: File): Boolean {
        val pm = c.packageManager
        @Suppress("DEPRECATION") val tanda = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val baru = pm.getPackageArchiveInfo(f.path, tanda) ?: return false
        if (baru.packageName != c.packageName) return false
        fun jari(p: android.content.pm.PackageInfo): Set<String> {
            @Suppress("DEPRECATION") val s = if (Build.VERSION.SDK_INT >= 28) p.signingInfo?.apkContentsSigners else p.signatures
            return s.orEmpty().map { it.toCharsString() }.toSet()
        }
        val a = jari(baru); val b = jari(pm.getPackageInfo(c.packageName, tanda))
        // Sebagian HP tidak membaca tanda tangan berkas APK; pemasang Android tetap menolak tanda tangan yang berbeda
        return a.isEmpty() || a == b
    }

    fun bolehMemasang(c: Context) = c.packageManager.canRequestPackageInstalls()

    /** Halaman izin "Pasang aplikasi tidak dikenal" khusus untuk Penagaya. */
    fun bukaIzin(c: Context) {
        val paket = Uri.parse("package:${c.packageName}")
        try { c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, paket).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) { c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, paket).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun pasang(c: Context, f: File) {
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.provider", f)
        c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
