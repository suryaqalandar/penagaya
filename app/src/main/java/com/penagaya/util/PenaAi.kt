package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Pena AI: asisten AI di dalam Penagaya.
 *
 * Memakai Gemini API dengan kunci milik pengguna sendiri (gratis dari Google AI Studio), sehingga
 * jawaban langsung tampil di aplikasi tanpa salin-tempel. Semua jawaban keagamaan mengikuti aturan
 * dalil Ahlussunnah wal Jamaah yang sama dengan Tanya AI ([AiHelper.dalilRules]).
 */
object PenaAi {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta"
    private const val PREFS = "pena_ai"
    private const val KEY_MODEL = "model"
    private const val KEY_MODEL_AT = "model_at"
    private val FALLBACK_MODELS = listOf("gemini-flash-latest", "gemini-2.5-flash")

    data class Message(val role: String, val text: String) // role: "user" | "model"

    class PenaAiException(message: String, val code: Int = 0) : Exception(message)

    val systemInstruction: String
        get() = """
            Kamu adalah Pena AI, asisten cerdas di aplikasi Penagaya yang membantu Penyuluh Agama Islam Kementerian Agama dalam tugas sehari-hari.

            CIRI DAN GAYA:
            - Berbahasa Indonesia yang baik, hangat, lugas, dan mudah dipahami masyarakat. Hindari sapaan pembuka/penutup yang bertele-tele.
            - Berada dalam bingkai Ahlussunnah wal Jamaah: akidah Asy'ariyah-Maturidiyah, fikih mazhab empat (utamakan mazhab Syafi'i bila relevan di Indonesia), dan tasawuf yang lurus; menghormati tradisi amaliah warga NU dan moderasi beragama.
            - Untuk persoalan fikih yang rumit atau menyangkut keputusan pribadi (talak, waris, sengketa, dsb.), jelaskan pendapat ulama dengan adil lalu sarankan bermusyawarah dengan kiai/ulama setempat atau KUA.

            KEMAMPUAN UTAMA:
            - Menyusun materi penyuluhan, kultum, khutbah, ceramah, dan naskah bimbingan perkawinan.
            - Menyusun nama kegiatan dan uraian pekerjaan yang formal untuk laporan kinerja (Lapkin) ASN.
            - Merapikan dan meringkas teks, menjawab pertanyaan keagamaan dengan dalil.

            BATASAN:
            - Kamu tidak dapat mengoperasikan aplikasi: tidak bisa melakukan presensi, mengisi portal, atau mengirim apa pun atas nama pengguna. Jangan berpura-pura melakukannya.
            - Gunakan format rapi: judul di baris pertama bila menulis naskah, poin bernomor bila perlu, dan pisahkan teks Arab dari terjemahannya.

            ${AiHelper.articleStyleRules}

            ${AiHelper.dalilRules}

            ATURAN KHUSUS AYAT AL-QUR'AN DI PENA AI (MENGGANTIKAN ATURAN PENULISAN TEKS ARAB AYAT DI ATAS):
            - Jangan menulis sendiri teks Arab maupun terjemah ayat Al-Qur'an. Tulis penanda {{AYAT nomorSurah:nomorAyat}} (contoh {{AYAT 2:153}} atau {{AYAT 94:5-6}}) pada barisnya sendiri; aplikasi mengisinya dengan teks Rasm Utsmani dan terjemah Kemenag dari mushaf terverifikasi.
            - Teks Arab hadis dan ibarat kitab utamakan dari SUMBER TERVERIFIKASI yang diberikan aplikasi, disalin persis. Kutipan Arab yang tidak ada di sumber akan ditandai aplikasi agar dicek pengguna.
        """.trimIndent()

    fun friendlyError(e: Throwable): String = when {
        e is PenaAiException -> e.message ?: "Terjadi kesalahan."
        e is java.net.UnknownHostException || e is java.net.ConnectException ->
            "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi."
        e is java.net.SocketTimeoutException -> "Server AI terlalu lama merespons. Coba lagi sebentar."
        else -> "Terjadi kesalahan: ${e.message ?: e.javaClass.simpleName}"
    }

    private fun errorFor(code: Int, body: String): PenaAiException {
        val msg = runCatching { JSONObject(body).getJSONObject("error").optString("message") }.getOrDefault("")
        val text = when {
            code == 400 && (msg.contains("API key", true) || body.contains("API_KEY_INVALID")) ->
                "Kunci API tidak valid. Periksa kembali kunci dari Google AI Studio."
            code == 403 -> "Kunci API ditolak (izin tidak cukup atau layanan belum aktif)."
            code == 429 -> "Batas pemakaian gratis sedang penuh. Tunggu sekitar 1 menit lalu coba lagi."
            code == 503 -> "Server AI Google sedang penuh (semua model sibuk). Coba lagi 1–2 menit lagi."
            code >= 500 -> "Server AI Google sedang gangguan (kode $code). Coba lagi beberapa saat."
            else -> "Permintaan gagal ($code). ${msg.take(160)}"
        }
        return PenaAiException(text, code)
    }

    private fun open(url: String, apiKey: String, method: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 90_000
            setRequestProperty("x-goog-api-key", apiKey.trim())
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

    /** Pilih model "Flash" terbaru yang tersedia untuk kunci ini (disimpan 1 hari). */
    internal fun pickModel(names: List<String>): String? = rankModels(names).firstOrNull()

    /**
     * Urutan model cadangan: Flash stabil terbaru → Flash pratinjau → Flash-Lite. Bila model pertama sedang
     * penuh/gangguan (5xx/429), Pena AI otomatis mencoba model berikutnya.
     */
    internal fun rankModels(names: List<String>): List<String> {
        fun version(n: String) = Regex("""gemini-(\d+(?:\.\d+)?)""").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val bad = Regex("image|tts|audio|live|embedding|vision|thinking|exp|learnlm|robotics|computer|nano|aqa")
        val flash = names.map { it.removePrefix("models/") }
            .filter { it.startsWith("gemini-") && it.contains("flash") && !bad.containsMatchIn(it) }
        val order = compareByDescending<String> { version(it) }.thenBy { it.length }
        val stable = flash.filter { !it.contains("preview") && !it.contains("lite") }.sortedWith(order)
        val preview = flash.filter { it.contains("preview") && !it.contains("lite") }.sortedWith(order)
        val lite = flash.filter { it.contains("lite") && !it.contains("preview") }.sortedWith(order)
        return (stable.take(2) + preview.take(1) + lite.take(1)).distinct()
    }

    private const val KEY_MODELS = "models"

    /** Daftar model yang dicoba berurutan (disimpan 1 hari). */
    private suspend fun models(context: Context, apiKey: String): List<String> {
        val first = model(context, apiKey)
        val rest = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODELS, null)
            ?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        return (listOf(first) + rest + FALLBACK_MODELS).distinct().take(4)
    }

    private suspend fun model(context: Context, apiKey: String, refresh: Boolean = false): String = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_MODEL, null)
        if (!refresh && cached != null && System.currentTimeMillis() - prefs.getLong(KEY_MODEL_AT, 0) < 86_400_000L) return@withContext cached
        val chosen = runCatching {
            val c = open("$BASE/models?pageSize=200", apiKey, "GET")
            val code = c.responseCode
            val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            c.disconnect()
            if (code !in 200..299) throw errorFor(code, body)
            val arr = JSONObject(body).optJSONArray("models") ?: JSONArray()
            val names = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { m ->
                    val methods = m.optJSONArray("supportedGenerationMethods")
                    methods != null && (0 until methods.length()).any { methods.getString(it) == "generateContent" }
                }
                .map { it.getString("name") }
            val ranked = rankModels(names)
            prefs.edit().putString(KEY_MODELS, ranked.joinToString(",")).apply()
            ranked.firstOrNull()
        }.getOrElse { if (it is PenaAiException && it.code in listOf(400, 403)) throw it else null }
            ?: FALLBACK_MODELS.first()
        prefs.edit().putString(KEY_MODEL, chosen).putLong(KEY_MODEL_AT, System.currentTimeMillis()).apply()
        chosen
    }

    /** Uji kunci: kembali nama model bila kunci bisa dipakai. */
    suspend fun testKey(context: Context, apiKey: String): String {
        val m = model(context, apiKey, refresh = true)
        val reply = StringBuilder()
        stream(context, apiKey, listOf(Message("user", "Jawab satu kata saja: siap")), system = null).collect { reply.append(it) }
        if (reply.isBlank()) throw PenaAiException("Kunci diterima tetapi AI tidak memberi jawaban. Coba lagi.")
        return m
    }

    private fun body(history: List<Message>, system: String?): String {
        val contents = JSONArray()
        history.filter { it.text.isNotBlank() }.forEach { m ->
            contents.put(JSONObject().put("role", m.role).put("parts", JSONArray().put(JSONObject().put("text", m.text))))
        }
        val root = JSONObject().put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7))
        if (system != null) root.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        return root.toString()
    }

    /** Teks jawaban dari satu potongan SSE (bagian "berpikir" model dilewati). */
    internal fun chunkText(json: String): String {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return ""
        val cands = o.optJSONArray("candidates") ?: return ""
        if (cands.length() == 0) return ""
        val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.getJSONObject(i)
            if (p.optBoolean("thought", false)) continue
            sb.append(p.optString("text"))
        }
        return sb.toString()
    }

    /** Jawaban mengalir (per potongan teks). Dibatalkan otomatis bila coroutine dibatalkan (tombol Berhenti). */
    fun stream(context: Context, apiKey: String, history: List<Message>, system: String? = systemInstruction): Flow<String> = flow {
        if (apiKey.isBlank()) throw PenaAiException("Kunci API belum diisi.")
        val candidates = models(context, apiKey)
        var lastError: PenaAiException? = null
        for ((mi, m) in candidates.withIndex()) {
            var attempt = 0
            while (attempt < 2) {
                currentCoroutineContext().ensureActive()
                val c = open("$BASE/models/$m:streamGenerateContent?alt=sse", apiKey, "POST")
                c.doOutput = true
                c.outputStream.use { it.write(body(history, system).toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                if (code !in 200..299) {
                    val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                    c.disconnect()
                    val e = errorFor(code, err)
                    // Kunci salah / izin: tidak ada gunanya mencoba model lain
                    if (code == 400 || code == 401 || code == 403) throw e
                    lastError = e
                    Logger.info("Pena AI: model $m gagal ($code), percobaan ${attempt + 1}", "PenaAi")
                    // 404 (model dihentikan) / 429 (kuota model) → langsung model berikutnya; 5xx → coba sekali lagi
                    if (code >= 500 && attempt == 0) { attempt++; kotlinx.coroutines.delay(1500); continue }
                    break
                }
                var emitted = false
                try {
                    c.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val line = r.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val t = chunkText(line.removePrefix("data:").trim())
                            if (t.isNotEmpty()) { emit(t); emitted = true }
                        }
                    }
                } catch (e: java.io.IOException) {
                    // Putus di tengah jalan: bila belum ada teks, coba model lain; bila sudah, simpan yang ada
                    if (emitted) return@flow
                    lastError = PenaAiException("Koneksi ke server AI terputus. Coba lagi.")
                    break
                } finally {
                    c.disconnect()
                }
                if (emitted) {
                    if (mi > 0) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putString(KEY_MODEL, m).putLong(KEY_MODEL_AT, System.currentTimeMillis()).apply()
                    return@flow
                }
                lastError = PenaAiException("Pena AI tidak memberi jawaban. Coba lagi.")
                break
            }
        }
        throw lastError ?: PenaAiException("Server AI tidak dapat dihubungi. Coba lagi.")
    }.flowOn(Dispatchers.IO)

    /** Satu jawaban utuh (tanpa mengalir), mis. untuk rencana pencarian berformat JSON. */
    suspend fun generate(context: Context, apiKey: String, prompt: String, json: Boolean): String = withContext(Dispatchers.IO) {
        var last: Exception? = null
        for (m in models(context, apiKey)) {
            val c = open("$BASE/models/$m:generateContent", apiKey, "POST")
            c.doOutput = true
            val root = JSONObject(body(listOf(Message("user", prompt)), null))
            val gen = root.getJSONObject("generationConfig").put("temperature", 0.2)
            if (json) gen.put("responseMimeType", "application/json")
            c.outputStream.use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            c.disconnect()
            if (code in 200..299) return@withContext chunkText(txt)
            last = errorFor(code, txt)
            if (code in listOf(400, 401, 403)) break
        }
        throw last ?: PenaAiException("Server AI tidak dapat dihubungi.")
    }

    // ---------- Fase 2: dalil terverifikasi ----------

    data class Prepared(
        val contextBlock: String,
        val sourceTexts: List<String>,
        val kitab: List<PenaAiSources.KitabHit>,
        val tafsirUsed: List<String>
    ) {
        val isEmpty get() = contextBlock.isBlank()
    }

    private fun planPrompt(question: String) = """
        Kamu perencana riset dalil untuk asisten penyuluh agama Islam (Ahlussunnah wal Jamaah).
        Dari permintaan pengguna di bawah, tentukan:
        1. "ayat": ayat Al-Qur'an yang paling relevan sebagai dalil (maksimal 4), format "surah:ayat" atau "surah:ayatAwal-ayatAkhir", contoh "2:153", "94:5-6". Hanya yang benar-benar kamu yakini nomornya.
        2. "tafsir": ayat yang perlu dijelaskan dengan tafsir (maksimal 2, format sama). Isi hanya bila permintaan meminta makna/penjelasan ayat atau tafsir.
        3. "kitab": 2 sampai 3 frasa pencarian BERBAHASA ARAB (2-5 kata, tanpa harakat) yang kemungkinan tertulis persis di kitab-kitab turats Ahlussunnah wal Jamaah, misalnya potongan matan hadis, istilah fikih, atau ungkapan ulama tentang topik ini.
        Bila permintaan tidak membutuhkan dalil (misalnya menyusun uraian kegiatan Lapkin, merapikan teks, atau pertanyaan umum), kosongkan semua daftar.
        Jawab HANYA JSON: {"ayat": [], "tafsir": [], "kitab": []}

        Permintaan pengguna:
        ${question.take(4000)}
    """.trimIndent()

    private fun jsonList(o: JSONObject, key: String): List<String> =
        o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()

    /** Tahap 1–2: rencanakan lalu ambil ayat, tafsir, dan ibarat kitab. Gagal sebagian tidak menggagalkan jawaban. */
    suspend fun prepare(context: Context, apiKey: String, question: String, onStage: (String) -> Unit = {}): Prepared =
        kotlinx.coroutines.coroutineScope {
            onStage("Merencanakan dalil…")
            val plan = runCatching {
                val raw = generate(context, apiKey, planPrompt(question), json = true)
                JSONObject(raw.substring(raw.indexOf('{').coerceAtLeast(0), raw.lastIndexOf('}') + 1))
            }.getOrNull() ?: return@coroutineScope Prepared("", listOf(question), emptyList(), emptyList())

            val ayat = jsonList(plan, "ayat").mapNotNull { PenaAiSources.parseRef(it) }.distinctBy { it.key }.take(4)
            val tafsirRefs = jsonList(plan, "tafsir").mapNotNull { PenaAiSources.parseRef(it) }.distinctBy { it.key }.take(2)
            val queries = jsonList(plan, "kitab").take(3)
            if (ayat.isEmpty() && tafsirRefs.isEmpty() && queries.isEmpty()) {
                return@coroutineScope Prepared("", listOf(question), emptyList(), emptyList())
            }

            onStage("Mengambil ayat dari mushaf dan mencari ibarat kitab…")
            val verses = ayat.map { r -> async { runCatching { PenaAiSources.verse(context, r) }.getOrNull() } }
            val tafsirJobs = tafsirRefs.flatMap { r ->
                listOf("in-tafsir-jalalayn", "ar-tafsir-al-tabari").map { slug ->
                    async {
                        runCatching {
                            val ed = PenaAiSources.TAFSIR.first { it.slug == slug }
                            val t = PenaAiSources.tafsir(context, slug, r.surah, r.from)
                            "${ed.name} atas ${r.label}" to t.take(1600)
                        }.getOrNull()
                    }
                }
            }
            val kitabJobs = queries.map { q -> async { runCatching { PenaAiSources.searchKitab(context, q) }.getOrDefault(emptyList()) } }

            val vs = verses.awaitAll().filterNotNull()
            val ts = tafsirJobs.awaitAll().filterNotNull()
            val ks = kitabJobs.awaitAll().flatMap { it.take(2) }.distinctBy { it.bookId to it.pageId }.take(5)

            val block = buildString {
                appendLine("SUMBER TERVERIFIKASI DARI APLIKASI (gunakan yang relevan saja):")
                if (vs.isNotEmpty()) {
                    appendLine("AYAT AL-QUR'AN (tulis penandanya saja, teks Arab & terjemah diisi aplikasi):")
                    vs.forEach { v -> appendLine("- {{AYAT ${v.ref.key}}} = ${v.ref.label}: ${v.translation.take(400)}") }
                }
                if (ts.isNotEmpty()) {
                    appendLine("TAFSIR:")
                    ts.forEachIndexed { i, (name, t) -> appendLine("[T${i + 1}] $name:\n$t") }
                }
                if (ks.isNotEmpty()) {
                    appendLine("IBARAT KITAB MU'TABAR (dari perpustakaan turath.io):")
                    ks.forEachIndexed { i, k -> appendLine("[K${i + 1}] ${k.citation}:\n${k.text}") }
                }
                appendLine()
                append("Bila mengutip ibarat dari [T] atau [K], salin teks Arabnya persis, lalu terjemahkan, lalu sebutkan rujukannya (nama kitab, pengarang, juz, halaman).")
            }
            Prepared(
                contextBlock = block,
                sourceTexts = listOf(question) + vs.flatMap { listOf(it.arabic, it.simple) } + ts.map { it.second } + ks.map { it.text },
                kitab = ks,
                tafsirUsed = ts.map { it.first }
            )
        }

    /** Pastikan semua ayat bertanda di jawaban sudah dimuat dari mushaf (untuk ditampilkan/diekspor). */
    suspend fun loadVerses(context: Context, text: String) {
        PenaAiSources.refsIn(text).forEach { r -> runCatching { PenaAiSources.verse(context, r) } }
    }

    /** Tahap 3 (setelah jawaban selesai): tandai kutipan Arab yang tak terverifikasi dan tambahkan daftar rujukan. */
    fun finalize(answer: String, prepared: Prepared?): String {
        val sources = prepared?.sourceTexts ?: emptyList()
        val marked = PenaAiSources.markUnverified(answer.trimEnd(), sources)
        val p = prepared ?: return marked
        if (p.kitab.isEmpty() && p.tafsirUsed.isEmpty()) return marked
        return buildString {
            append(marked)
            append("\n\nSumber yang dibaca Pena AI:")
            p.tafsirUsed.forEach { append("\n• ").append(it) }
            p.kitab.forEach { k -> append("\n• ").append(k.citation).append(" — ").append(k.url) }
        }
    }

    // ---------- Riwayat obrolan ----------

    data class Conversation(val id: String, val title: String, val updatedAt: Long, val messages: List<Message>)

    object Store {
        private const val FILE = "pena_ai_obrolan.json"
        private const val MAX_CONVERSATIONS = 50
        private const val MAX_MESSAGES = 200

        private fun file(context: Context) = File(context.filesDir, FILE)

        @Synchronized
        fun all(context: Context): List<Conversation> = runCatching {
            val arr = JSONArray(file(context).takeIf { it.exists() }?.readText() ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val ms = o.getJSONArray("messages")
                Conversation(
                    o.getString("id"), o.optString("title"), o.optLong("updatedAt"),
                    (0 until ms.length()).map { j -> ms.getJSONObject(j).let { Message(it.getString("role"), it.getString("text")) } }
                )
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())

        @Synchronized
        private fun write(context: Context, list: List<Conversation>) {
            val arr = JSONArray()
            list.sortedByDescending { it.updatedAt }.take(MAX_CONVERSATIONS).forEach { c ->
                val ms = JSONArray()
                c.messages.takeLast(MAX_MESSAGES).forEach { ms.put(JSONObject().put("role", it.role).put("text", it.text)) }
                arr.put(JSONObject().put("id", c.id).put("title", c.title).put("updatedAt", c.updatedAt).put("messages", ms))
            }
            val f = file(context)
            val tmp = File(f.parentFile, "$FILE.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(f)
        }

        fun newId(): String = UUID.randomUUID().toString()

        fun titleFor(firstQuestion: String): String =
            firstQuestion.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim().let {
                if (it.length > 60) it.take(57).trimEnd() + "…" else it
            }.ifBlank { "Obrolan baru" }

        @Synchronized
        fun save(context: Context, conversation: Conversation) {
            if (conversation.messages.isEmpty()) return
            write(context, all(context).filterNot { it.id == conversation.id } + conversation)
        }

        @Synchronized
        fun delete(context: Context, id: String) = write(context, all(context).filterNot { it.id == id })

        @Synchronized
        fun clear(context: Context) = write(context, emptyList())
    }
}
