package com.penagaya.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PlaceSearchResult(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val category: String = "",       // e.g. "KUA", "Kantor", "Tempat Ibadah", "Pendidikan", "Alamat Jalan", "Desa", "Kecamatan"
    val roadAddress: String = "",    // Jalan dan nomor bangunan spesifik
    val source: String = "",
    val specificityScore: Int = 0
)

object PlaceSearchHelper {

    /**
     * Mencari lokasi presisi dan spesifik untuk fitur Ciluk Ba di seluruh Indonesia.
     * Menggabungkan Android Geocoder (Google), OpenStreetMap Nominatim, Google Suggest,
     * dan ekspansi varian instansi (KUA, Kemenag, Madrasah, Masjid, dll.).
     *
     * Hasil difilter dan diranking agar lokasi spesifik (POI, Kantor, Gedung, Alamat Jalan)
     * selalu diprioritaskan di atas batas administratif wilayah umum (Kabupaten/Provinsi).
     */
    suspend fun searchPlaces(context: Context, rawQuery: String): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isBlank()) return@withContext emptyList()

        coroutineScope {
            // Task 1: Fetch Google Suggestions
            val googleSuggestionsDeferred = async {
                fetchGoogleSuggestions(query)
            }

            // Task 2: Query Android Geocoder langsung dengan raw query
            val geocoderDirectDeferred = async {
                searchWithGeocoder(context, query, 12)
            }

            // Task 3: Query Nominatim langsung dengan raw query
            val nominatimDirectDeferred = async {
                fetchNominatim(query, 12)
            }

            // Await initial tasks
            val suggestions = googleSuggestionsDeferred.await()
            val geocoderDirect = geocoderDirectDeferred.await()
            val nominatimDirect = nominatimDirectDeferred.await()

            // Task 4: Geocode saran pengetikan Google teratas untuk menemukan varian lokasi di berbagai kota
            val suggestionGeocodingDeferred = suggestions.take(8).map { sug ->
                async {
                    val fromGeo = searchWithGeocoder(context, sug, 4)
                    if (fromGeo.isNotEmpty()) fromGeo
                    else fetchNominatim(sug, 4)
                }
            }

            // Task 5: Ekspansi akronim instansi spesifik (KUA, Kemenag, MAN, MTsN, Masjid, dll.)
            val acronymVariantsDeferred = async {
                val results = mutableListOf<PlaceSearchResult>()
                val upper = query.uppercase(Locale.ROOT)
                val base = query.replace(Regex("(?i)\\b(kua|kemenag|man|mtsn|min|masjid|kantor|kecamatan|kec)\\b"), "").trim()

                if (upper.contains("KUA")) {
                    if (base.isNotBlank()) {
                        results.addAll(searchWithGeocoder(context, "Kantor Urusan Agama $base", 5))
                        results.addAll(searchWithGeocoder(context, "KUA Kecamatan $base", 5))
                        results.addAll(fetchNominatim("Kantor Urusan Agama $base", 5))
                        results.addAll(fetchNominatim("KUA $base", 5))
                    }
                } else if (upper.contains("KEMENAG")) {
                    if (base.isNotBlank()) {
                        results.addAll(searchWithGeocoder(context, "Kantor Kementerian Agama $base", 5))
                        results.addAll(searchWithGeocoder(context, "Kemenag $base", 5))
                        results.addAll(fetchNominatim("Kantor Kementerian Agama $base", 5))
                    }
                } else if (upper.matches(Regex(".*\\b(MAN|MTSN|MIN)\\b.*"))) {
                    if (base.isNotBlank()) {
                        results.addAll(searchWithGeocoder(context, "Madrasah $base", 5))
                        results.addAll(fetchNominatim("Madrasah $base", 5))
                    }
                } else if (upper.contains("MASJID")) {
                    if (base.isNotBlank()) {
                        results.addAll(searchWithGeocoder(context, "Masjid Agung $base", 4))
                        results.addAll(searchWithGeocoder(context, "Masjid Besar $base", 4))
                        results.addAll(fetchNominatim("Masjid $base", 5))
                    }
                }

                // Jika query pendek seperti nama daerah saja, tambahkan pencarian kantor instansi terkait
                if (query.split(" ").size in 1..2 && !upper.contains("KUA") && !upper.contains("KEMENAG")) {
                    results.addAll(searchWithGeocoder(context, "Kecamatan $query", 3))
                }

                results
            }

            val suggestionResults = suggestionGeocodingDeferred.awaitAll().flatten()
            val acronymResults = acronymVariantsDeferred.await()

            // Gabungkan seluruh kandidat hasil pencarian
            val allCandidates = mutableListOf<PlaceSearchResult>()
            allCandidates.addAll(geocoderDirect)
            allCandidates.addAll(suggestionResults)
            allCandidates.addAll(nominatimDirect)
            allCandidates.addAll(acronymResults)

            // Deduplikasi cerdas dan perangkingan spesifisitas
            deduplicateAndRank(allCandidates, query)
        }
    }

    private fun fetchGoogleSuggestions(query: String): List<String> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr = "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded&hl=id"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                connectTimeout = 3000
                readTimeout = 3000
                doInput = true
            }
            conn.connect()
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonText)
                if (jsonArray.length() >= 2) {
                    val suggestionsArray = jsonArray.getJSONArray(1)
                    val list = mutableListOf<String>()
                    for (i in 0 until suggestionsArray.length()) {
                        val item = suggestionsArray.optString(i)
                        if (item.isNotBlank()) {
                            list.add(item)
                        }
                    }
                    list
                } else emptyList()
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchWithGeocoder(context: Context, query: String, maxResults: Int): List<PlaceSearchResult> {
        return try {
            if (!Geocoder.isPresent()) return emptyList()
            val geocoder = Geocoder(context, Locale("id", "ID"))

            // Prioritaskan bounding box wilayah Indonesia (lat: -11.0..6.0, lon: 95.0..141.0)
            val addresses: List<Address> = try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, maxResults, -11.0, 95.0, 6.0, 141.0).orEmpty()
            } catch (_: Exception) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, maxResults).orEmpty()
            }

            addresses.mapNotNull { address ->
                val lat = address.latitude
                val lon = address.longitude
                if (lat == 0.0 && lon == 0.0) return@mapNotNull null

                val subAdmin = address.subAdminArea.orEmpty().trim() // e.g. "Kabupaten Trenggalek" / "Kota Blitar"
                val locality = address.locality.orEmpty().trim()     // e.g. "Gandusari" / "Kepanjenkidul"
                val adminArea = address.adminArea.orEmpty().trim()   // e.g. "Jawa Timur"
                val feature = address.featureName.orEmpty().trim()
                val thoroughfare = address.thoroughfare.orEmpty().trim()
                val subThoroughfare = address.subThoroughfare.orEmpty().trim()
                val premises = address.premises.orEmpty().trim()
                val subLocality = address.subLocality.orEmpty().trim()
                val postalCode = address.postalCode.orEmpty().trim()

                // Bersihkan alamat lengkap bawaan Geocoder
                val rawFullAddress = address.getAddressLine(0).orEmpty()
                    .replace(Regex(",?\\s*Indonesia$", RegexOption.IGNORE_CASE), "")
                    .replace(Regex(",?\\s*ID$", RegexOption.IGNORE_CASE), "")
                    .trim()

                // Ekstrak nama jalan + nomor spesifik
                val roadWithNumber = when {
                    thoroughfare.isNotBlank() && subThoroughfare.isNotBlank() ->
                        "$thoroughfare No. $subThoroughfare"
                    thoroughfare.isNotBlank() -> thoroughfare
                    feature.isNotBlank() && feature.matches(Regex("^(Jl\\.|Jalan|Gang|Gg\\.).*", RegexOption.IGNORE_CASE)) ->
                        feature
                    else -> ""
                }

                // Tentukan Title spesifik: Utamakan nama tempat/gedung/instansi atau nama jalan bernomor
                val addressParts = rawFullAddress.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val firstPart = addressParts.firstOrNull().orEmpty()

                val title = when {
                    premises.isNotBlank() -> premises
                    firstPart.isNotBlank() &&
                            !firstPart.equals(locality, ignoreCase = true) &&
                            !firstPart.equals(subAdmin, ignoreCase = true) &&
                            !firstPart.equals(adminArea, ignoreCase = true) &&
                            !firstPart.matches(Regex("^\\d+$")) -> firstPart
                    feature.isNotBlank() &&
                            !feature.matches(Regex("^\\d+$")) &&
                            !feature.equals(locality, ignoreCase = true) &&
                            !feature.equals(subAdmin, ignoreCase = true) &&
                            !feature.equals(adminArea, ignoreCase = true) -> feature
                    roadWithNumber.isNotBlank() -> roadWithNumber
                    locality.isNotBlank() -> locality
                    else -> query
                }

                // Susun hirarki Subtitle yang sangat spesifik dan informatif
                val subtitleParts = mutableListOf<String>()

                // 1. Nama Jalan & Nomor jika belum menjadi Title
                if (roadWithNumber.isNotBlank() && !title.contains(roadWithNumber, ignoreCase = true) && !roadWithNumber.contains(title, ignoreCase = true)) {
                    subtitleParts.add(roadWithNumber)
                }

                // 2. Dusun / Kelurahan / Desa
                if (subLocality.isNotBlank() && !title.equals(subLocality, ignoreCase = true) && !subtitleParts.any { it.contains(subLocality, ignoreCase = true) }) {
                    val kelPrefix = if (subLocality.startsWith("Kel", ignoreCase = true) || subLocality.startsWith("Desa", ignoreCase = true)) "" else "Kel. "
                    subtitleParts.add("$kelPrefix$subLocality")
                }

                // 3. Kecamatan
                if (locality.isNotBlank() && !title.equals(locality, ignoreCase = true) && !subtitleParts.any { it.contains(locality, ignoreCase = true) }) {
                    val kecPrefix = if (locality.startsWith("Kec", ignoreCase = true)) "" else "Kec. "
                    subtitleParts.add("$kecPrefix$locality")
                }

                // 4. Kabupaten / Kota
                if (subAdmin.isNotBlank() && !title.equals(subAdmin, ignoreCase = true) && !subtitleParts.contains(subAdmin)) {
                    subtitleParts.add(subAdmin)
                }

                // 5. Provinsi & Kode Pos
                val provPost = buildString {
                    if (adminArea.isNotBlank() && !subtitleParts.contains(adminArea)) append(adminArea)
                    if (postalCode.isNotBlank()) {
                        if (isNotEmpty()) append(" ")
                        append(postalCode)
                    }
                }
                if (provPost.isNotBlank()) subtitleParts.add(provPost)

                val subtitle = if (subtitleParts.isNotEmpty()) {
                    subtitleParts.joinToString(", ")
                } else if (rawFullAddress.isNotBlank()) {
                    rawFullAddress
                } else {
                    subAdmin.ifBlank { adminArea }
                }

                val (category, score) = detectCategoryAndScore(title, subtitle, "", "")

                PlaceSearchResult(
                    title = title,
                    subtitle = subtitle,
                    latitude = lat,
                    longitude = lon,
                    category = category,
                    roadAddress = roadWithNumber,
                    source = "Google",
                    specificityScore = score
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchNominatim(query: String, maxResults: Int): List<PlaceSearchResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr = "https://nominatim.openstreetmap.org/search?format=json&q=$encoded&addressdetails=1&extratags=1&limit=$maxResults&countrycodes=id"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "PenagayaApp/1.0 (contact@penagaya.com)")
                connectTimeout = 4000
                readTimeout = 4000
                doInput = true
            }
            conn.connect()
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonText)
                val results = mutableListOf<PlaceSearchResult>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val lat = obj.optDouble("lat", Double.NaN)
                    val lon = obj.optDouble("lon", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val displayName = obj.optString("display_name")
                        .replace(Regex(",?\\s*Indonesia$", RegexOption.IGNORE_CASE), "")
                        .trim()
                    val addrObj = obj.optJSONObject("address")
                    val objClass = obj.optString("class")
                    val objType = obj.optString("type")

                    val rawName = obj.optString("name").trim()
                    val road = addrObj?.optString("road").orEmpty().trim()
                    val houseNumber = addrObj?.optString("house_number").orEmpty().trim()
                    val suburb = (addrObj?.optString("suburb") ?: addrObj?.optString("village") ?: addrObj?.optString("hamlet")).orEmpty().trim()
                    val municipality = (addrObj?.optString("municipality") ?: addrObj?.optString("town") ?: addrObj?.optString("subdistrict")).orEmpty().trim()
                    val city = (addrObj?.optString("city") ?: addrObj?.optString("county") ?: addrObj?.optString("regency")).orEmpty().trim()
                    val state = addrObj?.optString("state").orEmpty().trim()
                    val postcode = addrObj?.optString("postcode").orEmpty().trim()

                    val roadWithNumber = when {
                        road.isNotBlank() && houseNumber.isNotBlank() -> "$road No. $houseNumber"
                        road.isNotBlank() -> road
                        else -> ""
                    }

                    // Tentukan Title spesifik
                    val firstDisplay = displayName.substringBefore(",").trim()
                    val title = when {
                        rawName.isNotBlank() && !rawName.equals(city, ignoreCase = true) && !rawName.equals(state, ignoreCase = true) -> rawName
                        firstDisplay.isNotBlank() && !firstDisplay.equals(city, ignoreCase = true) && !firstDisplay.equals(state, ignoreCase = true) -> firstDisplay
                        roadWithNumber.isNotBlank() -> roadWithNumber
                        municipality.isNotBlank() -> "Kecamatan $municipality"
                        suburb.isNotBlank() -> suburb
                        else -> query
                    }

                    // Susun Subtitle spesifik
                    val subParts = mutableListOf<String>()
                    if (roadWithNumber.isNotBlank() && !title.contains(roadWithNumber, ignoreCase = true)) {
                        subParts.add(roadWithNumber)
                    }
                    if (suburb.isNotBlank() && !title.equals(suburb, ignoreCase = true) && !subParts.contains(suburb)) {
                        val prefix = if (suburb.startsWith("Kel", ignoreCase = true) || suburb.startsWith("Desa", ignoreCase = true)) "" else "Desa "
                        subParts.add("$prefix$suburb")
                    }
                    if (municipality.isNotBlank() && !title.contains(municipality, ignoreCase = true) && !subParts.any { it.contains(municipality, ignoreCase = true) }) {
                        val prefix = if (municipality.startsWith("Kec", ignoreCase = true)) "" else "Kec. "
                        subParts.add("$prefix$municipality")
                    }
                    if (city.isNotBlank() && !title.equals(city, ignoreCase = true) && !subParts.contains(city)) {
                        subParts.add(city)
                    }
                    val statePost = buildString {
                        if (state.isNotBlank() && !subParts.contains(state)) append(state)
                        if (postcode.isNotBlank()) {
                            if (isNotEmpty()) append(" ")
                            append(postcode)
                        }
                    }
                    if (statePost.isNotBlank()) subParts.add(statePost)

                    val subtitle = if (subParts.isNotEmpty()) {
                        subParts.joinToString(", ")
                    } else {
                        displayName
                    }

                    val (category, score) = detectCategoryAndScore(title, subtitle, objClass, objType)

                    results.add(
                        PlaceSearchResult(
                            title = title,
                            subtitle = subtitle,
                            latitude = lat,
                            longitude = lon,
                            category = category,
                            roadAddress = roadWithNumber,
                            source = "OSM",
                            specificityScore = score
                        )
                    )
                }
                results
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Mendeteksi kategori tempat dan memberikan skor spesifisitas.
     * Skor tinggi diberikan untuk POI, Kantor KUA, Gedung, Tempat Ibadah, dan Alamat Jalan,
     * sedangkan wilayah administratif umum yang luas (Kota/Kabupaten) diberikan skor rendah/penalti.
     */
    private fun detectCategoryAndScore(
        title: String,
        subtitle: String,
        objClass: String,
        objType: String
    ): Pair<String, Int> {
        val combined = "$title $subtitle $objClass $objType".lowercase(Locale.ROOT)

        return when {
            // 1. KUA / Kantor Urusan Agama (Prioritas Utama untuk aplikasi ASN Kemenag)
            combined.contains("kua") || combined.contains("kantor urusan agama") -> {
                Pair("KUA / Instansi", 85)
            }
            // 2. Kantor Kementerian Agama & Pemerintahan / Instansi
            combined.contains("kemenag") || combined.contains("kementerian agama") -> {
                Pair("Kantor Kemenag", 80)
            }
            combined.contains("kantor") || combined.contains("dinas") || combined.contains("pemerintah") ||
                    combined.contains("bupati") || combined.contains("walikota") || combined.contains("balai") ||
                    combined.contains("camat") || combined.contains("polsek") || combined.contains("koramil") ||
                    objClass == "office" || objType == "government" -> {
                Pair("Kantor / Instansi", 75)
            }
            // 3. Tempat Ibadah
            combined.contains("masjid") || combined.contains("musholla") || combined.contains("mushola") ||
                    combined.contains("gereja") || combined.contains("vihara") || combined.contains("pura") ||
                    objType == "place_of_worship" -> {
                Pair("Tempat Ibadah", 70)
            }
            // 4. Lembaga Pendidikan / Madrasah
            combined.contains("madrasah") || combined.contains("man ") || combined.contains("mtsn") ||
                    combined.contains("min ") || combined.contains("sekolah") || combined.contains("sdn") ||
                    combined.contains("smpn") || combined.contains("sman") || combined.contains("pesantren") ||
                    combined.contains("universitas") || objType == "school" || objType == "college" -> {
                Pair("Pendidikan", 65)
            }
            // 5. Fasilitas Kesehatan
            combined.contains("puskesmas") || combined.contains("rumah sakit") || combined.contains("rsud") ||
                    combined.contains("klinik") || objType == "hospital" || objType == "clinic" -> {
                Pair("Kesehatan", 65)
            }
            // 6. Alamat Jalan dan Nomor Rumah / Bangunan Spesifik
            Regex("^(jl\\.|jalan|gang|gg\\.).*", RegexOption.IGNORE_CASE).containsMatchIn(title) ||
                    Regex("no\\.\\s*\\d+", RegexOption.IGNORE_CASE).containsMatchIn("$title $subtitle") ||
                    objClass == "highway" -> {
                Pair("Alamat Jalan", 50)
            }
            // 7. Kelurahan / Desa
            combined.contains("kelurahan") || combined.contains("desa ") ||
                    objType == "village" || objType == "suburb" || objType == "hamlet" -> {
                Pair("Kelurahan / Desa", 30)
            }
            // 8. Kecamatan
            combined.contains("kecamatan") || combined.contains("kec. ") ||
                    objType == "municipality" || objType == "town" || objType == "subdistrict" -> {
                Pair("Kecamatan", 15)
            }
            // 9. Batas Administratif Wilayah / Kota Luas (Sangat Umum)
            objClass == "boundary" || objType == "administrative" ||
                    title.startsWith("Kabupaten", ignoreCase = true) || title.startsWith("Kota", ignoreCase = true) -> {
                Pair("Wilayah Kota/Kab", -20)
            }
            else -> {
                Pair("Lokasi", 20)
            }
        }
    }

    /**
     * Melakukan deduplikasi dalam radius presisi (60 meter) dan mengurutkan hasil
     * berdasarkan relevansi kata kunci + tingkat spesifisitas lokasi.
     */
    private fun deduplicateAndRank(candidates: List<PlaceSearchResult>, query: String): List<PlaceSearchResult> {
        val unique = mutableListOf<PlaceSearchResult>()
        val queryKeywords = query.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9]"))
            .filter { it.length > 2 && it != "kua" && it != "kec" && it != "kab" && it != "kota" }

        for (cand in candidates) {
            // Deduplikasi cerdas: Radius 60 meter untuk lokasi berbeda, atau 200m jika nama/title hampir identik
            val existing = unique.find { u ->
                val dist = distanceBetween(u.latitude, u.longitude, cand.latitude, cand.longitude)
                val sameName = u.title.equals(cand.title, ignoreCase = true) ||
                        u.title.contains(cand.title, ignoreCase = true) ||
                        cand.title.contains(u.title, ignoreCase = true)
                dist < 60.0 || (dist < 200.0 && sameName)
            }

            if (existing == null) {
                unique.add(cand)
            } else {
                // Pilih yang memiliki skor spesifisitas lebih tinggi atau subtitle lebih kaya informasi
                if (cand.specificityScore > existing.specificityScore ||
                    (cand.specificityScore == existing.specificityScore && cand.subtitle.length > existing.subtitle.length)) {
                    val idx = unique.indexOf(existing)
                    unique[idx] = cand
                }
            }
        }

        val cleanQuery = query.trim().lowercase(Locale.ROOT)

        // Urutkan dengan pembobotan spesifisitas tinggi
        return unique.sortedByDescending { r ->
            var score = r.specificityScore
            val fullText = "${r.title} ${r.subtitle}".lowercase(Locale.ROOT)
            val titleLower = r.title.lowercase(Locale.ROOT)

            // Bonus kecocokan Title dengan query
            if (titleLower == cleanQuery) score += 60
            else if (titleLower.startsWith(cleanQuery)) score += 35
            else if (titleLower.contains(cleanQuery)) score += 25

            // Bonus kecocokan kata kunci
            for (kw in queryKeywords) {
                if (titleLower.contains(kw)) score += 20
                else if (fullText.contains(kw)) score += 8
            }

            // Bonus jika memiliki alamat jalan dan nomor lengkap
            if (r.roadAddress.isNotBlank()) score += 25

            // Bonus jika mencantumkan Kabupaten / Kota dengan jelas di Subtitle
            if (r.subtitle.contains("Kabupaten", ignoreCase = true) || r.subtitle.contains("Kota", ignoreCase = true)) {
                score += 5
            }

            // Penalti untuk hasil yang hanya berupa nama Kabupaten/Kota tanpa jalan atau tempat spesifik
            if (r.category == "Wilayah Kota/Kab") {
                score -= 35
            }

            score
        }
    }

    private fun distanceBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Radius Bumi dalam meter
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}

