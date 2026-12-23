package com.penagaya.util

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

/**
 * Aplikasi AI terpasang yang bisa menerima prompt Catatan ("Aplikasi AI").
 * Pilihan pengguna disimpan dan dipakai terus sampai diganti.
 */
object AiApps {
    data class App(val packageName: String, val label: String, val icon: Drawable?)

    /** Aplikasi AI yang dikenal, berurutan seperti ditampilkan. */
    val KNOWN = listOf(
        "com.google.android.apps.bard" to "Gemini",
        "com.openai.chatgpt" to "ChatGPT",
        "com.anthropic.claude" to "Claude",
        "com.microsoft.copilot" to "Copilot",
        "com.deepseek.chat" to "DeepSeek",
        "ai.perplexity.app.android" to "Perplexity",
        "ai.x.grok" to "Grok",
        "ai.mistral.chat" to "Le Chat",
        "com.moonshot.kimichat" to "Kimi",
    )

    private const val PREFS = "pena_ai"
    private const val KEY = "ai_app_package"

    /** Aplikasi AI yang terpasang dan menerima teks yang dibagikan. */
    fun installed(context: Context): List<App> {
        val pm = context.packageManager
        return KNOWN.mapNotNull { (pkg, label) ->
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg)
            if (send.resolveActivity(pm) == null) return@mapNotNull null
            App(pkg, label, runCatching { pm.getApplicationIcon(pkg) }.getOrNull())
        }
    }

    fun saved(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun save(context: Context, packageName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, packageName).apply()
    }

    /** Aplikasi tersimpan, bila masih terpasang. */
    fun current(context: Context): App? {
        val pkg = saved(context) ?: return null
        return installed(context).firstOrNull { it.packageName == pkg }
    }

    fun label(packageName: String): String = KNOWN.firstOrNull { it.first == packageName }?.second ?: packageName
}
