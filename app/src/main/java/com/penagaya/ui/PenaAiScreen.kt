package com.penagaya.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.data.AiPreferences
import com.penagaya.util.MarkdownUtils
import com.penagaya.util.PenaAi
import com.penagaya.util.PenaAiUsage
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val PenaGreen = Color(0xFF06706C) // hijau toska logo Pena AI
private val PenaBlue = Color(0xFF0284C7)

private val SARAN = listOf(
    "Buatkan materi kultum 7 menit tentang sabar",
    "Susun uraian pekerjaan untuk kegiatan Bimwin calon pengantin",
    "Apa dalil keutamaan silaturahmi?",
    "Buat ringkasan materi ngaji: menjaga lisan"
)

/**
 * Layar obrolan Pena AI. [onSaveAsNote] menerima teks jawaban untuk dibuka di editor Catatan
 * (judul dan isi dipisah otomatis oleh editor).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PenaAiScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit,
    onSaveAsNote: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keys by AiPreferences.getKeys(context).collectAsState(initial = null)
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)

    var conversationId by remember { mutableStateOf(PenaAi.Store.newId()) }
    val messages = remember { mutableStateListOf<PenaAi.Message>() }
    var input by remember { mutableStateOf("") }
    var streaming by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var stage by remember { mutableStateOf<String?>(null) } // tahap kerja saat menyiapkan dalil
    var versesTick by remember { mutableStateOf(0) } // naik saat ayat selesai dimuat dari mushaf
    var tafsirRefs by remember { mutableStateOf<List<com.penagaya.util.PenaAiSources.Ref>?>(null) }
    val listState = rememberLazyListState()

    fun persist() {
        val firstQ = messages.firstOrNull { it.role == "user" }?.text.orEmpty()
        PenaAi.Store.save(
            context,
            PenaAi.Conversation(conversationId, PenaAi.Store.titleFor(firstQ), System.currentTimeMillis(), messages.toList())
        )
    }

    fun runReply() {
        val key = keys?.takeIf { it.any } ?: return
        error = null
        val history = messages.toList()
        messages.add(PenaAi.Message("model", ""))
        val idx = messages.lastIndex
        streaming = scope.launch {
            val sb = StringBuilder()
            var prepared: PenaAi.Prepared? = null
            try {
                // Tahap 1-2: cari ayat (mushaf), tafsir, dan ibarat kitab mu'tabar sebelum menulis
                val question = history.last().text
                prepared = runCatching { PenaAi.prepare(context, key, question) { stage = it } }.getOrNull()
                stage = "Menulis jawaban…"
                val apiHistory = if (prepared == null || prepared.isEmpty) history
                else history.dropLast(1) + PenaAi.Message("user", question + "\n\n" + prepared.contextBlock)
                PenaAi.stream(context, key, apiHistory, onProvider = { p -> stage = "Menulis jawaban (${p.label})…" }).collect { part ->
                    sb.append(part)
                    messages[idx] = PenaAi.Message("model", sb.toString())
                }
                if (sb.isBlank()) error = "Pena AI tidak memberi jawaban. Coba ulangi pertanyaan."
            } catch (e: kotlinx.coroutines.CancellationException) {
                // dihentikan pengguna: simpan jawaban sejauh ini
            } catch (e: Exception) {
                error = PenaAi.friendlyError(e)
            } finally {
                stage = null
                if (sb.isBlank()) messages.removeAt(idx)
                else {
                    // Tahap 3: tandai kutipan Arab yang tak terverifikasi + daftar sumber, lalu muat ayat
                    val final = PenaAi.finalize(sb.toString(), prepared)
                    messages[idx] = PenaAi.Message("model", final)
                    scope.launch { PenaAi.loadVerses(context, final); versesTick++ }
                }
                streaming = null
                persist()
            }
        }
    }

    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || streaming != null) return
        messages.add(PenaAi.Message("user", q))
        input = ""
        runReply()
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    // Keyboard: jangan biarkan sistem menggeser layar (adjustPan) karena jarak keyboard
    // sudah diatur imePadding(). Kalau keduanya jalan, jaraknya dobel: judul hilang ke atas
    // dan kotak ketik melayang di tengah layar.
    val hostActivity = LocalContext.current.let { c ->
        var x: android.content.Context? = c
        while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext
        x as? android.app.Activity
    }
    androidx.compose.runtime.DisposableEffect(hostActivity) {
        val w = hostActivity?.window
        val prev = w?.attributes?.softInputMode
        @Suppress("DEPRECATION")
        w?.setSoftInputMode(
            ((prev ?: 0) and android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
        onDispose { if (w != null && prev != null) w.setSoftInputMode(prev) }
    }

    BackHandler {
        when {
            showHistory -> showHistory = false
            else -> { streaming?.cancel(); onNavigateBack() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Bilah atas
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { streaming?.cancel(); onNavigateBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = textColor)
            }
            PenaLogo(Modifier.size(34.dp))
            Spacer(Modifier.width(10.dp))
            // Judul dua baris: selalu satu baris masing-masing, mengecil sendiri bila huruf HP besar
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                AutoSizeText(
                    text = "Pena AI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    style = androidx.compose.ui.text.TextStyle(lineHeight = 22.sp),
                    minScale = 0.7f
                )
                AutoSizeText(
                    text = "Asisten Penyuluh Agama",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = subColor,
                    letterSpacing = 0.1.sp,
                    style = androidx.compose.ui.text.TextStyle(lineHeight = 15.sp),
                    minScale = 0.6f
                )
            }
            IconButton(onClick = {
                streaming?.cancel()
                conversationId = PenaAi.Store.newId(); messages.clear(); error = null
            }) { Icon(Icons.Default.Add, contentDescription = "Obrolan baru", tint = textColor) }
            IconButton(onClick = { showHistory = true }) { Icon(Icons.Default.History, contentDescription = "Riwayat", tint = textColor) }
            Box {
                IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = textColor) }
                val activeKeys = keys?.ordered()?.size ?: 0
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    offset = androidx.compose.ui.unit.DpOffset(x = (-6).dp, y = 2.dp),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = card,
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, border),
                    modifier = Modifier.width(272.dp)
                ) {
                    Text(
                        "PENGATURAN", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
                        color = subColor, modifier = Modifier.padding(start = 18.dp, top = 6.dp, bottom = 6.dp)
                    )
                    MenuRow(
                        icon = Icons.Default.Key, tint = PenaGreen,
                        title = "Kunci API",
                        subtitle = "Claude · Gemini · ChatGPT",
                        badge = if (activeKeys > 0) "$activeKeys aktif" else "Belum diisi",
                        badgeOn = activeKeys > 0,
                        textColor = textColor, subColor = subColor,
                        onClick = { showMenu = false; showKeyDialog = true }
                    )
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(border))
                    MenuRow(
                        icon = Icons.Default.Delete, tint = Color(0xFFDC2626),
                        title = "Hapus semua riwayat",
                        subtitle = "Seluruh obrolan Pena AI di HP ini",
                        titleColor = Color(0xFFDC2626),
                        textColor = textColor, subColor = subColor,
                        onClick = { showMenu = false; confirmClear = true }
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        if (confirmClear) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { confirmClear = false },
                icon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFDC2626)) },
                title = { Text("Hapus semua riwayat?", fontWeight = FontWeight.SemiBold) },
                text = { Text("Seluruh obrolan Pena AI di HP ini akan dihapus dan tidak bisa dikembalikan. Kunci API tetap tersimpan.", lineHeight = 20.sp) },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmClear = false
                            streaming?.cancel()
                            PenaAi.Store.clear(context)
                            conversationId = PenaAi.Store.newId(); messages.clear(); error = null
                            Toast.makeText(context, "Riwayat Pena AI dihapus", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Hapus") }
                },
                dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Batal", color = textColor) } },
                containerColor = card,
                shape = RoundedCornerShape(24.dp)
            )
        }

        if (keys == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PenaGreen) }
            return@Column
        }
        if (keys?.any != true) {
            // Belum ada kunci: panduan singkat
            KeySetupCard(
                modifier = Modifier.weight(1f).padding(16.dp),
                isDarkTheme = isDarkTheme, card = card, textColor = textColor, subColor = subColor, border = border,
                onSaved = { }
            )
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PenaLogo(Modifier.size(72.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Assalamu'alaikum, ada yang bisa dibantu?", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = textColor)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Materi penyuluhan, uraian kegiatan Lapkin, dalil dan rujukan kitab, atau merapikan teks.",
                            fontSize = 12.sp, color = subColor, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SARAN.forEach { s ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp), color = card,
                                    modifier = Modifier.border(1.dp, border, RoundedCornerShape(16.dp)).clickable { send(s) }
                                ) { Text(s, fontSize = 12.sp, color = textColor, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
                            }
                        }
                    }
                }
            }
            itemsIndexed(messages) { i, m ->
                if (m.role == "user") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                            color = PenaBlue,
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            SelectionContainer {
                                Text(m.text, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                            }
                        }
                    }
                } else {
                    val isLive = streaming != null && i == messages.lastIndex
                    Column(Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp),
                            color = card,
                            modifier = Modifier.fillMaxWidth().border(1.dp, border, RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                        ) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (m.text.isEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = PenaGreen)
                                        Spacer(Modifier.width(8.dp))
                                        Text(stage ?: "Pena AI sedang menulis…", fontSize = 13.sp, color = subColor)
                                    }
                                } else {
                                    val shown = remember(m.text, versesTick) { com.penagaya.util.PenaAiSources.expand(m.text) }
                                    SelectionContainer {
                                        Text(
                                            MarkdownUtils.parseMarkdown(shown, textColor),
                                            fontSize = 14.sp, lineHeight = 21.sp, color = textColor
                                        )
                                    }
                                }
                            }
                        }
                        if (!isLive && m.text.isNotEmpty()) {
                            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                val full = { com.penagaya.util.PenaAiSources.expand(m.text) }
                                SmallAction(Icons.Default.ContentCopy, "Salin", subColor) { copy(context, full()) }
                                SmallAction(Icons.Default.NoteAdd, "Catatan", subColor) { onSaveAsNote(PenaAi.withoutSources(full())) }
                                SmallAction(Icons.Default.Share, "Bagikan", subColor) { share(context, full()) }
                                val refs = com.penagaya.util.PenaAiSources.refsIn(m.text)
                                if (refs.isNotEmpty()) {
                                    SmallAction(Icons.Default.MenuBook, "Tafsir", subColor) { tafsirRefs = refs }
                                }
                                if (i == messages.lastIndex) {
                                    SmallAction(Icons.Default.Refresh, "Ulangi", subColor) {
                                        messages.removeAt(i); runReply()
                                    }
                                }
                            }
                        }
                    }
                }
            }
            error?.let { e ->
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFEF4444).copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(e, fontSize = 13.sp, color = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFB91C1C), modifier = Modifier.weight(1f))
                            if (messages.lastOrNull()?.role == "user") {
                                TextButton(onClick = { runReply() }) { Text("Coba lagi") }
                            }
                        }
                    }
                }
            }
        }

        // Kotak tanya
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp, max = 160.dp),
                placeholder = { Text("Tanya Pena AI…", fontSize = 14.sp) },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = card, unfocusedContainerColor = card,
                    focusedBorderColor = PenaGreen, unfocusedBorderColor = border,
                    focusedTextColor = textColor, unfocusedTextColor = textColor
                )
            )
            Spacer(Modifier.width(8.dp))
            val busy = streaming != null
            IconButton(
                onClick = { if (busy) streaming?.cancel() else send(input) },
                modifier = Modifier.size(52.dp).background(if (busy) Color(0xFFDC2626) else PenaGreen, CircleShape)
            ) {
                Icon(
                    if (busy) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = if (busy) "Berhenti" else "Kirim",
                    tint = Color.White
                )
            }
        }
    }

    // Ayat dari riwayat obrolan: muat ulang dari mushaf (cache) agar tampil utuh
    LaunchedEffect(conversationId, messages.size) {
        messages.filter { it.role == "model" }.forEach { PenaAi.loadVerses(context, it.text) }
        versesTick++
    }

    tafsirRefs?.let { refs ->
        TafsirDialog(refs = refs, isDarkTheme = isDarkTheme, onDismiss = { tafsirRefs = null })
    }

    if (showHistory) {
        val all = remember(showHistory) { PenaAi.Store.all(context) }
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Riwayat Pena AI") },
            text = {
                if (all.isEmpty()) Text("Belum ada obrolan tersimpan.")
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    itemsIndexed(all) { _, c ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                streaming?.cancel()
                                conversationId = c.id
                                messages.clear(); messages.addAll(c.messages); error = null
                                showHistory = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.title, fontWeight = FontWeight.Medium, maxLines = 2)
                                Text(
                                    java.text.SimpleDateFormat("d MMM yyyy, HH.mm", java.util.Locale("id", "ID")).format(java.util.Date(c.updatedAt)),
                                    fontSize = 11.sp, color = subColor
                                )
                            }
                            IconButton(onClick = {
                                PenaAi.Store.delete(context, c.id)
                                if (c.id == conversationId) { messages.clear(); conversationId = PenaAi.Store.newId() }
                                showHistory = false
                            }) { Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = subColor) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Tutup") } }
        )
    }

    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Kunci API Pena AI") },
            text = {
                KeySetupCard(
                    modifier = Modifier, isDarkTheme = isDarkTheme, card = Color.Transparent,
                    textColor = textColor, subColor = subColor, border = Color.Transparent,
                    onSaved = { showKeyDialog = false }, compact = true
                )
            },
            confirmButton = { TextButton(onClick = { showKeyDialog = false }) { Text("Tutup") } }
        )
    }
}

/** Tafsir ayat dari kitab-kitab tafsir mu'tabar (data quran.com/QUL). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TafsirDialog(refs: List<com.penagaya.util.PenaAiSources.Ref>, isDarkTheme: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val S = com.penagaya.util.PenaAiSources
    var ref by remember { mutableStateOf(refs.first()) }
    var ayah by remember(ref) { mutableStateOf(ref.from) }
    var edition by remember { mutableStateOf(S.TAFSIR.first()) }
    var text by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ref, ayah, edition) {
        text = null; failed = null
        try { text = S.tafsir(context, edition.slug, ref.surah, ayah).ifBlank { "(Tafsir untuk ayat ini tidak tersedia pada kitab ini.)" } }
        catch (e: Exception) { failed = "Tafsir gagal dimuat. Periksa internet lalu coba lagi." }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tafsir ${S.SURAH[ref.surah - 1]} [${ref.surah}]: $ayah", fontSize = 17.sp) },
        text = {
            Column {
                if (refs.size > 1 || ref.from != ref.to) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        refs.forEach { r ->
                            (r.from..r.to).forEach { a ->
                                val sel = r == ref && a == ayah
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) PenaGreen else Color.Transparent,
                                    modifier = Modifier.border(1.dp, PenaGreen, RoundedCornerShape(12.dp)).clickable { ref = r; ayah = a }
                                ) { Text("${r.surah}:$a", fontSize = 12.sp, color = if (sel) Color.White else PenaGreen, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    S.TAFSIR.forEach { e ->
                        val sel = e == edition
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) PenaGreen else Color.Transparent,
                            modifier = Modifier.border(1.dp, PenaGreen.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).clickable { edition = e }
                        ) { Text(e.name, fontSize = 11.sp, color = if (sel) Color.White else PenaGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.heightIn(min = 120.dp, max = 380.dp).fillMaxWidth()) {
                    when {
                        failed != null -> Text(failed!!, color = Color(0xFFDC2626), fontSize = 13.sp)
                        text == null -> CircularProgressIndicator(Modifier.size(24.dp).align(Alignment.Center), color = PenaGreen)
                        else -> androidx.compose.foundation.lazy.LazyColumn {
                            item {
                                SelectionContainer {
                                    if (edition.arabic) {
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                                        ) {
                                            Text(
                                                text!!, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = 17.sp, lineHeight = 32.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    } else Text(text!!, fontSize = 14.sp, lineHeight = 21.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Sumber: ${edition.name}, data quran.com/QUL", fontSize = 10.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Row {
                val t = text
                if (t != null) TextButton(onClick = {
                    copy(context, "${edition.name}, ${S.SURAH[ref.surah - 1]} [${ref.surah}]: $ayah\n\n$t")
                }) { Text("Salin") }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}

/** Logo resmi Pena AI. */
@Composable
fun PenaLogo(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(com.penagaya.R.drawable.ic_pena_ai_3d),
        contentDescription = "Pena AI",
        modifier = modifier
    )
}

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = tint)
    }
}

/** Pengaturan kunci API: tiga baris ringkas (Claude → Gemini → ChatGPT); ketuk baris untuk mengisi. */
@Composable
private fun KeySetupCard(
    modifier: Modifier,
    isDarkTheme: Boolean,
    card: Color,
    textColor: Color,
    subColor: Color,
    border: Color,
    onSaved: () -> Unit,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val keys by AiPreferences.getKeys(context).collectAsState(initial = null)
    val k = keys ?: return
    var open by remember { mutableStateOf<PenaAi.Provider?>(if (k.any) null else PenaAi.Provider.GEMINI) }
    val shape = if (compact) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(20.dp)
    Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = card) {
        Column(
            Modifier
                .then(if (compact) Modifier else Modifier.border(1.dp, border, shape))
                .padding(if (compact) 2.dp else 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (!compact) {
                PenaLogo(Modifier.size(44.dp))
                Spacer(Modifier.height(8.dp))
                Text("Aktifkan Pena AI", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textColor)
                Spacer(Modifier.height(4.dp))
            }
            Text("Isi minimal satu. Dipakai berurutan; bila satu gagal atau kuotanya habis, pindah otomatis.", fontSize = 13.sp, color = subColor)
            Spacer(Modifier.height(12.dp))
            listOf(
                Triple(PenaAi.Provider.CLAUDE, k.claude, "Berbayar"),
                Triple(PenaAi.Provider.GEMINI, k.gemini, "Gratis harian"),
                Triple(PenaAi.Provider.OPENAI, k.openai, "Berbayar")
            ).forEachIndexed { i, (provider, saved, price) ->
                KeyRow(
                    no = i + 1, provider = provider, saved = saved, price = price,
                    expanded = open == provider, isDarkTheme = isDarkTheme, textColor = textColor, subColor = subColor,
                    onToggle = { open = if (open == provider) null else provider },
                    onSaved = { open = null; onSaved() }
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "ⓘ Kunci gratis Gemini: isi pertanyaan dapat dipakai Google. Hindari data pribadi atau rahasia dinas.",
                fontSize = 11.sp, color = subColor, lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun KeyRow(
    no: Int, provider: PenaAi.Provider, saved: String?, price: String, expanded: Boolean, isDarkTheme: Boolean,
    textColor: Color, subColor: Color, onToggle: () -> Unit, onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = !saved.isNullOrBlank()
    var key by remember(saved, expanded) { mutableStateOf(saved.orEmpty()) }
    var visible by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var status by remember(expanded) { mutableStateOf<String?>(null) }
    val rowBorder = if (expanded) PenaGreen else (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
    val rowBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White

    Surface(shape = RoundedCornerShape(16.dp), color = rowBg, modifier = Modifier.fillMaxWidth().border(1.dp, rowBorder, RoundedCornerShape(16.dp))) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(26.dp).background(if (active) PenaGreen else subColor.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("$no", color = if (active) Color.White else textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(provider.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = textColor)
                    Text(price, fontSize = 11.sp, color = subColor)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PenaGreen.copy(alpha = 0.14f) else subColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        if (active) "Aktif" else "Kosong", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = if (active) PenaGreen else subColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (active) UsageStrip(provider, isDarkTheme, textColor, subColor)
            if (expanded) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    OutlinedTextField(
                        value = key, onValueChange = { key = it.trim(); status = null },
                        placeholder = { Text("Tempel kunci API ${provider.label}", fontSize = 13.sp) },
                        singleLine = true,
                        visualTransformation = if (visible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row {
                                IconButton(onClick = {
                                    val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                        .primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                    if (!clip.isNullOrBlank()) { key = clip; status = null }
                                }) { Icon(Icons.Default.ContentPaste, contentDescription = "Tempel", tint = subColor) }
                                IconButton(onClick = { visible = !visible }) {
                                    Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Lihat", tint = subColor)
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Dapatkan kunci ↗", fontSize = 12.sp, color = PenaGreen, fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(provider.keyUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }.padding(vertical = 8.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        if (active) {
                            TextButton(onClick = {
                                scope.launch { AiPreferences.saveKey(context, provider, ""); key = ""; status = "Kunci dihapus." }
                            }) { Text("Hapus", fontSize = 13.sp, color = Color(0xFFDC2626), maxLines = 1) }
                        }
                        Button(
                            enabled = key.length > 10 && !checking,
                            onClick = {
                                checking = true; status = null
                                scope.launch {
                                    try {
                                        PenaAi.testKey(context, provider, key)
                                        AiPreferences.saveKey(context, provider, key)
                                        Toast.makeText(context, "${provider.label} aktif", Toast.LENGTH_SHORT).show()
                                        onSaved()
                                    } catch (e: Exception) {
                                        status = PenaAi.friendlyError(e)
                                    } finally { checking = false }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PenaGreen),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            if (checking) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            else Text("Simpan", fontSize = 13.sp, maxLines = 1)
                        }
                    }
                    status?.let { Text(it, fontSize = 12.sp, color = Color(0xFFDC2626), lineHeight = 16.sp) }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, title: String, subtitle: String,
    textColor: Color, subColor: Color, onClick: () -> Unit,
    titleColor: Color = textColor, badge: String? = null, badgeOn: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).background(tint.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = titleColor, maxLines = 1)
            Text(subtitle, fontSize = 12.sp, color = subColor, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        if (badge != null) {
            Spacer(Modifier.width(8.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = if (badgeOn) PenaGreen.copy(alpha = 0.14f) else subColor.copy(alpha = 0.12f)) {
                Text(
                    badge, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    color = if (badgeOn) PenaGreen else subColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/** Indikator pemakaian di bawah kolom kunci: status kuota, pemakaian hari ini, tautan cek sisa kuota. */
@Composable
private fun UsageStrip(provider: PenaAi.Provider, isDarkTheme: Boolean, textColor: Color, subColor: Color) {
    val context = LocalContext.current
    val tick by PenaAiUsage.changes.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); now = System.currentTimeMillis() } }
    val u = remember(tick, now) { PenaAiUsage.get(context, provider, now) }

    val amber = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
    val red = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
    val (dot, label) = when (u.state) {
        PenaAiUsage.State.OK -> PenaGreen to "Lancar"
        PenaAiUsage.State.PER_MINUTE -> amber to "Sedang penuh · tunggu ±1 menit"
        PenaAiUsage.State.DAILY -> red to "Kuota habis · pulih ±${PenaAiUsage.clock(u.until)}"
        PenaAiUsage.State.EMPTY -> red to "Saldo/kuota habis"
    }
    val usageText = if (u.requests == 0) "Belum dipakai hari ini"
        else "Hari ini: ${u.requests} permintaan · ${PenaAiUsage.formatTokens(u.tokens)} token"
    val stripBg = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.55f) else Color(0xFFF1F5F9)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .background(stripBg, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(dot, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(
                label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = if (u.state == PenaAiUsage.State.OK) textColor else dot,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "Cek sisa ↗", fontSize = 12.sp, color = PenaGreen, fontWeight = FontWeight.Medium, maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PenaAiUsage.usageUrl(provider))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            usageText + if (provider == PenaAi.Provider.GEMINI) " · diulang ±${PenaAiUsage.clock(PenaAiUsage.nextReset(provider, now))}" else "",
            fontSize = 11.sp, color = subColor, lineHeight = 14.sp, modifier = Modifier.padding(start = 16.dp, end = 8.dp)
        )
    }
}

private fun copy(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pena AI", text))
    Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show()
}

private fun share(context: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(i, "Bagikan jawaban").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
