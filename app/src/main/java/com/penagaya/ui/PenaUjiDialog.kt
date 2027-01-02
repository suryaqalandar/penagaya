package com.penagaya.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.util.PenaAi
import com.penagaya.util.PenaUji
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UjiGreen = Color(0xFF06706C)
private val UjiRed = Color(0xFFDC2626)

/** Layar uji mutu Pena AI: pilih kategori → jalankan soal tetap → nilai otomatis → bagikan laporan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PenaUjiDialog(keys: PenaAi.Keys?, isDarkTheme: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    // Di latar gelap, hijau dan merah dicerahkan agar terbaca
    val accent = if (isDarkTheme) Color(0xFF5EC9C1) else UjiGreen
    val danger = if (isDarkTheme) Color(0xFFFCA5A5) else UjiRed

    val chosen = remember { mutableStateListOf<String>().apply { addAll(PenaUji.KATEGORI) } }
    val results = remember { mutableStateListOf<PenaUji.Result>() }
    var job by remember { mutableStateOf<Job?>(null) }
    var current by remember { mutableStateOf<PenaUji.Case?>(null) }
    var stage by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0) }
    var open by remember { mutableStateOf<PenaUji.Result?>(null) }
    val selected = PenaUji.CASES.filter { it.kategori in chosen }
    val running = job != null

    fun reportText() = PenaUji.report(results.toList(), appVersion(context),
        SimpleDateFormat("d MMM yyyy HH:mm", Locale("id")).format(Date()), PenaAi.ModelLog.summary(keys))

    var one by remember { mutableStateOf<Job?>(null) }

    /** [only] = ulangi soal tertentu saja; hasil soal lain dipertahankan. */
    fun start(only: List<PenaUji.Case>? = null) {
        val k = keys?.takeIf { it.any } ?: run {
            Toast.makeText(context, "Isi kunci API dulu", Toast.LENGTH_SHORT).show(); return
        }
        val list = only ?: selected
        if (only == null) { results.clear(); PenaAi.ModelLog.reset() }
        total = list.size; done = 0
        job = scope.launch {
            try {
                suspend fun runOne(case: PenaUji.Case) {
                    current = case; stage = "Merencanakan…"
                    // Dijalankan sebagai pekerjaan sendiri agar satu soal bisa dilewati tanpa menghentikan seluruh uji
                    var r: PenaUji.Result? = null
                    val began = System.currentTimeMillis()
                    val task = launch { r = PenaUji.runPatient(context, k, case) { stage = it } }
                    one = task; task.join(); one = null
                    val result = r ?: PenaUji.Result(case, "", null, emptyList(), ((System.currentTimeMillis() - began) / 1000).toInt(), "Dilewati oleh penguji")
                    val at = results.indexOfFirst { it.case.id == case.id }
                    if (at >= 0) results[at] = result else results += result
                    done++
                    runCatching { File(context.filesDir, "pena_uji_laporan.txt").writeText(reportText()) }
                }
                for ((i, case) in list.withIndex()) {
                    // Jeda antarsoal agar kuota per menit AI dan situs kitab tidak terlampaui
                    if (i > 0) { stage = "Jeda sebentar…"; kotlinx.coroutines.delay(8_000) }
                    runOne(case)
                }
                // Soal yang dilewati karena situs kitab membatasi permintaan diulang di akhir, sesudah situs dibuka lagi,
                // agar laporan menilai mutu jawaban, bukan jatah situs kitab
                val skipped = list.filter { c -> results.firstOrNull { it.case.id == c.id }?.error?.startsWith("Dilewati: situs kitab") == true }
                if (skipped.isNotEmpty()) {
                    total += skipped.size
                    current = null
                    val pace = com.penagaya.util.PenaAiSources.TurathPace
                    val until = System.currentTimeMillis() + 20 * 60_000L
                    while (pace.restLeft() > 0 && System.currentTimeMillis() < until) {
                        val left = pace.restLeft() / 1000
                        stage = "Mengulang ${skipped.size} soal yang dilewati setelah situs kitab dibuka: ${left / 60}:${(left % 60).toString().padStart(2, '0')}"
                        kotlinx.coroutines.delay(1_000)
                    }
                    for (case in skipped) { stage = "Jeda sebentar…"; kotlinx.coroutines.delay(8_000); runOne(case) }
                }
            } finally {
                current = null; stage = null; job = null
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!running) onDismiss()
            else Toast.makeText(context, "Uji masih berjalan. Ketuk Hentikan dulu bila ingin keluar.", Toast.LENGTH_SHORT).show()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogStatusBar(isDarkTheme)
        Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Uji mutu", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                    Text("${PenaUji.CASES.size} soal tetap · dinilai otomatis", fontSize = 13.sp, color = subColor)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(border))

            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!running && results.isEmpty()) {
                    item {
                        Text("Pilih kategori yang diuji. Setiap soal memakai 3–6 panggilan AI (perencanaan, menulis, pemeriksaan), jadi uji sebagian kategori lebih hemat kuota.",
                            fontSize = 13.sp, color = subColor, lineHeight = 19.sp)
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PenaUji.KATEGORI.forEach { kat ->
                                val on = kat in chosen
                                val n = PenaUji.CASES.count { it.kategori == kat }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (on) accent.copy(alpha = 0.14f) else card,
                                    modifier = Modifier.border(1.dp, if (on) accent else border, RoundedCornerShape(20.dp))
                                        .clip(RoundedCornerShape(20.dp)).clickable { if (on) chosen.remove(kat) else chosen.add(kat) }
                                ) {
                                    Text("$kat ($n)", fontSize = 13.sp, color = if (on) accent else textColor,
                                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("DAFTAR SOAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = subColor)
                    }
                    items(selected, key = { it.id }) { c ->
                        Column(Modifier.fillMaxWidth().background(card, RoundedCornerShape(12.dp)).border(1.dp, border, RoundedCornerShape(12.dp)).padding(12.dp)) {
                            Text("${c.id} · ${c.judul}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                            c.turns.forEach { t -> Text(t, fontSize = 12.sp, color = subColor, lineHeight = 17.sp) }
                        }
                    }
                }
                if (running || results.isNotEmpty()) {
                    item {
                        val checks = results.flatMap { it.checks }
                        Column(Modifier.fillMaxWidth().background(card, RoundedCornerShape(14.dp)).border(1.dp, border, RoundedCornerShape(14.dp)).padding(14.dp)) {
                            Text(if (running) "Menguji $done/$total…" else "Selesai: ${results.count { it.ok }}/${results.size} soal lulus penuh",
                                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor)
                            if (checks.isNotEmpty()) Text("Pemeriksaan lulus ${checks.count { it.ok }}/${checks.size} · rata-rata ${results.sumOf { it.seconds } / results.size.coerceAtLeast(1)} detik/soal",
                                fontSize = 12.sp, color = subColor)
                            if (running) {
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(progress = { if (total == 0) 0f else done / total.toFloat() }, color = accent, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text("${current?.id ?: ""} ${current?.judul ?: ""} — ${stage ?: ""}", fontSize = 12.sp, color = subColor, maxLines = 2)
                                }
                            }
                        }
                    }
                    items(results.toList(), key = { it.case.id }) { r ->
                        Column(Modifier.fillMaxWidth().background(card, RoundedCornerShape(12.dp))
                            .border(1.dp, if (r.ok) accent.copy(alpha = 0.5f) else danger.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp)).clickable { open = r }.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(22.dp).background((if (r.ok) accent else danger).copy(alpha = 0.14f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                    if (r.ok) Icon(Icons.Default.Check, null, tint = accent, modifier = Modifier.size(15.dp))
                                    else Text("✗", color = danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(10.dp))
                                Text("${r.case.id} · ${r.case.judul}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor, modifier = Modifier.weight(1f))
                                Text(if (r.error != null) "gagal" else "${r.passed}/${r.total}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    color = if (r.ok) accent else danger)
                            }
                            r.error?.let { Text(it, fontSize = 12.sp, color = danger, modifier = Modifier.padding(top = 4.dp)) }
                            if (r.diag.isNotBlank()) Text(r.diag, fontSize = 11.sp, color = subColor, modifier = Modifier.padding(top = 3.dp))
                            r.checks.filterNot { it.ok }.forEach { c ->
                                Text("✗ ${c.name}${if (c.detail.isNotBlank()) " — ${c.detail}" else ""}", fontSize = 12.sp, color = subColor,
                                    lineHeight = 17.sp, modifier = Modifier.padding(top = 3.dp))
                            }
                            Text("${r.seconds} detik · ketuk untuk melihat jawaban", fontSize = 11.sp, color = subColor, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(border))
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    running -> {
                        OutlinedButton(onClick = { job?.cancel() }, modifier = Modifier.weight(1f)) { Text("Hentikan") }
                        OutlinedButton(onClick = { one?.cancel() }, enabled = one != null, modifier = Modifier.weight(1f)) { Text("Lewati soal ini") }
                    }
                    results.isNotEmpty() -> {
                        val unfinished = results.filter { it.error != null }.map { it.case }
                        if (unfinished.isEmpty()) OutlinedButton(onClick = { results.clear() }, modifier = Modifier.weight(1f)) { Text("Uji lagi") }
                        else OutlinedButton(onClick = { start(unfinished) }, modifier = Modifier.weight(1f)) { Text("Ulangi ${unfinished.size} soal") }
                        Button(onClick = { shareReport(context, reportText()) }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = UjiGreen, contentColor = Color.White)) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Bagikan laporan")
                        }
                    }
                    else -> Button(onClick = { start() }, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = UjiGreen, contentColor = Color.White)) { Text("Mulai uji (${selected.size} soal)") }
                }
            }
        }

        open?.let { r ->
            Dialog(onDismissRequest = { open = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Column(Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp).background(card, RoundedCornerShape(18.dp)).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.case.id} · ${r.case.judul}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.weight(1f))
                        IconButton(onClick = { open = null }) { Icon(Icons.Default.Close, "Tutup", tint = textColor) }
                    }
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        r.checks.forEach { c ->
                            Text("${if (c.ok) "✓" else "✗"} ${c.name}${if (c.detail.isNotBlank()) " — ${c.detail}" else ""}",
                                fontSize = 12.sp, color = if (c.ok) accent else danger, lineHeight = 17.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        SelectionContainer {
                            Text(r.answer.ifBlank { r.error ?: "(tidak ada jawaban)" }, fontSize = 13.sp, color = textColor, lineHeight = 20.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "-"

/** Laporan disimpan sebagai berkas .txt lalu dibagikan (WhatsApp, Drive, dll.). */
private fun shareReport(context: Context, text: String) {
    runCatching {
        val dir = File(context.cacheDir, "laporan").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val f = File(dir, "Laporan-uji-Pena-AI-$stamp.txt").apply { writeText(text) }
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", f)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan uji mutu Pena AI")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan laporan uji").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { Toast.makeText(context, "Gagal membagikan laporan", Toast.LENGTH_SHORT).show() }
}
