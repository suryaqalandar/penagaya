package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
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

            ${AiHelper.dalilRules}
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
            code >= 500 -> "Server AI Google sedang gangguan. Coba lagi beberapa saat."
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
    internal fun pickModel(names: List<String>): String? {
        fun version(n: String) = Regex("""gemini-(\d+(?:\.\d+)?)""").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val bad = Regex("lite|image|tts|audio|live|embedding|vision|thinking|exp|learnlm|robotics|computer|nano|aqa")
        val flash = names.map { it.removePrefix("models/") }
            .filter { it.startsWith("gemini-") && it.contains("flash") && !bad.containsMatchIn(it) }
        val stable = flash.filterNot { it.contains("preview") }
        val pool = stable.ifEmpty { flash }
        return pool.sortedWith(compareByDescending<String> { version(it) }.thenBy { it.length }).firstOrNull()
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
            pickModel(names)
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
        var m = model(context, apiKey)
        var attempt = 0
        while (true) {
            val c = open("$BASE/models/$m:streamGenerateContent?alt=sse", apiKey, "POST")
            c.doOutput = true
            c.outputStream.use { it.write(body(history, system).toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            if (code == 404 && attempt == 0) { // model lama sudah dihentikan Google → pilih ulang
                c.disconnect(); attempt++
                m = model(context, apiKey, refresh = true)
                continue
            }
            if (code !in 200..299) {
                val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                c.disconnect()
                throw errorFor(code, err)
            }
            try {
                c.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = r.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val t = chunkText(line.removePrefix("data:").trim())
                        if (t.isNotEmpty()) emit(t)
                    }
                }
            } finally {
                c.disconnect()
            }
            break
        }
    }.flowOn(Dispatchers.IO)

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
