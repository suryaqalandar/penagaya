package com.penagaya.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.SkpHalaman
import com.penagaya.util.SkpLangkah
import com.penagaya.util.SkpMesin
import com.penagaya.util.SkpMesin.Tahap
import com.penagaya.util.SkpPerintah
import com.penagaya.util.SkpSemua
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpTugas
import com.penagaya.util.gabung
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

/**
 * Keadaan fitur SKP: ringkasan di perangkat, halaman yang tampil, dan tugas yang sedang berjalan di e-Kinerja.
 * Portal ASN Digital tetap hidup di balik halaman SKP, sehingga cukup masuk (dan OTP) sekali.
 */
class SkpKendali(private val app: Context, awal: SkpSemua, dariPortal: Boolean) {
    var data by mutableStateOf(awal); private set
    var portal by mutableStateOf(dariPortal)
    var lembar by mutableStateOf(!dariPortal)
    var mesin by mutableStateOf<SkpMesin?>(null); private set
    var tampilan by mutableStateOf<SkpTampilan?>(null); private set

    // Halaman SKP yang sedang dibuka: tahun, periode, lalu satu RHK
    var tahunPilih by mutableStateOf<LocalDate?>(null)
    var periodePilih by mutableStateOf<Pair<LocalDate, LocalDate>?>(null)
    var rhkPilih by mutableStateOf<Pair<String, String>?>(null)
    /** Isian yang sedang disiapkan, per RHK. Kuncinya memuat isi RHK, jadi draf lama gugur sendiri sesudah RHK-nya berubah. */
    val draf = androidx.compose.runtime.mutableStateMapOf<Any, com.penagaya.util.SkpIsian>()
    /** Sedang menampilkan contoh; tidak ada yang dibuka atau disimpan. */
    var contoh by mutableStateOf<SkpSemua?>(null)
    val tampil get() = contoh ?: data

    fun mulai(t: SkpTugas, hariIni: LocalDate = LocalDate.now()) {
        if (contoh != null) { PortalSnack.show("Ini hanya contoh"); return }
        lateinit var m: SkpMesin
        m = SkpMesin(t, hariIni) { th, umum ->
            data = data.gabung(th, umum).let { d -> if (m.daftarTahun.isEmpty()) d else d.copy(ada = m.daftarTahun) }
            tahunPilih = th.awal
            SkpSimpanan.simpan(app, data)
        }
        mesin = m; segarkan(); portal = true; lembar = false
    }
    fun berhenti() { mesin = null; tampilan = null }
    fun segarkan() { tampilan = mesin?.let { SkpTampilan(it.tahap, it.pesan, it.indeks, it.langkah.size, it.kini, it.manual, it.tersimpan.size, it.jeda) } }
    fun hapusData() { data = SkpSemua(); tahunPilih = null; periodePilih = null; rhkPilih = null; draf.clear(); SkpSimpanan.hapus(app) }
}

data class SkpTampilan(val tahap: Tahap, val pesan: String, val indeks: Int, val jumlah: Int, val kini: SkpLangkah?, val manual: Boolean, val tersimpan: Int, val jeda: Boolean = false)

private suspend fun WebView.jalankan(js: String): String? = withTimeoutOrNull(5_000) {
    suspendCancellableCoroutine { k -> evaluateJavascript(js) { if (k.isActive) k.resume(it) } }
}

/** Jawaban evaluateJavascript berupa teks yang dibungkus JSON sekali lagi. */
private fun lepas(s: String?): String? = try { org.json.JSONTokener(s ?: "").nextValue() as? String } catch (_: Exception) { null }

/** Bilah penuntun di atas halaman e-Kinerja. Menyimpan (OK) selalu ditekan pengguna sendiri. */
@Composable
internal fun SkpPanel(k: SkpKendali, web: WebView?, isDark: Boolean, modifier: Modifier = Modifier) {
    val mesin = k.mesin ?: return
    val context = LocalContext.current
    LaunchedEffect(mesin, web) {
        val pustaka = try { context.assets.open("skp/skp.js").bufferedReader().use { it.readText() } } catch (_: Exception) { return@LaunchedEffect }
        while (true) {
            delay(400)
            val v = web ?: continue
            // Hanya halaman BKN yang dibaca; halaman lain dianggap belum sampai
            val bkn = Uri.parse(v.url ?: "").host.orEmpty().let { it == "bkn.go.id" || it.endsWith(".bkn.go.id") }
            val h = SkpHalaman.dari(if (bkn) lepas(v.jalankan("$pustaka;JSON.stringify(__pgSkp.baca())")) else """{"jenis":"LUAR"}""")
            if (h != null) when (val p = mesin.terima(h, System.currentTimeMillis())) {
                is SkpPerintah.Js -> mesin.jawaban(p, lepas(v.jalankan("$pustaka;String(__pgSkp.${p.js})")) ?: "ok", System.currentTimeMillis())
                SkpPerintah.Mundur -> if (v.canGoBack()) v.goBack()
                SkpPerintah.Tunggu -> {}
            }
            k.segarkan()
            if (mesin.tahap == Tahap.SELESAI && mesin.tugas is SkpTugas.Baca) { k.berhenti(); k.lembar = true; break }
        }
    }
    val t = k.tampilan ?: return
    SkpBilah(
        t, mesin.tugas,
        onBuka = { mesin.buka(); k.segarkan() }, onLewati = { mesin.lewati(); k.segarkan() }, onJeda = { mesin.jeda(); k.segarkan() }, onUlang = { mesin.cobaLagi(); k.segarkan() },
        onBacaUlang = { k.mulai(SkpTugas.Baca((mesin.tugas as? SkpTugas.BuatPeriode)?.tahunAwal)) },
        onTutup = { k.berhenti(); k.lembar = true }, modifier = modifier
    )
}

private val NAVY = Color(0xFF12324A)
private val PUCAT = Color(0xFFB9D3E2)

@Composable
internal fun SkpBilah(
    t: SkpTampilan, tugas: SkpTugas, onBuka: () -> Unit, onLewati: () -> Unit, onJeda: () -> Unit, onUlang: () -> Unit, onBacaUlang: () -> Unit, onTutup: () -> Unit, modifier: Modifier = Modifier
) {
    val isi = tugas is SkpTugas.Isi
    val judul: String; val bawah: String
    val langkahIni = listOfNotNull(t.kini?.no?.takeIf { it.isNotBlank() }?.let { "Rencana ${it.trimEnd('.')}" }, t.kini?.judul).joinToString(", ").replaceFirstChar { it.uppercase() }
    when (t.tahap) {
        Tahap.MASUK -> { judul = t.pesan; bawah = "Sesudah itu Penagaya membuka SKP sendiri" }
        Tahap.JALAN -> { judul = t.pesan.ifBlank { "Sebentar" }; bawah = if (tugas is SkpTugas.Baca) "Hanya membaca, tidak mengubah apa pun" else "Tunggu halamannya terbuka" }
        Tahap.SELESAI -> if (isi) { judul = if (t.tersimpan == t.jumlah) "Semua tersimpan" else "${t.tersimpan} dari ${t.jumlah} tersimpan"; bawah = if (t.tersimpan == t.jumlah) "${t.jumlah} isian sudah ada di e-Kinerja" else "Sisanya dilewati" } else { judul = t.pesan; bawah = "Baca ulang agar daftarnya ikut baru" }
        Tahap.GAGAL -> { judul = "Belum berhasil"; bawah = t.pesan }
        Tahap.ARAHKAN -> { judul = "Buat periodenya"; bawah = t.pesan }
        Tahap.TERISI -> { judul = "Sudah terisi, tekan OK"; bawah = if (t.indeks + 1 >= t.jumlah) "Ini formulir terakhir" else if (t.jeda) "Sesudah ini berhenti dulu" else "Formulir berikutnya terbuka sendiri" }
        Tahap.MEMBUKA -> { judul = "Membuka formulir"; bawah = langkahIni }
        Tahap.MEMASTIKAN -> { judul = "Memastikan tersimpan"; bawah = langkahIni }
        else -> { judul = if (t.manual) t.pesan else langkahIni; bawah = if (t.manual) langkahIni else if (t.jeda) "Dijeda. Ketuk Lanjutkan bila sudah siap" else "Bersiap membuka formulir" }
    }
    Surface(
        modifier.navigationBarsPadding().padding(12.dp).widthIn(max = 560.dp).fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(22.dp), color = NAVY, contentColor = Color.White, shadowElevation = 10.dp
    ) {
        Column(Modifier.padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (t.tahap in setOf(Tahap.JALAN, Tahap.MEMBUKA, Tahap.MEMASTIKAN)) { CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF7CC4E4), strokeWidth = 2.dp); Spacer(Modifier.width(14.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(judul, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
                    if (bawah.isNotBlank()) Text(bawah, color = PUCAT, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
                }
                if (t.tahap in setOf(Tahap.JALAN, Tahap.MASUK, Tahap.ARAHKAN)) Polos("Batal", onTutup)
                if (t.tahap == Tahap.TERISI && !t.jeda && t.indeks + 1 < t.jumlah) Polos("Jeda", onJeda)
            }
            if (t.manual && t.kini != null && t.tahap == Tahap.SIAP) {
                Spacer(Modifier.height(8.dp)); Salin(t.kini.satu); Salin(t.kini.dua)
            }
            when (t.tahap) {
                Tahap.SIAP -> if (t.jeda) Baris { if (t.manual) Polos("Lewati", onLewati) else Polos("Selesai", onTutup); Putih(if (t.manual) "Coba lagi" else "Lanjutkan", onBuka) }
                Tahap.GAGAL -> Baris { Polos("Tutup", onTutup); Putih("Coba lagi", onUlang) }
                Tahap.SELESAI -> Baris { if (isi) Putih("Kembali ke SKP", onTutup) else { Polos("Tutup", onTutup); Putih("Baca ulang", onBacaUlang) } }
                else -> {}
            }
            // Kemajuan seluruh isian, juga saat berpindah antarformulir
            if (isi && t.jumlah > 1 && t.tahap in setOf(Tahap.SIAP, Tahap.MEMBUKA, Tahap.TERISI, Tahap.MEMASTIKAN)) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.padding(end = 6.dp).fillMaxWidth().height(6.dp).background(Color(0xFF3B5F77), CircleShape)) {
                    Box(Modifier.fillMaxWidth(((t.indeks + 1f) / t.jumlah).coerceIn(0f, 1f)).height(6.dp).background(Color(0xFF7CC4E4), CircleShape))
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, end = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${t.indeks + 1} dari ${t.jumlah}", color = PUCAT, fontSize = 13.sp)
                    if (t.tahap == Tahap.TERISI) Text(langkahIni, color = PUCAT, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun Baris(isi: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { isi() }

@Composable
private fun Polos(teks: String, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        Text(teks, color = Color(0xFFD5E8F2), fontSize = 14.5.sp, maxLines = 1)
    }
}

@Composable
private fun Putih(teks: String, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(Color.White).clickable(role = Role.Button, onClick = onClick).heightIn(min = 46.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Text(teks, color = NAVY, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Cadangan bila pengisian otomatis tidak berhasil. */
@Composable
private fun Salin(isi: String) {
    if (isi.isBlank()) return
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(isi, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Polos("Salin") {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SKP", isi))
            PortalSnack.show("Sudah disalin")
        }
    }
}
