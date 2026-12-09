package com.example.aranya.data.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.aranya.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface LocationRepository {
    val locationState: StateFlow<LocationState>
    fun hasLocationPermission(): Boolean
    fun isGpsProviderEnabled(): Boolean
    fun startTracking()
    fun stopTracking()
    fun refreshLocation()
    fun onPermissionResult(granted: Boolean)
}

class AndroidLocationRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : LocationRepository {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var isTracking = false
    private var stalenessJob: Job? = null

    private val _locationState = MutableStateFlow(buildInitialState())
    override val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location, isLiveGps = location.provider == LocationManager.GPS_PROVIDER)
        }

        override fun onProviderEnabled(provider: String) {
            if (isTracking) startTracking()
        }

        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) {
                transitionToGpsDisabled()
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    override fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    override fun isGpsProviderEnabled(): Boolean {
        return runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    override fun onPermissionResult(granted: Boolean) {
        settingsRepository.toggleLocationPermission(granted && hasLocationPermission())
        if (granted && hasLocationPermission()) {
            startTracking()
        } else {
            val cached = readCachedLastKnown()
            _locationState.value = if (cached != null) {
                cached.copy(
                    status = LocationFixStatus.PERMISSION_DENIED,
                    statusMessage = "Location permission denied. Showing cached position."
                )
            } else {
                LocationState(
                    status = LocationFixStatus.PERMISSION_DENIED,
                    statusMessage = "Location permission required to acquire GPS coordinates."
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun startTracking() {
        val permitted = hasLocationPermission()
        settingsRepository.toggleLocationPermission(permitted)
        if (!permitted) {
            val cached = readCachedLastKnown()
            _locationState.value = cached?.copy(
                status = LocationFixStatus.PERMISSION_DENIED,
                statusMessage = "Location permission unavailable. Grant GPS permission to see live coordinates."
            ) ?: LocationState(
                status = LocationFixStatus.PERMISSION_DENIED,
                statusMessage = "Location permission unavailable."
            )
            return
        }

        val gpsEnabled = isGpsProviderEnabled()
        val lastKnownSystem = readBestSystemLastKnown()
        if (lastKnownSystem != null) {
            persistLastKnown(lastKnownSystem)
        }
        val fallback = lastKnownSystem?.toLocationState(LocationFixStatus.LAST_KNOWN) ?: readCachedLastKnown()

        if (!gpsEnabled) {
            _locationState.value = fallback?.copy(
                status = LocationFixStatus.GPS_DISABLED,
                statusMessage = "GPS is disabled. Showing last known location — turn on device GPS for live satellite fix."
            ) ?: LocationState(
                status = LocationFixStatus.GPS_DISABLED,
                statusMessage = "GPS is disabled on this device. Enable Location services for satellite positioning."
            )
            return
        }

        isTracking = true
        _locationState.value = fallback?.copy(
            status = LocationFixStatus.LAST_KNOWN,
            statusMessage = "Acquiring live GPS satellite fix… showing last known position"
        ) ?: LocationState(
            status = LocationFixStatus.ACQUIRING,
            statusMessage = "Acquiring GPS satellite signal (works offline)…"
        )

        runCatching {
            locationManager.removeUpdates(gpsListener)
        }
        runCatching {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                2_000L,
                2f,
                gpsListener,
                Looper.getMainLooper()
            )
        }
        // Passive listener for fused only on API 31+; tagged separately
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (locationManager.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                    locationManager.requestLocationUpdates(
                        LocationManager.FUSED_PROVIDER,
                        4_000L,
                        5f,
                        gpsListener,
                        Looper.getMainLooper()
                    )
                }
            }
        }
        startStalenessMonitor()
    }

    override fun stopTracking() {
        isTracking = false
        stalenessJob?.cancel()
        runCatching {
            locationManager.removeUpdates(gpsListener)
        }
    }

    @SuppressLint("MissingPermission")
    override fun refreshLocation() {
        if (!hasLocationPermission()) {
            onPermissionResult(false)
            return
        }
        if (!isGpsProviderEnabled()) {
            transitionToGpsDisabled()
            return
        }
        startTracking()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                locationManager.getCurrentLocation(
                    LocationManager.GPS_PROVIDER,
                    null,
                    context.mainExecutor
                ) { location ->
                    if (location != null) {
                        handleNewLocation(location, isLiveGps = true)
                    }
                }
            }
        }
    }

    private fun handleNewLocation(location: Location, isLiveGps: Boolean) {
        persistLastKnown(location)
        val status = if (isLiveGps) LocationFixStatus.LIVE_GPS else LocationFixStatus.LAST_KNOWN
        val providerLabel = when {
            location.provider == LocationManager.GPS_PROVIDER -> "GPS / GNSS (Offline capable)"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                location.provider == LocationManager.FUSED_PROVIDER -> "Device Location"
            else -> "Network / Last known"
        }
        _locationState.value = LocationState(
            status = status,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            bearingDegrees = if (location.hasBearing()) location.bearing else null,
            speedMps = if (location.hasSpeed()) location.speed else null,
            timestampMs = location.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            providerLabel = providerLabel,
            statusMessage = if (isLiveGps) {
                val acc = if (location.hasAccuracy()) "±${location.accuracy.toInt()} m" else "Active fix"
                "Live GPS fix · $acc"
            } else {
                "Estimated position (waiting for GNSS lock)"
            }
        )
    }

    private fun transitionToGpsDisabled() {
        val current = _locationState.value
        val fallback = if (current.hasCoordinates) current else readCachedLastKnown()
        _locationState.value = fallback?.copy(
            status = LocationFixStatus.GPS_DISABLED,
            statusMessage = "GPS is turned off. Showing last known location."
        ) ?: LocationState(
            status = LocationFixStatus.GPS_DISABLED,
            statusMessage = "GPS is disabled. Enable device Location for offline satellite positioning."
        )
    }

    private fun startStalenessMonitor() {
        stalenessJob?.cancel()
        stalenessJob = scope.launch {
            while (isTracking) {
                delay(10_000L)
                val current = _locationState.value
                val fixTime = current.timestampMs
                if (current.status == LocationFixStatus.LIVE_GPS &&
                    fixTime != null &&
                    System.currentTimeMillis() - fixTime > LIVE_FIX_STALE_MS
                ) {
                    _locationState.value = current.copy(
                        status = LocationFixStatus.LAST_KNOWN,
                        statusMessage = "Signal interrupted — showing last known GPS location"
                    )
                } else if (!isGpsProviderEnabled() && current.status != LocationFixStatus.GPS_DISABLED) {
                    transitionToGpsDisabled()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readBestSystemLastKnown(): Location? {
        if (!hasLocationPermission()) return null
        val gps = runCatching {
            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull()
        val net = runCatching {
            locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
        return when {
            gps != null && net != null -> if (gps.time >= net.time) gps else net
            gps != null -> gps
            else -> net
        }
    }

    private fun buildInitialState(): LocationState {
        val cached = readCachedLastKnown()
        return when {
            !hasLocationPermission() -> cached?.copy(
                status = LocationFixStatus.PERMISSION_DENIED,
                statusMessage = "Location permission needed for live GPS."
            ) ?: LocationState(
                status = LocationFixStatus.PERMISSION_DENIED,
                statusMessage = "Location permission needed for live GPS."
            )
            !isGpsProviderEnabled() -> cached?.copy(
                status = LocationFixStatus.GPS_DISABLED,
                statusMessage = "GPS is off. Showing last known position."
            ) ?: LocationState(
                status = LocationFixStatus.GPS_DISABLED,
                statusMessage = "GPS is off. Turn on Location to acquire fix."
            )
            cached != null -> cached.copy(
                status = LocationFixStatus.LAST_KNOWN,
                statusMessage = "Last known position loaded · Tap recenter for live GPS"
            )
            else -> LocationState(
                status = LocationFixStatus.ACQUIRING,
                statusMessage = "Ready to acquire satellite fix"
            )
        }
    }

    private fun persistLastKnown(location: Location) {
        prefs.edit {
            putFloat(KEY_LAT, location.latitude.toFloat())
            putFloat(KEY_LON, location.longitude.toFloat())
            putDoubleString(KEY_LAT_STR, location.latitude)
            putDoubleString(KEY_LON_STR, location.longitude)
            putFloat(KEY_ACC, if (location.hasAccuracy()) location.accuracy else -1f)
            putString(KEY_ALT_STR, if (location.hasAltitude()) location.altitude.toString() else null)
            putLong(KEY_TIME, location.time.takeIf { it > 0L } ?: System.currentTimeMillis())
            putString(KEY_PROVIDER, location.provider ?: "GPS")
        }
    }

    private fun SharedPreferences.Editor.putDoubleString(key: String, value: Double) {
        putString(key, value.toString())
    }

    private fun readCachedLastKnown(): LocationState? {
        val lat = prefs.getString(KEY_LAT_STR, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LON_STR, null)?.toDoubleOrNull() ?: return null
        val acc = prefs.getFloat(KEY_ACC, -1f).takeIf { it >= 0f }
        val alt = prefs.getString(KEY_ALT_STR, null)?.toDoubleOrNull()
        val time = prefs.getLong(KEY_TIME, 0L).takeIf { it > 0L }
        val provider = prefs.getString(KEY_PROVIDER, "Last known GPS") ?: "Last known GPS"
        return LocationState(
            status = LocationFixStatus.LAST_KNOWN,
            latitude = lat,
            longitude = lon,
            accuracyMeters = acc,
            altitudeMeters = alt,
            timestampMs = time,
            providerLabel = "$provider (cached)",
            statusMessage = "Last known position"
        )
    }

    private fun Location.toLocationState(status: LocationFixStatus): LocationState {
        return LocationState(
            status = status,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            altitudeMeters = if (hasAltitude()) altitude else null,
            bearingDegrees = if (hasBearing()) bearing else null,
            speedMps = if (hasSpeed()) speed else null,
            timestampMs = time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            providerLabel = provider ?: "GPS",
            statusMessage = "Last known position"
        )
    }

    private companion object {
        const val PREFS_NAME = "aranya_location_cache"
        const val KEY_LAT = "lat"
        const val KEY_LON = "lon"
        const val KEY_LAT_STR = "lat_str"
        const val KEY_LON_STR = "lon_str"
        const val KEY_ACC = "accuracy"
        const val KEY_ALT_STR = "alt_str"
        const val KEY_TIME = "timestamp_ms"
        const val KEY_PROVIDER = "provider"
        const val LIVE_FIX_STALE_MS = 35_000L
    }
}
