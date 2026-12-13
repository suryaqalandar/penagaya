package com.penagaya.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
    val specificityScore: Int = 0,
    val distanceKm: Double? = null   // jarak dari titik peta saat pencarian (bila diketahui)
)

object PlaceSearchHelper {

    // ── Batas pemakaian layanan gratis OpenStreetMap: maks. 1 permintaan per detik ──
    private val nominatimMutex = Mutex()
    private var lastNominatimAt = 0L
    private const val MAX_NOMINATIM_PER_SEARCH = 2
    private const val TOTAL_TIMEOUT_MS = 8000L

    private val cache = object : LinkedHashMap<String, List<PlaceSearchResult>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<PlaceSearchResult>>?) = size > 20
    }

    /**
     * Mencari lokasi untuk Ciluk Ba.
     *
     * - Koordinat atau link Google Maps yang ditempel langsung dikenali (lihat [MapLinkParser]).
     * - Hasil dari Google Geocoder, saran Google, dan OpenStreetMap digabung, diberi kategori,
     *   lalu diurutkan dengan mengutamakan tempat spesifik yang DEKAT dengan titik peta saat ini
     *   ([biasLat], [biasLng]).
     * - [onPartial] dipanggil (di thread utama) setiap kali ada sumber yang selesai, sehingga
     *   hasil pertama tampil cepat tanpa menunggu sumber yang lambat.
     */
    suspend fun searchPlaces(
        context: Context,
        rawQuery: String,
        biasLat: Double? = null,
        biasLng: Double? = null,
        onPartial: ((List<PlaceSearchResult>) -> Unit)? = null,
    ): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isBlank()) return@withContext emptyList()

        // 1. Koordinat / link peta
        if (MapLinkParser.looksLikeLocationInput(query) || MapLinkParser.isLink(query)) {
            when (val link = MapLinkParser.resolveLink(query)) {
                is MapLinkParser.LinkResult.Coords -> {
                    val c = link.coordinate
                    return@withContext listOf(coordinateResult(c, biasLat, biasLng))
                }
                is MapLinkParser.LinkResult.PlaceText -> {
                    return@withContext searchPlaces(context, link.text, biasLat, biasLng, onPartial)
                }
                null -> if (MapLinkParser.isLink(query)) return@withContext emptyList()
            }
        }

        val cacheKey = "${query.lowercase(Locale.ROOT)}|${biasLat?.let { "%.1f".format(Locale.ROOT, it) }}|${biasLng?.let { "%.1f".format(Locale.ROOT, it) }}"
        synchronized(cache) { cache[cacheKey] }?.let { return@withContext it }

        val collected = mutableListOf<PlaceSearchResult>()
        val emitLock = Mutex()
        suspend fun add(items: List<PlaceSearchResult>) {
            if (items.isEmpty()) return
            emitLock.withLock {
                collected.addAll(items)
                val ranked = deduplicateAndRank(collected.toList(), query, biasLat, biasLng)
                onPartial?.let { cb -> withContext(Dispatchers.Main) { cb(ranked) } }
            }
        }
        fun geocode(q: String, max: Int) = searchWithGeocoder(context, q, max, biasLat, biasLng)

        // Geocoder & jaringan tidak bisa dibatalkan di tengah jalan, jadi tugas dijalankan di
        // scope terpisah dan hasil diambil seadanya saat batas waktu habis.
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val upper = query.uppercase(Locale.ROOT)
        val base = query.replace(Regex("(?i)\\b(kua|kemenag|man|mtsn|min|masjid|kantor|kecamatan|kec)\\b"), "")
            .replace(Regex("\\s+"), " ").trim()
        val expanded: List<String> = buildList {
            if (base.isNotBlank()) when {
                Regex("\\bKUA\\b").containsMatchIn(upper) -> { add("Kantor Urusan Agama $base"); add("KUA Kecamatan $base") }
                Regex("\\bKEMENAG\\b").containsMatchIn(upper) -> { add("Kantor Kementerian Agama $base"); add("Kemenag Kabupaten $base") }
                Regex("\\bMAN\\b").containsMatchIn(upper) -> add("Madrasah Aliyah Negeri $base")
                Regex("\\bMTSN\\b").containsMatchIn(upper) -> add("Madrasah Tsanawiyah Negeri $base")
                Regex("\\bMIN\\b").containsMatchIn(upper) -> add("Madrasah Ibtidaiyah Negeri $base")
                Regex("\\bMASJID\\b").containsMatchIn(upper) -> { add("Masjid Agung $base"); add("Masjid Besar $base") }
            }
        }

        val jobs = listOf(
            scope.async { add(geocode(query, 10)) },
            scope.async {
                val suggestions = fetchGoogleSuggestions(query)
                    .filterNot { it.equals(query, ignoreCase = true) }
                    .take(5)
                suggestions.map { sug -> scope.async { add(geocode(sug, 3)) } }.awaitAll()
            },
            scope.async { expanded.map { q -> scope.async { add(geocode(q, 4)) } }.awaitAll() },
            scope.async {
                // OpenStreetMap: maksimal 2 permintaan, berurutan (dibatasi 1/detik).
                val osmQueries = (listOf(query) + expanded).distinct().take(MAX_NOMINATIM_PER_SEARCH)
                for (q in osmQueries) add(fetchNominatim(q, 6, biasLat, biasLng))
            },
        )
        try {
            withTimeoutOrNull(TOTAL_TIMEOUT_MS) { jobs.awaitAll() }
        } finally {
            // Hentikan sisa tugas (juga bila pencarian ini dibatalkan oleh pencarian baru),
            // supaya hasil lama tidak menimpa hasil pencarian berikutnya.
            scope.cancel()
        }

        val result = emitLock.withLock { deduplicateAndRank(collected.toList(), query, biasLat, biasLng) }
        if (result.isNotEmpty()) synchronized(cache) { cache[cacheKey] = result }
        result
    }

    private fun coordinateResult(c: MapLinkParser.Coordinate, biasLat: Double?, biasLng: Double?): PlaceSearchResult {
        val coordText = "%.6f, %.6f".format(Locale.ROOT, c.latitude, c.longitude)
        return PlaceSearchResult(
            title = c.placeName ?: "Titik koordinat",
            subtitle = coordText,
            latitude = c.latitude,
            longitude = c.longitude,
            category = "Koordinat",
            source = SOURCE_COORDINATE,
            specificityScore = 100,
            distanceKm = distanceKm(biasLat, biasLng, c.latitude, c.longitude),
        )
    }

    const val SOURCE_COORDINATE = "Koordinat"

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

    private fun searchWithGeocoder(
        context: Context,
        query: String,
        maxResults: Int,
        biasLat: Double? = null,
        biasLng: Double? = null,
    ): List<PlaceSearchResult> {
        return try {
            if (!Geocoder.isPresent()) return emptyList()
            val geocoder = Geocoder(context, Locale("id", "ID"))

            // Cari dulu di sekitar titik peta (±0,7° ≈ 75 km), lalu seluruh Indonesia
            // (lat: -11.0..6.0, lon: 95.0..141.0) agar tempat bernama sama di daerah lain tetap muncul.
            @Suppress("DEPRECATION")
            fun inBox(s: Double, w: Double, n: Double, e: Double): List<Address> =
                try { geocoder.getFromLocationName(query, maxResults, s, w, n, e).orEmpty() } catch (_: Exception) { emptyList() }
            val nearby = if (biasLat != null && biasLng != null) {
                inBox(biasLat - 0.7, biasLng - 0.7, biasLat + 0.7, biasLng + 0.7)
            } else emptyList()
            val national = inBox(-11.0, 95.0, 6.0, 141.0).ifEmpty {
                @Suppress("DEPRECATION")
                try { geocoder.getFromLocationName(query, maxResults).orEmpty() } catch (_: Exception) { emptyList() }
            }
            val addresses: List<Address> = nearby + national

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
                    specificityScore = score,
                    distanceKm = distanceKm(biasLat, biasLng, lat, lon)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchNominatim(
        query: String,
        maxResults: Int,
        biasLat: Double? = null,
        biasLng: Double? = null,
    ): List<PlaceSearchResult> {
        // Patuhi kebijakan Nominatim: jeda minimal 1,1 detik antar permintaan dari aplikasi ini.
        nominatimMutex.withLock {
            val wait = 1100L - (System.currentTimeMillis() - lastNominatimAt)
            if (wait > 0) delay(wait)
            lastNominatimAt = System.currentTimeMillis()
        }
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            // viewbox = sekitar titik peta (bukan pembatas), agar hasil terdekat didahulukan.
            val viewbox = if (biasLat != null && biasLng != null) {
                "&viewbox=%.4f,%.4f,%.4f,%.4f".format(Locale.ROOT, biasLng - 0.7, biasLat + 0.7, biasLng + 0.7, biasLat - 0.7)
            } else ""
            val urlStr = "https://nominatim.openstreetmap.org/search?format=json&q=$encoded&addressdetails=1&limit=$maxResults&countrycodes=id&accept-language=id$viewbox"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "Penagaya/2.0 (Android; +https://github.com/suryaqalandar/penagaya)")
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

                    // optString() mengembalikan "" (bukan null) untuk kunci yang tidak ada,
                    // jadi ambil kunci pertama yang benar-benar berisi.
                    fun pick(vararg keys: String): String =
                        keys.firstNotNullOfOrNull { k -> addrObj?.optString(k)?.trim()?.takeIf { it.isNotBlank() } }.orEmpty()

                    val rawName = obj.optString("name").trim()
                    val road = pick("road", "pedestrian", "footway")
                    val houseNumber = pick("house_number")
                    val suburb = pick("village", "suburb", "hamlet", "neighbourhood", "quarter")
                    val municipality = pick("municipality", "city_district", "subdistrict", "town", "district")
                    val city = pick("regency", "county", "city")
                    val state = pick("state")
                    val postcode = pick("postcode")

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
                            specificityScore = score,
                            distanceKm = distanceKm(biasLat, biasLng, lat, lon)
                        )
                    )
                }
                results
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun wordRegex(vararg words: String) =
        Regex("""(?<![\p{L}\p{N}])(?:${words.joinToString("|")})(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

    private val kuaRx = wordRegex("kua", "kantor urusan agama")
    private val kemenagRx = wordRegex("kemenag", "kementerian agama", "kementrian agama")
    private val officeRx = wordRegex(
        "kantor", "dinas", "pemkab", "pemkot", "pemda", "pemerintah", "bupati", "walikota", "wali kota",
        "balai", "camat", "polsek", "polres", "polda", "koramil", "kodim", "lapas", "rutan", "pengadilan",
        "kejaksaan", "dprd", "setda", "bappeda", "kelurahan kantor", "balai desa", "kantor desa"
    )
    private val worshipRx = wordRegex("masjid", "musholla", "mushola", "mushalla", "musala", "surau", "langgar", "gereja", "vihara", "klenteng", "pura")
    private val eduRx = wordRegex(
        "madrasah", "man", "mtsn", "mts", "min", "sekolah", "sd", "sdn", "smp", "smpn", "sma", "sman", "smk", "smkn",
        "pesantren", "ponpes", "pondok pesantren", "universitas", "institut", "stai", "iain", "uin", "politeknik", "tk", "ra"
    )
    private val healthRx = wordRegex("puskesmas", "rumah sakit", "rs", "rsud", "rsu", "klinik", "posyandu", "apotek", "apotik")
    private val roadRx = Regex("""^(jl\.?|jln\.?|jalan|gang|gg\.?)(\s|$)""", RegexOption.IGNORE_CASE)
    private val villageRx = wordRegex("desa", "kelurahan", "dusun", "dukuh")
    private val districtRx = Regex("""^(kecamatan|kec\.)\s""", RegexOption.IGNORE_CASE)

    /**
     * Mendeteksi kategori tempat dan skor spesifisitas.
     * Kategori ditentukan dari NAMA tempat (bukan alamatnya) dengan pencocokan kata utuh,
     * agar "Kuala" tidak dianggap KUA, "Kecamatan" tidak dianggap kantor camat, dan
     * "Jl. Masjid" di alamat tidak membuat sebuah rumah dianggap tempat ibadah.
     */
    internal fun detectCategoryAndScore(
        title: String,
        subtitle: String,
        objClass: String,
        objType: String
    ): Pair<String, Int> {
        val t = title.trim()
        return when {
            kuaRx.containsMatchIn(t) -> Pair("KUA / Instansi", 85)
            kemenagRx.containsMatchIn(t) -> Pair("Kantor Kemenag", 80)
            objType == "place_of_worship" || worshipRx.containsMatchIn(t) -> Pair("Tempat Ibadah", 70)
            objType in setOf("school", "college", "university", "kindergarten") || eduRx.containsMatchIn(t) -> Pair("Pendidikan", 65)
            objType in setOf("hospital", "clinic", "doctors", "pharmacy") || healthRx.containsMatchIn(t) -> Pair("Kesehatan", 65)
            objClass == "office" || objType in setOf("government", "townhall", "police", "courthouse", "prison") ||
                officeRx.containsMatchIn(t) -> Pair("Kantor / Instansi", 75)
            objClass == "highway" || roadRx.containsMatchIn(t) ||
                Regex("""no\.\s*\d+""", RegexOption.IGNORE_CASE).containsMatchIn(t) -> Pair("Alamat Jalan", 50)
            objType in setOf("village", "suburb", "hamlet", "neighbourhood", "quarter") || villageRx.containsMatchIn(t) ->
                Pair("Kelurahan / Desa", 30)
            objType in setOf("municipality", "town", "subdistrict", "city_district") || districtRx.containsMatchIn(t) ->
                Pair("Kecamatan", 15)
            objClass == "boundary" || objType == "administrative" ||
                Regex("""^(kabupaten|kab\.|kota|provinsi)\s""", RegexOption.IGNORE_CASE).containsMatchIn(t) ->
                Pair("Wilayah Kota/Kab", -20)
            objClass == "amenity" || objClass == "building" || objClass == "shop" || objClass == "tourism" -> Pair("Lokasi", 40)
            else -> Pair("Lokasi", 20)
        }
    }

    /**
     * Deduplikasi (radius 40 m, atau 200 m bila namanya sama) lalu urutkan berdasarkan
     * kecocokan kata kunci, spesifisitas tempat, dan JARAK dari titik peta.
     */
    internal fun deduplicateAndRank(
        candidates: List<PlaceSearchResult>,
        query: String,
        biasLat: Double? = null,
        biasLng: Double? = null,
    ): List<PlaceSearchResult> {
        val unique = mutableListOf<PlaceSearchResult>()
        val queryKeywords = query.lowercase(Locale.ROOT)
            .split(Regex("""[^\p{L}\p{N}]+"""))
            .filter { it.length > 2 && it !in setOf("kua", "kec", "kab", "kota", "jalan", "desa") }

        for (cand0 in candidates) {
            val cand = if (cand0.distanceKm == null) cand0.copy(distanceKm = distanceKm(biasLat, biasLng, cand0.latitude, cand0.longitude)) else cand0
            val existingIdx = unique.indexOfFirst { u ->
                val dist = distanceBetween(u.latitude, u.longitude, cand.latitude, cand.longitude)
                val sameName = u.title.equals(cand.title, ignoreCase = true) ||
                        u.title.contains(cand.title, ignoreCase = true) ||
                        cand.title.contains(u.title, ignoreCase = true)
                (dist < 40.0 && (sameName || u.category == cand.category)) || (dist < 200.0 && sameName)
            }
            if (existingIdx < 0) {
                unique.add(cand)
            } else {
                val existing = unique[existingIdx]
                if (cand.specificityScore > existing.specificityScore ||
                    (cand.specificityScore == existing.specificityScore && cand.subtitle.length > existing.subtitle.length)) {
                    unique[existingIdx] = cand
                }
            }
        }

        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        return unique.sortedByDescending { r -> rankScore(r, cleanQuery, queryKeywords) }
    }

    private fun rankScore(r: PlaceSearchResult, cleanQuery: String, queryKeywords: List<String>): Int {
        var score = r.specificityScore
        val fullText = "${r.title} ${r.subtitle}".lowercase(Locale.ROOT)
        val titleLower = r.title.lowercase(Locale.ROOT)

        if (titleLower == cleanQuery) score += 60
        else if (titleLower.startsWith(cleanQuery)) score += 35
        else if (titleLower.contains(cleanQuery)) score += 25

        var matched = 0
        for (kw in queryKeywords) {
            if (titleLower.contains(kw)) { score += 20; matched++ }
            else if (fullText.contains(kw)) { score += 10; matched++ }
        }
        // Hasil yang sama sekali tidak memuat kata kunci pencarian diturunkan.
        if (queryKeywords.isNotEmpty() && matched == 0) score -= 40

        if (r.roadAddress.isNotBlank()) score += 15
        if (r.category == "Wilayah Kota/Kab") score -= 35

        // Kedekatan dengan titik peta: tempat bernama sama di kota lain turun ke bawah.
        r.distanceKm?.let { d ->
            score += when {
                d < 3 -> 45
                d < 15 -> 35
                d < 40 -> 25
                d < 100 -> 10
                d < 300 -> 0
                d < 800 -> -25
                else -> -45
            }
        }
        return score
    }

    private fun distanceKm(lat1: Double?, lon1: Double?, lat2: Double, lon2: Double): Double? =
        if (lat1 == null || lon1 == null) null else distanceBetween(lat1, lon1, lat2, lon2) / 1000.0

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
