package com.penagaya.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Naskah yang dibacakan di depan jamaah: khutbah, kultum, ceramah. */
internal fun isPulpitText(text: String): Boolean {
    val head = text.take(700)
    return text.contains("KHUTBAH PERTAMA") || Regex("""(?i)\bassal[aā]mu\W{0,2}alai?kum""").containsMatchIn(head) || "السَّلَامُ عَلَيْكُمْ" in head || "السلام عليكم" in head
}

/** Isi catatan sebagai naskah polos: judul di baris pertama, tanpa penanda format, garis pemisah, dan daftar sumber. */
internal fun naskahCatatan(judul: String, isi: String): String {
    val polos = com.penagaya.util.MarkdownUtils.parseMarkdownStructure(com.penagaya.util.PenaAi.withoutSources(isi)).cleanText.replace('\u200B', '\n').lines()
        .filterNot { com.penagaya.util.MarkdownUtils.isDividerLine(it) }.map { it.replace(Regex("""^\s*#{1,6}\s+"""), "") }
    val j = judul.trim(); val pertama = polos.firstOrNull { it.isNotBlank() }?.trim()
    return (if (j.isEmpty() || j.equals(pertama, ignoreCase = true)) "" else "$j\n\n") + polos.joinToString("\n").trim()
}

internal val IKON_MIMBAR get() = Icons.Default.RecordVoiceOver

internal enum class LineKind { TITLE, LABEL, ARABIC, CITATION, PROSE }

/** Naskah dipecah per baris berisi, beserta jenisnya. */
internal fun pulpitLines(text: String): List<Pair<String, LineKind>> {
    // Penanda rubu' (۞) bukan bacaan, jadi tidak ikut ditampilkan
    val lines = text.replace("۞", "").lines().map { it.trim() }.filter { it.isNotEmpty() }
    return lines.mapIndexed { i, l ->
        val letters = l.count(Char::isLetter)
        val arabic = l.count { it in '\u0621'..'\u064A' }
        l to when {
            Regex("""(?i)^KHUTBAH (PERTAMA|KEDUA)\W*$""").matches(l) -> LineKind.LABEL
            l.startsWith("(") && l.endsWith(")") && l.length in 8..260 && !Regex("""[.!?]\)$""").containsMatchIn(l) -> LineKind.CITATION
            letters > 0 && arabic * 2 > letters -> LineKind.ARABIC
            i == 0 && l.length <= 120 && l.last() !in ".!?,:" -> LineKind.TITLE
            else -> LineKind.PROSE
        }
    }
}

/** Perkiraan lama membaca dengan tempo mimbar: ±110 kata Latin atau ±75 kata Arab per menit; rujukan tidak dibaca. */
internal fun pulpitMinutes(text: String): Int {
    var minutes = 0.0
    for ((line, kind) in pulpitLines(text)) {
        val words = line.split(Regex("""\s+""")).count { w -> w.any(Char::isLetter) }
        if (kind == LineKind.ARABIC) minutes += words / 75.0 else if (kind != LineKind.CITATION) minutes += words / 110.0
    }
    return Math.round(minutes).toInt().coerceAtLeast(1)
}

private const val PREF = "pena_ui_prefs"

/** Satu layar penuh untuk dibaca di mimbar: huruf besar, layar tidak padam, rujukan kitab dibuat kecil. */
@Composable
internal fun MimbarPage(text: String, isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREF, Context.MODE_PRIVATE) }
    var size by remember { mutableIntStateOf(prefs.getInt("mimbar_font", 23)) }
    fun resize(by: Int) { size = (size + by).coerceIn(17, 39); prefs.edit().putInt("mimbar_font", size).apply() }
    val lines = remember(text) { pulpitLines(text) }
    val minutes = remember(text) { pulpitMinutes(text) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val textColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0B1220)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accent = penaAccent(isDarkTheme)

    PenaPage("Mode Mimbar", "Sekitar $minutes menit dibaca", isDarkTheme, onClose, actions = {
        PageAction(Icons.Default.TextDecrease, "Perkecil huruf", textColor) { resize(-2) }
        PageAction(Icons.Default.TextIncrease, "Perbesar huruf", textColor) { resize(2) }
        PageAction(Icons.Default.Close, "Tutup", textColor, onClose)
    }) {
        val view = LocalView.current
        // Layar tetap menyala selama Mode Mimbar terbuka: di jendela ini dan di jendela aplikasi di baliknya
        val jendela = remember(context) { generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()?.window }
        DisposableEffect(view) {
            val nyala = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            view.keepScreenOn = true; jendela?.addFlags(nyala)
            onDispose { view.keepScreenOn = false; jendela?.clearFlags(nyala) }
        }
        val labels = remember(lines) { lines.withIndex().filter { it.value.second == LineKind.LABEL } }
        if (labels.size > 1) Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEach { (i, l) ->
                Text(
                    l.first.lowercase().replaceFirstChar(Char::uppercase), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(penaSoft(isDarkTheme)).clickable { scope.launch { list.animateScrollToItem(i) } }.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = list, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp)) {
            itemsIndexed(lines) { _, (line, kind) ->
                when (kind) {
                    LineKind.ARABIC -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(line, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = (size * 1.35f).sp, lineHeight = (size * 2.7f).sp, color = textColor,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    }
                    LineKind.CITATION -> Text(line, fontSize = 13.sp, lineHeight = 20.sp, color = subColor, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    LineKind.LABEL -> Text(line, fontSize = (size * 0.85f).sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.SemiBold, color = accent, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))
                    LineKind.TITLE -> Text(line, fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = (size * 1.15f).sp, lineHeight = (size * 1.55f).sp, fontWeight = FontWeight.SemiBold, color = textColor, modifier = Modifier.padding(bottom = 8.dp))
                    LineKind.PROSE -> Text(line, fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = size.sp, lineHeight = (size * 1.6f).sp, color = textColor, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
    }
}
