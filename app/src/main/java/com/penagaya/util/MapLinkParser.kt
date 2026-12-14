package com.penagaya.util

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

/**
 * Mengenali koordinat yang ditempel pengguna di kolom cari peta Ciluk Ba:
 * - angka desimal: "-8.0512, 111.7123" atau "-8.0512 111.7123"
 * - format derajat Google Maps: 8°03'04.3"S 111°42'44.3"E
 * - link Google Maps panjang (…/@-8.05,111.71,17z, …!3d-8.05!4d111.71, ?q=-8.05,111.71)
 * - link geo:-8.05,111.71
 * - link pendek Bagikan (maps.app.goo.gl/…, goo.gl/maps/…), diikuti pengalihannya.
 */
object MapLinkParser {

    data class Coordinate(val latitude: Double, val longitude: Double, val placeName: String? = null)

    /** Hasil membaca link: koordinat, atau teks nama tempat bila link tidak memuat koordinat. */
    sealed class LinkResult {
        data class Coords(val coordinate: Coordinate) : LinkResult()
        data class PlaceText(val text: String) : LinkResult()
    }

    private const val NUM = """-?\d{1,3}(?:\.\d+)?"""
    private val pinRegex = Regex("""!3d(-?\d{1,2}\.\d+)!4d(-?\d{1,3}\.\d+)""")
    private val atRegex = Regex("""@(-?\d{1,2}\.\d+),(-?\d{1,3}\.\d+)""")
    private val paramRegex = Regex("""[?&](?:q|query|ll|sll|center|destination|daddr)=(?:loc:)?\s*(-?\d{1,2}\.\d+)\s*(?:,|%2C)\s*\+?(-?\d{1,3}\.\d+)""", RegexOption.IGNORE_CASE)
    private val geoRegex = Regex("""geo:(-?\d{1,2}(?:\.\d+)?),(-?\d{1,3}(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
    private val plainRegex = Regex("""^\s*\(?\s*($NUM)\s*[,;\s]\s*($NUM)\s*\)?\s*$""")
    private val dmsRegex = Regex(
        """(\d{1,2})\s*°\s*(\d{1,2})\s*['′]\s*(\d{1,2}(?:[.,]\d+)?)\s*["″]?\s*([NSUnsu])\s*,?\s*""" +
            """(\d{1,3})\s*°\s*(\d{1,2})\s*['′]\s*(\d{1,2}(?:[.,]\d+)?)\s*["″]?\s*([EWTBewtb])"""
    )
    private val placeNameRegex = Regex("""/maps/place/([^/@?]+)""")
    private val shortLinkRegex = Regex("""https?://(?:maps\.app\.goo\.gl|goo\.gl/maps|g\.co/kgs|maps\.google\.[a-z.]+/\?cid)[^\s]*""", RegexOption.IGNORE_CASE)
    private val urlRegex = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE)

    /** Koordinat dari teks/link tanpa akses internet, atau null. */
    fun parse(input: String): Coordinate? {
        val text = input.trim()
        if (text.isEmpty()) return null
        val name = placeNameRegex.find(text)?.groupValues?.get(1)?.let(::decodeName)

        // Urutan penting: pin tempat (!3d!4d) lebih akurat daripada pusat tampilan peta (@).
        pinRegex.find(text)?.let { return make(it.groupValues[1], it.groupValues[2], name) }
        paramRegex.find(text)?.let { return make(it.groupValues[1], it.groupValues[2], name) }
        atRegex.find(text)?.let { return make(it.groupValues[1], it.groupValues[2], name) }
        geoRegex.find(text)?.let { return make(it.groupValues[1], it.groupValues[2], null) }
        dmsRegex.find(text)?.let { m ->
            val g = m.groupValues
            var lat = g[1].toDouble() + g[2].toDouble() / 60 + g[3].replace(',', '.').toDouble() / 3600
            var lng = g[5].toDouble() + g[6].toDouble() / 60 + g[7].replace(',', '.').toDouble() / 3600
            if (g[4].uppercase() == "S") lat = -lat
            if (g[8].uppercase() in setOf("W", "B")) lng = -lng
            return make(lat.toString(), lng.toString(), null)
        }
        plainRegex.find(text)?.let { m ->
            // Hindari menganggap angka biasa ("12 34") sebagai koordinat: wajib ada desimal.
            if (m.groupValues[1].contains('.') && m.groupValues[2].contains('.')) {
                return make(m.groupValues[1], m.groupValues[2], null)
            }
        }
        return null
    }

    /** True bila teks berupa link (perlu dibaca lewat internet) atau koordinat. */
    fun looksLikeLocationInput(input: String): Boolean =
        parse(input) != null || shortLinkRegex.containsMatchIn(input) ||
            (urlRegex.containsMatchIn(input) && input.contains("map", ignoreCase = true))

    fun isLink(input: String): Boolean = urlRegex.containsMatchIn(input)

    /**
     * Membaca link (termasuk link pendek) lewat internet: ikuti pengalihan sampai
     * ketemu koordinat. Bila link hanya berisi nama tempat (?q=Nama+Alamat),
     * kembalikan teks itu untuk dicari biasa.
     */
    fun resolveLink(input: String): LinkResult? {
        parse(input)?.let { return LinkResult.Coords(it) }
        var url = urlRegex.find(input)?.value ?: return null
        var lastQueryText: String? = queryText(url)
        repeat(6) {
            val conn = try {
                (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
                }
            } catch (_: Exception) { return lastQueryText?.let { LinkResult.PlaceText(it) } }
            try {
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                if (code in 300..399 && !location.isNullOrBlank()) {
                    url = URL(URL(url), location).toString()
                    parse(url)?.let { return LinkResult.Coords(it) }
                    queryText(url)?.let { lastQueryText = it }
                } else {
                    // Halaman akhir: cari koordinat di isi halaman (meta/og) bila ada.
                    val body = runCatching {
                        conn.inputStream.bufferedReader().use { r -> CharArray(200_000).let { buf -> String(buf, 0, r.read(buf).coerceAtLeast(0)) } }
                    }.getOrDefault("")
                    val decoded = runCatching { URLDecoder.decode(body.replace("\\u003d", "=").replace("\\u0026", "&"), "UTF-8") }.getOrDefault(body)
                    val fromBody = pinRegex.find(decoded) ?: Regex("""center=(-?\d{1,2}\.\d+)(?:,|%2C)(-?\d{1,3}\.\d+)""").find(decoded)
                    if (fromBody != null) {
                        make(fromBody.groupValues[1], fromBody.groupValues[2], placeNameRegex.find(url)?.groupValues?.get(1)?.let(::decodeName))
                            ?.let { c -> return LinkResult.Coords(c) }
                    }
                    return lastQueryText?.let { LinkResult.PlaceText(it) }
                }
            } catch (_: Exception) {
                return lastQueryText?.let { LinkResult.PlaceText(it) }
            } finally {
                conn.disconnect()
            }
        }
        return lastQueryText?.let { LinkResult.PlaceText(it) }
    }

    /** Nama tempat dari ?q=… atau /maps/place/… pada link tanpa koordinat. */
    private fun queryText(url: String): String? {
        placeNameRegex.find(url)?.groupValues?.get(1)?.let(::decodeName)?.takeIf { it.isNotBlank() }?.let { return it }
        val q = Regex("""[?&]q=([^&]+)""").find(url)?.groupValues?.get(1) ?: return null
        return decodeName(q).takeIf { it.isNotBlank() && parse(it) == null }
    }

    private fun decodeName(raw: String): String =
        runCatching { URLDecoder.decode(raw.replace("+", " "), "UTF-8") }.getOrDefault(raw).trim()

    private fun make(latStr: String, lngStr: String, name: String?): Coordinate? {
        val lat = latStr.toDoubleOrNull() ?: return null
        val lng = lngStr.toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        if (lat == 0.0 && lng == 0.0) return null
        return Coordinate(lat, lng, name?.takeIf { it.isNotBlank() })
    }
}
