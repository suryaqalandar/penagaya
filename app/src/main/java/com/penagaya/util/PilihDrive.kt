package com.penagaya.util

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.penagaya.MainActivity
import com.penagaya.R

/**
 * Memilih folder Google Drive tanpa menyalin tautan: Drive dibuka di tab peramban dengan bilah Penagaya di bawahnya, dan alamat halaman
 * yang sedang terbuka dikirim peramban saat tombolnya diketuk. Penagaya tidak masuk ke akun Google dan tidak membaca isi Drive.
 * Cadangannya: tautan yang disalin pengguna dari aplikasi Drive dibaca sekali saat ia kembali.
 */
object PilihDrive {
    data class Hasil(val url: String, val nama: String)
    /** Folder yang baru dipilih, menunggu dipasang oleh halaman yang memintanya. */
    var hasil by mutableStateOf<Hasil?>(null)
    const val BERANDA = "https://drive.google.com/drive/my-drive"
    private const val KODE = 20301
    private const val DARI = "dari"

    /** [mulai]: folder yang pertama dibuka. [untuk]: tulisan di bilah. */
    fun buka(a: Activity, mulai: String, untuk: String) {
        hasil = null
        val paket = CustomTabsClient.getPackageName(a, listOf("com.android.chrome"), true) ?: CustomTabsClient.getPackageName(a, null)
        try {
            if (paket == null) { bukaAplikasi(a, mulai); return }
            val balik = PendingIntent.getBroadcast(a, KODE, Intent(a, PilihDriveReceiver::class.java).putExtra(DARI, Skp.tautanDrive(mulai).orEmpty()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            val bilah = RemoteViews(a.packageName, R.layout.drive_bilah).apply { setTextViewText(R.id.drive_untuk, untuk) }
            CustomTabsIntent.Builder().setShowTitle(true).setSecondaryToolbarViews(bilah, intArrayOf(R.id.drive_pakai), balik).build().apply { intent.setPackage(paket) }.launchUrl(a, Uri.parse(mulai))
        } catch (e: Exception) { Logger.error("Tab Drive tidak terbuka", e, "PenagayaApp-SKP"); bukaAplikasi(a, mulai) }
    }

    /** Aplikasi Drive; bila tidak terpasang, apa pun yang bisa membuka tautannya. */
    fun bukaAplikasi(a: Activity, mulai: String) {
        hasil = null
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(mulai))
        try { a.startActivity(Intent(i).setPackage("com.google.android.apps.docs")) }
        catch (_: Exception) { try { a.startActivity(i) } catch (_: Exception) { Toast.makeText(a, "Google Drive tidak bisa dibuka", Toast.LENGTH_SHORT).show() } }
    }

    /** Alamat yang sedang terbuka menjadi folder pilihan, atau kalimat yang menjelaskan mengapa belum bisa. [dari]: folder pembuka, bukan pilihan pengguna. */
    fun periksa(alamat: String?, judul: String?, dari: String): Pair<Hasil?, String> {
        val u = Skp.tautanDrive(alamat.orEmpty()) ?: return null to if ("accounts.google" in alamat.orEmpty()) "Masuk dulu ke akun Google Anda" else "Buka dulu foldernya, lalu ketuk Pakai Folder Ini"
        if (dari.isNotBlank() && Skp.kodeTautan(u) == Skp.kodeTautan(dari)) return null to "Ini masih Folder Utama. Buka folder di dalamnya dulu"
        val nama = judul.orEmpty().replace(Regex("\\s*[-–—|]\\s*Google (Drive|Docs|Dokumen|Spreadsheet|Sheets|Slides?|Formulir|Forms)$", RegexOption.IGNORE_CASE), "").trim()
        return Hasil(u, if (nama.contains("google", true) || "://" in nama) "" else nama.take(60)) to ""
    }

    fun terima(c: Context, i: Intent) {
        val (h, pesan) = periksa(i.dataString, i.getStringExtra(Intent.EXTRA_SUBJECT), i.getStringExtra(DARI).orEmpty())
        if (h == null) { Toast.makeText(c, pesan, Toast.LENGTH_LONG).show(); return }
        hasil = h
        // Kembali ke Penagaya sekaligus menutup tabnya. Bila sistem menolak, hasilnya tetap terpasang saat pengguna kembali sendiri
        try { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
        catch (e: Exception) { Logger.error("Tidak bisa kembali dari tab Drive", e, "PenagayaApp-SKP") }
    }

    /** Tautan Drive yang disalin sesudah [sejak]. Yang disalin sebelumnya tidak dibaca. */
    fun papanKlip(c: Context, sejak: Long): Hasil? = try {
        val m = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; val d = m.primaryClipDescription
        if (d == null || d.timestamp <= sejak || !d.hasMimeType("text/*")) null
        else m.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString()?.let { Regex("https?://\\S+").find(it)?.value }?.let(Skp::tautanDrive)?.let { Hasil(it, "") }
    } catch (_: Exception) { null }
}

/** Dipanggil peramban saat "Pakai Folder Ini" diketuk; data intent-nya alamat halaman yang sedang tampil. */
class PilihDriveReceiver : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) = PilihDrive.terima(context, intent) }
