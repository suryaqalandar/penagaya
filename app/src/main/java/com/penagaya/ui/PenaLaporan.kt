package com.penagaya.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Laporan jawaban keliru. Tidak ada yang terkirim otomatis: pengguna melihat isinya, lalu mengirimnya sendiri lewat aplikasi email. */
internal object PenaLaporan {
    /** Alamat dengan tanda "+" masuk ke kotak yang sama, tetapi mudah disaring. */
    const val ALAMAT = "penagaya2024+penaai@gmail.com"
    val JENIS = listOf("Dalil atau rujukan keliru", "Hukum atau isi keliru", "Terjemahan keliru", "Bahasa kurang tepat", "Tidak menjawab pertanyaan", "Lainnya")

    fun subject(jenis: String) = "[Pena AI] $jenis"

    fun body(jenis: String, catatan: String, question: String, answer: String, sertakan: Boolean, versi: String): String = buildString {
        appendLine("Jenis: $jenis")
        appendLine("Versi: Penagaya $versi")
        appendLine(); appendLine("CATATAN"); appendLine(catatan.trim().ifEmpty { "(tidak diisi)" })
        if (sertakan) {
            appendLine(); appendLine("PERTANYAAN"); appendLine(question.trim().take(4_000))
            appendLine(); appendLine("JAWABAN PENA AI"); append(answer.trim().take(40_000))
        }
    }.trim()

    fun intent(jenis: String, body: String): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(ALAMAT))
        putExtra(Intent.EXTRA_SUBJECT, subject(jenis))
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

private fun versionOf(context: Context) = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "-"

@Composable
internal fun ReportPage(question: String, answer: String, isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var jenis by remember { mutableStateOf<String?>(null) }
    var catatan by remember { mutableStateOf("") }
    var sertakan by remember { mutableStateOf(true) }
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accent = penaAccent(isDarkTheme)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFDDE5E5)

    PenaPage("Laporkan jawaban", "Dikirim lewat aplikasi email Anda", isDarkTheme, onClose, actions = { PageAction(Icons.Default.Close, "Tutup", textColor, onClose) }) {
        Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Apa yang keliru?", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Spacer(Modifier.height(8.dp))
            PenaLaporan.JENIS.forEach { j ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { jenis = j }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = jenis == j, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = subColor), modifier = Modifier.padding(horizontal = 8.dp))
                    Text(j, fontSize = 15.sp, color = textColor)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = catatan, onValueChange = { catatan = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), shape = RoundedCornerShape(16.dp),
                placeholder = { Text("Bagian mana yang keliru, dan bagaimana yang benar?", fontSize = 15.sp, color = subColor) },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = border, cursorColor = accent, focusedTextColor = textColor, unfocusedTextColor = textColor)
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable { sertakan = !sertakan }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = sertakan, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = accent), modifier = Modifier.padding(horizontal = 8.dp))
                Text("Sertakan pertanyaan dan jawabannya", fontSize = 15.sp, color = textColor)
            }
            val isi = PenaLaporan.body(jenis ?: "-", catatan, question, answer, sertakan, versionOf(context))
            Spacer(Modifier.height(12.dp))
            Text("Yang akan dikirim", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = subColor)
            Text(
                isi, fontSize = 13.sp, lineHeight = 20.sp, color = subColor,
                modifier = Modifier.padding(top = 6.dp).fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(14.dp)).background(penaSoft(isDarkTheme))
                    .border(1.dp, border, RoundedCornerShape(14.dp)).verticalScroll(rememberScrollState()).padding(14.dp)
            )
            Text("Alamat email Anda akan terlihat oleh pengembang. Hapus nama atau hal pribadi yang tidak perlu sebelum mengirim.", fontSize = 13.sp, lineHeight = 19.sp, color = subColor, modifier = Modifier.padding(vertical = 12.dp))
            Button(
                onClick = {
                    if (runCatching { context.startActivity(PenaLaporan.intent(jenis!!, isi)) }.isSuccess) onClose()
                    else Toast.makeText(context, "Tidak ada aplikasi email di HP ini", Toast.LENGTH_LONG).show()
                },
                enabled = jenis != null, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PenaGreen, contentColor = Color.White)
            ) { Text("Buka email", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
