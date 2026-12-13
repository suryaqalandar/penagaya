package com.penagaya.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class GpsLocationDetails(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitude: Double = 0.0,
    val accuracy: Float = 0f,
    val dmsCoordinates: String = "",
    val ddCoordinates: String = "",
    val street: String = "",
    val rtRw: String = "",          // RT dan RW jika tersedia
    val village: String = "",       // Kelurahan / Desa
    val subDistrict: String = "",   // Kecamatan
    val city: String = "",          // Kabupaten / Kota
    val province: String = "",      // Provinsi
    val postalCode: String = "",    // Kode Pos
    val fullAddress: String = "",
    val timezone: String = "WIB",
    val timestampMillis: Long = System.currentTimeMillis(),
    val hasFix: Boolean = false,
    val isLocating: Boolean = true,
    val mapBitmap: Bitmap? = null,
    val headingDegrees: Float = 0f,
    val headingDirection: String = "" // Contoh: "295° Barat Laut (NW)"
)

class GpsLocationHelper(private val context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)
    private var sensorListener: SensorEventListener? = null

    private val _locationDetails = MutableStateFlow(GpsLocationDetails())
    val locationDetails: StateFlow<GpsLocationDetails> = _locationDetails.asStateFlow()

    private var locationCallback: LocationCallback? = null
    private var nativeGpsListener: android.location.LocationListener? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val geocodeCache = ConcurrentHashMap<String, Address>()
    private var isTracking = false

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (isTracking) return
        isTracking = true

        _locationDetails.value = _locationDetails.value.copy(isLocating = true)
        startCompassUpdates()

        // 1. Instantly fetch last known location for zero-delay display
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && !_locationDetails.value.hasFix) {
                    processLocation(loc, isFresh = false)
                }
            }
        } catch (e: SecurityException) {
            Logger.error("GpsLocationHelper: Missing location permission", e, "GPS")
        }

        // 2. Start high-frequency, high-accuracy real-time location stream (0m distance threshold for stationary precision)
        try {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                .setMinUpdateIntervalMillis(500L)
                .setMinUpdateDistanceMeters(0f)
                .setMaxUpdateDelayMillis(1000L)
                .build()

            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val lastLoc = result.lastLocation ?: return
                    processLocation(lastLoc, isFresh = true)
                }
            }

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Logger.error("GpsLocationHelper: SecurityException on requestLocationUpdates", e, "GPS")
        } catch (e: Exception) {
            Logger.error("GpsLocationHelper: Error starting location updates", e, "GPS")
        }

        // 3. Direct hardware GPS Provider companion stream for raw satellite lock
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            if (locationManager != null && locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
                nativeGpsListener = android.location.LocationListener { loc ->
                    processLocation(loc, isFresh = true)
                }
                locationManager.requestLocationUpdates(
                    android.location.LocationManager.GPS_PROVIDER,
                    500L,
                    0f,
                    nativeGpsListener!!,
                    Looper.getMainLooper()
                )
            }
        } catch (e: SecurityException) {
            Logger.error("GpsLocationHelper: Missing permission for GPS_PROVIDER", e, "GPS")
        } catch (e: Exception) {
            Logger.error("GpsLocationHelper: Error requesting GPS_PROVIDER updates", e, "GPS")
        }
    }

    fun stopLocationUpdates() {
        if (!isTracking) return
        isTracking = false
        stopCompassUpdates()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            nativeGpsListener?.let {
                locationManager?.removeUpdates(it)
                nativeGpsListener = null
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun startCompassUpdates() {
        val sm = sensorManager ?: return
        val sensor = rotationSensor ?: return
        if (sensorListener != null) return

        sensorListener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientationValues = FloatArray(3)
            private var lastUpdate = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastUpdate < 250L) return // Update ~4 kali per detik
                lastUpdate = now

                var deg = 0f
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientationValues)
                    deg = ((Math.toDegrees(orientationValues[0].toDouble()) + 360) % 360).toFloat()
                } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
                    deg = (event.values[0] + 360) % 360
                }

                val cardinal = getCardinalDirection(deg)
                val headingStr = "${deg.toInt()}° $cardinal"
                _locationDetails.value = _locationDetails.value.copy(
                    headingDegrees = deg,
                    headingDirection = headingStr
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sm.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    private fun stopCompassUpdates() {
        sensorListener?.let {
            sensorManager?.unregisterListener(it)
            sensorListener = null
        }
    }

    private fun getCardinalDirection(deg: Float): String {
        return when {
            deg in 22.5f..67.5f -> "Timur Laut (NE)"
            deg in 67.5f..112.5f -> "Timur (E)"
            deg in 112.5f..157.5f -> "Tenggara (SE)"
            deg in 157.5f..202.5f -> "Selatan (S)"
            deg in 202.5f..247.5f -> "Barat Daya (SW)"
            deg in 247.5f..292.5f -> "Barat (W)"
            deg in 292.5f..337.5f -> "Barat Laut (NW)"
            else -> "Utara (N)"
        }
    }

    private fun processLocation(loc: Location, isFresh: Boolean) {
        val current = _locationDetails.value
        val now = System.currentTimeMillis()

        // High-precision protection: If we already have a recent high-accuracy fix (<15s old),
        // reject new updates with significantly degraded accuracy (e.g. cell tower >20m when we have <10m satellite lock).
        if (current.hasFix && isFresh) {
            val isCurrentRecent = (now - current.timestampMillis) < 15_000L
            val isAccuracySignificantlyWorse = loc.accuracy > (current.accuracy * 1.8f)
            if (isCurrentRecent && isAccuracySignificantlyWorse && current.accuracy > 0f) {
                return
            }
        }

        val lat = loc.latitude
        val lon = loc.longitude
        val alt = loc.altitude
        val acc = loc.accuracy

        val dd = String.format(Locale.US, "%.6f°, %.6f°", lat, lon)
        val dms = formatDms(lat, lon)
        val tz = detectIndonesianTimezone(lon, lat)

        // Update state with coordinates immediately so UI is instantaneous
        _locationDetails.value = current.copy(
            latitude = lat,
            longitude = lon,
            altitude = alt,
            accuracy = acc,
            ddCoordinates = dd,
            dmsCoordinates = dms,
            timezone = tz,
            timestampMillis = loc.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
            hasFix = true,
            isLocating = false
        )

        // Asynchronously reverse geocode in background
        scope.launch(Dispatchers.IO) {
            val address = reverseGeocode(lat, lon)
            withContext(Dispatchers.Main) {
                if (address != null) {
                    val subThorough = address.subThoroughfare ?: ""
                    val subThoroughIsRtRw = subThorough.contains("RT", ignoreCase = true) || subThorough.contains("RW", ignoreCase = true)
                    val street = address.thoroughfare?.let {
                        if (subThorough.isNotEmpty() && !subThoroughIsRtRw) "$it No. $subThorough" else it
                    } ?: ""
                    val rtRw = extractRtRw(address)
                    val village = address.subLocality ?: ""
                    val district = address.locality?.replace("Kecamatan", "Kec.")?.trim() ?: ""
                    val city = address.subAdminArea?.replace("Kabupaten", "Kab.")?.trim() ?: ""
                    val province = address.adminArea ?: ""
                    val postal = address.postalCode ?: ""

                    val parts = mutableListOf<String>()
                    if (street.isNotEmpty()) parts.add(street)
                    if (rtRw.isNotEmpty() && !street.contains("RT", ignoreCase = true) && !village.contains("RT", ignoreCase = true)) {
                        parts.add(rtRw)
                    }
                    if (village.isNotEmpty()) parts.add(village)
                    if (district.isNotEmpty()) parts.add(district)
                    if (city.isNotEmpty()) parts.add(city)
                    if (province.isNotEmpty()) parts.add(province)
                    if (postal.isNotEmpty()) parts.add(postal)

                    val full = when {
                        parts.isNotEmpty() -> parts.joinToString(", ")
                        !address.getAddressLine(0).isNullOrBlank() -> address.getAddressLine(0)
                        else -> dd
                    }

                    // Refine timezone if province is known
                    val resolvedTz = when {
                        province.contains("Jawa", ignoreCase = true) ||
                        province.contains("Sumatera", ignoreCase = true) ||
                        province.contains("Jakarta", ignoreCase = true) ||
                        province.contains("Banten", ignoreCase = true) ||
                        province.contains("Yogyakarta", ignoreCase = true) ||
                        province.contains("Kalimantan Barat", ignoreCase = true) ||
                        province.contains("Kalimantan Tengah", ignoreCase = true) -> "WIB"
                        province.contains("Bali", ignoreCase = true) ||
                        province.contains("Nusa Tenggara", ignoreCase = true) ||
                        province.contains("Sulawesi", ignoreCase = true) ||
                        province.contains("Kalimantan Selatan", ignoreCase = true) ||
                        province.contains("Kalimantan Timur", ignoreCase = true) ||
                        province.contains("Kalimantan Utara", ignoreCase = true) -> "WITA"
                        province.contains("Maluku", ignoreCase = true) ||
                        province.contains("Papua", ignoreCase = true) -> "WIT"
                        else -> tz
                    }

                    _locationDetails.value = _locationDetails.value.copy(
                        street = street,
                        rtRw = rtRw,
                        village = village,
                        subDistrict = district,
                        city = city,
                        province = province,
                        postalCode = postal,
                        fullAddress = full,
                        timezone = resolvedTz
                    )
                } else if (_locationDetails.value.fullAddress.isEmpty()) {
                    _locationDetails.value = _locationDetails.value.copy(
                        fullAddress = dd
                    )
                }
            }

            // Asynchronously fetch or generate map thumbnail
            val mapBmp = GpsMapHelper.getMapBitmap(lat, lon, 256)
            withContext(Dispatchers.Main) {
                _locationDetails.value = _locationDetails.value.copy(mapBitmap = mapBmp)
            }
        }
    }

    private fun reverseGeocode(lat: Double, lon: Double): Address? {
        // Cache key rounded to ~3 decimal places (~110 meters) for quick cache hits
        val cacheKey = String.format(Locale.US, "%.3f,%.3f", lat, lon)
        geocodeCache[cacheKey]?.let { return it }

        return try {
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val list = geocoder.getFromLocation(lat, lon, 1)
            if (!list.isNullOrEmpty()) {
                val addr = list[0]
                geocodeCache[cacheKey] = addr
                addr
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        fun extractRtRw(address: Address): String {
            val sources = mutableListOf<String>()
            try {
                val line0 = address.getAddressLine(0)
                if (!line0.isNullOrBlank()) sources.add(line0)
            } catch (_: Exception) {}
            address.subThoroughfare?.takeIf { it.isNotBlank() }?.let { sources.add(it) }
            address.premises?.takeIf { it.isNotBlank() }?.let { sources.add(it) }
            address.featureName?.takeIf { it.isNotBlank() }?.let { sources.add(it) }
            address.subLocality?.takeIf { it.isNotBlank() }?.let { sources.add(it) }
            address.thoroughfare?.takeIf { it.isNotBlank() }?.let { sources.add(it) }

            // Pattern 1: Format "RT.01/RW.02", "RT 01 / RW 02", "RT.001/RW.002", "RT 01, RW 02", "RT 01 RW 02"
            val p1 = Regex("""\bRT[\.\s]*([0-9A-Za-z]+)\s*[/,\s\-]+\s*RW[\.\s]*([0-9A-Za-z]+)\b""", RegexOption.IGNORE_CASE)
            for (src in sources) {
                val m = p1.find(src)
                if (m != null) {
                    val rt = m.groupValues[1]
                    val rw = m.groupValues[2]
                    return "RT $rt/RW $rw"
                }
            }

            // Pattern 2: Format "RT/RW 01/02" atau "RT/RW: 01/02"
            val p2 = Regex("""\bRT\s*/\s*RW[\s\.:]*([0-9A-Za-z]+)\s*/\s*([0-9A-Za-z]+)\b""", RegexOption.IGNORE_CASE)
            for (src in sources) {
                val m = p2.find(src)
                if (m != null) {
                    val rt = m.groupValues[1]
                    val rw = m.groupValues[2]
                    return "RT $rt/RW $rw"
                }
            }

            // Pattern 3: Terpisah (misal hanya RT atau hanya RW di dalam string)
            var foundRt: String? = null
            var foundRw: String? = null
            val rtRegex = Regex("""\bRT[\.\s]+([0-9A-Za-z]+)\b""", RegexOption.IGNORE_CASE)
            val rwRegex = Regex("""\bRW[\.\s]+([0-9A-Za-z]+)\b""", RegexOption.IGNORE_CASE)

            for (src in sources) {
                if (foundRt == null) {
                    val m = rtRegex.find(src)
                    if (m != null) foundRt = m.groupValues[1]
                }
                if (foundRw == null) {
                    val m = rwRegex.find(src)
                    if (m != null) foundRw = m.groupValues[1]
                }
            }

            return when {
                foundRt != null && foundRw != null -> "RT $foundRt/RW $foundRw"
                foundRt != null -> "RT $foundRt"
                foundRw != null -> "RW $foundRw"
                else -> ""
            }
        }

        fun formatDms(lat: Double, lon: Double): String {
            fun toDms(deg: Double, isLat: Boolean): String {
                val dir = if (isLat) {
                    if (deg >= 0) "U" else "S"
                } else {
                    if (deg >= 0) "T" else "B"
                }
                val abs = kotlin.math.abs(deg)
                val d = abs.toInt()
                val m = ((abs - d) * 60).toInt()
                val s = (abs - d - m / 60.0) * 3600
                return String.format(Locale.US, "%d°%02d'%04.1f\"%s", d, m, s, dir)
            }
            return "${toDms(lat, true)} ${toDms(lon, false)}"
        }

        fun detectIndonesianTimezone(longitude: Double, latitude: Double = 0.0): String {
            // Indonesia Timezone boundaries:
            // WIB (UTC+7): All Sumatra, All Java & Madura (~105°E - 114.6°E), West & Central Kalimantan (< 114.6°E)
            // WITA (UTC+8): Bali, NTB, NTT, South/East/North Kalimantan, All Sulawesi (114.6°E - 125.0°E)
            // WIT (UTC+9): Maluku, North Maluku, All Papua (> 125.0°E)
            if (longitude != 0.0) {
                // Java & Madura island bounding box: lat -9.0..-5.5, lon 105.0..114.6 -> Definitely WIB
                if (latitude in -9.2..-5.5 && longitude in 105.0..114.65) {
                    return "WIB"
                }
                // Sumatra island bounding box: lat -6.0..6.0, lon 95.0..106.5 -> Definitely WIB
                if (latitude in -6.0..6.0 && longitude in 95.0..106.5) {
                    return "WIB"
                }
                return when {
                    longitude < 114.6 -> "WIB"
                    longitude < 125.0 -> "WITA"
                    else -> "WIT"
                }
            }
            val offsetHours = (TimeZone.getDefault().rawOffset / 3600000.0)
            return when {
                offsetHours >= 8.5 -> "WIT"
                offsetHours >= 7.5 -> "WITA"
                offsetHours >= 6.5 -> "WIB"
                else -> TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT)
            }
        }
    }
}
