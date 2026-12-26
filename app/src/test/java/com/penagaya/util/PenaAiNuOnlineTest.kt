package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PenaAiNuOnlineTest {
    @Test fun topikSingkatUntukPencarian() {
        assertEquals("hukum menyentuh istri batal wudu", PenaAiNuOnline.topic("hukum menyentuh istri batal wudu", "x"))
        assertEquals("bersentuhan kulit istri membatalkan wudu",
            PenaAiNuOnline.topic("", "Apakah bersentuhan kulit dengan istri membatalkan wudu? Jelaskan pendapat mazhab Syafi'i."))
        // topik berhuruf Arab tidak cocok untuk situs berbahasa Indonesia
        assertEquals("jamaah masjid menjamak shalat hujan", PenaAiNuOnline.topic("الجمع بالمطر", "Bolehkah jamaah masjid menjamak shalat karena hujan lebat?"))
    }

    @Test fun barisSumberMembukaPencarianResmi() {
        assertEquals("Baca juga di NU Online: batal wudu — https://islam.nu.or.id/search?q=batal+wudu", PenaAiNuOnline.sourceLine("batal wudu"))
        assertNull(PenaAiNuOnline.sourceLine(" "))
    }
}
