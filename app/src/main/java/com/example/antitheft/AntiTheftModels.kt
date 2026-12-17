package com.example.antitheft

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ProtectedDevice(
    val id: String,
    val deviceName: String,
    val modelLabel: String,
    val protectionEnabled: Boolean,
    val lostMode: Boolean,
    val lostMessage: String,
    val emergencyPhone: String,
    val ringAlarm: Boolean,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val batteryLevel: Int,
    val charging: Boolean,
    val networkType: String,
    val lastSeenLabel: String,
    val lastSeenEpochMs: Long,
    val isCurrentDevice: Boolean = false,
)

data class DeviceLocationPing(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val batteryLevel: Int,
    val charging: Boolean,
    val networkType: String,
    val source: String,
    val recordedLabel: String,
    val recordedEpochMs: Long,
)

data class LocalAntiTheftConfig(
    val deviceId: String,
    val deviceName: String,
    val protectionEnabled: Boolean = false,
    val lostMode: Boolean = false,
    val lostMessage: String = DEFAULT_LOST_MESSAGE,
    val emergencyPhone: String = "",
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastAccuracyMeters: Float = 0f,
    val lastSeenLabel: String = "Jamais localisé",
    val lastSeenEpochMs: Long = 0L,
) {
    companion object {
        const val DEFAULT_LOST_MESSAGE =
            "Ce téléphone est protégé par OMISSI Anti-Vol. Merci de contacter le propriétaire."
    }
}

interface LocalAntiTheftStore {
    fun getOrCreateDeviceId(): String
    fun loadConfig(defaultDeviceName: String): LocalAntiTheftConfig
    fun saveConfig(config: LocalAntiTheftConfig)
    fun loadLocalPings(): List<DeviceLocationPing>
    fun saveLocalPings(pings: List<DeviceLocationPing>)
}

class SharedPreferencesAntiTheftStore(
    context: Context,
    scopeKey: String,
) : LocalAntiTheftStore {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        "omissi_antitheft_${scopeKey.replace(Regex("[^A-Za-z0-9._-]"), "_")}",
        Context.MODE_PRIVATE,
    )

    override fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim().orEmpty()
        if (existing.matches(Regex("^[a-zA-Z0-9_-]{8,48}$"))) {
            return existing
        }
        val cleanUuid = UUID.randomUUID().toString().replace("-", "").take(16)
        val generated = "dev_$cleanUuid"
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    override fun loadConfig(defaultDeviceName: String): LocalAntiTheftConfig {
        val deviceId = getOrCreateDeviceId()
        val hasLat = prefs.contains(KEY_LAST_LAT) && prefs.contains(KEY_LAST_LNG)
        val savedName = prefs.getString(KEY_DEVICE_NAME, null)?.trim().orEmpty()
        return LocalAntiTheftConfig(
            deviceId = deviceId,
            deviceName = savedName.ifBlank { defaultDeviceName },
            protectionEnabled = prefs.getBoolean(KEY_PROTECTION_ENABLED, false),
            lostMode = prefs.getBoolean(KEY_LOST_MODE, false),
            lostMessage = prefs.getString(KEY_LOST_MESSAGE, LocalAntiTheftConfig.DEFAULT_LOST_MESSAGE)
                ?.takeIf { it.isNotBlank() }
                ?: LocalAntiTheftConfig.DEFAULT_LOST_MESSAGE,
            emergencyPhone = prefs.getString(KEY_EMERGENCY_PHONE, "") ?: "",
            lastLatitude = if (hasLat) prefs.getFloat(KEY_LAST_LAT, 0f).toDouble() else null,
            lastLongitude = if (hasLat) prefs.getFloat(KEY_LAST_LNG, 0f).toDouble() else null,
            lastAccuracyMeters = prefs.getFloat(KEY_LAST_ACCURACY, 0f),
            lastSeenLabel = prefs.getString(KEY_LAST_SEEN_LABEL, "Jamais localisé") ?: "Jamais localisé",
            lastSeenEpochMs = prefs.getLong(KEY_LAST_SEEN_MS, 0L),
        )
    }

    override fun saveConfig(config: LocalAntiTheftConfig) {
        prefs.edit().apply {
            putString(KEY_DEVICE_ID, config.deviceId)
            putString(KEY_DEVICE_NAME, config.deviceName)
            putBoolean(KEY_PROTECTION_ENABLED, config.protectionEnabled)
            putBoolean(KEY_LOST_MODE, config.lostMode)
            putString(KEY_LOST_MESSAGE, config.lostMessage)
            putString(KEY_EMERGENCY_PHONE, config.emergencyPhone)
            if (config.lastLatitude != null && config.lastLongitude != null) {
                putFloat(KEY_LAST_LAT, config.lastLatitude.toFloat())
                putFloat(KEY_LAST_LNG, config.lastLongitude.toFloat())
                putFloat(KEY_LAST_ACCURACY, config.lastAccuracyMeters)
            }
            putString(KEY_LAST_SEEN_LABEL, config.lastSeenLabel)
            putLong(KEY_LAST_SEEN_MS, config.lastSeenEpochMs)
            apply()
        }
    }

    override fun loadLocalPings(): List<DeviceLocationPing> {
        val raw = prefs.getString(KEY_PINGS_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        DeviceLocationPing(
                            id = obj.optString("id"),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            accuracyMeters = obj.optDouble("accuracyMeters", 0.0).toFloat(),
                            batteryLevel = obj.optInt("batteryLevel", 0),
                            charging = obj.optBoolean("charging", false),
                            networkType = obj.optString("networkType", "Inconnu"),
                            source = obj.optString("source", "GPS"),
                            recordedLabel = obj.optString("recordedLabel", ""),
                            recordedEpochMs = obj.optLong("recordedEpochMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveLocalPings(pings: List<DeviceLocationPing>) {
        val trimmed = pings.take(40)
        val array = JSONArray()
        trimmed.forEach { ping ->
            array.put(
                JSONObject().apply {
                    put("id", ping.id)
                    put("latitude", ping.latitude)
                    put("longitude", ping.longitude)
                    put("accuracyMeters", ping.accuracyMeters.toDouble())
                    put("batteryLevel", ping.batteryLevel)
                    put("charging", ping.charging)
                    put("networkType", ping.networkType)
                    put("source", ping.source)
                    put("recordedLabel", ping.recordedLabel)
                    put("recordedEpochMs", ping.recordedEpochMs)
                },
            )
        }
        prefs.edit().putString(KEY_PINGS_JSON, array.toString()).apply()
    }

    private companion object {
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_DEVICE_NAME = "device_name"
        const val KEY_PROTECTION_ENABLED = "protection_enabled"
        const val KEY_LOST_MODE = "lost_mode"
        const val KEY_LOST_MESSAGE = "lost_message"
        const val KEY_EMERGENCY_PHONE = "emergency_phone"
        const val KEY_LAST_LAT = "last_lat"
        const val KEY_LAST_LNG = "last_lng"
        const val KEY_LAST_ACCURACY = "last_accuracy"
        const val KEY_LAST_SEEN_LABEL = "last_seen_label"
        const val KEY_LAST_SEEN_MS = "last_seen_ms"
        const val KEY_PINGS_JSON = "pings_json"
    }
}
