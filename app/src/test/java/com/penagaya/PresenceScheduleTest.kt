package com.penagaya

import com.penagaya.util.PresenceSchedule
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class PresenceScheduleTest {
    private fun slot(now: String, daysOff: Set<String> = emptySet()): String? {
        val instant = LocalDateTime.parse(now).atZone(PresenceSchedule.zone).toInstant()
        return PresenceSchedule.next(instant, setOf(2026)) { it.toString() in daysOff }?.toLocalDateTime()?.toString()
    }

    @Test fun morningAndEveningInJakarta() {
        assertEquals("2026-12-14T07:00", slot("2026-12-14T06:59"))
        assertEquals("2026-12-14T16:00", slot("2026-12-14T07:00"))
        assertEquals("2026-12-18T16:30", slot("2026-12-18T07:00"))
    }
    @Test fun skipsWeekendHolidaysAndCollectiveLeave() {
        assertEquals("2026-12-23T07:00", slot("2026-12-18T16:30", setOf("2026-12-21","2026-12-22")))
        assertNull(slot("2026-12-31T16:00"))
    }
}
