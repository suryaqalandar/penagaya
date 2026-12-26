package com.penagaya.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.penagaya.MainActivity
import com.penagaya.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pengingat SKP: menjelang batas periode yang belum lengkap dan menjelang akhir periode yang belum dibuat.
 * Berdasarkan ringkasan terakhir di perangkat; tidak membuka e-Kinerja sendiri.
 */
object SkpPengingat {
    private const val SALURAN = "skp_channel"
    private const val KODE = 20201
    private val JAM: LocalTime = LocalTime.of(8, 10)
    /** Hari sebelum tenggat saat pengingat muncul. */
    val JARAK = listOf(14L, 7L, 3L, 1L, 0L)

    /** Notifikasi diketuk: buka halaman SKP. */
    var minta by mutableStateOf(false)
    const val AKSI = "com.penagaya.action.OPEN_SKP"

    data class Pesan(val judul: String, val isi: String)

    fun aktif(c: Context) = c.getSharedPreferences("skp", Context.MODE_PRIVATE).getBoolean("pengingat", true)
    fun atur(c: Context, nyala: Boolean) { c.getSharedPreferences("skp", Context.MODE_PRIVATE).edit().putBoolean("pengingat", nyala).apply(); jadwalkan(c) }

    /** SKP tahun baru yang belum dibuat diingatkan beberapa kali di bulan Januari. */
    private fun tanggalAwalTahun(y: Int) = listOf(2, 7, 14, 21, 28).map { LocalDate.of(y, 1, it) }
    private fun kapan(n: Long) = when (n) { 0L -> "hari ini"; 1L -> "besok"; else -> "$n hari lagi" }

    /** Isi pengingat pada [hari], atau null bila tidak ada yang perlu disampaikan hari itu. */
    fun pesan(s: SkpSemua, hari: LocalDate): Pesan? {
        val baris = mutableListOf<Pesan>()
        s.tahun.forEach { t ->
            val sebut = Skp.sebutan(t, s.khas)
            Skp.pekerjaan(t, hari).forEach { q ->
                if (q.batas == LocalDate.MAX || !q.periode?.nilai.isNullOrBlank()) return@forEach
                val n = Skp.sisaHari(q.batas, hari); if (n !in JARAK) return@forEach
                baris += when (q.status) {
                    SkpStatus.BELUM_ADA -> Pesan("SKP ${q.nama} belum dibuat", "${q.nama} berakhir ${kapan(n)}.")
                    SkpStatus.BELUM_TERBACA -> Pesan("Periksa SKP ${q.nama}", "Isi ${q.nama} belum dibaca Penagaya, batasnya ${kapan(n)}.")
                    else -> Skp.rhkKurang(t, q.periode).mapNotNull { sebut[it.kunci] }.let { x -> Pesan("SKP ${q.nama} belum lengkap", "${q.kurang} RHK ${q.nama} belum lengkap (${Skp.gabung(if (x.size > 3) x.take(2) + "${x.size - 2} lainnya" else x)}), batasnya ${kapan(n)}.") }
                }
            }
        }
        Skp.tahunKosong(s, hari)?.takeIf { hari in tanggalAwalTahun(it) }?.let { baris += Pesan("SKP $it belum dibuat", "SKP $it belum ada di daftar e-Kinerja saat terakhir dibaca Penagaya.") }
        return if (baris.isEmpty()) null else Pesan(baris.first().judul, baris.joinToString(" ") { it.isi })
    }

    /** Tanggal berikutnya yang mungkin punya pengingat; isinya dihitung lagi saat waktunya tiba. */
    fun berikutnya(s: SkpSemua, kini: LocalDateTime): LocalDateTime? {
        val mulai = if (kini.toLocalTime().isBefore(JAM)) kini.toLocalDate() else kini.toLocalDate().plusDays(1)
        val tenggat = s.tahun.flatMap { t -> Skp.setahun(t, t.akhir).flatMap { q -> listOfNotNull(q.akhir, q.periode?.batas) } }.distinct()
        val awalTahun = if (s.tahun.isEmpty()) emptyList() else listOf(mulai.year, mulai.year + 1).flatMap(::tanggalAwalTahun).filter { Skp.tahunKosong(s, it) != null }
        return (tenggat.flatMap { z -> JARAK.map { z.minusDays(it) } } + awalTahun).filter { !it.isBefore(mulai) }.minOrNull()?.atTime(JAM)
    }

    /** Pengingat berikutnya yang memang ada isinya, untuk ditunjukkan ke pengguna. */
    fun berikutnyaBerisi(s: SkpSemua, kini: LocalDateTime): Pair<LocalDate, Pesan>? {
        var w = kini
        repeat(40) { w = berikutnya(s, w) ?: return null; pesan(s, w.toLocalDate())?.let { return w.toLocalDate() to it } }
        return null
    }

    /** [s]: ringkasan yang baru disimpan, supaya berkasnya tidak perlu dibaca ulang. */
    fun jadwalkan(c: Context, s: SkpSemua? = null) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(c, KODE, Intent(c, SkpPengingatReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
        if (!aktif(c)) return
        val w = berikutnya(s ?: SkpSimpanan.baca(c), LocalDateTime.now()) ?: return
        // Tidak perlu tepat menit: hemat baterai
        try { AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, w.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi) }
        catch (e: Exception) { Logger.error("Gagal menjadwalkan pengingat SKP", e, "PenagayaApp-SKP") }
    }

    fun tampilkan(c: Context, p: Pesan) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(SALURAN, "Pengingat SKP", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Batas periode dan periode yang belum dibuat" })
        val buka = PendingIntent.getActivity(c, KODE + 1, Intent(c, MainActivity::class.java).apply { action = AKSI; flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, SALURAN).setSmallIcon(R.drawable.ic_stat_penagaya).setColor(0xFF286480.toInt()).setContentTitle(p.judul).setContentText(p.isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(p.isi)).setCategory(NotificationCompat.CATEGORY_REMINDER).setAutoCancel(true).setContentIntent(buka).build()
        try { NotificationManagerCompat.from(c).notify(KODE + 2, n) } catch (_: SecurityException) { /* izin notifikasi belum diberikan */ }
    }
}

class SkpPengingatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tunggu = goAsync(); val c = context.applicationContext
        Thread({
            try {
                if (SkpPengingat.aktif(c)) SkpPengingat.pesan(SkpSimpanan.baca(c), LocalDate.now())?.let { SkpPengingat.tampilkan(c, it) }
            } catch (e: Exception) { Logger.error("Pengingat SKP gagal", e, "PenagayaApp-SKP") }
            finally { SkpPengingat.jadwalkan(c); tunggu?.finish() }
        }, "PengingatSkp").start()
    }
}
