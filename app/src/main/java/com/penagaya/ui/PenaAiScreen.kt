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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.horizontalScroll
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
    var showUji by remember { mutableStateOf(false) }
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

    var replyVersion by remember { mutableStateOf(0L) }

    fun leaveConversation(saveDraft: Boolean) {
        replyVersion++
        if (streaming != null) {
            streaming?.cancel()
            streaming = null
            if (saveDraft && messages.lastOrNull()?.role == "model") {
                val last = messages.last()
                if (last.text.isBlank()) messages.removeAt(messages.lastIndex)
                else messages[messages.lastIndex] = last.copy(text = "Draf belum selesai diperiksa.\n\n" + last.text)
                persist()
            }
        }
        stage = null
    }

    fun runReply() {
        val key = keys?.takeIf { it.any } ?: return
        error = null
        val previousAnswer = messages.lastOrNull { it.role == "model" }?.text
        val thread = messages.toList()
        val version = ++replyVersion
        messages.add(PenaAi.Message("model", ""))
        val idx = messages.lastIndex
        streaming = scope.launch {
            val sb = StringBuilder()
            var prepared: PenaAi.Prepared? = null
            var checkedAnswer = false
            try {
                // Tahap 1-2: cari ayat (mushaf), tafsir, dan ibarat kitab mu'tabar sebelum menulis
                val memory = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    com.penagaya.util.PenaConversationMemory.from(thread)
                }
                val history = memory.messages
                val question = history.last().text
                if (previousAnswer != null && com.penagaya.util.PenaScopedEdit.target(question) != null) {
                    stage = "Menyunting bagian yang diminta…"
                    val edited = com.penagaya.util.PenaScopedEdit.apply(context, key, question, previousAnswer)
                    if (edited != null) {
                        sb.append(edited)
                        checkedAnswer = true
                        return@launch
                    }
                }
                prepared = try {
                    PenaAi.prepare(context, key, question, memory.researchContext) { if (version == replyVersion) stage = it }
                } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                catch (_: Exception) { null }
                if (version != replyVersion) return@launch
                stage = "Menulis jawaban…"
                val system = PenaAi.systemFor(prepared?.mode ?: PenaAi.guessMode(question))
                val apiHistory = if (prepared == null || prepared.isEmpty) history
                else history.dropLast(1) + PenaAi.Message("user", question + "\n\n" + prepared.contextBlock)
                PenaAi.stream(context, key, apiHistory, system = system, onProvider = { p -> if (version == replyVersion) stage = "Menulis jawaban (${p.label})…" }).collect { part ->
                    if (version != replyVersion) return@collect
                    sb.append(part)
                    messages[idx] = PenaAi.Message("model", sb.toString())
                }
                if (sb.isBlank()) error = "Pena AI tidak memberi jawaban. Coba ulangi pertanyaan."
                else {
                    // Tahap pemeriksaan: kutipan Arab dicocokkan ke kitab; yang tidak ditemukan diganti
                    val (checked, p2) = PenaAi.verifyAndRevise(
                        context, key, apiHistory, sb.toString(), prepared,
                        onStage = { if (version == replyVersion) stage = it }, system = system
                    )
                    if (version != replyVersion) return@launch
                    sb.setLength(0); sb.append(checked)
                    messages[idx] = PenaAi.Message("model", checked)
                    prepared = p2
                    checkedAnswer = true
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // dihentikan pengguna: simpan jawaban sejauh ini
            } catch (e: Exception) {
                if (version == replyVersion) error = PenaAi.friendlyError(e)
            } finally {
                if (version == replyVersion) {
                    stage = null
                    if (sb.isBlank()) messages.removeAt(idx)
                    else {
                        // Tahap 3: tandai kutipan Arab yang tak terverifikasi + daftar sumber, lalu muat ayat
                        val final = if (checkedAnswer) PenaAi.finalize(sb.toString(), prepared)
                        else "Draf belum selesai diperiksa.\n\n" + sb.toString()
                        messages[idx] = PenaAi.Message("model", final)
                        scope.launch { PenaAi.loadVerses(context, final); versesTick++ }
                    }
                    streaming = null
                    persist()
                }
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

    val newChat = {
        leaveConversation(true)
        conversationId = PenaAi.Store.newId(); messages.clear(); error = null; input = ""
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
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { streaming?.cancel(); onNavigateBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = textColor)
            }
            Box(
                Modifier.size(42.dp).background(PenaGreen.copy(alpha = if (isDarkTheme) 0.22f else 0.10f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) { PenaLogo(Modifier.size(28.dp)) }
            Spacer(Modifier.width(12.dp))
            // Judul dua baris: selalu satu baris masing-masing, mengecil sendiri bila huruf HP besar
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                AutoSizeText(
                    text = "Pena AI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    letterSpacing = (-0.2).sp,
                    style = androidx.compose.ui.text.TextStyle(lineHeight = 22.sp),
                    minScale = 0.7f
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(if (streaming != null) Color(0xFFF59E0B) else Color(0xFF10B981), CircleShape))
                    Spacer(Modifier.width(5.dp))
                    AutoSizeText(
                        text = if (streaming != null) "Sedang menulis…" else "Asisten Penyuluh Agama",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = subColor,
                        letterSpacing = 0.1.sp,
                        style = androidx.compose.ui.text.TextStyle(lineHeight = 15.sp),
                        minScale = 0.6f
                    )
                }
            }
            HeaderButton(Icons.Default.History, "Riwayat", isDarkTheme, textColor) { showHistory = true }
            Spacer(Modifier.width(8.dp))
            Box {
                HeaderButton(Icons.Default.MoreVert, "Menu", isDarkTheme, textColor) { showMenu = true }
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
                        icon = Icons.Default.Add, tint = PenaBlue,
                        title = "Obrolan baru",
                        subtitle = "Mulai percakapan dari awal",
                        textColor = textColor, subColor = subColor,
                        onClick = { showMenu = false; newChat() }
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
                    MenuRow(
                        icon = Icons.Default.Check, tint = PenaGreen,
                        title = "Uji mutu Pena AI",
                        subtitle = "${com.penagaya.util.PenaUji.CASES.size} soal tetap, dinilai otomatis",
                        textColor = textColor, subColor = subColor,
                        onClick = { showMenu = false; showUji = true }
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

        Box(Modifier.fillMaxWidth().height(1.dp).background(border.copy(alpha = 0.7f)))

        if (showUji) PenaUjiDialog(keys = keys, isDarkTheme = isDarkTheme, onDismiss = { showUji = false })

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
                            leaveConversation(false)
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
                    val sources = remember(m.text) { PenaAi.parseSources(m.text) }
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
                                    val body = remember(shown) { PenaAi.withoutSources(shown) }
                                    Column {
                                        SelectionContainer {
                                            Text(
                                                MarkdownUtils.parseMarkdown(body, textColor),
                                                fontSize = 14.sp, lineHeight = 21.sp, color = textColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (sources.isNotEmpty()) SourcesCard(sources, isDarkTheme, textColor, subColor, border)
                        if (!isLive && m.text.isNotEmpty()) {
                            Row(
                                Modifier.padding(top = 4.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
        HistorySheet(
            isDarkTheme = isDarkTheme, card = card, bg = bg, textColor = textColor, subColor = subColor, border = border,
            currentId = conversationId,
            onOpen = { c ->
                leaveConversation(true)
                conversationId = c.id
                messages.clear(); messages.addAll(PenaAi.Store.all(context).firstOrNull { it.id == c.id }?.messages ?: c.messages); error = null; input = ""
                showHistory = false
            },
            onDeleted = { id -> if (id == conversationId) { leaveConversation(false); messages.clear(); conversationId = PenaAi.Store.newId() } },
            onNew = { newChat(); showHistory = false },
            onDismiss = { showHistory = false }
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
        containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column {
                Text("Tafsir", fontSize = 12.sp, color = PenaGreen, fontWeight = FontWeight.SemiBold)
                Text("QS. ${S.SURAH[ref.surah - 1]} [${ref.surah}]: $ayah", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                if (refs.size > 1 || ref.from != ref.to) {
                    Text("Ayat", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Spacer(Modifier.height(10.dp))
                }
                Text("Kitab tafsir", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    S.TAFSIR.forEach { e ->
                        val sel = e == edition
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) PenaGreen else Color.Transparent,
                            modifier = Modifier.border(1.dp, PenaGreen.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).clickable { edition = e }
                        ) { Text(e.name.removePrefix("Tafsir "), fontSize = 12.sp, maxLines = 1, softWrap = false, color = if (sel) Color.White else PenaGreen, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.heightIn(min = 160.dp, max = 420.dp).fillMaxWidth()
                        .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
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
                Text("Sumber: ${edition.name}", fontSize = 11.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Row {
                val t = text
                if (t != null) TextButton(onClick = {
                    copy(context, "${edition.name}, ${S.SURAH[ref.surah - 1]} [${ref.surah}]: $ayah\n\n$t")
                }) { Text("Salin") }
                S.tafsirUrl(edition.slug, ref.surah, ayah)?.let { link ->
                    TextButton(onClick = {
                        openSourceInBrowser(context, link)
                    }) { Text("Sumber ↗") }
                }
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
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 12.sp, color = tint, maxLines = 1, softWrap = false)
    }
}

/** Tombol bulat lembut di bilah atas. */
@Composable
private fun HeaderButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, isDarkTheme: Boolean, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp)) }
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
            Text("Isi minimal satu. Tiap penyedia boleh lebih dari satu kunci (mis. dari beberapa akun Google). Dipakai bergiliran: bila satu kunci limit atau gagal, otomatis pindah ke kunci berikutnya.", fontSize = 13.sp, color = subColor, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            listOf(
                Triple(PenaAi.Provider.CLAUDE, k.list(PenaAi.Provider.CLAUDE), "Berbayar"),
                Triple(PenaAi.Provider.GEMINI, k.list(PenaAi.Provider.GEMINI), "Gratis harian · per akun Google"),
                Triple(PenaAi.Provider.OPENAI, k.list(PenaAi.Provider.OPENAI), "Berbayar")
            ).forEachIndexed { i, (provider, saved, price) ->
                KeyRow(
                    no = i + 1, provider = provider, saved = saved, price = price,
                    expanded = open == provider, isDarkTheme = isDarkTheme, textColor = textColor, subColor = subColor,
                    onToggle = { open = if (open == provider) null else provider },
                    // Kunci pertama → langsung ke obrolan; kunci tambahan → tetap di sini agar bisa menambah lagi
                    onSaved = { if (!k.any) { open = null; onSaved() } }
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
    no: Int, provider: PenaAi.Provider, saved: List<String>, price: String, expanded: Boolean, isDarkTheme: Boolean,
    textColor: Color, subColor: Color, onToggle: () -> Unit, onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = saved.isNotEmpty()
    var key by remember(expanded) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var status by remember(expanded) { mutableStateOf<String?>(null) }
    var toRemove by remember { mutableStateOf<String?>(null) }
    var waitingForKey by remember { mutableStateOf(false) }
    // Kembali dari laman pembuatan kunci: tempel otomatis kunci yang baru disalin
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle, expanded) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && expanded && waitingForKey) {
                scope.launch {
                    kotlinx.coroutines.delay(400) // papan klip baru bisa dibaca setelah jendela kembali fokus
                    val clip = runCatching {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                    }.getOrNull()
                    if (clip != null && provider.looksLikeKey(clip) && clip !in saved) {
                        key = clip; status = null; waitingForKey = false
                        Toast.makeText(context, "Kunci ditempel. Ketuk ${if (saved.isEmpty()) "Simpan" else "Tambah"}.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val line = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val rowBorder = if (expanded) PenaGreen else line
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
                        when { !active -> "Kosong"; saved.size == 1 -> "Aktif"; else -> "${saved.size} kunci" },
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = if (active) PenaGreen else subColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            // Setiap kunci tersimpan: nama, akhir kunci, pemakaian & status kuotanya sendiri
            saved.forEachIndexed { i, k ->
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Kunci ${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("••••" + k.takeLast(4), fontSize = 12.sp, color = subColor, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        modifier = Modifier.weight(1f))
                    if (expanded) IconButton(onClick = { toRemove = k }) {
                        Icon(Icons.Default.DeleteOutline, "Hapus kunci ${i + 1}", tint = Color(0xFFDC2626), modifier = Modifier.size(19.dp))
                    }
                }
                UsageStrip(provider, isDarkTheme, textColor, subColor, key = k)
            }
            if (expanded) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    if (active) Text(
                        "Tambah kunci lain (mis. dari akun Google lain) agar bisa bergantian saat satu kunci limit.",
                        fontSize = 12.sp, color = subColor, lineHeight = 16.sp, modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = key, onValueChange = { key = it.trim(); status = null },
                        placeholder = { Text(if (active) "Tempel kunci ${provider.label} berikutnya" else "Tempel kunci API ${provider.label}", fontSize = 13.sp) },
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
                    // Langsung ke laman pembuatan kunci; saat kembali ke aplikasi, kunci di papan klip ditempel otomatis
                    OutlinedButton(
                        onClick = {
                            waitingForKey = true
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(provider.createKeyUrl(active)))
                                        .addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure { status = "Tidak ada peramban untuk membuka laman kunci." }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PenaGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Key, null, tint = PenaGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (provider == PenaAi.Provider.GEMINI && active) "Buat kunci di akun Google lain ↗" else "Buat kunci ${provider.label} ↗",
                            color = PenaGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                        )
                    }
                    Text(
                        when (provider) {
                            PenaAi.Provider.GEMINI -> "Pilih akun → ketuk Create API key → Salin. Kembali ke sini, kunci ditempel otomatis."
                            PenaAi.Provider.CLAUDE -> "Ketuk Create Key → beri nama → Salin. Kembali ke sini, kunci ditempel otomatis."
                            PenaAi.Provider.OPENAI -> "Ketuk Create new secret key → Salin. Kembali ke sini, kunci ditempel otomatis."
                        },
                        fontSize = 11.sp, color = subColor, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        Button(
                            enabled = key.length > 10 && !checking,
                            onClick = {
                                if (key in saved) { status = "Kunci ini sudah tersimpan."; return@Button }
                                checking = true; status = null
                                scope.launch {
                                    try {
                                        val check = PenaAi.testKey(context, provider, key)
                                        AiPreferences.addKey(context, provider, key)
                                        Toast.makeText(
                                            context,
                                            if (check.verified) "Kunci ${provider.label} ke-${saved.size + 1} aktif"
                                            else "Kunci disimpan. Koneksi sedang lambat, kunci akan diuji saat dipakai.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        key = ""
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
                            else Text(if (active) "Tambah" else "Simpan", fontSize = 13.sp, maxLines = 1)
                        }
                    }
                    status?.let { Text(it, fontSize = 12.sp, color = Color(0xFFDC2626), lineHeight = 16.sp) }
                }
            }
        }
    }

    toRemove?.let { k ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Hapus kunci ini?", fontWeight = FontWeight.SemiBold) },
            text = { Text("Kunci ${provider.label} ••••${k.takeLast(4)} akan dihapus dari HP ini. Kunci lain tetap dipakai.", lineHeight = 20.sp) },
            confirmButton = {
                Button(
                    onClick = { scope.launch { AiPreferences.removeKey(context, provider, k) }; toRemove = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), shape = RoundedCornerShape(12.dp)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Batal") } },
            shape = RoundedCornerShape(24.dp)
        )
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
private fun UsageStrip(provider: PenaAi.Provider, isDarkTheme: Boolean, textColor: Color, subColor: Color, key: String? = null) {
    val context = LocalContext.current
    val tick by PenaAiUsage.changes.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); now = System.currentTimeMillis() } }
    val u = remember(tick, now, key) { PenaAiUsage.get(context, provider, now, key) }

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

/** Alamat utama referensi, termasuk tautan dari riwayat lama. */
internal fun sourceWebUrl(url: String): String = com.penagaya.util.PenaAiSources.primaryUrl(url)

private fun openSourceInBrowser(context: Context, raw: String) {
    val uri = Uri.parse(raw.trim())
    if (uri.host.isNullOrBlank() || uri.scheme !in listOf("https", "http")) {
        Toast.makeText(context, "Alamat sumber tidak valid", Toast.LENGTH_LONG).show()
        return
    }
    val view = Intent(Intent.ACTION_VIEW, uri)
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(view)
        return
    } catch (_: android.content.ActivityNotFoundException) {
        // Perangkat tidak memiliki aplikasi untuk tautan web.
    } catch (_: SecurityException) {
        // Pembukaan tautan dibatasi oleh perangkat.
    }
    Toast.makeText(context, "Tidak ada peramban untuk membuka sumber ini", Toast.LENGTH_LONG).show()
}

private fun copy(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pena AI", text))
    Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show()
}

private fun share(context: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(i, "Bagikan jawaban").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Label tombol utama untuk satu rujukan. */
private fun openLabel(url: String) = when {
    url.contains("nu.or.id") -> "Baca di NU Online ↗"
    url.contains("tafsir.app") || url.contains("quran.com") -> "Buka tafsir ↗"
    else -> "Buka kitab ↗"
}

/** Nama situs yang mudah dibaca, mis. "Maktabah Syamilah". */
private fun siteName(url: String): String {
    val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
    return when {
        host.contains("shamela") -> "Maktabah Syamilah"
        host.contains("turath") -> "Turath"
        host.contains("tafsir.app") -> "Al-Bāḥits al-Qurʾānī"
        host.contains("quran.com") -> "Quran.com"
        host.contains("nu.or.id") -> "NU Online"
        host.contains("waqfeya") -> "Maktabah Waqfiyyah"
        host.contains("ketabonline") -> "Jāmiʿ al-Kutub"
        host.contains("nyu.edu") -> "Arabic Collections Online"
        else -> host.removePrefix("www.")
    }
}

/**
 * Sumber jawaban: kartu ringkas di bawah balon chat. Diketuk → daftar rujukan (jendela sendiri, bisa digulir);
 * rujukan diketuk → laman aslinya dibuka di pembaca dalam Pena AI.
 */
@Composable
internal fun SourcesCard(
    items: List<PenaAi.SourceItem>, isDarkTheme: Boolean, textColor: Color, subColor: Color, border: Color
) {
    var expanded by remember { mutableStateOf(false) }
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val kitabCount = items.count { it.url?.let { u -> !u.contains("tafsir.app") && !u.contains("quran.com") && !u.contains("nu.or.id") } ?: false }
    val summary = listOfNotNull(
        kitabCount.takeIf { it > 0 }?.let { "$it kitab" },
        items.count { it.url?.contains("tafsir.app") == true || it.url?.contains("quran.com") == true || it.title.startsWith("Tafsir") }.takeIf { it > 0 }?.let { "$it tafsir" },
        items.count { it.url?.contains("nu.or.id") == true }.takeIf { it > 0 }?.let { "$it NU Online" }
    ).joinToString(" · ").ifBlank { "${items.size} rujukan" }

    Row(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(card)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Lihat sumber") { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).background(PenaGreen.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.MenuBook, null, tint = PenaGreen, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Lihat sumber (${items.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Text(summary + " · ketuk untuk memeriksa", fontSize = 11.sp, color = subColor, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Text("›", fontSize = 22.sp, color = subColor)
    }
    if (!expanded) return

    val listState = rememberLazyListState()
    var selected by remember { mutableStateOf<Pair<PenaAi.SourceItem, String>?>(null) }
    selected?.let { (item, url) ->
        SourceReader(item, url, isDarkTheme) { selected = null }
        return
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = { expanded = false }) {
        Surface(shape = RoundedCornerShape(26.dp), color = card, shadowElevation = 10.dp) {
            Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp)) {
                Row(Modifier.padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp).background(PenaGreen.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.MenuBook, null, tint = PenaGreen, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sumber yang dibaca Pena AI", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Text("$summary · ketuk untuk membuka", fontSize = 11.sp, color = subColor)
                    }
                    IconButton(onClick = { expanded = false }) { Icon(Icons.Default.Close, "Tutup", tint = subColor) }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items) { i, it ->
                        val target = it.url?.takeIf(String::isNotBlank)?.let(::sourceWebUrl)
                        val openSource = if (target == null) Modifier else Modifier.clickable(
                            onClickLabel = "Buka sumber asli"
                        ) { selected = it to target }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                                .border(1.dp, border, RoundedCornerShape(16.dp))
                                .then(openSource)
                                .padding(start = 12.dp, top = 10.dp, bottom = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                Modifier.padding(top = 4.dp).size(24.dp).background(PenaGreen.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Text("${i + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PenaGreen) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                if (it.arabic) {
                                    androidx.compose.runtime.CompositionLocalProvider(
                                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                                    ) {
                                        Text(
                                            it.title, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = 16.sp, lineHeight = 27.sp,
                                            color = textColor, modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
                                        )
                                    }
                                } else Text(it.title, fontSize = 13.sp, color = textColor, lineHeight = 18.sp, modifier = Modifier.padding(end = 8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        if (it.detail.isNotBlank()) Text(it.detail, fontSize = 11.sp, color = subColor)
                                        it.url?.let { u -> Text(siteName(sourceWebUrl(u)), fontSize = 10.sp, color = subColor.copy(alpha = 0.8f)) }
                                    }
                                    it.url?.let { url ->
                                        Text(
                                            openLabel(url), fontSize = 12.sp, color = PenaGreen, fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(PenaGreen.copy(alpha = 0.10f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                        val mirrors = remember(url, it.title) { com.penagaya.util.PenaAiSources.mirrors(url, it.title) }
                                        if (mirrors.isNotEmpty()) {
                                            var menu by remember { mutableStateOf(false) }
                                            Box {
                                                Text(
                                                    "Lainnya ▾", fontSize = 11.sp, color = subColor, fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { menu = true }
                                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                                )
                                                DropdownMenu(
                                                    expanded = menu, onDismissRequest = { menu = false },
                                                    shape = RoundedCornerShape(16.dp),
                                                    containerColor = card,
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, border)
                                                ) {
                                                    mirrors.forEach { m ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Column {
                                                                    Text(m.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                                                                    Text(m.note, fontSize = 11.sp, color = subColor)
                                                                }
                                                            },
                                                            onClick = { menu = false; selected = it to m.url }
                                                        )
                                                    }
                                                }
                                            }
                                        } else Spacer(Modifier.width(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pembaca laman sumber di dalam Pena AI. Gangguan jaringan dicoba ulang otomatis; galat HTTP (mis. pemeriksaan
 * keamanan Cloudflare) tidak menutup laman agar halaman tetap bisa selesai dimuat. Bila tetap gagal, tersedia
 * Coba lagi, situs cadangan (Turath ↔ Syamilah), dan Peramban.
 */
@Composable
private fun SourceReader(item: PenaAi.SourceItem, url: String, isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val uri = remember(url) { Uri.parse(url) }
    val valid = uri.scheme in listOf("https", "http") && !uri.host.isNullOrBlank()
    var current by remember(url) { mutableStateOf(url) }
    var progress by remember(url) { mutableStateOf(0) }
    var failed by remember(url) { mutableStateOf(!valid) }
    var attempt by remember(url) { mutableStateOf(0) }
    var autoRetries by remember(url) { mutableStateOf(0) }
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    // Situs cadangan untuk laman yang gagal: Syamilah ↔ Turath
    val backup = remember(current) {
        com.penagaya.util.PenaAiSources.bookRef(current)?.let { (b, pg) ->
            if (current.contains("shamela")) "Turath" to "https://turath.io/book/$b?page=$pg"
            else "Maktabah Syamilah" to "https://shamela.ws/book/$b/$pg"
        }
    }
    // Gangguan jaringan sesaat: coba ulang otomatis (2×, jeda 1,5 detik)
    LaunchedEffect(failed, autoRetries) {
        if (failed && valid && autoRetries < 2) {
            kotlinx.coroutines.delay(1500)
            autoRetries++; failed = false; attempt++
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali ke daftar sumber", tint = textColor)
                    }
                    Column(Modifier.weight(1f)) {
                        if (item.arabic) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                            ) {
                                Text(item.title, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = 16.sp, lineHeight = 24.sp,
                                    color = textColor, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth())
                            }
                        } else Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            listOf(siteName(current), item.detail).filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = 11.sp, color = subColor, maxLines = 1
                        )
                    }
                    if (valid) HeaderButton(Icons.Default.Share, "Bagikan tautan", isDarkTheme, textColor) {
                        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, current) }
                        runCatching { context.startActivity(Intent.createChooser(i, "Bagikan tautan sumber").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    Spacer(Modifier.width(6.dp))
                    if (valid) TextButton(onClick = { openSourceInBrowser(context, current) }) {
                        Text("Peramban", color = PenaGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(current, Modifier.padding(horizontal = 16.dp), fontSize = 10.sp, color = subColor, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                if (!failed && progress in 0..99) androidx.compose.material3.LinearProgressIndicator(
                    progress = { (progress.coerceAtLeast(8)) / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = PenaGreen, trackColor = Color.Transparent
                ) else Box(Modifier.fillMaxWidth().height(2.dp).background(border))
                if (failed && (autoRetries >= 2 || !valid)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(32.dp))
                        Box(
                            Modifier.size(56.dp).background(Color(0xFFF59E0B).copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFF59E0B)) }
                        Spacer(Modifier.height(12.dp))
                        Text("Halaman sumber gagal dimuat.", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        Text(
                            "Biasanya karena sinyal sedang lemah atau situsnya sibuk. Rujukannya tetap ada; coba lagi atau buka lewat situs lain.",
                            fontSize = 13.sp, color = subColor, lineHeight = 19.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        if (valid) Button(
                            onClick = { autoRetries = 0; failed = false; attempt++ },
                            colors = ButtonDefaults.buttonColors(containerColor = PenaGreen), shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) { Text("Coba lagi") }
                        backup?.let { (name, link) ->
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { current = link; autoRetries = 0; failed = false; attempt++ },
                                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) { Text("Buka di $name", color = PenaGreen) }
                        }
                        if (valid) TextButton(onClick = { openSourceInBrowser(context, current) }) { Text("Buka di peramban", color = subColor) }
                    }
                } else if (!failed) androidx.compose.runtime.key(current, attempt) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                                // Tampil seperti Chrome biasa (sebagian situs memperlambat/menolak penanda "wv")
                                settings.userAgentString = settings.userAgentString.replace("; wv", "")
                                webChromeClient = object : android.webkit.WebChromeClient() {
                                    override fun onProgressChanged(view: android.webkit.WebView, newProgress: Int) { progress = newProgress }
                                }
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: android.webkit.WebView,
                                        request: android.webkit.WebResourceRequest): Boolean =
                                        request.url.scheme !in listOf("https", "http")
                                    override fun onPageFinished(view: android.webkit.WebView, address: String) { progress = 100 }
                                    override fun onReceivedError(view: android.webkit.WebView,
                                        request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                                        // Hanya gangguan jaringan pada laman utama yang dianggap gagal
                                        if (request.isForMainFrame) failed = true
                                    }
                                }
                                loadUrl(current)
                            }
                        },
                        onRelease = { it.stopLoading(); it.destroy() },
                        update = {}
                    )
                } else {
                    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(Modifier.size(26.dp), color = PenaGreen, strokeWidth = 2.5.dp)
                        Text("Menyambung ulang…", fontSize = 12.sp, color = subColor, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
}

/** Riwayat obrolan: lembar bawah dengan pencarian, pengelompokan tanggal, dan cuplikan jawaban. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistorySheet(
    isDarkTheme: Boolean, card: Color, bg: Color, textColor: Color, subColor: Color, border: Color,
    currentId: String,
    onOpen: (PenaAi.Conversation) -> Unit,
    onDeleted: (String) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var all by remember { mutableStateOf(PenaAi.Store.all(context)) }
    var query by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<PenaAi.Conversation?>(null) }
    val filtered = remember(all, query) {
        val q = query.trim()
        if (q.isEmpty()) all else all.filter { c -> c.title.contains(q, true) || c.messages.any { it.text.contains(q, true) } }
    }
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.LocalDate.now(zone)
    fun dateOf(c: PenaAi.Conversation) = java.time.Instant.ofEpochMilli(c.updatedAt).atZone(zone).toLocalDate()
    fun group(c: PenaAi.Conversation): String {
        val d = dateOf(c)
        return when {
            d == today -> "Hari ini"
            d == today.minusDays(1) -> "Kemarin"
            d.isAfter(today.minusDays(7)) -> "7 hari terakhir"
            d.isAfter(today.minusDays(30)) -> "30 hari terakhir"
            else -> "Lebih lama"
        }
    }
    fun timeLabel(c: PenaAi.Conversation): String {
        val z = java.time.Instant.ofEpochMilli(c.updatedAt).atZone(zone)
        val d = z.toLocalDate()
        val id = java.util.Locale("id", "ID")
        return when {
            d == today -> z.format(java.time.format.DateTimeFormatter.ofPattern("HH.mm"))
            d == today.minusDays(1) -> "Kemarin"
            d.year == today.year -> z.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", id))
            else -> z.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", id))
        }
    }
    fun preview(c: PenaAi.Conversation): String =
        PenaAi.withoutSources(c.messages.firstOrNull { it.role == "model" }?.text.orEmpty())
            .replace(Regex("""\{\{AYAT[^}]*\}\}"""), "")
            .replace(Regex("""[*#_>`]"""), "")
            .lines().map { it.trim() }.firstOrNull { it.length > 3 && !it.contains(Regex("[\\u0600-\\u06FF]")) }
            ?: "${c.messages.size} pesan"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = bg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Riwayat obrolan", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text(
                        if (all.isEmpty()) "Belum ada obrolan" else "${all.size} obrolan tersimpan di HP ini",
                        fontSize = 12.sp, color = subColor
                    )
                }
                Button(
                    onClick = onNew, shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PenaGreen),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Obrolan baru", fontSize = 13.sp, maxLines = 1)
                }
            }
            if (all.size > 3) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Cari obrolan…", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = subColor) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Hapus pencarian", tint = subColor) }
                    },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = card, unfocusedContainerColor = card,
                        focusedBorderColor = PenaGreen, unfocusedBorderColor = border,
                        focusedTextColor = textColor, unfocusedTextColor = textColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(56.dp).background(PenaGreen.copy(alpha = 0.10f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(if (all.isEmpty()) Icons.Default.Forum else Icons.Default.Search, null, tint = PenaGreen) }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (all.isEmpty()) "Obrolan Anda akan tersimpan di sini" else "Tidak ada obrolan yang cocok",
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textColor
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                    filtered.groupBy { group(it) }.forEach { (label, list) ->
                        item(key = "h_$label") {
                            Text(
                                label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = subColor,
                                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        itemsIndexed(list, key = { _, c -> c.id }) { _, c ->
                            val current = c.id == currentId
                            Row(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(card)
                                    .border(1.dp, if (current) PenaGreen else border, RoundedCornerShape(16.dp))
                                    .clickable { onOpen(c) }
                                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(38.dp).background(PenaGreen.copy(alpha = 0.10f), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.Forum, null, tint = PenaGreen, modifier = Modifier.size(19.dp)) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            c.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(timeLabel(c), fontSize = 11.sp, color = subColor, maxLines = 1)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (current) "Sedang dibuka" else preview(c),
                                        fontSize = 12.sp, color = if (current) PenaGreen else subColor, maxLines = 1,
                                        fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { toDelete = c }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus obrolan", tint = subColor, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus obrolan ini?", fontWeight = FontWeight.SemiBold) },
            text = { Text("“${c.title}” akan dihapus dari HP ini.", lineHeight = 20.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        PenaAi.Store.delete(context, c.id); onDeleted(c.id)
                        all = PenaAi.Store.all(context); toDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), shape = RoundedCornerShape(12.dp)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal", color = textColor) } },
            containerColor = card, shape = RoundedCornerShape(24.dp)
        )
    }
}

/**
 * Dialog "Pena AI sedang menulis" (dipakai di editor Catatan): tahapan kerja, pratinjau yang ikut
 * bergulir, jumlah kata, tombol Berhenti. Bila [error] terisi, tampil sebagai pesan gagal.
 */
@Composable
fun PenaWritingDialog(isDarkTheme: Boolean, stage: String?, preview: String, error: String?, onStop: () -> Unit, onClose: () -> Unit) {
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val red = Color(0xFFDC2626)
    val provider = stage?.let { Regex("""\(([^)]+)\)""").find(it)?.groupValues?.get(1) }?.removePrefix("untuk ")
    val step = when {
        stage == null -> if (preview.isBlank()) 0 else 2
        stage.contains("Merencanakan") -> 0
        stage.contains("Mengambil") || stage.contains("mencari") -> 1
        else -> 2
    }
    val shown = remember(preview) { com.penagaya.util.PenaAiSources.expand(preview).let { PenaAi.withoutSources(it) } }
    val words = remember(shown) { shown.split(Regex("\\s+")).count { it.isNotBlank() } }
    val scroll = rememberScrollState()
    LaunchedEffect(shown.length) { scroll.animateScrollTo(scroll.maxValue) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = { if (error != null) onClose() },
        properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = error != null, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp), color = card, shadowElevation = 12.dp,
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().widthIn(max = 440.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).background((if (error != null) red else PenaGreen).copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (error != null) Icon(Icons.Default.ErrorOutline, null, tint = red)
                        else PenaLogo(Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (error != null) "Pena AI gagal menulis" else "Pena AI sedang menulis",
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1
                        )
                        Text(
                            if (error != null) "Naskah belum ditempel ke catatan"
                            else listOfNotNull(provider, "Naskah ditempel otomatis setelah selesai").joinToString(" · "),
                            fontSize = 12.sp, color = subColor, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (error != null) {
                    Text(error, fontSize = 14.sp, color = textColor, lineHeight = 20.sp)
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onClose, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PenaGreen)
                    ) { Text("Tutup") }
                    return@Column
                }
                // Tahapan
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    listOf("Rencana dalil", "Ambil sumber", "Menulis").forEachIndexed { i, label ->
                        val done = i < step; val now = i == step
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(20.dp).background(
                                    when { done -> PenaGreen; now -> PenaGreen.copy(alpha = 0.15f); else -> border }, CircleShape
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    done -> Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    now -> CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.6.dp, color = PenaGreen)
                                    else -> Text("${i + 1}", fontSize = 10.sp, color = subColor, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                label, fontSize = 11.sp, maxLines = 1, softWrap = false,
                                color = if (done || now) textColor else subColor,
                                fontWeight = if (now) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC), RoundedCornerShape(16.dp))
                        .border(1.dp, border, RoundedCornerShape(16.dp))
                ) {
                    if (shown.isBlank()) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                when (step) { 0 -> "Merencanakan ayat, hadis, dan kitab…"; 1 -> "Mengambil ayat dari mushaf dan ibarat kitab…"; else -> "Menyiapkan naskah…" },
                                fontSize = 13.sp, color = subColor, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    } else {
                        Text(
                            MarkdownUtils.parseMarkdown(shown, textColor),
                            fontSize = 13.sp, lineHeight = 20.sp, color = textColor,
                            modifier = Modifier.verticalScroll(scroll).padding(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (words > 0) "$words kata" else " ", fontSize = 11.sp, color = subColor,
                    modifier = Modifier.align(Alignment.End)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onStop, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, red.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.Stop, null, tint = red, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Berhenti", color = red)
                }
            }
        }
    }
}
