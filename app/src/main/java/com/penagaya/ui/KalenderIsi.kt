package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.CalendarUtils
import com.penagaya.util.HolidayUtils
import java.time.LocalDate
import java.time.YearMonth

internal val HARI = listOf("Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
internal val HARI_SINGKAT = listOf("Ahad", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

/** Warna yang hanya dipakai kalender; selebihnya memakai [SkpWarna]. */
private object WarnaKalender {
    fun merah(gelap: Boolean) = if (gelap) Color(0xFFF5898F) else Color(0xFFC93A42)
    fun cuti(gelap: Boolean) = if (gelap) Color(0xFFF2B27C) else Color(0xFFB4600F)
    fun kini(gelap: Boolean) = if (gelap) Color(0xFF2A7196) else Color(0xFF1E5F80)
    fun latarPilih(gelap: Boolean) = if (gelap) Color(0xFF24465A) else Color(0xFFD9EAF2)
    fun garis(gelap: Boolean) = if (gelap) Color(0xFF334353) else Color(0xFFDDE6EB)
    fun latar(gelap: Boolean) = if (gelap) Color(0xFF1A2636) else Color.White
    fun latarMerah(gelap: Boolean) = if (gelap) Color(0xFF35232D) else Color(0xFFFDF1F1)
    fun latarCuti(gelap: Boolean) = if (gelap) Color(0xFF362C22) else Color(0xFFFFF6EC)
    fun latarHari(gelap: Boolean) = if (gelap) Color(0xFF223243) else Color(0xFFEDF3F6)
    fun latarKosong(gelap: Boolean) = if (gelap) Color(0xFF141E2C) else Color(0xFFF7F9FA)
    val KET_KINI = Color(0xFFDCEAF1)
    val AKTIVITAS_KINI = Color(0xFF8FD3B8)
    val PENGINGAT_KINI = Color(0xFFF6C38B)
}

@Composable
private fun Baris(s: String, ukuran: Float, tinggi: Float, warna: Color, tebal: FontWeight = FontWeight.Normal, maks: Float = 1.1f) =
    Text(s, color = warna, fontSize = cappedSp(ukuran, maks), lineHeight = cappedSp(tinggi, maks), letterSpacing = 0.sp, fontWeight = tebal, maxLines = 1, softWrap = false)

@Composable
private fun Titik(warna: Color, ukuran: Dp = 5.dp) = Box(Modifier.size(ukuran).background(warna, CircleShape))

/**
 * Kisi berkotak seperti kalender dinding: tanggal di kiri atas, angka Hijriah di kanan atas, pasaran di bawahnya,
 * titik aktivitas dan pengingat di kiri bawah.
 * [koreksiHijri] hanya supaya kisi digambar ulang sesudah koreksi Hijriah diubah di pengaturan.
 */
@Composable
internal fun KisiKalender(
    bulan: YearMonth, hariIni: LocalDate, dipilih: LocalDate?, aktivitas: Set<LocalDate>, pengingat: Set<LocalDate>, w: SkpWarna,
    koreksiHijri: Long, modifier: Modifier = Modifier, onKetuk: (LocalDate) -> Unit
) {
    val versi = Triple(CalendarUtils.dataVersion.intValue, HolidayUtils.dataVersion.intValue, koreksiHijri)
    val hijriah = remember(bulan, versi) { (1..bulan.lengthOfMonth()).map { CalendarUtils.hijriFor(bulan.atDay(it)) } }
    val libur = remember(bulan, versi) { HolidayUtils.holidaysIn(bulan).associateBy { it.date } }
    val awal = bulan.atDay(1).dayOfWeek.value % 7
    val hurufHp = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lapang = maxWidth >= 560.dp // tablet: hurufnya ikut membesar
        val sempit = maxWidth < 320.dp // kotaknya hanya sekitar 41dp
        val maks = if (lapang) 1.1f else 1f // di HP, tanggal dan angka Hijriah sebaris: huruf yang membesar akan terpotong
        val besar = if (lapang) 22f else if (sempit) 15.5f else 17f
        val kecil = if (lapang) 13f else if (sempit) 9.5f else 10.5f
        val tinggi = (if (lapang) 84.dp else 66.dp) * hurufHp.coerceIn(1f, maks)
        val hari = if (effectiveWidthDp() < 400f) HARI_SINGKAT else HARI
        val bingkai = RoundedCornerShape(18.dp); val garis = WarnaKalender.garis(w.gelap)
        Column {
            // Garis kisi = latar yang terlihat di sela 1dp antarkotak
            Column(Modifier.fillMaxWidth().clip(bingkai).background(garis).border(1.dp, garis, bingkai).padding(1.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    hari.forEachIndexed { i, s ->
                        Box(Modifier.weight(1f).background(if (i == 0) WarnaKalender.latarMerah(w.gelap) else WarnaKalender.latarHari(w.gelap)).padding(vertical = if (lapang) 9.dp else 6.dp), contentAlignment = Alignment.Center) {
                            Baris(s, if (lapang) 14.5f else 12.5f, 18f, if (i == 0) WarnaKalender.merah(w.gelap) else w.redup, maks = maks)
                        }
                    }
                }
                for (baris in 0 until (awal + bulan.lengthOfMonth() + 6) / 7) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (kolom in 0..6) {
                        val n = baris * 7 + kolom - awal + 1
                        if (n !in 1..bulan.lengthOfMonth()) { Spacer(Modifier.weight(1f).height(tinggi).background(WarnaKalender.latarKosong(w.gelap))); continue }
                        val t = bulan.atDay(n); val h = hijriah[n - 1]; val l = libur[t]; val kini = t == hariIni
                        val pasaran = CalendarUtils.javanesePasaran(t); val adaAktivitas = t in aktivitas; val adaPengingat = t in pengingat
                        val merah = kolom == 0 || l?.type == HolidayUtils.Type.LIBUR_NASIONAL
                        val warna = if (kini) Color.White else if (merah) WarnaKalender.merah(w.gelap) else if (l != null) WarnaKalender.cuti(w.gelap) else w.teks
                        val latar = if (kini) WarnaKalender.kini(w.gelap) else if (t == dipilih) WarnaKalender.latarPilih(w.gelap) else if (merah) WarnaKalender.latarMerah(w.gelap) else if (l != null) WarnaKalender.latarCuti(w.gelap) else WarnaKalender.latar(w.gelap)
                        val redup = if (kini) WarnaKalender.KET_KINI else w.redup
                        val sebutan = listOfNotNull(
                            if (kini) "Hari ini" else null, "${HARI[kolom]} $pasaran, $n", "${h.day} ${h.monthName}", l?.let { "${it.type.label} ${it.name}" },
                            if (adaAktivitas) "ada aktivitas" else null, if (adaPengingat) "ada pengingat" else null
                        ).joinToString(", ")
                        Box(
                            Modifier.weight(1f).height(tinggi).background(latar)
                                .clickable(role = Role.Button, onClickLabel = "Buat pengingat") { onKetuk(t) }.semantics { contentDescription = sebutan }
                                .padding(2.dp)
                        ) {
                            val tepi = if (lapang) 9.dp else if (sempit) 2.dp else 4.dp
                            Column(Modifier.fillMaxWidth().padding(start = tepi, end = if (lapang) 8.dp else 2.dp, top = if (lapang) 6.dp else 3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Baris("$n", besar, besar * 1.26f, warna, FontWeight.Medium, maks)
                                    Baris("${h.day}", if (lapang) 12.5f else if (sempit) 9f else 9.5f, kecil * 1.4f, redup, maks = maks)
                                }
                                Baris(pasaran, kecil, kecil * 1.3f, redup, maks = maks)
                            }
                            Row(Modifier.align(Alignment.BottomStart).padding(start = tepi + 1.dp, bottom = if (lapang) 8.dp else 5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (adaAktivitas) Titik(if (kini) WarnaKalender.AKTIVITAS_KINI else w.baik, if (lapang) 7.dp else 5.dp)
                                if (adaPengingat) Titik(if (kini) WarnaKalender.PENGINGAT_KINI else w.titik, if (lapang) 7.dp else 5.dp)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)) {
                for ((c, s) in listOf(w.baik to "Aktivitas", w.titik to "Pengingat")) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Titik(c); Baris(s, 12.5f, 18f, w.redup) }
            }
        }
    }
}

/** Kartu keterangan di bawah kisi: titik warna dan judul, lalu isinya. */
@Composable
internal fun KartuKalender(judul: String, titik: Color, garis: Color, gelap: Boolean, isi: @Composable () -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth().padding(top = 14.dp), shape = RoundedCornerShape(22.dp),
    color = if (gelap) Color(0xFF1E293B).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f), border = BorderStroke(1.dp, garis)
) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Titik(titik, 8.dp)
            Text(judul, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (gelap) Color(0xFFF1F5F9) else Color(0xFF0F172A))
        }
        isi()
    }
}

/** Libur nasional dan cuti bersama sebulan, satu baris per tanggal (bentuk ini pilihan pemilik). */
@Composable
internal fun LiburSebulan(libur: List<HolidayUtils.Holiday>, gelap: Boolean) {
    if (libur.isEmpty()) return
    val lebarTanggal = 78.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f) // huruf besar: tanggalnya tetap satu baris
    KartuKalender("Hari Libur Bulan Ini (SKB 3 Menteri)", Color(0xFFEF4444), if (gelap) Color.White.copy(alpha = 0.1f) else Color(0xFFFECACA), gelap) {
        libur.forEach { h ->
            val aksen = if (h.type == HolidayUtils.Type.LIBUR_NASIONAL) Color(0xFFEF4444) else Color(0xFFD97706)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    h.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM", java.util.Locale("id", "ID"))),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = aksen, modifier = Modifier.width(lebarTanggal)
                )
                Column(Modifier.weight(1f)) {
                    Text(h.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (gelap) Color(0xFFE2E8F0) else Color(0xFF1E293B))
                    Text(h.type.label, style = MaterialTheme.typography.labelSmall, color = aksen)
                }
            }
        }
    }
}
