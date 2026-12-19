package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class CapturedLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val addressLabel: String,
    val recordedAtMillis: Long,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f
)

data class LiveLocationRuntimeStatus(
    val gpsEnabled: Boolean = false,
    val networkEnabled: Boolean = false,
    val isTrackingActive: Boolean = false,
    val highFrequencyMode: Boolean = false,
    val lastFixAtMillis: Long = 0L,
    val lastProvider: String = "",
    val latestFix: CapturedLocation? = null
) {
    val anyProviderEnabled: Boolean get() = gpsEnabled || networkEnabled
}

class LiveLocationTracker(private val context: Context) {

    private val manager: LocationManager?
        get() = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _runtimeStatus = MutableStateFlow(readProviderStatus())
    val runtimeStatus: StateFlow<LiveLocationRuntimeStatus> = _runtimeStatus.asStateFlow()

    fun hasLocationPermission(): Boolean {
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

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun refreshProviderStatus() {
        val current = _runtimeStatus.value
        val fresh = readProviderStatus()
        _runtimeStatus.value = current.copy(
            gpsEnabled = fresh.gpsEnabled,
            networkEnabled = fresh.networkEnabled
        )
    }

    fun openLocationSettings() {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun readProviderStatus(): LiveLocationRuntimeStatus {
        val mgr = manager ?: return LiveLocationRuntimeStatus()
        val gps = runCatching { mgr.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val net = runCatching { mgr.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        return LiveLocationRuntimeStatus(gpsEnabled = gps, networkEnabled = net)
    }

    @SuppressLint("MissingPermission")
    fun startForegroundUpdates(
        scope: CoroutineScope,
        highFrequency: Boolean = false,
        onLocationCaptured: (CapturedLocation) -> Unit
    ): () -> Unit {
        val mgr = manager ?: return {}
        if (!hasLocationPermission()) {
            _runtimeStatus.value = readProviderStatus().copy(isTrackingActive = false)
            return {}
        }

        val minTimeMs = if (highFrequency) 2_000L else 5_000L
        val minDistanceM = if (highFrequency) 3f else 5f
        val persistDistanceM = if (highFrequency) 5f else 10f
        val persistIntervalMs = if (highFrequency) 8_000L else 20_000L

        var lastRecordedLocation: Location? = null
        var lastRecordedTime = 0L
        var lastGeocodeLocation: Location? = null
        var lastGeocodeLabel = ""
        var prevRuntimeLocation: Location? = null
        var prevRuntimeTime = 0L

        val initialStatus = readProviderStatus()
        _runtimeStatus.value = _runtimeStatus.value.copy(
            gpsEnabled = initialStatus.gpsEnabled,
            networkEnabled = initialStatus.networkEnabled,
            isTrackingActive = true,
            highFrequencyMode = highFrequency
        )

        fun computeTelemetry(loc: Location, prevLoc: Location?, prevTime: Long, now: Long): Pair<Float, Float> {
            val speed = if (loc.hasSpeed() && loc.speed >= 0f) {
                loc.speed
            } else if (prevLoc != null && prevTime > 0L) {
                val dt = ((now - prevTime) / 1000f).coerceAtLeast(0.5f)
                val dist = prevLoc.distanceTo(loc)
                if (dist >= 2f) (dist / dt).coerceAtMost(60f) else 0f
            } else {
                0f
            }

            val bearing = if (loc.hasBearing() && loc.bearing != 0f) {
                normalizeBearing(loc.bearing)
            } else if (prevLoc != null && prevLoc.distanceTo(loc) >= 3f) {
                normalizeBearing(prevLoc.bearingTo(loc))
            } else {
                0f
            }
            return speed to bearing
        }

        fun handleLocation(loc: Location, force: Boolean = false) {
            val now = System.currentTimeMillis()
            val (liveSpeed, liveBearing) = computeTelemetry(loc, prevRuntimeLocation, prevRuntimeTime, now)
            prevRuntimeLocation = loc
            prevRuntimeTime = now

            val previewLabel = if (lastGeocodeLabel.isNotBlank() &&
                lastGeocodeLocation != null &&
                lastGeocodeLocation!!.distanceTo(loc) < 35f
            ) {
                lastGeocodeLabel
            } else {
                _runtimeStatus.value.latestFix?.addressLabel?.takeIf { it.isNotBlank() }
                    ?: formatCoordsFallback(loc.latitude, loc.longitude)
            }

            val livePreview = CapturedLocation(
                latitude = loc.latitude,
                longitude = loc.longitude,
                accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 0f,
                provider = loc.provider ?: "gps",
                addressLabel = previewLabel,
                recordedAtMillis = now,
                speedMps = liveSpeed,
                bearingDeg = liveBearing
            )
            _runtimeStatus.value = _runtimeStatus.value.copy(
                lastFixAtMillis = now,
                lastProvider = livePreview.provider,
                latestFix = livePreview
            )

            val prev = lastRecordedLocation
            val distance = prev?.distanceTo(loc) ?: Float.MAX_VALUE
            val elapsed = now - lastRecordedTime
            if (!force && prev != null && distance < persistDistanceM && elapsed < persistIntervalMs) {
                return
            }

            val (recordSpeed, recordBearing) = computeTelemetry(loc, prev, lastRecordedTime, now)
            lastRecordedLocation = loc
            lastRecordedTime = now

            scope.launch {
                val shouldGeocode = lastGeocodeLabel.isBlank() ||
                    lastGeocodeLocation == null ||
                    lastGeocodeLocation!!.distanceTo(loc) >= 20f
                val label = if (shouldGeocode) {
                    resolveAddressLabel(loc.latitude, loc.longitude).also { resolved ->
                        lastGeocodeLocation = loc
                        lastGeocodeLabel = resolved
                    }
                } else {
                    lastGeocodeLabel
                }

                val captured = CapturedLocation(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 0f,
                    provider = loc.provider ?: "gps",
                    addressLabel = label,
                    recordedAtMillis = now,
                    speedMps = recordSpeed,
                    bearingDeg = recordBearing
                )
                _runtimeStatus.value = _runtimeStatus.value.copy(
                    lastFixAtMillis = now,
                    lastProvider = captured.provider,
                    latestFix = captured
                )
                onLocationCaptured(captured)
            }
        }

        val bestLastKnown = pickBestLastKnownLocation(mgr)
        if (bestLastKnown != null) {
            handleLocation(bestLastKnown, force = true)
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                handleLocation(location)
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) {
                refreshProviderStatus()
            }

            override fun onProviderDisabled(provider: String) {
                refreshProviderStatus()
            }
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        providers.forEach { provider ->
            runCatching {
                if (mgr.isProviderEnabled(provider)) {
                    mgr.requestLocationUpdates(
                        provider,
                        minTimeMs,
                        minDistanceM,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            }
        }

        return {
            runCatching { mgr.removeUpdates(listener) }
            _runtimeStatus.value = _runtimeStatus.value.copy(
                isTrackingActive = false,
                highFrequencyMode = false
            )
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun captureSingleLocationNow(): CapturedLocation? {
        if (!hasLocationPermission()) return null
        val mgr = manager ?: return null
        refreshProviderStatus()

        val preferredProvider = when {
            hasFineLocationPermission() && runCatching { mgr.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            runCatching { mgr.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            else -> null
        }

        val freshLocation: Location? = if (preferredProvider != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        mgr.getCurrentLocation(
                            preferredProvider,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { location ->
                            if (cont.isActive) cont.resume(location)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            null
        }

        val chosen = freshLocation ?: pickBestLastKnownLocation(mgr) ?: return null
        val now = System.currentTimeMillis()
        val label = resolveAddressLabel(chosen.latitude, chosen.longitude)
        val captured = CapturedLocation(
            latitude = chosen.latitude,
            longitude = chosen.longitude,
            accuracyMeters = if (chosen.hasAccuracy()) chosen.accuracy else 0f,
            provider = chosen.provider ?: preferredProvider ?: "gps",
            addressLabel = label,
            recordedAtMillis = now,
            speedMps = if (chosen.hasSpeed() && chosen.speed >= 0f) chosen.speed else 0f,
            bearingDeg = if (chosen.hasBearing()) normalizeBearing(chosen.bearing) else 0f
        )
        _runtimeStatus.value = _runtimeStatus.value.copy(
            lastFixAtMillis = now,
            lastProvider = captured.provider,
            latestFix = captured
        )
        return captured
    }

    @SuppressLint("MissingPermission")
    private fun pickBestLastKnownLocation(mgr: LocationManager): Location? {
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching { mgr.getLastKnownLocation(provider) }.getOrNull()
        }
        return candidates.maxByOrNull { it.time }
    }

    private suspend fun resolveAddressLabel(lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) {
                return@withContext formatCoordsFallback(lat, lng)
            }
            val geocoder = Geocoder(context, Locale("tr", "TR"))
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            val first = addresses.firstOrNull()
                            val formatted = formatAddress(first) ?: formatCoordsFallback(lat, lng)
                            if (cont.isActive) cont.resume(formatted)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val list = geocoder.getFromLocation(lat, lng, 1)
                    formatAddress(list?.firstOrNull()) ?: formatCoordsFallback(lat, lng)
                }
            }.getOrElse { formatCoordsFallback(lat, lng) }
        }

    private fun formatAddress(addr: Address?): String? {
        addr ?: return null
        val street = listOfNotNull(addr.thoroughfare, addr.subThoroughfare)
            .joinToString(" ")
            .trim()
            .takeIf { it.isNotBlank() }
        val parts = listOfNotNull(
            street ?: addr.subLocality,
            addr.subAdminArea ?: addr.locality,
            addr.adminArea
        ).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0)
    }

    private fun formatCoordsFallback(lat: Double, lng: Double): String {
        return String.format(Locale.US, "%.5f, %.5f", lat, lng)
    }

    private fun normalizeBearing(raw: Float): Float {
        val m = raw % 360f
        return if (m < 0f) m + 360f else m
    }
}
