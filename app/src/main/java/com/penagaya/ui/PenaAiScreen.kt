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
import androidx.compose.foundation.indication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val PenaGreen = Color(0xFF06706C) // hijau toska logo Pena AI

/** Merah gelembung "AI" pada logo Pena AI; di latar gelap sedikit lebih terang agar tetap terbaca. */
internal fun penaRed(isDark: Boolean) = if (isDark) Color(0xFFEF5350) else Color(0xFFC02222)

/** Teks dengan setiap "AI" pada "Pena AI" diberi warna merah logo. Teks lain tidak berubah. */
fun penaAiText(text: String, isDark: Boolean): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        Regex("Pena AI").findAll(text).forEach { m ->
            append(text.substring(i, m.range.first + 5))
            pushStyle(androidx.compose.ui.text.SpanStyle(color = penaRed(isDark)))
            append("AI")
            pop()
            i = m.range.last + 1
        }
        append(text.substring(i))
    }

/** Hijau untuk teks dan ikon: lebih terang di tema gelap agar tetap terbaca. */
internal fun penaAccent(isDarkTheme: Boolean) = if (isDarkTheme) Color(0xFF5EC9C1) else PenaGreen
/** Latar lembut untuk elemen di atas latar utama (kotak ketik, balon pertanyaan, baris sumber). */
internal fun penaSoft(isDarkTheme: Boolean) = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F5)

/**
 * Layar obrolan Pena AI. [onSaveAsNote] menerima teks jawaban untuk dibuka di editor Catatan
 * (judul dan isi dipisah otomatis oleh editor).
 */
@Composable
fun PenaAiScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit,
    catatan: List<com.penagaya.data.database.entity.Note> = emptyList(),
    onTambahAktivitas: (String, String) -> Unit = { _, _ -> },
    onSaveAsNote: (String) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { com.penagaya.util.PenaKoreksi.muat(context); com.penagaya.util.PenaSampai.muat(context) }
    // Pena AI hanya untuk HP yang sudah diizinkan Pengembang Penagaya
    val gateOpen by com.penagaya.util.PenaGate.unlocked(context)
    if (!gateOpen) {
        PenaLockedScreen(isDarkTheme = isDarkTheme, onNavigateBack = onNavigateBack)
        return
    }
    val scope = rememberCoroutineScope()
    val keys by AiPreferences.getKeys(context).collectAsState(initial = null)
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD) // sama dengan latar aplikasi, agar menyatu di tablet
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val soft = penaSoft(isDarkTheme)
    val accent = penaAccent(isDarkTheme)
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)

    var conversationId by remember { mutableStateOf(PenaAi.Store.newId()) }
    val messages = remember { mutableStateListOf<PenaAi.Message>() }
    var input by remember { mutableStateOf("") }
    var streaming by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    var showUji by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    // Baru dibuka dari layar terkunci: langsung arahkan ke pengisian kunci API.
    // Bila belum ada kunci, panduan kunci sudah tampil memenuhi layar; bila sudah ada, buka halaman Kunci API.
    LaunchedEffect(keys) {
        val k = keys ?: return@LaunchedEffect
        if (com.penagaya.util.PenaGate.openKeySetup) {
            com.penagaya.util.PenaGate.openKeySetup = false
            if (k.any) showKeyDialog = true
        }
    }
    // Hanya untuk sapaan di layar awal; tidak pernah dikirim ke AI
    val namePrefs = remember { context.getSharedPreferences(PENA_UI_PREFS, Context.MODE_PRIVATE) }
    var nickname by remember { mutableStateOf(namePrefs.getString(NICKNAME, null).orEmpty()) }
    var previousEvidence by remember { mutableStateOf<Pair<String, PenaAi.Prepared>?>(null) }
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

    var panjang by remember { mutableStateOf(com.penagaya.util.PenaPanjang.load(context)) }
    var pulpit by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<Pair<String, String>?>(null) }
    var replyVersion by remember { mutableStateOf(0L) }
    // Periksa Naskah: null tertutup, kosong dibuka dari menu, berisi naskah dari obrolan beserta daftar sumbernya
    var periksa by remember { mutableStateOf<String?>(null) }
    var showKoreksi by remember { mutableStateOf(false) }
    var jadikan by remember { mutableStateOf<String?>(null) } // naskah yang akan diubah bentuknya; lembar pilihan terbuka
    var bentuk by remember { mutableStateOf<Pair<com.penagaya.util.PenaJadikan.Bentuk, String>?>(null) }
    var showSampai by remember { mutableStateOf(false) }
    var catatSampai by remember { mutableStateOf<com.penagaya.util.PenaSampai.Butir?>(null) }
    var pernah by remember { mutableStateOf<com.penagaya.util.PenaSampai.Butir?>(null) }
    var saranAktif by remember { mutableStateOf(namePrefs.getBoolean(SARAN_TEMA, true)) }
    var tawaran by remember { mutableStateOf<List<com.penagaya.util.PenaKoreksi.Butir>>(emptyList()) }

    fun leaveConversation(saveDraft: Boolean) {
        replyVersion++
        previousEvidence = null
        tawaran = emptyList(); pernah = null; bentuk = null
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
        tawaran = emptyList(); pernah = null
        val previousAnswer = messages.asReversed().firstOrNull { it.role == "model" }?.text
        val thread = messages.toList()
        val length = panjang // pilihan saat dikirim; perubahan sesudahnya berlaku untuk jawaban berikutnya
        val version = ++replyVersion
        messages.add(PenaAi.Message("model", ""))
        val idx = messages.lastIndex
        streaming = scope.launch {
            val sb = StringBuilder()
            var prepared: PenaAi.Prepared? = null
            var checkedAnswer = false
            var previewsNeedChecking = true
            var limited = false
            val start = android.os.SystemClock.elapsedRealtime()
            var sourceStart: Long? = null
            var writingStart: Long? = null
            var verificationStart: Long? = null
            var firstVisibleMs: Long? = null
            var lastRender = start
            fun publish(text: String) {
                if (text.isBlank() || messages[idx].text == text) return
                if (firstVisibleMs == null) firstVisibleMs = android.os.SystemClock.elapsedRealtime() - start
                messages[idx] = PenaAi.Message("model", text)
            }
            try {
                PenaAi.simpleGreeting(thread.last().text)?.let { greeting ->
                    sb.append(greeting)
                    checkedAnswer = true
                    return@launch
                }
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
                // "Jadikan kultum": bentuknya diubah dari naskah yang ada, tanpa mencari sumber lagi
                val ubah = bentuk?.takeIf { it.first.pesan == question } ?: com.penagaya.util.PenaJadikan.diminta(question)?.let { b -> com.penagaya.util.PenaJadikan.asal(thread.dropLast(1))?.let { b to it } }
                if (ubah != null) {
                    sb.append(com.penagaya.util.PenaJadikan.kerjakan(context, key, ubah.second, ubah.first) { if (version == replyVersion) stage = it })
                    checkedAnswer = true
                    return@launch
                }
                // "Betulkan bahasanya": naskah yang sudah ada disunting; tidak menulis baru dan tidak mencari sumber lagi
                com.penagaya.util.PenaRevisi.naskah(thread.dropLast(1), question)?.let { naskah ->
                    // "Kata A ganti B": langsung diganti aplikasi di semua tempat, lalu ditawarkan untuk diingat
                    com.penagaya.util.PenaKoreksi.dari(question)?.let { pasangan ->
                        val hasil = com.penagaya.util.PenaKoreksi.ganti(naskah, pasangan)
                        if (hasil != naskah) {
                            sb.append(hasil); checkedAnswer = true
                            val jawa = com.penagaya.util.PenaKoreksi.jawa(naskah)
                            tawaran = pasangan.map { (a, b) -> com.penagaya.util.PenaKoreksi.Butir(a, b, jawa) }.filter { it !in com.penagaya.util.PenaKoreksi.daftar }
                            return@launch
                        }
                    }
                    if (com.penagaya.util.PenaRevisi.diminta(context, key, question, naskah)) {
                        sb.append(com.penagaya.util.PenaRevisi.kerjakan(context, key, thread, naskah) { if (version == replyVersion) stage = it } ?: com.penagaya.util.PenaRevisi.TIDAK_BERUBAH)
                        checkedAnswer = true
                        return@launch
                    }
                }
                prepared = try {
                    previousEvidence?.takeIf { it.first == previousAnswer }?.second
                        ?.let { PenaAi.reuseEvidence(question, it) }
                        ?: PenaAi.prepare(context, key, memory.planQuestion ?: question, memory.researchContext, length) {
                            if (it.startsWith("Mengambil ayat")) sourceStart = android.os.SystemClock.elapsedRealtime()
                            if (version == replyVersion) stage = it
                        }
                } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                catch (failure: PenaAi.ConnectionFailure) { throw failure }
                catch (_: Exception) {
                    val mode = PenaAi.guessMode(question)
                    PenaAi.Prepared(if (mode.religious) PenaAi.NO_SOURCE_RULE else "",
                        listOf(question), emptyList(), emptyList(), fiqh = mode.religious && PenaAi.asksForRuling(question),
                        mode = mode, bahasa = com.penagaya.util.PenaBahasa.asked(question) ?: com.penagaya.util.PenaBahasa.ID)
                }
                if (version != replyVersion) return@launch
                val mode = prepared?.mode ?: PenaAi.guessMode(question)
                // Sumber tipis tidak membuat jawaban ditolak: Pena AI tetap menjawab dengan aturan tanpa nukilan karangan,
                // lalu catatan di akhir jawaban menjelaskan keterbatasannya
                limited = PenaAi.researchLimitation(prepared) != null
                previewsNeedChecking = mode.religious
                writingStart = android.os.SystemClock.elapsedRealtime()
                stage = "Menulis jawaban…"
                val system = prepared?.let { PenaAi.systemFor(it, length) }
                    ?: PenaAi.systemFor(mode, com.penagaya.util.PenaBahasa.asked(question) ?: com.penagaya.util.PenaBahasa.ID, length)
                val apiHistory = if (prepared == null || prepared.isEmpty) history
                else history.dropLast(1) + PenaAi.Message("user", question + "\n\n" + prepared.contextBlock)
                PenaAi.stream(context, key, apiHistory, system = system, quick = !mode.religious || length <= com.penagaya.util.PenaPanjang.SEDANG, onProvider = { p -> if (version == replyVersion) stage = "Menulis jawaban (${p.label})…" }).collect { part ->
                    if (version != replyVersion) return@collect
                    sb.append(part)
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (messages[idx].text.isEmpty() || now - lastRender >= 80L) {
                        lastRender = now
                        val text = sb.toString()
                        publish(if (previewsNeedChecking) PenaAi.prosePreview(text) else text)
                    }
                }
                if (!previewsNeedChecking) publish(sb.toString())
                if (sb.isBlank()) error = "Pena AI tidak memberi jawaban. Coba ulangi pertanyaan."
                else {
                    verificationStart = android.os.SystemClock.elapsedRealtime()
                    // Tahap pemeriksaan: kutipan Arab dicocokkan ke kitab; yang tidak ditemukan diganti
                    val (checked, p2) = PenaAi.verifyAndRevise(
                        context, key, apiHistory, sb.toString(), prepared,
                        onStage = { if (version == replyVersion) stage = it }, system = system
                    )
                    if (version != replyVersion) return@launch
                    sb.setLength(0); sb.append(checked)
                    publish(checked)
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
                    val draft = if (!checkedAnswer && previewsNeedChecking) messages[idx].text else sb.toString()
                    if (draft.isBlank()) {
                        messages.removeAt(idx)
                        previousEvidence = null
                    } else {
                        val final = (if (checkedAnswer) PenaAi.finalize(draft, prepared)
                        else "Draf belum selesai diperiksa.\n\n" + draft).let { if (limited && checkedAnswer && PenaAi.RULING_NOTE !in it) it + "\n\n" + PenaAi.RULING_NOTE else it }
                        publish(final)
                        previousEvidence = if (checkedAnswer) prepared?.let { final to it } else null
                        scope.launch { PenaAi.loadVerses(context, final); versesTick++ }
                    }
                    streaming = null
                    val end = android.os.SystemClock.elapsedRealtime()
                    android.util.Log.i("PenaAiPerf", "firstVisibleMs=$firstVisibleMs researchMs=${writingStart?.let { it - start }} " +
                        "sourceMs=${writingStart?.let { endOfResearch -> sourceStart?.let { endOfResearch - it } }} " +
                        "generationMs=${verificationStart?.let { endOfWriting -> writingStart?.let { endOfWriting - it } }} " +
                        "verificationMs=${verificationStart?.let { end - it }} totalMs=${end - start} checked=$checkedAnswer")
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
        pernah = com.penagaya.util.PenaSampai.pernah(q)
        if (pernah == null) runReply() else error = null
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    PapanKetikTanpaGeser()
    val hostActivity = LocalContext.current.let { c ->
        var x: android.content.Context? = c
        while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext
        x as? android.app.Activity
    }
    // Ikon jam/baterai mengikuti tema: gelap di latar terang, terang di latar gelap
    androidx.compose.runtime.DisposableEffect(hostActivity, isDarkTheme) {
        val bars = hostActivity?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        val prev = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = !isDarkTheme
        onDispose { if (bars != null && prev != null) bars.isAppearanceLightStatusBars = prev }
    }

    BackHandler {
        when {
            drawer.isOpen -> scope.launch { drawer.close() }
            else -> { streaming?.cancel(); onNavigateBack() }
        }
    }

    val newChat = {
        leaveConversation(true)
        conversationId = PenaAi.Store.newId(); messages.clear(); error = null; input = ""
    }

    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    // Jarak huruf rapat seperti teks bacaan biasa
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(letterSpacing = 0.sp)
    ) {
    ModalNavigationDrawer(
        modifier = Modifier.clipToBounds(), // di tablet, panel yang tertutup tidak mengintip di tepi
        drawerState = drawer,
        // Panel dibuka lewat tombol ☰ saja, agar usapan dari tepi tetap menjadi "kembali" milik HP
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            PenaDrawer(
                open = drawer.isOpen || drawer.targetValue == DrawerValue.Open,
                isDarkTheme = isDarkTheme, card = card, textColor = textColor, subColor = subColor, border = border,
                currentId = conversationId, activeKeys = keys?.ordered()?.size ?: 0,
                onOpen = { c ->
                    leaveConversation(true)
                    conversationId = c.id
                    messages.clear(); messages.addAll(PenaAi.Store.all(context).firstOrNull { it.id == c.id }?.messages ?: c.messages); error = null; input = ""
                    scope.launch { drawer.close() }
                },
                onDeleted = { id -> if (id == conversationId) { leaveConversation(false); messages.clear(); conversationId = PenaAi.Store.newId() } },
                onNew = { newChat(); scope.launch { drawer.close() } },
                onSettings = { scope.launch { drawer.close() }; showSettings = true },
                onPeriksa = { scope.launch { drawer.close() }; if (keys?.any == true) periksa = "" else { Toast.makeText(context, "Isi kunci API dulu", Toast.LENGTH_SHORT).show(); showKeyDialog = true } },
                onUji = { scope.launch { drawer.close() }; showUji = true },
                onClearAll = { scope.launch { drawer.close() }; confirmClear = true }
            )
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .amanSamping()
            .imePadding()
    ) {
        // Bilah atas: menu · nama · obrolan baru
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp)) {
            IconButton(onClick = { focus.clearFocus(); scope.launch { drawer.open() } }, modifier = Modifier.size(48.dp).align(Alignment.CenterStart)) {
                Icon(Icons.Default.Menu, contentDescription = "Menu dan riwayat", tint = textColor, modifier = Modifier.size(24.dp))
            }
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                if (messages.isNotEmpty()) {
                    PenaLogo(Modifier.size(22.dp), bright = isDarkTheme)
                    Spacer(Modifier.width(8.dp))
                }
                Text(penaAiText("Pena AI", isDarkTheme), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1)
            }
            if (messages.isNotEmpty()) IconButton(onClick = { newChat() }, modifier = Modifier.size(48.dp).align(Alignment.CenterEnd)) {
                Icon(Icons.Outlined.AddComment, contentDescription = "Obrolan baru", tint = textColor, modifier = Modifier.size(23.dp))
            }
        }
        // Garis tipis hanya muncul saat isi sudah digulir ke bawah bilah
        val scrolled by remember { derivedStateOf { listState.canScrollBackward } }
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (scrolled) border else Color.Transparent))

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
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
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
                modifier = Modifier.weight(1f).align(Alignment.CenterHorizontally).widthIn(max = LEBAR_ISI_HALAMAN).padding(16.dp),
                isDarkTheme = isDarkTheme, card = card, textColor = textColor, subColor = subColor, border = border,
                onSaved = { }
            )
            return@Column
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
        if (messages.isEmpty() && error == null) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // Ruang sempit (HP mendatar, huruf besar): sapaan didahulukan daripada logo
                val lega = maxHeight >= 120.dp + 60.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
                Column(Modifier.padding(horizontal = 32.dp).padding(bottom = if (lega) 24.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (lega) { PenaLogo(Modifier.size(64.dp), bright = isDarkTheme); Spacer(Modifier.height(20.dp)) }
                    Text(
                        // Sapaan dibuat sedikit lebih kecil dan pudar agar tidak lebih menonjol dari kolom ketik
                        greeting(nickname), fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp,
                        color = textColor.copy(alpha = 0.72f), textAlign = TextAlign.Center
                    )
                }
            }
        }
        LazyColumn(
            state = listState,
            // Tablet: baris jawaban tidak terlalu panjang supaya enak dibaca
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = LEBAR_ISI_HALAMAN).fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            itemsIndexed(messages) { i, m ->
                if (m.role == "user") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                            color = if (isDarkTheme) Color(0xFF134E4A) else Color(0xFFE3F1F0),
                            modifier = Modifier.padding(start = 40.dp).widthIn(max = 440.dp)
                        ) {
                            SelectionContainer {
                                Text(m.text, color = textColor, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
                            }
                        }
                    }
                } else {
                    val isLive = streaming != null && i == messages.lastIndex
                    val sources = remember(m.text) { PenaAi.parseSources(m.text) }
                    Column(Modifier.fillMaxWidth()) {
                        // Jawaban tampil langsung di latar, tanpa kotak, agar nyaman dibaca panjang
                        if (m.text.isNotEmpty()) {
                            val shown = remember(m.text, versesTick) { com.penagaya.util.PenaAiSources.expand(m.text) }
                            val body = remember(shown) { PenaAi.withoutSources(shown) }
                            SelectionContainer {
                                Text(
                                    MarkdownUtils.parseMarkdown(body, textColor),
                                    fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 16.sp, lineHeight = 25.sp, color = textColor
                                )
                            }
                        }
                        if (isLive) ThinkingLine(stage, isDarkTheme, Modifier.padding(top = if (m.text.isEmpty()) 2.dp else 14.dp))
                        if (sources.isNotEmpty()) SourcesCard(sources, isDarkTheme, textColor, subColor, border)
                        if (!isLive && m.text.isNotEmpty() && com.penagaya.util.PenaJadikan.diminta(messages.getOrNull(i - 1)?.text.orEmpty()) == com.penagaya.util.PenaJadikan.Bentuk.URAIAN && !com.penagaya.util.PenaJadikan.layak(m.text)) {
                            PenaTombol("Tambah ke Aktivitas", GayaPena.UTAMA, remember(isDarkTheme) { PenaWarna(isDarkTheme) }, Modifier.padding(top = 14.dp).fillMaxWidth()) {
                                onTambahAktivitas(com.penagaya.util.PenaJadikan.nama(com.penagaya.util.PenaJadikan.asal(messages.take(i))), m.text.trim())
                            }
                        }
                        if (!isLive && m.text.isNotEmpty()) {
                            val full = { com.penagaya.util.PenaAiSources.expand(m.text) }
                            val lisan = isPulpitText(m.text); val naskah = com.penagaya.util.PenaJadikan.layak(m.text)
                            val refs = com.penagaya.util.PenaAiSources.refsIn(m.text)
                            val ask = messages.take(i).lastOrNull { it.role == "user" }?.text.orEmpty()
                            val aksi = buildList {
                                add(Aksi(Icons.Default.ContentCopy, "Salin") { copy(context, full()) })
                                if (lisan) add(Aksi(Icons.Default.RecordVoiceOver, "Mimbar") { pulpit = PenaAi.withoutSources(full()) })
                                if (naskah) add(Aksi(Icons.Default.SwapHoriz, "Jadikan") { if (streaming == null) jadikan = m.text else Toast.makeText(context, "Tunggu jawabannya selesai", Toast.LENGTH_SHORT).show() })
                                // Tiga tombol pertama terlihat, sisanya masuk menu Lainnya
                                if (naskah) add(Aksi(Icons.Default.Spellcheck, "Periksa", "Periksa Naskah") { periksa = full() })
                                if (naskah) add(Aksi(Icons.Default.EventAvailable, "Disampaikan", "Catat Sudah Disampaikan") { catatSampai = com.penagaya.util.PenaSampai.dari(full(), ask) })
                                add(Aksi(Icons.Default.NoteAdd, "Catatan", "Simpan ke Catatan") { onSaveAsNote(PenaAi.withoutSources(full())) })
                                add(Aksi(Icons.Default.Share, "Bagikan") { share(context, full()) })
                                if (refs.isNotEmpty()) add(Aksi(Icons.Default.MenuBook, "Tafsir", "Tafsir Ayatnya") { tafsirRefs = refs })
                                add(Aksi(Icons.Default.Flag, "Laporkan", "Laporkan Jawaban") { report = ask to full() })
                                if (i == messages.lastIndex) add(Aksi(Icons.Default.Refresh, "Ulangi") { messages.removeAt(i); runReply() })
                            }
                            DeretanAksi(aksi.take(3), aksi.drop(3), subColor, textColor, card, border)
                        }
                    }
                }
            }
            pernah?.let { b -> if (streaming == null) item(key = "pernah") {
                PeringatanSampai(b, remember(isDarkTheme) { PenaWarna(isDarkTheme) }, {
                    val q = messages.removeAt(messages.lastIndex).text; messages.add(PenaAi.Message("user", com.penagaya.util.PenaSampai.ayatLain(q, b))); runReply()
                }, { input = messages.removeAt(messages.lastIndex).text; pernah = null }, { runReply() })
            } }
            if (tawaran.isNotEmpty() && streaming == null) item(key = "tawaran") {
                TawaranIngat(tawaran, remember(isDarkTheme) { PenaWarna(isDarkTheme) }, { tawaran = emptyList() }) {
                    com.penagaya.util.PenaKoreksi.ingat(context, tawaran); tawaran = emptyList()
                    Toast.makeText(context, "Diingat. Daftarnya ada di Pengaturan", Toast.LENGTH_SHORT).show()
                }
            }
            error?.let { e ->
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFEF4444).copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(e, fontSize = 14.sp, lineHeight = 20.sp, color = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFB91C1C), modifier = Modifier.weight(1f))
                            if (messages.lastOrNull()?.role == "user") {
                                TextButton(onClick = { runReply() }) { Text("Coba lagi", color = accent, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
        }

            // Tawaran mengingat koreksi harus langsung terlihat utuh
            LaunchedEffect(tawaran, pernah, streaming == null) {
                if ((tawaran.isNotEmpty() || pernah != null) && streaming == null) { androidx.compose.runtime.withFrameNanos { }; listState.scrollToItem(maxOf(0, listState.layoutInfo.totalItemsCount - 1), 1_000_000) }
            }
            // Tombol turun: muncul bila masih ada isi di bawah
            val more by remember { derivedStateOf { listState.canScrollForward } }
            if (more && messages.isNotEmpty()) Surface(
                onClick = { scope.launch { listState.scrollToItem(maxOf(messages.lastIndex, listState.layoutInfo.totalItemsCount - 1), 1_000_000) } },
                shape = CircleShape, color = card, shadowElevation = 4.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, border),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).size(40.dp)
            ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.ArrowDownward, "Ke bagian bawah", tint = textColor, modifier = Modifier.size(20.dp)) } }
        }

        // Saran tema: hanya menjelang hari besar Islam dan selama kolom tanya masih kosong
        if (saranAktif && messages.isEmpty() && error == null && input.isEmpty() && androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) == 0) {
            val versi = com.penagaya.util.CalendarUtils.dataVersion.intValue
            val saran = remember(versi) { runCatching { com.penagaya.util.PenaSaranTema.saran(java.time.LocalDate.now()) { com.penagaya.util.CalendarUtils.hijriFor(it) } }.getOrDefault(emptyList()) }
            if (saran.isNotEmpty()) SaranTema(saran.take(if (hurufBesar() && androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp in 480..700) 1 else 2), remember(isDarkTheme) { PenaWarna(isDarkTheme) }, Modifier.align(Alignment.CenterHorizontally).widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) { input = it }
        }

        // Kotak tanya: kolom ketik, lalu pilihan panjang jawaban dan tombol kirim di bawahnya
        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = LEBAR_ISI_HALAMAN)
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(soft)
                .border(1.dp, border, RoundedCornerShape(28.dp))
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp, max = 168.dp),
                placeholder = { Text("Tanya Pena AI…", fontSize = 16.sp, color = subColor) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, fontSize = 16.sp, lineHeight = 23.sp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = accent, focusedTextColor = textColor, unfocusedTextColor = textColor
                )
            )
            Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LengthPicker(panjang, isDarkTheme, card, border, textColor, subColor) { panjang = it; com.penagaya.util.PenaPanjang.save(context, it) }
            Spacer(Modifier.weight(1f))
            val busy = streaming != null
            val ready = input.isNotBlank(); val sentuh = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                Modifier
                    .padding(end = 4.dp, bottom = 4.dp)
                    .size(48.dp)
                    .clickable(sentuh, null, enabled = busy || ready, onClickLabel = if (busy) "Berhenti" else "Kirim") { if (busy) streaming?.cancel() else send(input) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(40.dp).background(if (busy) penaRed(isDarkTheme) else if (ready) PenaGreen else if (isDarkTheme) Color(0xFF334155) else Color(0xFFD5DDDD), CircleShape).clip(CircleShape).indication(sentuh, androidx.compose.foundation.LocalIndication.current),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (busy) Icons.Default.Stop else Icons.Default.ArrowUpward,
                        contentDescription = if (busy) "Berhenti" else "Kirim",
                        tint = if (isDarkTheme && !busy && !ready) subColor else Color.White, modifier = Modifier.size(22.dp)
                    )
                }
            }
            }
        }
        PenaCatatanKaki(subColor, Modifier.align(Alignment.CenterHorizontally))
    }
    }
    }

    // Ayat dari riwayat obrolan: muat ulang dari mushaf (cache) agar tampil utuh
    LaunchedEffect(conversationId, messages.size) {
        messages.filter { it.role == "model" }.forEach { PenaAi.loadVerses(context, it.text) }
        versesTick++
    }

    pulpit?.let { MimbarPage(it, isDarkTheme) { pulpit = null } }
    periksa?.let { asal ->
        val badan = PenaAi.withoutSources(asal); val sumber = asal.removePrefix(badan).trim()
        PeriksaNaskahPage(
            badan.ifEmpty { null }, keys ?: PenaAi.Keys(), catatan, isDarkTheme,
            onPakai = if (badan.isEmpty()) null else { hasil ->
                periksa = null; tawaran = emptyList(); previousEvidence = null
                messages.add(PenaAi.Message("user", "Periksa naskah ini")); messages.add(PenaAi.Message("model", hasil + if (sumber.isEmpty()) "" else "\n\n$sumber")); persist()
            },
            onSimpanCatatan = { periksa = null; onSaveAsNote(it) }, onClose = { periksa = null }
        )
    }
    jadikan?.let { asal ->
        LembarJadikan(isDarkTheme, { jadikan = null }) { b -> jadikan = null; if (streaming == null) { bentuk = b to asal; messages.add(PenaAi.Message("user", b.pesan)); runReply() } }
    }
    if (showSampai) SampaiPage(isDarkTheme) { showSampai = false }
    catatSampai?.let { CatatSampaiPage(it, isDarkTheme) { catatSampai = null } }
    if (showKoreksi) KoreksiPage(isDarkTheme) { showKoreksi = false }
    report?.let { (q, a) -> ReportPage(q, a, isDarkTheme) { report = null } }

    tafsirRefs?.let { refs ->
        TafsirDialog(refs = refs, isDarkTheme = isDarkTheme, onDismiss = { tafsirRefs = null })
    }

    if (showSettings) {
        PenaPage(
            title = "Pengaturan", subtitle = "Pena AI", isDarkTheme = isDarkTheme, onClose = { showSettings = false },
            actions = { TextButton(onClick = { showSettings = false }) { Text("Selesai", color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) } }
        ) {
            SettingsContent(
                nickname, { nickname = it; namePrefs.edit().putString(NICKNAME, it.trim()).apply() },
                keys?.ordered()?.size ?: 0, isDarkTheme, textColor, subColor, onKoreksi = { showKoreksi = true },
                saran = saranAktif, onSaran = { saranAktif = it; namePrefs.edit().putBoolean(SARAN_TEMA, it).apply() }, onSampai = { showSampai = true }
            ) { showKeyDialog = true }
        }
    }

    if (showKeyDialog) {
        PenaPage(
            title = "Kunci API", subtitle = "Atur AI mana yang dipakai duluan", isDarkTheme = isDarkTheme, onClose = { showKeyDialog = false },
            actions = { TextButton(onClick = { showKeyDialog = false }) { Text("Selesai", color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) } }
        ) {
            KeySetupCard(
                modifier = Modifier.weight(1f).imePadding().padding(horizontal = 20.dp).padding(top = 10.dp), isDarkTheme = isDarkTheme, card = Color.Transparent,
                textColor = textColor, subColor = subColor, border = Color.Transparent,
                onSaved = { showKeyDialog = false }, compact = true
            )
        }
    }
}

/** Pengingat kecil di bawah kotak tanya. */
@Composable
internal fun PenaCatatanKaki(warna: Color, modifier: Modifier = Modifier) = Text(
    "Pena AI adalah akal buatan, kendalikan dengan akal pikiran.",
    fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, color = warna, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
)

/** Halaman Kunci API berdiri sendiri (dipakai editor Catatan sesudah Pena AI dibuka). */
@Composable
internal fun PenaKeySetupPage(isDarkTheme: Boolean, onClose: () -> Unit) {
    val accent = penaAccent(isDarkTheme)
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    PenaPage(
        title = "Kunci API", subtitle = "Pena AI", isDarkTheme = isDarkTheme, onClose = onClose,
        actions = { TextButton(onClick = onClose) { Text("Selesai", color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) } }
    ) {
        KeySetupCard(
            modifier = Modifier.weight(1f).imePadding().padding(horizontal = 20.dp).padding(top = 10.dp), isDarkTheme = isDarkTheme, card = Color.Transparent,
            textColor = textColor, subColor = subColor, border = Color.Transparent,
            onSaved = onClose, compact = true
        )
    }
}

private const val NICKNAME = "nama_panggilan"
private const val SARAN_TEMA = "saran_tema"

/** Sapaan layar awal, dengan nama panggilan bila diisi. */
internal fun greeting(nickname: String): String =
    nickname.trim().let { if (it.isEmpty()) "Assalamu'alaikum,\nada yang bisa dibantu?" else "Assalamu'alaikum, $it.\nAda yang bisa dibantu?" }

@Composable
private fun SettingsContent(
    nickname: String, onNickname: (String) -> Unit, keyCount: Int, isDarkTheme: Boolean, textColor: Color, subColor: Color, onKoreksi: () -> Unit,
    saran: Boolean, onSaran: (Boolean) -> Unit, onSampai: () -> Unit, onKeys: () -> Unit
) {
    val line = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val rowBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text("Nama panggilan", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = nickname, onValueChange = { onNickname(it.replace('\n', ' ').take(24)) },
            placeholder = { Text("Misalnya: Ustaz Ahmad", fontSize = 15.sp, color = subColor) },
            singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.material3.LocalTextStyle.current.copy(fontSize = 16.sp, color = textColor),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { focus.clearFocus() }),
            trailingIcon = if (nickname.isEmpty()) null else { { IconButton(onClick = { onNickname("") }) { Icon(Icons.Default.Close, "Kosongkan nama", tint = subColor, modifier = Modifier.size(20.dp)) } } },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PenaGreen, unfocusedBorderColor = line, focusedContainerColor = rowBg, unfocusedContainerColor = rowBg, cursorColor = PenaGreen)
        )
        Text(
            "Hanya untuk sapaan di layar awal. Disimpan di HP ini dan tidak dikirim ke AI.",
            fontSize = 13.sp, color = subColor, lineHeight = 18.sp, modifier = Modifier.padding(top = 8.dp, bottom = 26.dp)
        )
        val garis = @Composable { Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(line)) }
        @Composable fun baris(judul: String, ket: String, onClick: () -> Unit, ekor: @Composable () -> Unit) =
            Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(judul, fontSize = 16.sp, lineHeight = 22.sp, color = textColor)
                    Text(ket, fontSize = 13.sp, lineHeight = 18.sp, color = subColor)
                }
                ekor()
            }
        val panah = @Composable { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = subColor) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(rowBg).border(1.dp, line, RoundedCornerShape(18.dp))) {
            baris("Saran Tema", "Muncul di halaman awal menjelang hari besar Islam", { onSaran(!saran) }) {
                androidx.compose.material3.Switch(saran, onSaran, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = PenaGreen, checkedThumbColor = Color.White))
            }
            garis()
            baris("Koreksi Saya", com.penagaya.util.PenaKoreksi.daftar.size.let { if (it > 0) "$it kata diingat" else "Kata yang Anda ganti bisa diingat di sini" }, onKoreksi, panah)
            garis()
            baris("Sudah Disampaikan", com.penagaya.util.PenaSampai.daftar.size.let { if (it > 0) "$it naskah tercatat" else "Catatan tema, ayat, dan tempat" }, onSampai, panah)
            garis()
            baris("Kunci API", if (keyCount > 0) "$keyCount kunci tersimpan" else "Belum diisi", onKeys, panah)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Pilihan panjang jawaban: Pendek, Sedang, Panjang, lalu (di bawah garis tipis) Detail dan mendalam. */
@Composable
private fun LengthPicker(value: com.penagaya.util.PenaPanjang, isDarkTheme: Boolean, card: Color, border: Color, textColor: Color, subColor: Color, onPick: (com.penagaya.util.PenaPanjang) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val accent = penaAccent(isDarkTheme)
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Pilih panjang jawaban") { open = true }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (value == com.penagaya.util.PenaPanjang.PENDEK) subColor else accent)
            Icon(Icons.Default.ExpandMore, null, tint = subColor, modifier = Modifier.padding(start = 2.dp).size(18.dp))
        }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(20.dp), containerColor = card,
            border = androidx.compose.foundation.BorderStroke(1.dp, border), modifier = Modifier.widthIn(min = 260.dp)
        ) {
            com.penagaya.util.PenaPanjang.entries.forEach { p ->
                if (p == com.penagaya.util.PenaPanjang.MENDALAM) androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = border.copy(alpha = 0.6f))
                DropdownMenuItem(
                    text = {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text(p.label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (p == value) accent else textColor)
                            Text(p.note, fontSize = 13.sp, color = subColor)
                        }
                    },
                    trailingIcon = if (p == value) ({ Icon(Icons.Default.Check, "Dipilih", tint = accent, modifier = Modifier.size(20.dp)) }) else null,
                    onClick = { open = false; onPick(p) }
                )
            }
        }
    }
}

/** Tanda Pena AI sedang bekerja: logo berdenyut pelan dan satu kata kerja sederhana. */
@Composable
internal fun ThinkingLine(stage: String?, isDarkTheme: Boolean, modifier: Modifier = Modifier, apaAdanya: Boolean = false) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "pena")
    val alpha by pulse.animateFloat(
        initialValue = 1f, targetValue = 0.35f, label = "denyut",
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900), androidx.compose.animation.core.RepeatMode.Reverse
        )
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        PenaLogo(Modifier.size(22.dp).graphicsLayer { this.alpha = alpha }, bright = isDarkTheme)
        Spacer(Modifier.width(10.dp))
        Text(if (apaAdanya) stage.orEmpty() else PenaAi.simpleStage(stage), fontSize = 15.sp, color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
    }
}

/** Tafsir ayat dari kitab-kitab tafsir mu'tabar (data quran.com/QUL). */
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
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    PenaPage(
        title = "Tafsir QS. ${S.SURAH[ref.surah - 1]}: $ayah", subtitle = edition.name, isDarkTheme = isDarkTheme, onClose = onDismiss,
        actions = {
            text?.let { t ->
                PageAction(Icons.Default.ContentCopy, "Salin tafsir", textColor) {
                    copy(context, "${edition.name}, ${S.SURAH[ref.surah - 1]} [${ref.surah}]: $ayah\n\n$t")
                }
            }
            S.tafsirUrl(edition.slug, ref.surah, ayah)?.let { link ->
                PageAction(Icons.Default.OpenInBrowser, "Buka sumber tafsir", textColor) { openSourceInBrowser(context, link) }
            }
        }
    ) {
        if (refs.size > 1 || ref.from != ref.to) {
            ChoiceRow(refs.flatMap { r -> (r.from..r.to).map { a -> r to a } }, { (r, a) -> r == ref && a == ayah }, { (r, a) -> "Ayat ${r.surah}:$a" }, isDarkTheme) { (r, a) -> ref = r; ayah = a }
            Spacer(Modifier.height(8.dp))
        }
        ChoiceRow(S.TAFSIR, { it == edition }, { it.name.removePrefix("Tafsir ") }, isDarkTheme) { edition = it }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                failed != null -> Text(failed!!, color = subColor, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(32.dp))
                text == null -> LoadingNote("Memuat tafsir…", isDarkTheme, subColor, Modifier.align(Alignment.Center))
                else -> SelectionContainer {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp)) {
                        if (edition.arabic) androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                        ) {
                            Text(text!!, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = 20.sp, lineHeight = 38.sp, color = textColor,
                                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                        } else Text(text!!, fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 16.5.sp, lineHeight = 25.sp, color = textColor)
                    }
                }
            }
        }
    }
}

/** Halaman penuh di atas obrolan (sumber web, tafsir): judul, keterangan, dan paling banyak dua tombol. Ditutup dengan tombol kembali HP. */
@Composable
internal fun PenaPage(
    title: String, subtitle: String, isDarkTheme: Boolean, onClose: () -> Unit, arabicTitle: Boolean = false, sempit: Boolean = false,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) = androidx.compose.ui.window.Dialog(
    onDismissRequest = onClose,
    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
) {
    DialogStatusBar(isDarkTheme)
    PenaPageIsi(title, subtitle, isDarkTheme, arabicTitle, sempit, actions, content)
}

/** Isi halaman tanpa jendela dialognya. [sempit]: isinya dibatasi lebarnya dan ditengahkan di tablet. */
@Composable
internal fun PenaPageIsi(
    title: String, subtitle: String, isDarkTheme: Boolean, arabicTitle: Boolean = false, sempit: Boolean = false,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
        Surface(Modifier.fillMaxSize(), color = bg) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(letterSpacing = 0.sp)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Column(Modifier.statusBarsPadding().navigationBarsPadding().then(if (sempit) Modifier.amanSamping().widthIn(max = LEBAR_ISI_HALAMAN) else Modifier)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                title, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontFamily = if (arabicTitle) com.penagaya.util.ArabicText.amiri else null,
                                fontSize = if (arabicTitle) 18.sp else 17.sp, lineHeight = if (arabicTitle) 27.sp else 23.sp,
                                fontWeight = if (arabicTitle) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(subtitle, fontSize = 13.sp, color = subColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        actions()
                    }
                    content()
                } }
            }
        }
}

/** Ikon jam/baterai di jendela dialog mengikuti tema. */
@Composable
internal fun DialogStatusBar(isDarkTheme: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !isDarkTheme
        }
    }
}

@Composable
internal fun PageAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) { Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun LoadingNote(text: String, isDarkTheme: Boolean, subColor: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(Modifier.size(28.dp), color = penaAccent(isDarkTheme), strokeWidth = 2.5.dp)
        Text(text, fontSize = 14.sp, color = subColor, modifier = Modifier.padding(top = 14.dp))
    }
}

/** Pilihan berjajar yang bisa digeser ke samping. */
@Composable
private fun <T> ChoiceRow(items: List<T>, selected: (T) -> Boolean, label: (T) -> String, isDarkTheme: Boolean, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { x ->
            val on = selected(x)
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) PenaGreen else penaSoft(isDarkTheme)).clickable { onPick(x) }
                    .heightIn(min = 40.dp).padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label(x), fontSize = 14.sp, maxLines = 1, softWrap = false, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) Color.White else if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155))
            }
        }
    }
}

/** Pencerah hijau logo untuk latar gelap. */
internal val PenaLogoBright = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf( 1.1f, 0f, 0f, 0f, 60f, 0f, 1.1f, 0f, 0f, 78f, 0f, 0f, 1.1f, 0f, 74f, 0f, 0f, 0f, 1f, 0f)))

/** Logo resmi Pena AI. */
@Composable
fun PenaLogo(modifier: Modifier = Modifier, bright: Boolean = false) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(com.penagaya.R.drawable.ic_pena_ai_3d),
        contentDescription = "Pena AI",
        // Di latar gelap, hijau logo dicerahkan agar tidak tenggelam
        colorFilter = null, // logo baru sudah kontras di latar gelap; tidak dicerahkan lagi
        modifier = modifier
    )
}

private class Aksi(val ikon: androidx.compose.ui.graphics.vector.ImageVector, val label: String, val panjang: String = label, val onClick: () -> Unit)

/** Tombol di bawah jawaban. Yang di [lainnya] dibuka lewat titik tiga, jadi tidak ada yang tersembunyi di luar tepi layar. */
@Composable
private fun DeretanAksi(utama: List<Aksi>, lainnya: List<Aksi>, tint: Color, teks: Color, card: Color, border: Color) {
    Row(Modifier.padding(top = 6.dp).offset(x = (-10).dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) { utama.forEach { SmallAction(it.ikon, it.label, tint, it.onClick) } }
        if (lainnya.isNotEmpty()) {
            var buka by remember { mutableStateOf(false) }
            Box {
                IconButton({ buka = true }, Modifier.size(44.dp)) { Icon(Icons.Default.MoreHoriz, "Lainnya", tint = tint, modifier = Modifier.size(21.dp)) }
                DropdownMenu(buka, { buka = false }, shape = RoundedCornerShape(20.dp), containerColor = card, border = androidx.compose.foundation.BorderStroke(1.dp, border), modifier = Modifier.widthIn(min = 230.dp)) {
                    lainnya.forEach { a ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(a.panjang, fontSize = 15.sp, lineHeight = 21.sp, color = teks) }, leadingIcon = { Icon(a.ikon, null, tint = tint, modifier = Modifier.size(20.dp)) },
                            onClick = { buka = false; a.onClick() }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, color = tint, maxLines = 1, softWrap = false)
    }
}

/** Pengaturan kunci API: penyedia yang sudah berkunci bisa digeser untuk menentukan mana yang dipakai duluan. */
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
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val keys by AiPreferences.getKeys(context).collectAsState(initial = null)
    val k = keys ?: return
    var open by remember { mutableStateOf<PenaAi.Provider?>(if (k.any) null else PenaAi.Provider.GEMINI) }
    val saved = k.providers().filter { k.list(it).isNotEmpty() }
    val empty = k.providers().filter { k.list(it).isEmpty() }.sortedBy { if (it == PenaAi.Provider.GEMINI) 0 else 1 }
    var list by remember(saved) { mutableStateOf(saved) }
    var dragged by remember { mutableStateOf<PenaAi.Provider?>(null) }
    var offset by remember { mutableStateOf(0f) }
    val heights = remember { mutableMapOf<PenaAi.Provider, Int>() }
    val gap = with(density) { 10.dp.toPx() }

    fun store() { val now = list; scope.launch { AiPreferences.saveOrder(context, now + k.providers().filter { it !in now }) } }
    fun swap(from: Int, to: Int) { list = list.toMutableList().apply { add(to, removeAt(from)) } }
    fun drag(p: PenaAi.Provider, dy: Float) {
        offset += dy
        val i = list.indexOf(p)
        val next = list.getOrNull(i + 1)?.let { (heights[it] ?: 0) + gap }
        val prev = list.getOrNull(i - 1)?.let { (heights[it] ?: 0) + gap }
        if (next != null && offset > next / 2) { swap(i, i + 1); offset -= next; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
        else if (prev != null && offset < -prev / 2) { swap(i, i - 1); offset += prev; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
    }

    // Gestur yang sedang berjalan selalu memakai daftar terbaru, juga setelah urutannya berubah
    val onMove by androidx.compose.runtime.rememberUpdatedState<(PenaAi.Provider, Float) -> Unit> { p, dy -> drag(p, dy) }
    val onStore by androidx.compose.runtime.rememberUpdatedState<() -> Unit> { store() }

    @Composable fun heading(title: String, note: String) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        Text(note, fontSize = 13.sp, color = subColor, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
    }
    @Composable fun row(p: PenaAi.Provider, rank: Int?, handle: Modifier?) = KeyRow(
        rank = rank, provider = p, saved = k.list(p), expanded = open == p && dragged == null, lifted = dragged == p, handle = handle,
        isDarkTheme = isDarkTheme, textColor = textColor, subColor = subColor,
        onToggle = { open = if (open == p) null else p },
        // Kunci pertama → langsung ke obrolan; kunci tambahan → tetap di sini agar bisa menambah lagi
        onSaved = { if (!k.any) { open = null; onSaved() } }
    )

    val shape = if (compact) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(20.dp)
    Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = card) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(if (compact) 0.dp else 16.dp)) {
            if (!compact) {
                PenaLogo(Modifier.size(52.dp), bright = isDarkTheme)
                Spacer(Modifier.height(14.dp))
                Text(penaAiText("Aktifkan Pena AI", isDarkTheme), fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = textColor)
                Spacer(Modifier.height(6.dp))
                Text("Cukup isi satu kunci untuk mulai. Paling mudah: Gemini, gratis dengan akun Google.", fontSize = 15.sp, color = subColor, lineHeight = 22.sp)
                Spacer(Modifier.height(18.dp))
            }
            if (list.isNotEmpty()) {
                heading("Urutan pemakaian", if (list.size > 1) "Yang paling atas dipakai duluan. Geser pegangan di kanan ke atas atau ke bawah untuk mengubahnya." else "Tambahkan penyedia lain di bawah sebagai cadangan.")
                list.forEachIndexed { i, p ->
                    androidx.compose.runtime.key(p) {
                        fun move(to: Int): Boolean { if (to !in list.indices) return false; swap(list.indexOf(p), to); store(); return true }
                        Box(
                            Modifier
                                .zIndex(if (dragged == p) 1f else 0f)
                                .graphicsLayer { translationY = if (dragged == p) offset else 0f }
                                .onSizeChanged { heights[p] = it.height }
                        ) {
                            row(p, i + 1, if (list.size < 2) null else Modifier
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Geser urutan ${p.label}"
                                    customActions = listOf(
                                        androidx.compose.ui.semantics.CustomAccessibilityAction("Pindah ke atas") { move(list.indexOf(p) - 1) },
                                        androidx.compose.ui.semantics.CustomAccessibilityAction("Pindah ke bawah") { move(list.indexOf(p) + 1) }
                                    )
                                }
                                .pointerInput(p) {
                                    detectDragGestures(
                                        onDragStart = { dragged = p; offset = 0f; open = null; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) },
                                        onDragEnd = { dragged = null; offset = 0f; onStore() },
                                        onDragCancel = { dragged = null; offset = 0f; onStore() }
                                    ) { change, d -> change.consume(); onMove(p, d.y) }
                                })
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                Text(
                    "Bila yang atas habis kuotanya atau gagal, Pena AI otomatis pindah ke bawahnya.",
                    fontSize = 12.sp, color = subColor, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp, bottom = 22.dp)
                )
            }
            if (empty.isNotEmpty()) {
                if (list.isNotEmpty()) heading("Tambah penyedia", "Ketuk untuk memasukkan kuncinya.")
                empty.forEach { p -> androidx.compose.runtime.key(p) { row(p, null, null); Spacer(Modifier.height(10.dp)) } }
            }
            Text(
                "Pertanyaan dikirim ke server penyedia yang dipakai, dan pada kunci gratis Gemini dapat dipakai Google. Hindari data pribadi atau rahasia dinas.",
                fontSize = 12.sp, color = subColor, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun KeyRow(
    rank: Int?, provider: PenaAi.Provider, saved: List<String>, expanded: Boolean, lifted: Boolean, handle: Modifier?, isDarkTheme: Boolean,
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
    val rowBorder = if (expanded || lifted) PenaGreen else line
    val rowBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val tick by PenaAiUsage.changes.collectAsState()
    val ready = remember(tick, saved) { saved.count { PenaAiUsage.get(context, provider, key = it).state == PenaAiUsage.State.OK } }
    val amber = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)

    Surface(
        shape = RoundedCornerShape(16.dp), color = rowBg, shadowElevation = if (lifted) 10.dp else 0.dp,
        modifier = Modifier.fillMaxWidth().border(if (lifted) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(16.dp))
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClick = onToggle).padding(start = 14.dp, end = if (handle == null) 14.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rank != null) {
                    Box(Modifier.size(28.dp).background(if (rank == 1) PenaGreen else penaSoft(isDarkTheme), CircleShape), contentAlignment = Alignment.Center) {
                        Text("$rank", color = if (rank == 1) Color.White else penaAccent(isDarkTheme), style = com.penagaya.ui.theme.circleLabel(13.sp), fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(provider.label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = textColor)
                        if (rank == 1) Text(
                            "Dipakai duluan", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = penaAccent(isDarkTheme), maxLines = 1,
                            modifier = Modifier.padding(start = 8.dp).background(penaSoft(isDarkTheme), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        when {
                            !active && provider == PenaAi.Provider.GEMINI -> "Gratis, dengan batas harian per akun Google"
                            !active && provider == PenaAi.Provider.SANDBASE -> "Model DeepSeek, ada versi gratisnya"
                            !active && provider == PenaAi.Provider.MNEMONIC -> "Model DeepSeek lewat perantara, ada kuota gratis"
                            !active -> "Berbayar, isi saldo di situsnya"
                            ready == saved.size -> "${saved.size} kunci · siap dipakai"
                            ready == 0 -> "${saved.size} kunci · sedang habis"
                            else -> "${saved.size} kunci · $ready siap dipakai"
                        },
                        fontSize = 13.sp, color = if (active && ready == 0) amber else subColor, lineHeight = 18.sp
                    )
                }
                if (!active) Icon(if (expanded) Icons.Default.Close else Icons.Default.Add, if (expanded) "Tutup" else "Isi kunci ${provider.label}", tint = penaAccent(isDarkTheme), modifier = Modifier.size(22.dp))
                else Icon(Icons.Default.ExpandMore, if (expanded) "Tutup rincian" else "Lihat kunci ${provider.label}", tint = subColor, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = if (expanded) 180f else 0f })
                if (handle != null) Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.DragHandle, null, tint = if (lifted) PenaGreen else subColor, modifier = Modifier.size(24.dp))
                }
            }
            // Setiap kunci tersimpan: nama, akhir kunci, pemakaian & status kuotanya sendiri
            if (expanded) saved.forEachIndexed { i, k ->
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
                    IconButton(onClick = { toRemove = k }) {
                        Icon(Icons.Default.DeleteOutline, "Hapus kunci ${i + 1}", tint = Color(0xFFDC2626), modifier = Modifier.size(19.dp))
                    }
                }
                UsageStrip(provider, isDarkTheme, textColor, subColor, key = k)
            }
            if (expanded) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    if (active) Text(
                        when (provider) {
                            PenaAi.Provider.GEMINI -> "Tambah kunci dari akun Google lain agar bisa bergantian saat satu kunci habis kuotanya."
                            PenaAi.Provider.SANDBASE -> "Kunci yang siap dipakai bergantian. Kunci dengan pemakaian terendah hari ini didahulukan."
                            else -> "Boleh menambah kunci lain sebagai cadangan bila kunci pertama gagal."
                        },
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
                    // Langsung ke laman pembuatan kunci; saat kembali ke aplikasi, kunci di papan klip ditempel otomatis.
                    // Penyedia tanpa laman kunci (Mnemonic Router, lewat bot Telegram) tidak diberi tombol ini.
                    if (provider.keyUrl.isNotBlank()) OutlinedButton(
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
                        Icon(Icons.Default.Key, null, tint = penaAccent(isDarkTheme), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (provider == PenaAi.Provider.GEMINI && active) "Buat kunci di akun Google lain ↗" else "Buat kunci ${provider.label} ↗",
                            color = penaAccent(isDarkTheme), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                        )
                    }
                    val keyHint = when (provider) {
                            PenaAi.Provider.GEMINI -> "Pilih akun → ketuk Create API key → Salin. Kembali ke sini, kunci ditempel otomatis."
                            PenaAi.Provider.CLAUDE -> "Ketuk Create Key → beri nama → Salin. Kembali ke sini, kunci ditempel otomatis."
                            PenaAi.Provider.SANDBASE -> "Masuk → ketuk New key → Salin. Kembali ke sini, kunci ditempel otomatis. Yang dipakai DeepSeek versi gratis dulu, lalu versi berbayar dari saldo Anda bila yang gratis sedang penuh."
                            PenaAi.Provider.OPENAI -> "Ketuk Create new secret key → Salin. Kembali ke sini, kunci ditempel otomatis."
                            PenaAi.Provider.MNEMONIC -> ""
                        }
                    if (keyHint.isNotEmpty()) Text(
                        keyHint,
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
                            colors = ButtonDefaults.buttonColors(containerColor = PenaGreen, contentColor = Color.White),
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White), shape = RoundedCornerShape(12.dp)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Batal") } },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/** Satu baris di panel samping. */
@Composable
private fun DrawerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color,
    background: Color = Color.Transparent, bold: Boolean = false, badge: String? = null, badgeColor: Color = color, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(background).clickable(onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 15.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (badge != null) Text(badge, fontSize = 13.sp, color = badgeColor, maxLines = 1)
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
            if (PenaAiUsage.usageUrl(provider).isNotBlank()) Text(
                "Cek sisa ↗", fontSize = 12.sp, color = penaAccent(isDarkTheme), fontWeight = FontWeight.Medium, maxLines = 1,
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

/** Selalu ke peramban (bukan ke aplikasi lain yang ikut menangani alamat situs itu). */
private fun openInBrowserApp(context: Context, raw: String) {
    val view = Intent(Intent.ACTION_VIEW, Uri.parse(raw.trim())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    view.selector = Intent(Intent.ACTION_VIEW, Uri.fromParts("https", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
    if (runCatching { context.startActivity(view) }.isFailure) openSourceInBrowser(context, raw)
}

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
    com.penagaya.util.PenaAiNuOnline.isSearch(url) -> "Buka di peramban ↗"
    url.contains("nu.or.id") -> "Baca di NU Online ↗"
    url.contains("piss-ktb.com") -> "Baca di PISS-KTB ↗"
    com.penagaya.util.PenaPesantren.siteOf(url) != null -> "Baca artikel ↗"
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
        host.contains("piss-ktb") -> "PISS-KTB"
        com.penagaya.util.PenaPesantren.siteOf(url) != null -> com.penagaya.util.PenaPesantren.siteOf(url)!!.name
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
    val kitabCount = items.count { it.url?.let { u -> !u.contains("tafsir.app") && !u.contains("quran.com") && !u.contains("nu.or.id") && !u.contains("piss-ktb.com") && com.penagaya.util.PenaPesantren.siteOf(u) == null } ?: false }
    val summary = listOfNotNull(
        items.count { it.url?.contains("piss-ktb.com") == true }.takeIf { it > 0 }?.let { "$it PISS-KTB" },
        items.count { it.url?.let(com.penagaya.util.PenaPesantren::siteOf) != null }.takeIf { it > 0 }?.let { "$it pesantren" },
        kitabCount.takeIf { it > 0 }?.let { "$it kitab" },
        items.count { it.url?.contains("tafsir.app") == true || it.url?.contains("quran.com") == true || it.title.startsWith("Tafsir") }.takeIf { it > 0 }?.let { "$it tafsir" },
        items.count { it.url?.contains("nu.or.id") == true }.takeIf { it > 0 }?.let { "NU Online" }
    ).joinToString(" · ").ifBlank { "${items.size} rujukan" }

    Row(
        Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(penaSoft(isDarkTheme))
            .clickable(onClickLabel = "Lihat sumber") { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).background(PenaGreen.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.MenuBook, null, tint = penaAccent(isDarkTheme), modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Lihat sumber (${items.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Text(summary, fontSize = 12.sp, color = subColor, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = subColor)
    }
    if (!expanded) return

    val context = LocalContext.current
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
                    ) { Icon(Icons.Default.MenuBook, null, tint = penaAccent(isDarkTheme), modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(penaAiText("Sumber yang dibaca Pena AI", isDarkTheme), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Text("$summary · ketuk untuk membuka", fontSize = 12.sp, color = subColor)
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
                        ) {
                            // Laman pencarian NU Online tampil putih di pembaca bawaan: langsung ke peramban HP
                            if (com.penagaya.util.PenaAiNuOnline.isSearch(target)) openInBrowserApp(context, target)
                            else selected = it to target
                        }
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
                            ) { Text("${i + 1}", style = com.penagaya.ui.theme.circleLabel(11.sp), fontWeight = FontWeight.SemiBold, color = penaAccent(isDarkTheme)) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                if (it.arabic) {
                                    androidx.compose.runtime.CompositionLocalProvider(
                                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                                    ) {
                                        Text(
                                            it.title, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = 16.sp, lineHeight = 27.sp,
                                            color = textColor, modifier = Modifier.fillMaxWidth().padding(start = 8.dp) // kanan: arahnya RTL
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
                                            openLabel(url), fontSize = 12.sp, color = penaAccent(isDarkTheme), fontWeight = FontWeight.SemiBold,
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
    var web by remember(url) { mutableStateOf<android.webkit.WebView?>(null) }
    var canGoBack by remember(url) { mutableStateOf(false) }
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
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

    PenaPage(
        title = item.title, arabicTitle = item.arabic, isDarkTheme = isDarkTheme, onClose = onClose,
        subtitle = listOf(siteName(current), item.detail).filter { it.isNotBlank() }.joinToString(" · "),
        actions = {
            if (valid) {
                PageAction(Icons.Default.Share, "Bagikan tautan", textColor) {
                    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, current) }
                    runCatching { context.startActivity(Intent.createChooser(i, "Bagikan tautan sumber").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                PageAction(Icons.Default.OpenInBrowser, "Buka di peramban", textColor) { openSourceInBrowser(context, current) }
            }
        }
    ) {
                // Tombol kembali HP: mundur dulu di dalam situs, lalu kembali ke daftar sumber
                BackHandler(enabled = canGoBack && !failed) { web?.goBack() }
                if (!failed && progress in 0..99) androidx.compose.material3.LinearProgressIndicator(
                    progress = { (progress.coerceAtLeast(8)) / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = penaAccent(isDarkTheme), trackColor = Color.Transparent
                ) else Box(Modifier.fillMaxWidth().height(2.dp).background(penaSoft(isDarkTheme)))
                if (failed && (autoRetries >= 2 || !valid)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(32.dp))
                        Box(
                            Modifier.size(56.dp).background(Color(0xFFF59E0B).copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFF59E0B)) }
                        Spacer(Modifier.height(12.dp))
                        Text("Halaman belum bisa dibuka", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        Text(
                            "Biasanya karena sinyal sedang lemah atau situsnya sibuk. Rujukannya tetap ada; coba lagi atau buka lewat situs lain.",
                            fontSize = 15.sp, color = subColor, lineHeight = 22.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        if (valid) Button(
                            onClick = { autoRetries = 0; failed = false; attempt++ },
                            colors = ButtonDefaults.buttonColors(containerColor = PenaGreen, contentColor = Color.White), shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) { Text("Coba lagi") }
                        backup?.let { (name, link) ->
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { current = link; autoRetries = 0; failed = false; attempt++ },
                                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) { Text("Buka di $name", color = penaAccent(isDarkTheme)) }
                        }
                        if (valid) TextButton(onClick = { openSourceInBrowser(context, current) }) { Text("Buka di peramban", color = subColor) }
                    }
                } else if (!failed) androidx.compose.runtime.key(current, attempt) {
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.javaScriptEnabled = com.penagaya.util.PenaAdBlock.scriptsAllowed(current)
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                // Bisa dicubit untuk memperbesar tulisan Arab
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                                // Tampil seperti Chrome biasa (sebagian situs memperlambat/menolak penanda "wv")
                                settings.userAgentString = settings.userAgentString.replace("; wv", "")
                                webChromeClient = object : android.webkit.WebChromeClient() {
                                    override fun onProgressChanged(view: android.webkit.WebView, newProgress: Int) { progress = newProgress }
                                }
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: android.webkit.WebView,
                                        request: android.webkit.WebResourceRequest): Boolean {
                                        val target = request.url.toString()
                                        if (request.url.scheme !in listOf("https", "http") || com.penagaya.util.PenaAdBlock.isAd(target)) return true
                                        if (request.isForMainFrame) view.settings.javaScriptEnabled = com.penagaya.util.PenaAdBlock.scriptsAllowed(target)
                                        return false
                                    }
                                    override fun onPageStarted(view: android.webkit.WebView, address: String, favicon: android.graphics.Bitmap?) {
                                        view.settings.javaScriptEnabled = com.penagaya.util.PenaAdBlock.scriptsAllowed(address)
                                    }
                                    // Jaringan iklan dijawab kosong
                                    override fun shouldInterceptRequest(view: android.webkit.WebView, request: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? {
                                        val target = request.url.toString()
                                        if (!request.isForMainFrame && com.penagaya.util.PenaAdBlock.isAd(target))
                                            return android.webkit.WebResourceResponse("text/plain", "UTF-8", java.io.ByteArrayInputStream(ByteArray(0)))
                                        // PISS-KTB: iklan kaos dan bilah unduh disembunyikan, kolom cari dipasang di atas
                                        if (request.isForMainFrame && request.method.equals("GET", true) && com.penagaya.util.PenaAdBlock.isPiss(target))
                                            return com.penagaya.util.PenaAdBlock.fetchCleanPiss(target, request.requestHeaders.orEmpty())
                                        return null
                                    }
                                    override fun onPageFinished(view: android.webkit.WebView, address: String) { progress = 100 }
                                    override fun doUpdateVisitedHistory(view: android.webkit.WebView, address: String?, isReload: Boolean) { canGoBack = view.canGoBack() }
                                    override fun onReceivedError(view: android.webkit.WebView,
                                        request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                                        // Hanya gangguan jaringan pada laman utama yang dianggap gagal
                                        if (request.isForMainFrame) failed = true
                                    }
                                }
                                web = this
                                loadUrl(current)
                            }
                        },
                        onRelease = { if (web === it) { web = null; canGoBack = false }; it.stopLoading(); it.destroy() },
                        update = {}
                    )
                    // Sebelum isi situs tampil: keterangan memuat, bukan layar kosong
                    if (progress < 40) Box(Modifier.fillMaxSize().background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)), contentAlignment = Alignment.Center) {
                        LoadingNote("Membuka ${siteName(current)}…", isDarkTheme, subColor)
                    }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { LoadingNote("Menyambung ulang…", isDarkTheme, subColor) }
                }
    }
}

/** Setelan kecil tampilan Pena AI. "Uji mutu" adalah alat pengembang: muncul setelah logo di panel diketuk 5 kali. */
private const val PENA_UI_PREFS = "pena_ui_prefs"
private const val SHOW_UJI = "tampilkan_uji_mutu"

/** Panel samping: obrolan baru, riwayat (tekan lama untuk menghapus), dan pengaturan dalam satu tempat. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PenaDrawer(
    open: Boolean,
    isDarkTheme: Boolean, card: Color, textColor: Color, subColor: Color, border: Color,
    currentId: String, activeKeys: Int,
    onOpen: (PenaAi.Conversation) -> Unit,
    onDeleted: (String) -> Unit,
    onNew: () -> Unit,
    onSettings: () -> Unit,
    onPeriksa: () -> Unit,
    onUji: () -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    val accent = penaAccent(isDarkTheme)
    val soft = penaSoft(isDarkTheme)
    var all by remember { mutableStateOf<List<PenaAi.Conversation>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<PenaAi.Conversation?>(null) }
    val uiPrefs = remember { context.getSharedPreferences(PENA_UI_PREFS, android.content.Context.MODE_PRIVATE) }
    var showUji by remember { mutableStateOf(uiPrefs.getBoolean(SHOW_UJI, false)) }
    var logoTaps by remember { mutableStateOf(0) }
    LaunchedEffect(open) {
        logoTaps = 0
        if (open) { query = ""; all = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PenaAi.Store.all(context) } }
    }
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
    ModalDrawerSheet(
        drawerContainerColor = if (isDarkTheme) Color(0xFF111C30) else Color.White,
        drawerTonalElevation = 0.dp,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier.padding(end = 56.dp).widthIn(max = 330.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            Row(
                Modifier
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                        if (++logoTaps >= 5) {
                            logoTaps = 0; showUji = !showUji
                            uiPrefs.edit().putBoolean(SHOW_UJI, showUji).apply()
                        }
                    }
                    .padding(start = 8.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PenaLogo(Modifier.size(28.dp), bright = isDarkTheme)
                Spacer(Modifier.width(10.dp))
                Text(penaAiText("Pena AI", isDarkTheme), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            }
            DrawerRow(Icons.Outlined.AddComment, "Obrolan baru", accent, background = accent.copy(alpha = 0.12f), bold = true, onClick = onNew)
            DrawerRow(Icons.Default.Spellcheck, "Periksa Naskah", textColor, onClick = onPeriksa)
            if (all.size > 3) {
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Cari obrolan", fontSize = 15.sp, color = subColor) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = subColor, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Hapus pencarian", tint = subColor) }
                    },
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, fontSize = 15.sp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = soft, unfocusedContainerColor = soft,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = accent, focusedTextColor = textColor, unfocusedTextColor = textColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (filtered.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (all.isEmpty()) "Obrolan Anda akan tersimpan di sini" else "Tidak ada obrolan yang cocok",
                        fontSize = 14.sp, color = subColor, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp)
                    )
                }
            } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 12.dp)) {
                filtered.groupBy { group(it) }.forEach { (label, list) ->
                    item(key = "h_$label") {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = subColor, modifier = Modifier.padding(start = 12.dp, top = 18.dp, bottom = 4.dp))
                    }
                    itemsIndexed(list, key = { _, c -> c.id }) { _, c ->
                        val current = c.id == currentId
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (current) soft else Color.Transparent)
                                .combinedClickable(onLongClickLabel = "Hapus obrolan", onLongClick = { toDelete = c }) { onOpen(c) }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                c.title, fontSize = 15.sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontWeight = if (current) FontWeight.Medium else FontWeight.Normal, modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(border))
            Spacer(Modifier.height(6.dp))
            DrawerRow(
                Icons.Default.Settings, "Pengaturan", textColor, badge = if (activeKeys > 0) null else "Kunci belum diisi",
                badgeColor = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309), onClick = onSettings
            )
            if (showUji) DrawerRow(Icons.Default.FactCheck, "Uji mutu", textColor, onClick = onUji)
            if (all.isNotEmpty()) DrawerRow(Icons.Default.DeleteOutline, "Hapus riwayat", if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFDC2626), onClick = onClearAll)
            Spacer(Modifier.height(8.dp))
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White), shape = RoundedCornerShape(12.dp)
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
    val label = PenaAi.simpleStage(stage)
    val step = when {
        label.startsWith("Memeriksa") -> 2
        label.startsWith("Menulis") || (stage == null && preview.isNotBlank()) -> 1
        else -> 0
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
                        else PenaLogo(Modifier.size(28.dp), bright = isDarkTheme)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (error != null) "Pena AI gagal menulis" else "Pena AI sedang menulis",
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1
                        )
                        Text(
                            if (error != null) "Naskah belum ditempel ke catatan"
                            else "Naskah ditempel otomatis setelah selesai",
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
                        colors = ButtonDefaults.buttonColors(containerColor = PenaGreen, contentColor = Color.White)
                    ) { Text("Tutup") }
                    return@Column
                }
                // Tahapan
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    listOf("Berpikir", "Menulis", "Memeriksa").forEachIndexed { i, label ->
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
                                    now -> CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.6.dp, color = penaAccent(isDarkTheme))
                                    else -> Text("${i + 1}", style = com.penagaya.ui.theme.circleLabel(10.sp), color = subColor, fontWeight = FontWeight.SemiBold)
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
                                label,
                                fontSize = 13.sp, color = subColor, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    } else {
                        Text(
                            MarkdownUtils.parseMarkdown(shown, textColor),
                            fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 14.5.sp, lineHeight = 22.sp, color = textColor,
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
