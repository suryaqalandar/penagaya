package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime
import java.time.ZoneId

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaAiUsageTest {
    private val ctx get() = org.robolectric.RuntimeEnvironment.getApplication()

    @Test fun kuotaGeminiDiulangTengahMalamPasifik() {
        // 15 Des 2026 14.00 WIB = 14 Des 23.00 PST → diulang 15 Des 00.00 PST = 15.00 WIB
        val now = ZonedDateTime.of(2026, 12, 15, 14, 0, 0, 0, ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()
        val reset = PenaAiUsage.nextReset(PenaAi.Provider.GEMINI, now)
        assertEquals(ZonedDateTime.of(2026, 12, 15, 15, 0, 0, 0, ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli(), reset)
        assertEquals("2026-12-14", PenaAiUsage.dayKey(PenaAi.Provider.GEMINI, now))
    }

    @Test fun catatDanStatus() {
        val p = PenaAi.Provider.CLAUDE
        PenaAiUsage.record(ctx, p, 1200)
        PenaAiUsage.record(ctx, p, 300)
        val s = PenaAiUsage.get(ctx, p)
        assertEquals(2, s.requests); assertEquals(1500L, s.tokens); assertEquals(PenaAiUsage.State.OK, s.state)
        PenaAiUsage.block(ctx, p, PenaAiUsage.State.EMPTY)
        assertEquals(PenaAiUsage.State.EMPTY, PenaAiUsage.get(ctx, p).state)
        val t0 = System.currentTimeMillis()
        PenaAiUsage.block(ctx, p, PenaAiUsage.State.PER_MINUTE, t0)
        assertEquals(PenaAiUsage.State.PER_MINUTE, PenaAiUsage.get(ctx, p, t0 + 10_000).state)
        assertEquals(PenaAiUsage.State.OK, PenaAiUsage.get(ctx, p, t0 + 61_000).state)
        PenaAiUsage.record(ctx, p, 10)
        assertEquals(PenaAiUsage.State.OK, PenaAiUsage.get(ctx, p).state)
    }

    @Test fun formatToken() {
        assertEquals("850", PenaAiUsage.formatTokens(850))
        assertEquals("48,3 rb", PenaAiUsage.formatTokens(48_300))
        assertEquals("2 rb", PenaAiUsage.formatTokens(2_000))
        assertTrue(PenaAiUsage.formatTokens(1_250_000).endsWith("jt"))
        assertEquals(3200L, PenaAi.usageTokens("""{"usageMetadata":{"promptTokenCount":3000,"totalTokenCount":3200}}"""))
    }

    @Test fun pemakaianTiapKunciTerpisah() {
        val p = PenaAi.Provider.GEMINI
        PenaAiUsage.record(ctx, p, 100, key = "AIzaKunciSatu123456")
        PenaAiUsage.block(ctx, p, PenaAiUsage.State.DAILY, key = "AIzaKunciSatu123456")
        PenaAiUsage.record(ctx, p, 50, key = "AIzaKunciDua1234567")
        assertEquals(PenaAiUsage.State.DAILY, PenaAiUsage.get(ctx, p, key = "AIzaKunciSatu123456").state)
        assertEquals(PenaAiUsage.State.OK, PenaAiUsage.get(ctx, p, key = "AIzaKunciDua1234567").state)
        assertEquals(50L, PenaAiUsage.get(ctx, p, key = "AIzaKunciDua1234567").tokens)
        assertTrue(PenaAiUsage.isBlocked(ctx, p, "AIzaKunciSatu123456"))
        // kunci yang limit dipakai paling akhir
        val order = PenaAi.usableOrder(ctx, PenaAi.Keys(gemini = "AIzaKunciSatu123456\nAIzaKunciDua1234567"))
        assertEquals("AIzaKunciDua1234567", order.first().second)
    }
}
