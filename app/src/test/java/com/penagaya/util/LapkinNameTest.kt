package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class LapkinNameTest {
    private fun d(y: Int, m: Int, day: Int) = Calendar.getInstance().apply { set(y, m - 1, day, 9, 0, 0) }.timeInMillis

    @Test fun namaBerkas() {
        assertEquals("Lapkin November 2026", LapkinName.of(10, 2026, emptyList()))
        assertEquals("Lapkin November 2026", LapkinName.of(null, null, listOf(d(2026, 11, 3), d(2026, 11, 28))))
        assertEquals("Lapkin Oktober - Desember 2026", LapkinName.of(null, null, listOf(d(2026, 12, 1), d(2026, 10, 5))))
        assertEquals("Lapkin Desember 2026 - Januari 2027", LapkinName.of(null, null, listOf(d(2026, 12, 30), d(2027, 1, 2))))
        assertEquals("Lapkin Desember 2026", LapkinName.of(null, null, emptyList(), now = d(2026, 12, 14)))
    }
}
