package com.penagaya.util

import android.location.Address
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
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

    // Hanya batas yang memuat titik GPS dan menyebut RT/RW secara eksplisit.
    fun fromAreas(names: List<String>): String {
        val numbers = names.map { parse(listOf(it)) }.flatMap { it.split("/") }.filter { it.isNotBlank() }
        val distinct = numbers.distinctBy { it.replace(Regex(""" 0+"""), " ").uppercase(Locale.ROOT) }
        if (distinct.count { it.startsWith("RT ") } > 1 || distinct.count { it.startsWith("RW ") } > 1) return ""
        return parse(distinct)
    }

    fun lookup(lat: Double, lon: Double): String {
        val point = String.format(Locale.US, "%.6f,%.6f", lat, lon)
        val query = """[out:json][timeout:8];is_in($point);area._["boundary"="administrative"]["admin_level"~"^(9|10)$"];out tags;"""
        val connection = URL("https://overpass-api.de/api/interpreter").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 12000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("User-Agent", "Penagaya/2.0 (https://github.com/suryaqalandar/penagaya)")
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.bufferedWriter().use { it.write("data=" + URLEncoder.encode(query, "UTF-8")) }
            val response = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            check(!response.has("remark"))
            val areas = response.getJSONArray("elements")
            return fromAreas((0 until areas.length()).map { index ->
                areas.getJSONObject(index).getJSONObject("tags").optString("name")
            })
        } finally {
            connection.disconnect()
        }
    }
}
