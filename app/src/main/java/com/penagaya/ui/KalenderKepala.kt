package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.CalendarUtils
import com.penagaya.util.Skp
import java.time.LocalDate
import java.time.YearMonth

private val HARI = listOf("Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")

/** Keterangan di bawah nama bulan: hari ini lengkap dengan pasarannya, atau bulan Hijriah yang dilalui bulan itu. */
internal fun keteranganBulan(bulan: YearMonth, hariIni: LocalDate): String {
    if (bulan == YearMonth.from(hariIni)) return "${CalendarUtils.formatHijriDate(hariIni)}, ${HARI[hariIni.dayOfWeek.value % 7]} ${CalendarUtils.javanesePasaran(hariIni)}"
    fun hijri(t: LocalDate) = CalendarUtils.formatHijriDate(t).substringAfter(' ')
    val a = hijri(bulan.atDay(1)); val z = hijri(bulan.atEndOfMonth())
    return if (a == z) a else if (a.substringAfterLast(' ') == z.substringAfterLast(' ')) "${a.substringBeforeLast(' ')} sampai $z" else "$a sampai $z"
}

/** Banner kalender: nama bulan (diketuk untuk memilih bulan), tanggal Hijriah, dan tombol berpindah bulan. Di layar pendek menjadi satu baris. */
@Composable
internal fun KalenderKepala(bulan: YearMonth, hariIni: LocalDate, gelap: Boolean, onKembali: () -> Unit, onPilih: () -> Unit, onGeser: (Long) -> Unit, onAtur: () -> Unit) {
    IkonBilahStatus(terang = true)
    val ringkas = lanskapPendek()
    @Composable fun bulat(ikon: ImageVector, nama: String, aksi: () -> Unit) = Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable(role = Role.Button, onClick = aksi), contentAlignment = Alignment.Center) {
        Icon(ikon, nama, tint = Color.White, modifier = Modifier.size(24.dp))
    }
    @Composable fun tanggal(m: Modifier) = Column(m.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Pilih bulan", onClick = onPilih).padding(horizontal = 8.dp, vertical = 4.dp)) {
        AutoSizeText("${Skp.bulan(bulan.atDay(1))} ${bulan.year}", fontSize = if (ringkas) 19.sp else 24.sp, fontWeight = FontWeight.Medium, color = Color.White)
        AutoSizeText(keteranganBulan(bulan, hariIni), fontSize = 14.sp, color = WarnaKepala.KET, modifier = Modifier.padding(top = 1.dp))
    }
    @Composable fun panah() = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        bulat(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Bulan Sebelumnya") { onGeser(-1) }; bulat(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Bulan Selanjutnya") { onGeser(1) }
    }
    @Composable fun kembali() = IconButton(onKembali) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = Color.White) }
    @Composable fun atur() = IconButton(onAtur) { Icon(Icons.Outlined.Settings, "Pengaturan", tint = Color.White) }
    Box(Modifier.fillMaxWidth().banner(Banner.Kalender, gelap, if (ringkas) 20.dp else 30.dp).statusBarsPadding().amanSamping(), contentAlignment = Alignment.TopCenter) {
        val lebar = Modifier.widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth()
        if (ringkas) Row(lebar.heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { kembali(); tanggal(Modifier.weight(1f)); panah(); atur() }
        else Column(lebar) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                kembali(); Text("Kalender", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 4.dp)); atur()
            }
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) { tanggal(Modifier.weight(1f).padding(end = 8.dp)); panah() }
        }
    }
}
