package com.penagaya.util

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.penagaya.MainActivity
import com.penagaya.R

object ShortcutHelper {
    const val ACTION_OPEN_PUSAKA = "com.penagaya.action.OPEN_PUSAKA"
    const val EXTRA_OPEN_FEATURE = "open_feature"
    const val FEATURE_PUSAKA = "pusaka"
    const val SHARE_CATEGORY = "com.penagaya.category.SHARE_CATATAN"

    fun initShortcuts(context: Context) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_PUSAKA
                putExtra(EXTRA_OPEN_FEATURE, FEATURE_PUSAKA)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pusakaShortcut = ShortcutInfoCompat.Builder(context, "shortcut_pusaka")
                .setShortLabel(context.getString(R.string.shortcut_pusaka_short))
                .setLongLabel(context.getString(R.string.shortcut_pusaka_long))
                .setIcon(IconCompat.createWithResource(context, R.drawable.logo_pusaka))
                .setIntent(intent)
                .build()

            ShortcutManagerCompat.pushDynamicShortcut(context, pusakaShortcut)
            Logger.info("Pusaka shortcut registered successfully")
        } catch (e: Exception) {
            Logger.error("Failed to register Pusaka shortcut", e)
        }
        // Bagikan langsung: "Catatan Penagaya" ditawarkan di deretan atas menu bagikan (tidak tampil di peluncur)
        try {
            val share = ShortcutInfoCompat.Builder(context, "share_catatan")
                .setShortLabel("Catatan Penagaya")
                .setLongLabel("Catatan Penagaya")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain"))
                .setCategories(setOf(SHARE_CATEGORY))
                .setLongLived(true)
                .setExcludedFromSurfaces(ShortcutInfoCompat.SURFACE_LAUNCHER)
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(context, share)
        } catch (e: Exception) {
            Logger.error("Failed to register share shortcut", e)
        }
    }

    /** Gemini kadang membagikan tautan percakapan, bukan teks jawabannya. */
    fun isGeminiShareLink(text: String): Boolean =
        Regex("""^\s*https?://(share\.gemini\.google|gemini\.google\.com/share|g\.co/gemini/share)\S*\s*$""", RegexOption.IGNORE_CASE).matches(text)
}
