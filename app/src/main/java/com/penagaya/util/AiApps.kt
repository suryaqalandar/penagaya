package com.penagaya.util

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri

/**
 * Aplikasi AI untuk "Aplikasi AI" di Catatan. Semua AI besar ditampilkan; yang aplikasinya terpasang
 * dibuka lewat aplikasinya, yang belum terpasang dibuka di web. Pilihan pengguna disimpan sampai diganti.
 */
object AiApps {
    /**
     * @param id kunci simpanan (nama paket aplikasinya bila ada)
     * @param packageName paket aplikasi Android utama, atau null bila hanya ada versi web
     * @param otherPackages paket lain untuk AI yang sama (mis. Qwen punya dua aplikasi resmi)
     * @param web alamat beranda web
     * @param webPrefill alamat web yang mengisi kotak pesan dengan prompt (null bila tidak didukung)
     */
    data class Ai(
        val id: String, val label: String, val packageName: String?, val web: String,
        val webPrefill: ((String) -> String)? = null, val otherPackages: List<String> = emptyList()
    ) {
        val packages: List<String> get() = listOfNotNull(packageName) + otherPackages
    }

    data class Choice(val ai: Ai, val installed: Boolean, val icon: Drawable?)

    /** Spasi ditulis "+" agar alamat berisi prompt lebih pendek. */
    private fun q(base: String): (String) -> String = { base + java.net.URLEncoder.encode(it, "UTF-8") }

    val KNOWN = listOf(
        Ai("com.google.android.apps.bard", "Gemini", "com.google.android.apps.bard", "https://gemini.google.com/app", q("https://gemini.google.com/app?text=")),
        Ai("com.openai.chatgpt", "ChatGPT", "com.openai.chatgpt", "https://chatgpt.com/", q("https://chatgpt.com/?q=")),
        Ai("com.anthropic.claude", "Claude", "com.anthropic.claude", "https://claude.ai/new", q("https://claude.ai/new?q=")),
        Ai("com.microsoft.copilot", "Copilot", "com.microsoft.copilot", "https://copilot.microsoft.com/", q("https://copilot.microsoft.com/?q=")),
        Ai("ai.perplexity.app.android", "Perplexity", "ai.perplexity.app.android", "https://www.perplexity.ai/", q("https://www.perplexity.ai/search?q=")),
        Ai("com.deepseek.chat", "DeepSeek", "com.deepseek.chat", "https://chat.deepseek.com/"),
        Ai("ai.x.grok", "Grok", "ai.x.grok", "https://grok.com/", q("https://grok.com/?q=")),
        Ai("ai.mistral.chat", "Le Chat", "ai.mistral.chat", "https://chat.mistral.ai/chat", q("https://chat.mistral.ai/chat?q=")),
        Ai("com.moonshot.kimichat", "Kimi", "com.moonshot.kimichat", "https://www.kimi.com/"),
        Ai("web.meta.ai", "Meta AI", null, "https://www.meta.ai/", otherPackages = listOf("com.facebook.stella")),
        Ai("web.qwen", "Qwen", null, "https://chat.qwen.ai/", otherPackages = listOf("com.tongyi.intl", "ai.qwenlm.chat.android", "com.aliyun.tongyi")),
    )

    /** Batas panjang alamat web berisi prompt; lebih dari ini, beranda dibuka dan prompt ditempel dari papan klip. */
    const val MAX_PREFILL_URL = 16000

    private const val PREFS = "pena_ai"
    private const val KEY = "ai_app_package"

    /** Aplikasi menerima teks yang dibagikan (kotak pesannya bisa langsung terisi prompt). */
    fun acceptsText(context: Context, pkg: String): Boolean =
        Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg).resolveActivity(context.packageManager) != null

    /**
     * Paket aplikasi AI yang terpasang, atau null. Yang menerima teks didahulukan, tetapi aplikasi yang tidak
     * menerima teks (mis. Qwen) tetap dihitung terpasang: aplikasinya dibuka dan prompt disalin ke papan klip.
     */
    fun installedPackage(context: Context, ai: Ai): String? =
        ai.packages.firstOrNull { acceptsText(context, it) }
            ?: ai.packages.firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }

    fun isInstalled(context: Context, ai: Ai): Boolean = installedPackage(context, ai) != null

    /** Semua AI, yang terpasang lebih dulu. */
    fun all(context: Context): List<Choice> = KNOWN.map { ai ->
        val pkg = installedPackage(context, ai)
        Choice(ai, pkg != null, pkg?.let { runCatching { context.packageManager.getApplicationIcon(it) }.getOrNull() })
    }.sortedBy { !it.installed }

    fun saved(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun save(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, id).apply()
    }

    fun byId(id: String?): Ai? = KNOWN.firstOrNull { it.id == id }

    /** AI tersimpan (terpasang atau web). */
    fun current(context: Context): Ai? = byId(saved(context))

    fun label(id: String): String = byId(id)?.label ?: id

    /** Ikon resmi situs AI (favicon) untuk AI yang belum terpasang; disimpan di cache agar cukup diunduh sekali. */
    fun loadWebIcon(context: Context, ai: Ai): android.graphics.Bitmap? = runCatching {
        val dir = java.io.File(context.cacheDir, "ai_icons").apply { mkdirs() }
        val file = java.io.File(dir, ai.id.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".png")
        if (!file.exists() || file.length() == 0L) {
            val host = Uri.parse(ai.web).host ?: return@runCatching null
            val conn = java.net.URL("https://www.google.com/s2/favicons?domain=$host&sz=128").openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 5000; conn.readTimeout = 5000
            try {
                if (conn.responseCode != 200) return@runCatching null
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.isEmpty()) return@runCatching null
                file.writeBytes(bytes)
            } finally { conn.disconnect() }
        }
        android.graphics.BitmapFactory.decodeFile(file.path)
    }.getOrNull()

    /** Alamat web untuk prompt: berisi prompt bila didukung dan tidak terlalu panjang, selain itu beranda. */
    fun webUrl(ai: Ai, prompt: String): String =
        ai.webPrefill?.invoke(prompt)?.takeIf { it.length <= MAX_PREFILL_URL } ?: ai.web

    /**
     * Prompt yang ikut tersalin bersama jawaban (mis. Perplexity) dibuang. Yang dibuang hanya satu blok berurutan
     * yang sebagian besar barisnya sama dengan baris prompt (minimal 3 baris), agar judul naskah yang kebetulan
     * sama dengan topik di bawahnya tetap utuh.
     */
    fun withoutPrompt(text: String, prompt: String?): String {
        if (prompt.isNullOrBlank()) return text
        fun norm(s: String) = s.replace("**", "").replace(Regex("""\s+"""), " ").trim().lowercase()
        val promptLines = prompt.lines().map(::norm).filter { it.length >= 12 }.toSet()
        val lines = text.lines()
        val hits = lines.indices.filter { norm(lines[it]) in promptLines }
        if (hits.size < 3) return text
        var first = hits.first(); var last = hits.last()
        val filled = (first..last).count { norm(lines[it]) in promptLines || lines[it].isBlank() }
        if (filled < (last - first + 1) * 0.6) return text
        // Baris prompt yang pendek (mis. topik "Puasa" di akhir prompt) ikut dibuang, masing-masing sekali saja,
        // supaya judul naskah yang sama dengan topik tetap utuh
        val allLines = prompt.lines().map(::norm).filter { it.isNotEmpty() }.toSet()
        val removed = (first..last).map { norm(lines[it]) }.toMutableSet()
        while (last + 1 < lines.size) {
            val n = norm(lines[last + 1])
            if (n.isEmpty() || (n in allLines && removed.add(n))) last++ else break
        }
        while (first - 1 >= 0) {
            val n = norm(lines[first - 1])
            if (n.isEmpty() || (n in allLines && removed.add(n))) first-- else break
        }
        return (lines.take(first) + lines.drop(last + 1)).joinToString("\n").trim()
    }
}
