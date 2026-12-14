package com.penagaya

import com.penagaya.util.RtRw
import org.junit.Assert.assertEquals
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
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

    @Test fun avoidsConflictingSuggestions() {
        assertEquals(RtRw.Suggestion("RW 01", true), RtRw.suggest(listOf("RT 02", "RT 03", "RW 01")))
        assertEquals(RtRw.Suggestion("", true), RtRw.suggest(listOf("RT 01/RW 02", "RT 01/RW 03")))
        assertEquals("RT 02/RW 01", RtRw.suggest(listOf("RW 01", "RT 02", "RT 2")).number)
        assertEquals("", RtRw.suggest(emptyList()).number)
    }

    @Test fun readsOnlyIndonesianAdministrativeFields() {
        val data = org.json.JSONObject("""{"features":[
            {"properties":{"countrycode":"ID","locality":"RW 02","name":"Kantor RT 07"}},
            {"properties":{"countrycode":"ID","district":"RT 03"}},
            {"properties":{"countrycode":"MY","locality":"RW 03"}}
        ]}""")
        assertEquals(listOf("RW 02", "RT 03"), RtRw.photonNumbers(data))
        assertEquals(emptyList<String>(), RtRw.photonNumbers(org.json.JSONObject("""{"features":[]}""")))
    }
}
