package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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

/** Nama bulan Hijriah untuk kotak tanggal yang sempit. */
private val HIJRI_SINGKAT = listOf("Muh.", "Safar", "R. Awal", "R. Akhir", "J. Ula", "J. Akhir", "Rajab", "Sya'ban", "Ramadh.", "Syawal", "Dzulq.", "Dzulh.")

/** Warna yang hanya dipakai kalender; selebihnya memakai [SkpWarna]. */
private object WarnaKalender {
    fun merah(gelap: Boolean) = if (gelap) Color(0xFFF5898F) else Color(0xFFC93A42)
    fun cuti(gelap: Boolean) = if (gelap) Color(0xFFF2B27C) else Color(0xFFB4600F)
    fun kini(gelap: Boolean) = if (gelap) Color(0xFF2A7196) else Color(0xFF1E5F80)
    fun hijri(gelap: Boolean) = if (gelap) Color(0xFF8CC8E6) else Color(0xFF1E5F80)
    val KET_KINI = Color(0xFFDCEAF1)
    val AKTIVITAS_KINI = Color(0xFF8FD3B8)
    val PENGINGAT_KINI = Color(0xFFF6C38B)
}

/** Libur bernama sama digabung; setiap keterangan menyebut harinya, mis. "Kam 24, Cuti Bersama". */
internal data class LiburBernama(val nama: String, val keterangan: List<Pair<HolidayUtils.Type, String>>)

internal fun gabungLibur(libur: List<HolidayUtils.Holiday>): List<LiburBernama> = libur.sortedBy { it.date }.groupBy { it.name }.map { (nama, hari) ->
    val ruas = mutableListOf<MutableList<HolidayUtils.Holiday>>()
    for (h in hari) {
        val z = ruas.lastOrNull()?.last()
        if (z != null && z.type == h.type && z.date.plusDays(1) == h.date) ruas.last() += h else ruas += mutableListOf(h)
    }
    fun hari(t: LocalDate) = "${HARI_SINGKAT[t.dayOfWeek.value % 7]} ${t.dayOfMonth}"
    LiburBernama(nama, ruas.map { r ->
        val waktu = when (r.size) { 1 -> hari(r[0].date); 2 -> "${hari(r[0].date)} dan ${hari(r[1].date)}"; else -> "${hari(r.first().date)} sampai ${hari(r.last().date)}" }
        r[0].type to "$waktu, ${r[0].type.label}"
    })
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
        val gaya = TextStyle(fontSize = cappedSp(kecil), letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
        val ukur = rememberTextMeasurer(); val kepadatan = LocalDensity.current; val muat = with(kepadatan) { (maxWidth / 7 - 4.dp).toPx() }
        // Awal bulan Hijriah menyebut nama bulannya; disingkat bila kotaknya sempit, lalu dikecilkan bila masih belum muat
        fun awalBulan(h: CalendarUtils.HijriDate): Pair<String, Float> {
            fun lebarnya(t: String) = ukur.measure(t, gaya, maxLines = 1, softWrap = false).size.width.toFloat()
            val penuh = "1 ${h.monthName}"; if (lebarnya(penuh) <= muat) return penuh to kecil
            val singkat = "1 ${HIJRI_SINGKAT[(h.month - 1).coerceIn(0, 11)]}"
            return singkat to kecil * (muat / lebarnya(singkat)).coerceIn(0.7f, 1f)
        }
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
                            .then(if (kini) Modifier.background(WarnaKalender.kini(w.gelap)) else if (t == dipilih) Modifier.border(1.5.dp, WarnaKalender.hijri(w.gelap), bentuk) else Modifier)
                            .clickable(role = Role.Button, onClickLabel = "Buat pengingat") { onKetuk(t) }.semantics { contentDescription = sebutan },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(Modifier.fillMaxSize().padding(top = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Baris("$n", if (lapang) 20f else 17f, if (lapang) 25f else 21f, warna, FontWeight.Medium)
                            Baris(pasaran, kecil, if (lapang) 16f else 12.5f, redup)
                            if (h.day == 1) awalBulan(h).let { (s, u) -> Baris(s, u, if (lapang) 16f else 12.5f, if (kini) Color.White else WarnaKalender.hijri(w.gelap), FontWeight.Medium) }
                            else Baris("${h.day}", kecil, if (lapang) 16f else 12.5f, redup)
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

/** Judul kecil di atas kartu. */
@Composable
internal fun JudulKalender(s: String, w: SkpWarna) = Kecil(s, w, Modifier.padding(start = 2.dp, top = 18.dp, bottom = 8.dp))

/** Kartu datar kalender. */
internal fun Modifier.kartuKalender(w: SkpWarna): Modifier = RoundedCornerShape(18.dp).let { s -> fillMaxWidth().clip(s).background(w.kartu).border(1.dp, w.garis, s) }

/** Libur nasional dan cuti bersama sebulan, yang bernama sama dalam satu baris. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiburSebulan(libur: List<HolidayUtils.Holiday>, w: SkpWarna) {
    if (libur.isEmpty()) return
    val lebar = LocalConfiguration.current.screenWidthDp >= 600 // di layar lebar keterangannya tetap berdekatan
    Column {
        JudulKalender("Hari Libur Bulan Ini", w)
        Column(Modifier.kartuKalender(w).padding(horizontal = 14.dp)) {
            gabungLibur(libur).forEachIndexed { i, l ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis.copy(alpha = 0.6f)))
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(l.nama, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
                    FlowRow(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = if (lebar) Arrangement.spacedBy(28.dp) else Arrangement.SpaceBetween) {
                        l.keterangan.forEach { (jenis, s) ->
                            Text(s, color = if (jenis == HolidayUtils.Type.LIBUR_NASIONAL) WarnaKalender.merah(w.gelap) else WarnaKalender.cuti(w.gelap), fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.sp)
                        }
                    }
                }
            }
        }
    }
}
