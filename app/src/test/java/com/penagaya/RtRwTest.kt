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

    @Test fun storeUsesNearestWithinRadius() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = com.penagaya.util.RtRwStore
        // Masjid A dan Masjid B berjarak ~220 m
        store.save(ctx, -8.05000, 111.71000, "RT 03/RW 05")
        store.save(ctx, -8.05200, 111.71000, "RT 01/RW 02")
        assertEquals("RT 03/RW 05", store.find(ctx, -8.05030, 111.71020)) // ~40 m dari A
        assertEquals("RT 01/RW 02", store.find(ctx, -8.05180, 111.71010)) // ~25 m dari B
        assertEquals(null, store.find(ctx, -8.06000, 111.71000))          // >1 km: tidak ada
        // Koreksi ulang di titik yang sama menggantikan nilai lama
        store.save(ctx, -8.05001, 111.71001, "RT 04/RW 05")
        assertEquals("RT 04/RW 05", store.find(ctx, -8.05000, 111.71000))
        store.remove(ctx, -8.05000, 111.71000)
        assertEquals(null, store.find(ctx, -8.05000, 111.71000))
    }

    @Test fun cadanganRtRwDigabung() {
        val store = com.penagaya.util.RtRwStore
        val P = com.penagaya.util.RtRwStore::Point
        val ada = listOf(P(-8.05, 111.71, "RT 01/RW 02", 100), P(-8.10, 111.70, "RT 05/RW 01", 300))
        val json = store.toJson(ada)
        assertEquals(ada, store.fromJson(json))
        val cadangan = listOf(
            P(-8.05001, 111.71001, "RT 03/RW 02", 200), // titik sama, lebih baru → mengganti
            P(-8.10001, 111.70001, "RT 09/RW 09", 50),  // titik sama, lebih lama → diabaikan
            P(-8.20, 111.60, "RT 07/RW 04", 150)       // titik baru → ditambahkan
        )
        val hasil = store.merge(ada, cadangan).map { it.number }.toSet()
        assertEquals(setOf("RT 03/RW 02", "RT 05/RW 01", "RT 07/RW 04"), hasil)
        assertEquals(emptyList<Any>(), store.fromJson("bukan json"))
    }
}
