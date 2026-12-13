package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapLinkParserTest {

    private fun assertCoord(input: String, lat: Double, lng: Double) {
        val c = MapLinkParser.parse(input)
        assertNotNull("Tidak terbaca: $input", c)
        assertEquals(input, lat, c!!.latitude, 1e-4)
        assertEquals(input, lng, c.longitude, 1e-4)
    }

    @Test fun desimal() {
        assertCoord("-8.0512, 111.7123", -8.0512, 111.7123)
        assertCoord("-8.0512 111.7123", -8.0512, 111.7123)
        assertCoord("(-8.0512,111.7123)", -8.0512, 111.7123)
    }

    @Test fun derajatMenitDetik() {
        // 8°03'04.3"S 111°42'44.3"E
        assertCoord("8°03'04.3\"S 111°42'44.3\"E", -(8 + 3 / 60.0 + 4.3 / 3600), 111 + 42 / 60.0 + 44.3 / 3600)
    }

    @Test fun linkGoogleMaps() {
        assertCoord("https://www.google.com/maps/@-8.0512,111.7123,17z", -8.0512, 111.7123)
        // Pin tempat (!3d!4d) diutamakan daripada pusat tampilan (@)
        val place = "https://www.google.com/maps/place/KUA+Kecamatan+Gandusari/@-8.1,111.6,15z/data=!4m6!3m5!1s0x0:0x0!8m2!3d-8.1234!4d111.6543"
        assertCoord(place, -8.1234, 111.6543)
        assertEquals("KUA Kecamatan Gandusari", MapLinkParser.parse(place)!!.placeName)
        assertCoord("https://maps.google.com/?q=-8.0512,111.7123", -8.0512, 111.7123)
        assertCoord("https://www.google.com/maps/search/?api=1&query=-8.0512%2C111.7123", -8.0512, 111.7123)
        assertCoord("geo:-8.0512,111.7123?z=17", -8.0512, 111.7123)
        assertCoord("Lokasi saya: https://www.google.com/maps?q=-8.0512,111.7123 ya", -8.0512, 111.7123)
    }

    @Test fun bukanKoordinat() {
        assertNull(MapLinkParser.parse("KUA Gandusari"))
        assertNull(MapLinkParser.parse("12 34"))
        assertNull(MapLinkParser.parse("Jl. Soekarno Hatta No. 12"))
        assertNull(MapLinkParser.parse("200.5, 300.1"))
        assertTrue(MapLinkParser.looksLikeLocationInput("https://maps.app.goo.gl/AbCdEf123"))
    }
}

class PlaceSearchRankingTest {

    private fun cat(title: String, cls: String = "", type: String = "") =
        PlaceSearchHelper.detectCategoryAndScore(title, "", cls, type).first

    @Test fun kategoriKataUtuh() {
        assertEquals("KUA / Instansi", cat("KUA Kecamatan Gandusari"))
        assertEquals("KUA / Instansi", cat("Kantor Urusan Agama Kec. Trenggalek"))
        assertTrue(cat("Kuala Tungkal") != "KUA / Instansi")
        assertEquals("Kecamatan", cat("Kecamatan Gandusari"))
        assertEquals("Kantor / Instansi", cat("Kantor Camat Gandusari"))
        assertTrue(cat("Purwodadi") != "Tempat Ibadah")
        assertEquals("Tempat Ibadah", cat("Masjid Agung Trenggalek"))
        assertEquals("Pendidikan", cat("MAN 1 Trenggalek"))
        assertEquals("Alamat Jalan", cat("Jl. Soekarno Hatta No. 12"))
        assertEquals("Kantor Kemenag", cat("Kantor Kementerian Agama Kabupaten Trenggalek"))
        assertEquals("Kantor / Instansi", cat("Lapas Kelas IIB Trenggalek"))
    }

    @Test fun yangDekatDidahulukan() {
        // Titik peta di Trenggalek
        val lat = -8.05; val lng = 111.71
        val blitar = PlaceSearchResult("KUA Kecamatan Gandusari", "Kab. Blitar", -8.02, 112.33, "KUA / Instansi", specificityScore = 85, source = "Google")
        val trenggalek = PlaceSearchResult("KUA Kecamatan Gandusari", "Kab. Trenggalek", -8.13, 111.60, "KUA / Instansi", specificityScore = 85, source = "Google")
        val tarakan = PlaceSearchResult("Gang Trenggalek", "Tarakan, Kalimantan Utara", 3.30, 117.59, "Alamat Jalan", roadAddress = "Gang Trenggalek", specificityScore = 50, source = "OSM")
        val ranked = PlaceSearchHelper.deduplicateAndRank(listOf(tarakan, blitar, trenggalek), "kua gandusari", lat, lng)
        assertEquals("Kab. Trenggalek", ranked.first().subtitle)
        assertTrue(ranked.first().distanceKm!! < 20)

        val man = PlaceSearchResult("MAN 1 Trenggalek", "Kab. Trenggalek", -8.06, 111.72, "Pendidikan", specificityScore = 65)
        val ranked2 = PlaceSearchHelper.deduplicateAndRank(listOf(tarakan, man), "MAN 1 Trenggalek", lat, lng)
        assertEquals("MAN 1 Trenggalek", ranked2.first().title)
    }
}
