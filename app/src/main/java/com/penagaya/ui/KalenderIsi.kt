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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.style.TextAlign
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
    fun garisPilih(gelap: Boolean) = if (gelap) Color(0xFF8CC8E6) else Color(0xFF1E5F80)
    val KET_KINI = Color(0xFFDCEAF1)
    val AKTIVITAS_KINI = Color(0xFF8FD3B8)
    val PENGINGAT_KINI = Color(0xFFF6C38B)
}

@Composable
private fun Baris(s: String, ukuran: Float, tinggi: Float, warna: Color, tebal: FontWeight = FontWeight.Normal) =
    Text(s, color = warna, fontSize = cappedSp(ukuran), lineHeight = cappedSp(tinggi), letterSpacing = 0.sp, fontWeight = tebal, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)

@Composable
private fun Titik(warna: Color, ukuran: Dp = 5.dp) = Box(Modifier.size(ukuran).background(warna, CircleShape))

/**
 * Kisi sebulan: tanggal, pasaran, tanggal Hijriah, dan titik aktivitas serta pengingat.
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
    val skala = LocalDensity.current.fontScale.coerceIn(1f, 1.1f)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lapang = maxWidth >= 560.dp // tablet: hurufnya ikut membesar
        val kecil = if (lapang) 12.5f else 10f
        val tinggi = (if (lapang) 78.dp else 62.dp) * skala
        val hari = if (effectiveWidthDp() < 400f) HARI_SINGKAT else HARI
        Column {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                hari.forEachIndexed { i, s -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Baris(s, if (lapang) 14f else 12.5f, 18f, if (i == 0) WarnaKalender.merah(w.gelap) else w.redup) } }
            }
            for (baris in 0 until (awal + bulan.lengthOfMonth() + 6) / 7) Row(Modifier.fillMaxWidth()) {
                for (kolom in 0..6) {
                    val n = baris * 7 + kolom - awal + 1
                    if (n !in 1..bulan.lengthOfMonth()) { Spacer(Modifier.weight(1f).height(tinggi)); continue }
                    val t = bulan.atDay(n); val h = hijriah[n - 1]; val l = libur[t]; val kini = t == hariIni
                    val pasaran = CalendarUtils.javanesePasaran(t); val adaAktivitas = t in aktivitas; val adaPengingat = t in pengingat
                    val warna = when {
                        kini -> Color.White
                        kolom == 0 || l?.type == HolidayUtils.Type.LIBUR_NASIONAL -> WarnaKalender.merah(w.gelap)
                        l != null -> WarnaKalender.cuti(w.gelap)
                        else -> w.teks
                    }
                    val redup = if (kini) WarnaKalender.KET_KINI else w.redup
                    val sebutan = listOfNotNull(
                        if (kini) "Hari ini" else null, "${HARI[kolom]} $pasaran, $n", "${h.day} ${h.monthName}", l?.let { "${it.type.label} ${it.name}" },
                        if (adaAktivitas) "ada aktivitas" else null, if (adaPengingat) "ada pengingat" else null
                    ).joinToString(", ")
                    val bentuk = RoundedCornerShape(14.dp)
                    Box(
                        Modifier.weight(1f).height(tinggi).padding(1.dp).clip(bentuk)
                            .then(if (kini) Modifier.background(WarnaKalender.kini(w.gelap)) else if (t == dipilih) Modifier.border(1.5.dp, WarnaKalender.garisPilih(w.gelap), bentuk) else Modifier)
                            .clickable(role = Role.Button, onClickLabel = "Buat pengingat") { onKetuk(t) }.semantics { contentDescription = sebutan },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(Modifier.fillMaxSize().padding(top = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Baris("$n", if (lapang) 20f else 17f, if (lapang) 25f else 21f, warna, FontWeight.Medium)
                            Baris(pasaran, kecil, if (lapang) 16f else 12.5f, redup)
                            Baris("${h.day}", kecil, if (lapang) 16f else 12.5f, redup)
                            Row(Modifier.padding(top = 1.5.dp).height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (adaAktivitas) Titik(if (kini) WarnaKalender.AKTIVITAS_KINI else w.baik)
                                if (adaPengingat) Titik(if (kini) WarnaKalender.PENGINGAT_KINI else w.titik)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)) {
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
