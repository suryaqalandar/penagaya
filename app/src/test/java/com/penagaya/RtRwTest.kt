package com.penagaya

import com.penagaya.util.RtRw
import org.junit.Assert.assertEquals
import org.junit.Test

class RtRwTest {
    @Test fun readsLabelledNumbersOnly() {
        assertEquals("RT 003/RW 02", RtRw.parse(listOf("RT.003/RW.02")))
        assertEquals("RT 01/RW 04", RtRw.parse(listOf("RT/RW: 01/04")))
        assertEquals("RT 01/RW 2", RtRw.parse(listOf("RT01", "RW: 2")))
        assertEquals("RW 09", RtRw.parse(listOf("Rukun Warga 09")))
        assertEquals("", RtRw.parse(listOf("Jl. Kartini 03/02", "RT Utara", "RW 000")))
    }

    @Test fun keepsStreetAndReplacesOldNumber() {
        assertEquals("Jl. Kartini, RT 03/RW 02, Ngantru",
            RtRw.format(listOf("Jl. Kartini RT.01/RW.01", "Ngantru"), "RT 03/RW 02", ""))
        assertEquals("RW 04, Ngantru", RtRw.format(listOf("", "Ngantru"), "RW 04", ""))
    }

    @Test fun rejectsOverlappingAreasWithConflictingNumbers() {
        assertEquals("", RtRw.fromAreas(listOf("RT 02", "RT 03", "RW 01")))
        assertEquals("RT 02/RW 01", RtRw.fromAreas(listOf("RW 01", "RT 02", "RT 2")))
        assertEquals("", RtRw.fromAreas(listOf("Dusun 2", "03")))
    }
}
