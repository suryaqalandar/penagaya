package com.penagaya.util

import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Deteksi aplikasi AI terpasang dan cara prompt dikirim. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class AiAppsTest {
    // Sama seperti di aplikasi: prompt dikirim dari Activity
    private val context: android.app.Activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
    private val qwen = AiApps.byId("web.qwen")!!

    private fun install(pkg: String, acceptsText: Boolean) {
        val pm = shadowOf(context.packageManager)
        val main = ComponentName(pkg, "$pkg.Main")
        pm.addActivityIfNotPresent(main)
        pm.addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        if (acceptsText) pm.addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_SEND).apply {
            addCategory(Intent.CATEGORY_DEFAULT); addDataType("text/plain")
        })
    }

    private fun clip() = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
        .primaryClip?.getItemAt(0)?.text?.toString().orEmpty()

    @Test fun belumTerpasangDibukaDiWeb() {
        assertFalse(AiApps.isInstalled(context, qwen))
        AiHelper.askAiNote(context, "Sedekah", NoteAiMode.PENDEK, qwen)
        assertEquals(Intent.ACTION_VIEW, shadowOf(context).nextStartedActivity.action)
    }

    @Test fun terpasangTanpaMenerimaTeksTetapDibukaAplikasinya() {
        install("com.tongyi.intl", acceptsText = false)
        assertTrue(AiApps.isInstalled(context, qwen))
        assertTrue(AiApps.all(context).first { it.ai.id == qwen.id }.installed)
        AiHelper.askAiNote(context, "Sedekah", NoteAiMode.PENDEK, qwen)
        val started = shadowOf(context).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals("com.tongyi.intl", started.component?.packageName ?: started.`package`)
        assertTrue(clip().contains("Sedekah"))
    }

    @Test fun terpasangDanMenerimaTeksLangsungDikirim() {
        install("ai.qwenlm.chat.android", acceptsText = true)
        AiHelper.askAiNote(context, "Sedekah", NoteAiMode.PENDEK, qwen)
        val started = shadowOf(context).nextStartedActivity
        assertEquals(Intent.ACTION_SEND, started.action)
        assertEquals("ai.qwenlm.chat.android", started.`package`)
        assertTrue(started.getStringExtra(Intent.EXTRA_TEXT)!!.contains("Sedekah"))
    }
}
