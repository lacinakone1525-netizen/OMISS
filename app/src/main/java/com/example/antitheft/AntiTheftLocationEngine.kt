package com.example.antitheft

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class CapturedGpsFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val source: String,
    val timestampMs: Long,
)

interface AntiTheftLocationProvider {
    fun hasLocationPermission(): Boolean
    fun isLocationEnabled(): Boolean
    suspend fun captureCurrentLocation(): Result<CapturedGpsFix>
    fun currentNetworkType(): String
    fun openLocationSettings()
    fun openInExternalMaps(latitude: Double, longitude: Double, label: String): Boolean
    fun shareLocationText(summary: String): Boolean
    fun dialEmergencyNumber(phone: String): Boolean
}

class AndroidAntiTheftLocationProvider(
    private val context: Context,
) : AntiTheftLocationProvider {

    override fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    override fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    @SuppressLint("MissingPermission")
    override suspend fun captureCurrentLocation(): Result<CapturedGpsFix> {
        if (!hasLocationPermission()) {
            return Result.failure(
                IllegalStateException("Autorisez d'abord la localisation pour enregistrer la position de cet appareil."),
            )
        }
        val manager = context.getSystemService(LocationManager::class.java)
            ?: return Result.failure(IllegalStateException("Service de localisation indisponible."))
        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            return Result.failure(
                IllegalStateException("Activez le GPS / Localisation dans les réglages Android puis réessayez."),
            )
        }

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.distinct().filter { provider ->
            runCatching { manager.allProviders.contains(provider) && manager.isProviderEnabled(provider) }
                .getOrDefault(false)
        }

        val activeProviders = if (candidateProviders.isNotEmpty()) {
            candidateProviders
        } else {
            runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        }

        var bestLocation: Location? = null
        for (provider in activeProviders) {
            val fresh = requestSingleFix(manager, provider, timeoutMs = 4_500L)
            if (fresh != null) {
                if (bestLocation == null || fresh.accuracy < bestLocation.accuracy) {
                    bestLocation = fresh
                }
                if (fresh.accuracy in 1f..45f) {
                    break
                }
            }
        }

        if (bestLocation == null) {
            val lastKnown = activeProviders
                .mapNotNull { provider ->
                    runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.time }
            if (lastKnown != null) {
                bestLocation = lastKnown
            }
        }

        val resolved = bestLocation
            ?: return Result.failure(
                IllegalStateException(
                    "Signal GPS insuffisant pour le moment. Approchez-vous d'une fenêtre ou activez le Wi-Fi / 4G.",
                ),
            )

        val label = when (resolved.provider) {
            LocationManager.GPS_PROVIDER -> "GPS"
            LocationManager.NETWORK_PROVIDER -> "Réseau / Wi-Fi"
            "fused" -> "Fusionné GPS+Réseau"
            else -> "Capteur"
        }
        return Result.success(
            CapturedGpsFix(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                accuracyMeters = resolved.accuracy.coerceAtLeast(1f),
                source = label,
                timestampMs = if (resolved.time > 0L) resolved.time else System.currentTimeMillis(),
            ),
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        manager: LocationManager,
        provider: String,
        timeoutMs: Long,
    ): Location? = withTimeoutOrNull(timeoutMs) {
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
        }
    }

    override fun currentNetworkType(): String {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return "Inconnu"
        val activeNetwork = cm.activeNetwork ?: return "Hors ligne"
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return "Inconnu"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Données mobiles"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connecté"
        }
    }

    override fun openLocationSettings() {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    override fun openInExternalMaps(latitude: Double, longitude: Double, label: String): Boolean {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)
        val encodedLabel = Uri.encode(label.ifBlank { "Appareil OMISSI" })

        val hasGoogleMaps = runCatching {
            context.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        }.getOrDefault(false)

        if (hasGoogleMaps) {
            val geoUri = Uri.parse("geo:$latStr,$lngStr?q=$latStr,$lngStr($encodedLabel)")
            val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(mapsIntent) }.isSuccess) {
                return true
            }
        }

        val webUri = Uri.parse("https://maps.google.com/?q=$latStr,$lngStr")
        val browserIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(browserIntent) }.isSuccess
    }

    override fun shareLocationText(summary: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Partager la position OMISSI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser) }.isSuccess
    }

    override fun dialEmergencyNumber(phone: String): Boolean {
        val cleaned = phone.trim()
        if (cleaned.isBlank()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
