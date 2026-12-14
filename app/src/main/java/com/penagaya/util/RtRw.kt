package com.penagaya.util

import android.location.Address
import org.json.JSONObject
import java.net.URL
import android.content.Context
import android.location.Geocoder
import android.location.Location
import java.io.IOException
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

internal object RtRw {
    private const val NUMBER = """(0*[1-9][0-9]*[a-z]?)\b"""
    private val pair = Regex("""\bRT\s*/\s*RW[.:\s]*$NUMBER\s*/\s*$NUMBER""", RegexOption.IGNORE_CASE)
    private val rt = Regex("""\b(?:RT|Rukun\s+Tetangga)[.:\s-]*$NUMBER""", RegexOption.IGNORE_CASE)
    private val rw = Regex("""\b(?:RW|Rukun\s+Warga)[.:\s-]*$NUMBER""", RegexOption.IGNORE_CASE)

    fun parse(sources: List<String>): String {
        var firstRt: String? = null
        var firstRw: String? = null
        for (source in sources) {
            pair.find(source)?.let { return "RT ${it.groupValues[1]}/RW ${it.groupValues[2]}" }
            val t = rt.find(source)?.groupValues?.get(1)
            val w = rw.find(source)?.groupValues?.get(1)
            if (t != null && w != null) return "RT $t/RW $w"
            if (firstRt == null) firstRt = t
            if (firstRw == null) firstRw = w
        }
        return listOfNotNull(firstRt?.let { "RT $it" }, firstRw?.let { "RW $it" }).joinToString("/")
    }

    fun extract(address: Address): String {
        val lines = (0..address.maxAddressLineIndex).mapNotNull { address.getAddressLine(it) }
        return parse(lines + listOfNotNull(
            address.subThoroughfare, address.premises, address.featureName,
            address.subLocality, address.thoroughfare, address.locality
        ))
    }

    fun clean(value: String?): String {
        val original = value.orEmpty().trim()
        val cleaned = original.replace(pair, "").replace(rt, "").replace(rw, "")
        if (cleaned == original) return original
        return cleaned.trim(' ', ',', '/', '-').replace(Regex("""([,/-])\s*[,/-]+\s*"""), "$1 ")
    }

    fun street(address: Address): String {
        val street = clean(address.thoroughfare)
        val house = clean(address.subThoroughfare)
        return if (street.isNotBlank() && house.isNotBlank()) "$street No. $house" else street
    }

    fun format(parts: List<String>, number: String, fallback: String): String {
        val fields = parts.map(::clean).filter { it.isNotBlank() }.toMutableList()
        if (fields.isEmpty()) clean(fallback).takeIf { it.isNotBlank() }?.let { fields.add(it) }
        if (number.isNotBlank()) fields.add(if (clean(parts.firstOrNull()).isBlank()) 0 else 1, number)
        return fields.joinToString(", ")
    }

    data class Suggestion(val number: String, val conflict: Boolean)

    // Alamat sekitar hanya saran. Nomor RT yang sama di dua RW bisa berbeda wilayah.
    fun suggest(numbers: List<String>): Suggestion {
        val labels = numbers.flatMap { it.split("/") }.filter { it.isNotBlank() }
        val unique = labels.distinctBy { it.replace(Regex(" 0+"), " ").uppercase(Locale.ROOT) }
        val wards = unique.filter { it.startsWith("RW ") }
        val blocks = unique.filter { it.startsWith("RT ") }
        if (wards.size > 1) return Suggestion("", true)
        if (blocks.size > 1) return Suggestion(wards.singleOrNull().orEmpty(), true)
        return Suggestion(parse(unique), false)
    }

    private fun nearby(context: Context, lat: Double, lon: Double): List<String> {
        val addresses = try {
            Geocoder(context, Locale("id", "ID")).getFromLocation(lat, lon, 5).orEmpty()
        } catch (_: IOException) {
            return emptyList()
        }
        val distance = FloatArray(1)
        return addresses.filter {
            if (!it.hasLatitude() || !it.hasLongitude()) return@filter false
            Location.distanceBetween(lat, lon, it.latitude, it.longitude, distance)
            distance[0] <= 30f
        }.map(::extract).filter { it.isNotBlank() }
    }

    fun photonNumbers(response: JSONObject): List<String> {
        val features = response.getJSONArray("features")
        return buildList {
            for (index in 0 until features.length()) {
                val fields = features.getJSONObject(index).getJSONObject("properties")
                if (!fields.optString("countrycode").equals("ID", ignoreCase = true)) continue
                for (key in listOf("locality", "district", "neighbourhood", "suburb")) {
                    val number = parse(listOf(fields.optString(key)))
                    if (number.isNotBlank()) add(number)
                }
            }
        }
    }

    fun lookup(context: Context, lat: Double, lon: Double): Suggestion {
        val local = nearby(context, lat, lon)
        val initial = suggest(local)
        if (initial.conflict || initial.number.contains("/")) return initial
        val point = String.format(Locale.US, "lat=%.6f&lon=%.6f", lat, lon)
        val url = URL("https://photon.komoot.io/reverse?$point&radius=0.03&limit=5")
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 8000
            connection.setRequestProperty("User-Agent", "Penagaya/2.0 (https://github.com/suryaqalandar/penagaya)")
            val response = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            return suggest(local + photonNumbers(response))
        } catch (error: IOException) {
            if (local.isNotEmpty()) return initial
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
