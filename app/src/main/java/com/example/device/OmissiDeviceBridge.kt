package com.example.device

import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.ConsumerIrManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.ContactsContract
import android.provider.OpenableColumns
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.Display
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SmartphoneHardwareSpecs(
    val deviceManufacturer: String = "OMISSI",
    val deviceModel: String = "OMISSI Phone",
    val socName: String = "SoC ARM64",
    val hardwareBoard: String = "omissi-board",
    val cpuCores: Int = 8,
    val supportedAbis: String = "arm64-v8a",
    val hasSecondaryStorage: Boolean = false,
    val secondaryStorageLabel: String = "Aucune carte SD détectée",
    val batteryTempCelsius: Float? = null,
    val batteryVoltageMv: Int? = null,
    val batteryTechnology: String = "Li-ion",
    val chargeSourceLabel: String = "Batterie",
    val batteryHealthLabel: String = "Bon état",
    val screenResolutionPx: String = "1080 × 2400 px",
    val screenDensityDpi: Int = 420,
    val refreshRateHz: Int = 60,
    val hasFingerprintHardware: Boolean = false,
    val hasVibratorHardware: Boolean = true,
    val totalCameraCount: Int = 2,
    val backCameraCount: Int = 1,
    val frontCameraCount: Int = 1,
    val hasAudioOutput: Boolean = true,
    val hasWifiHardware: Boolean = true,
    val hasBluetoothHardware: Boolean = true,
    val hasTelephonyModem: Boolean = true,
    val networkOperatorLabel: String = "Non détecté",
    val hasNfcHardware: Boolean = false,
    val isNfcEnabled: Boolean = false,
    val hasGpsHardware: Boolean = true,
    val hasIrBlaster: Boolean = false,
    val hasUwbHardware: Boolean = false,
    val hasUsbHostOtg: Boolean = false,
    val androidVersionRelease: String = "15",
    val sdkInt: Int = 35,
    val kernelVersion: String = "Linux",
    val bootloaderVersion: String = "Vérifié",
    val securityPatchLevel: String = "À jour",
    val buildDisplay: String = "OMISSI OS",
    val isStorageEncrypted: Boolean = true,
    val encryptionLabel: String = "Chiffrement actif",
    val hasStrongBoxTee: Boolean = false,
    val isDeviceSecureLock: Boolean = false,
    val sensorCount: Int = 0,
    val detectedSensorNames: List<String> = emptyList(),
)

data class PhysicalDeviceTelemetry(
    val ramTotalGb: Float = 8.0f,
    val ramUsedMb: Int = 3400,
    val ramAvailableMb: Int = 4792,
    val physicalStorageTotalGb: Float = 128.0f,
    val physicalStorageUsedGb: Float = 42.0f,
    val physicalStorageFreeGb: Float = 86.0f,
    val appCacheBytes: Long = 0L,
    val appCacheMb: Int = 0,
    val batteryLevel: Int = 87,
    val isCharging: Boolean = false,
    val hasWifi: Boolean = true,
    val hasCellular: Boolean = false,
    val networkLabel: String = "Wi-Fi actif",
    val signalBars: Int = 4,
    val hasCamera: Boolean = true,
    val hasMicrophone: Boolean = true,
    val hasFlashlight: Boolean = true,
    val isBiometricReady: Boolean = false,
    val isLiveHardware: Boolean = false,
    val hardwareSpecs: SmartphoneHardwareSpecs = SmartphoneHardwareSpecs(),
)

data class VirtualFileRecord(
    val id: String,
    val name: String,
    val category: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val dateLabel: String,
    val localPath: String,
    val mimeType: String,
    val durationSec: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class VirtualStorageStats(
    val totalFilesCount: Int = 0,
    val totalUsedBytes: Long = 0L,
    val photosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val docsBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val virtualQuotaBytes: Long = DEFAULT_VIRTUAL_QUOTA_BYTES,
) {
    companion object {
        const val DEFAULT_VIRTUAL_QUOTA_BYTES = 1000L * 1024L * 1024L * 1024L // 1000 Go OMISSI virtual storage ceiling
    }
}

interface DeviceHardwareBridge {
    fun readPhysicalTelemetry(): PhysicalDeviceTelemetry
    fun setTorchEnabled(enabled: Boolean): Boolean
    fun clearAppCache(): Long
    fun loadVirtualFiles(): List<VirtualFileRecord>
    fun computeVirtualStorageStats(files: List<VirtualFileRecord>): VirtualStorageStats
    fun importFromUri(uri: Uri): Result<VirtualFileRecord>
    fun createPhotoOutputFile(): File
    fun registerCapturedPhoto(file: File, modeLabel: String): VirtualFileRecord
    fun createAudioOutputFile(prefix: String = "vocal"): File
    fun registerAudioRecording(file: File, title: String, durationSec: Int): VirtualFileRecord
    fun deleteVirtualFile(localPath: String): Boolean
    fun exportVirtualFile(localPath: String, destUri: Uri): Result<Unit>
    fun saveVirtualBytes(fileName: String, mimeType: String?, bytes: ByteArray): Result<VirtualFileRecord>
    fun prepareBytesForCloudDrop(localPath: String, mimeType: String?): Result<Pair<ByteArray, String>>
    fun prepareBytesForPersonalCloud(
        localPath: String,
        mimeType: String?,
        maxCloudBytes: Long = 5_000_000L,
    ): Result<Triple<ByteArray, String, String>>

    fun prepareUriForPersonalCloud(
        uri: Uri,
        maxCloudBytes: Long = 5_000_000L,
    ): Result<Triple<ByteArray, String, String>>
}

class AndroidDeviceHardwareBridge(
    private val context: Context,
) : DeviceHardwareBridge {

    private val appContext = context.applicationContext
    private val virtualRoot = File(appContext.filesDir, "omissi_virtual").apply { mkdirs() }
    private val indexFile = File(virtualRoot, "omissi_virtual_index.json")
    private val dateFormatter = SimpleDateFormat("dd MMM • HH:mm", Locale.FRANCE)

    override fun readPhysicalTelemetry(): PhysicalDeviceTelemetry {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val hasRam = runCatching { am?.getMemoryInfo(memInfo); memInfo.totalMem > 0L }.getOrDefault(false)
        val ramTotalGb = if (hasRam) (memInfo.totalMem / (1024f * 1024f * 1024f)).coerceAtLeast(1f) else 8.0f
        val ramAvailMb = if (hasRam) (memInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(128) else 4200
        val ramUsedMb = if (hasRam) {
            ((memInfo.totalMem - memInfo.availMem) / (1024L * 1024L)).toInt().coerceAtLeast(256)
        } else 3600

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalBytes = stat?.totalBytes?.takeIf { it > 0L } ?: (128L * 1024 * 1024 * 1024)
        val availBytes = stat?.availableBytes?.coerceIn(0L, totalBytes) ?: (72L * 1024 * 1024 * 1024)
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val gbDivisor = 1024f * 1024f * 1024f

        val cacheBytes = dirSize(appContext.cacheDir) + dirSize(appContext.codeCacheDir)
        val cacheMb = (cacheBytes / (1024L * 1024L)).toInt()

        val batterySticky = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryPctFromIntent = batterySticky?.let { intent ->
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null
        }
        val batteryLevel = batteryPctFromIntent
            ?: bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
            ?: 87
        val status = batterySticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            (bm?.isCharging == true)

        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = if (activeNetwork != null) cm.getNetworkCapabilities(activeNetwork) else null
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val hasNet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val networkLabel = when {
            hasWifi -> "Wi-Fi connecté"
            hasCellular -> "Réseau mobile 5G/4G"
            hasNet -> "Réseau actif"
            else -> "Hors ligne"
        }

        val pm = appContext.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasMic = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val hasFlash = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) || findTorchCameraId() != null
        val bioReady = isDeviceBiometricReady(appContext)
        val specs = collectHardwareSpecs(batterySticky, pm)

        return PhysicalDeviceTelemetry(
            ramTotalGb = ramTotalGb,
            ramUsedMb = ramUsedMb,
            ramAvailableMb = ramAvailMb,
            physicalStorageTotalGb = totalBytes / gbDivisor,
            physicalStorageUsedGb = usedBytes / gbDivisor,
            physicalStorageFreeGb = availBytes / gbDivisor,
            appCacheBytes = cacheBytes,
            appCacheMb = cacheMb,
            batteryLevel = batteryLevel,
            isCharging = isCharging,
            hasWifi = hasWifi,
            hasCellular = hasCellular,
            networkLabel = networkLabel,
            signalBars = if (hasWifi || hasCellular || hasNet) 4 else 1,
            hasCamera = hasCamera,
            hasMicrophone = hasMic,
            hasFlashlight = hasFlash,
            isBiometricReady = bioReady,
            isLiveHardware = true,
            hardwareSpecs = specs,
        )
    }

    private fun collectHardwareSpecs(
        batterySticky: Intent?,
        pm: PackageManager,
    ): SmartphoneHardwareSpecs {
        val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mfg = Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            val model = Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            listOfNotNull(mfg, model).joinToString(" ").ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }

        val externalDirs = runCatching { appContext.getExternalFilesDirs(null).filterNotNull() }.getOrDefault(emptyList())
        val hasSd = externalDirs.size > 1
        val sdLabel = if (hasSd) "Volume secondaire / microSD monté" else "Aucune carte SD détectée"

        val tempTenths = batterySticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1500) tempTenths / 10f else null
        val voltageRaw = batterySticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = voltageRaw.takeIf { it > 0 }
        val tech = batterySticky?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Li-ion"
        val plugged = batterySticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargeSource = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "Chargeur secteur / USB-C"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "Port USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "Charge sans fil"
            else -> "Sur batterie"
        }
        val healthCode = batterySticky?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Bon état (protection active)"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Alerte surchauffe"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Surtension détectée"
            BatteryManager.BATTERY_HEALTH_COLD -> "Température basse"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Batterie usée"
            else -> "Normal"
        }

        val metrics = appContext.resources.displayMetrics
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = runCatching { display?.refreshRate?.toInt() ?: 60 }.getOrDefault(60)
        val resLabel = "${metrics.widthPixels} × ${metrics.heightPixels} px"

        val vibrator = getLegacyOrModernVibrator(appContext)
        val hasVibrator = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)

        val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        var totalCams = 0
        var backCams = 0
        var frontCams = 0
        runCatching {
            val ids = cm?.cameraIdList ?: emptyArray()
            totalCams = ids.size
            ids.forEach { id ->
                when (cm?.getCameraCharacteristics(id)?.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> backCams++
                    CameraCharacteristics.LENS_FACING_FRONT -> frontCams++
                }
            }
        }

        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val opName = runCatching { tm?.networkOperatorName?.trim() }.getOrNull().orEmpty().ifBlank { "SIM non détectée" }

        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(appContext) }.getOrNull()
        val hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC) || nfcAdapter != null
        val isNfcOn = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)

        val irManager = appContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        val hasIr = pm.hasSystemFeature(PackageManager.FEATURE_CONSUMER_IR) ||
            runCatching { irManager?.hasIrEmitter() == true }.getOrDefault(false)

        val hasUwb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pm.hasSystemFeature("android.hardware.uwb")
        } else false

        val dpm = appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        @Suppress("DEPRECATION")
        val encStatus = runCatching { dpm?.storageEncryptionStatus }.getOrNull()
        val isEncrypted = encStatus == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE ||
            encStatus == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER
        val encLabel = when (encStatus) {
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> "Chiffrement FBE par utilisateur actif"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE -> "Chiffrement matériel actif"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY -> "Chiffrement actif (clé défaut)"
            else -> "Chiffrement standard Android"
        }

        val hasStrongBox = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        } else false
        val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isSecureLock = runCatching { km?.isDeviceSecure == true }.getOrDefault(false)

        val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val allSensors = runCatching { sm?.getSensorList(Sensor.TYPE_ALL).orEmpty() }.getOrDefault(emptyList())
        val sensorNames = allSensors.map { "${it.name} (${it.vendor})" }.distinct()

        return SmartphoneHardwareSpecs(
            deviceManufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            deviceModel = Build.MODEL,
            socName = socName,
            hardwareBoard = Build.BOARD,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "arm64-v8a" },
            hasSecondaryStorage = hasSd,
            secondaryStorageLabel = sdLabel,
            batteryTempCelsius = tempC,
            batteryVoltageMv = voltageMv,
            batteryTechnology = tech,
            chargeSourceLabel = chargeSource,
            batteryHealthLabel = healthLabel,
            screenResolutionPx = resLabel,
            screenDensityDpi = metrics.densityDpi,
            refreshRateHz = refreshHz,
            hasFingerprintHardware = hasFingerprint,
            hasVibratorHardware = hasVibrator,
            totalCameraCount = totalCams,
            backCameraCount = backCams,
            frontCameraCount = frontCams,
            hasAudioOutput = pm.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT),
            hasWifiHardware = pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
            hasBluetoothHardware = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
            hasTelephonyModem = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            networkOperatorLabel = opName,
            hasNfcHardware = hasNfc,
            isNfcEnabled = isNfcOn,
            hasGpsHardware = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS),
            hasIrBlaster = hasIr,
            hasUwbHardware = hasUwb,
            hasUsbHostOtg = pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST),
            androidVersionRelease = Build.VERSION.RELEASE ?: "Android",
            sdkInt = Build.VERSION.SDK_INT,
            kernelVersion = System.getProperty("os.version") ?: "Linux",
            bootloaderVersion = Build.BOOTLOADER.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: "Verrouillé / Vérifié",
            securityPatchLevel = Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() } ?: "Standard",
            buildDisplay = Build.DISPLAY.takeIf { it.isNotBlank() } ?: "OMISSI OS",
            isStorageEncrypted = isEncrypted,
            encryptionLabel = encLabel,
            hasStrongBoxTee = hasStrongBox,
            isDeviceSecureLock = isSecureLock,
            sensorCount = allSensors.size,
            detectedSensorNames = sensorNames,
        )
    }

    override fun setTorchEnabled(enabled: Boolean): Boolean {
        val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val torchCameraId = findTorchCameraId(cm) ?: return false
        return runCatching {
            cm.setTorchMode(torchCameraId, enabled)
            true
        }.getOrDefault(false)
    }

    private fun findTorchCameraId(
        cm: CameraManager? = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager,
    ): String? {
        if (cm == null) return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    override fun clearAppCache(): Long {
        val before = dirSize(appContext.cacheDir) + dirSize(appContext.codeCacheDir)
        deleteChildren(appContext.cacheDir)
        deleteChildren(appContext.codeCacheDir)
        val after = dirSize(appContext.cacheDir) + dirSize(appContext.codeCacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    override fun loadVirtualFiles(): List<VirtualFileRecord> {
        val indexed = readIndex().filter { File(it.localPath).exists() }.toMutableList()
        val knownPaths = indexed.mapTo(mutableSetOf()) { it.localPath }

        // Reconcile any files saved on disk that aren't in the JSON index yet
        val subdirs = listOf("photos" to "Images", "audio" to "Audio", "documents" to "Documents", "imports" to "Documents")
        subdirs.forEach { (dirName, defaultCat) ->
            val dir = File(virtualRoot, dirName)
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.absolutePath !in knownPaths) {
                        val ext = file.extension.lowercase(Locale.ROOT)
                        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                            ?: if (defaultCat == "Images") "image/jpeg" else if (defaultCat == "Audio") "audio/mp4" else "application/octet-stream"
                        indexed.add(
                            VirtualFileRecord(
                                id = "vf_${file.name.hashCode().toUInt()}_${file.lastModified()}",
                                name = file.name,
                                category = categorizeMimeType(mime, file.name),
                                sizeBytes = file.length(),
                                sizeLabel = formatBytesFr(file.length()),
                                dateLabel = dateFormatter.format(Date(file.lastModified())),
                                localPath = file.absolutePath,
                                mimeType = mime,
                                createdAtMs = file.lastModified(),
                            ),
                        )
                    }
                }
            }
        }
        val sorted = indexed.sortedByDescending { it.createdAtMs }
        writeIndex(sorted)
        return sorted
    }

    override fun computeVirtualStorageStats(files: List<VirtualFileRecord>): VirtualStorageStats {
        var photos = 0L
        var audio = 0L
        var docs = 0L
        var other = 0L
        files.forEach { record ->
            val actualBytes = File(record.localPath).takeIf { it.exists() }?.length() ?: record.sizeBytes
            when (record.category) {
                "Images" -> photos += actualBytes
                "Audio" -> audio += actualBytes
                "Documents" -> docs += actualBytes
                else -> other += actualBytes
            }
        }
        return VirtualStorageStats(
            totalFilesCount = files.size,
            totalUsedBytes = photos + audio + docs + other,
            photosBytes = photos,
            audioBytes = audio,
            docsBytes = docs,
            otherBytes = other,
        )
    }

    override fun importFromUri(uri: Uri): Result<VirtualFileRecord> = runCatching {
        val resolver = appContext.contentResolver
        var displayName: String? = null
        var reportedSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
            }
        }
        val rawMime = resolver.getType(uri)
        val fallbackExt = rawMime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val cleanName = sanitizeFileName(
            displayName ?: "fichier_${System.currentTimeMillis()}${if (!fallbackExt.isNullOrBlank()) ".$fallbackExt" else ""}",
        )
        val mime = rawMime
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(cleanName.substringAfterLast('.', "").lowercase(Locale.ROOT))
            ?: "application/octet-stream"
        val category = categorizeMimeType(mime, cleanName)
        val subdir = when (category) {
            "Images" -> "photos"
            "Audio" -> "audio"
            "Documents" -> "documents"
            else -> "imports"
        }
        val targetDir = File(virtualRoot, subdir).apply { mkdirs() }
        val destFile = uniqueTargetFile(targetDir, cleanName)

        resolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output, bufferSize = 16 * 1024)
            }
        } ?: error("Impossible de lire le fichier sélectionné")

        val actualSize = destFile.length().takeIf { it > 0L } ?: reportedSize.coerceAtLeast(0L)
        val record = VirtualFileRecord(
            id = "vf_${System.currentTimeMillis()}_${destFile.name.hashCode().toUInt()}",
            name = cleanName,
            category = category,
            sizeBytes = actualSize,
            sizeLabel = formatBytesFr(actualSize),
            dateLabel = dateFormatter.format(Date()),
            localPath = destFile.absolutePath,
            mimeType = mime,
            createdAtMs = System.currentTimeMillis(),
        )
        prependRecord(record)
        record
    }

    override fun createPhotoOutputFile(): File {
        val dir = File(virtualRoot, "photos").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return uniqueTargetFile(dir, "OMISSI_IMG_$stamp.jpg")
    }

    override fun registerCapturedPhoto(file: File, modeLabel: String): VirtualFileRecord {
        val actualSize = file.length().coerceAtLeast(0L)
        val record = VirtualFileRecord(
            id = "cam_${System.currentTimeMillis()}",
            name = file.name,
            category = "Images",
            sizeBytes = actualSize,
            sizeLabel = formatBytesFr(actualSize),
            dateLabel = dateFormatter.format(Date()),
            localPath = file.absolutePath,
            mimeType = "image/jpeg",
            createdAtMs = System.currentTimeMillis(),
        )
        prependRecord(record)
        return record
    }

    override fun createAudioOutputFile(prefix: String): File {
        val dir = File(virtualRoot, "audio").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safePrefix = sanitizeFileName(prefix).substringBeforeLast('.')
        return uniqueTargetFile(dir, "${safePrefix}_$stamp.m4a")
    }

    override fun registerAudioRecording(file: File, title: String, durationSec: Int): VirtualFileRecord {
        val actualSize = file.length().coerceAtLeast(0L)
        val cleanTitle = title.trim().ifBlank { file.nameWithoutExtension }
        val record = VirtualFileRecord(
            id = "aud_${System.currentTimeMillis()}",
            name = if (cleanTitle.endsWith(".m4a", ignoreCase = true)) cleanTitle else "$cleanTitle.m4a",
            category = "Audio",
            sizeBytes = actualSize,
            sizeLabel = formatBytesFr(actualSize),
            dateLabel = dateFormatter.format(Date()),
            localPath = file.absolutePath,
            mimeType = "audio/mp4",
            durationSec = durationSec.coerceAtLeast(1),
            createdAtMs = System.currentTimeMillis(),
        )
        prependRecord(record)
        return record
    }

    override fun deleteVirtualFile(localPath: String): Boolean {
        val current = readIndex().filterNot { it.localPath == localPath }
        writeIndex(current)
        val file = File(localPath)
        return if (file.exists() && file.absolutePath.startsWith(virtualRoot.absolutePath)) {
            file.delete()
        } else false
    }

    override fun exportVirtualFile(localPath: String, destUri: Uri): Result<Unit> = runCatching {
        val source = File(localPath)
        require(source.exists()) { "Fichier virtuel introuvable" }
        appContext.contentResolver.openOutputStream(destUri)?.use { out ->
            source.inputStream().use { input ->
                input.copyTo(out, bufferSize = 16 * 1024)
            }
        } ?: error("Impossible d'écrire vers la destination du téléphone")
    }

    override fun saveVirtualBytes(
        fileName: String,
        mimeType: String?,
        bytes: ByteArray,
    ): Result<VirtualFileRecord> = runCatching {
        require(bytes.isNotEmpty()) { "Contenu de fichier vide" }
        val cleanName = sanitizeFileName(fileName)
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(cleanName.substringAfterLast('.', "").lowercase(Locale.ROOT))
            ?: "application/octet-stream"
        val category = categorizeMimeType(resolvedMime, cleanName)
        val subdir = when (category) {
            "Images" -> "photos"
            "Audio" -> "audio"
            "Documents" -> "documents"
            else -> "imports"
        }
        val targetDir = File(virtualRoot, subdir).apply { mkdirs() }
        val destFile = uniqueTargetFile(targetDir, cleanName)
        destFile.writeBytes(bytes)
        val actualSize = destFile.length().coerceAtLeast(bytes.size.toLong())
        val record = VirtualFileRecord(
            id = "vf_${System.currentTimeMillis()}_${destFile.name.hashCode().toUInt()}",
            name = cleanName,
            category = category,
            sizeBytes = actualSize,
            sizeLabel = formatBytesFr(actualSize),
            dateLabel = dateFormatter.format(Date()),
            localPath = destFile.absolutePath,
            mimeType = resolvedMime,
            createdAtMs = System.currentTimeMillis(),
        )
        prependRecord(record)
        record
    }

    override fun prepareBytesForCloudDrop(
        localPath: String,
        mimeType: String?,
    ): Result<Pair<ByteArray, String>> = runCatching {
        val file = File(localPath)
        require(file.exists()) { "Fichier local introuvable pour l'envoi Cloud" }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT))
            ?: "application/octet-stream"
        val maxRawBytes = 550_000
        if (file.length() <= maxRawBytes) {
            return@runCatching file.readBytes() to resolvedMime
        }
        if (resolvedMime.startsWith("image/")) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1280 || bounds.outHeight / sampleSize > 1280) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: error("Impossible de compresser l'image pour le transfert Cloud")
            try {
                var quality = 85
                var compressed: ByteArray
                do {
                    val baos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    compressed = baos.toByteArray()
                    quality -= 15
                } while (compressed.size > maxRawBytes && quality >= 35)
                require(compressed.size <= maxRawBytes) {
                    "Image trop volumineuse (> 550 Ko) pour un code OMISSI direct. Utilisez Extension Cloud."
                }
                return@runCatching compressed to "image/jpeg"
            } finally {
                bitmap.recycle()
            }
        }
        error("Ce fichier (${formatBytesFr(file.length())}) dépasse 550 Ko pour un transfert direct par code. Utilisez Mon Cloud Personnel.")
    }

    override fun prepareBytesForPersonalCloud(
        localPath: String,
        mimeType: String?,
        maxCloudBytes: Long,
    ): Result<Triple<ByteArray, String, String>> = runCatching {
        val file = File(localPath)
        require(file.exists() && file.length() > 0L) { "Fichier local introuvable pour Mon Cloud Personnel" }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT))
            ?: "application/octet-stream"
        if (file.length() <= maxCloudBytes) {
            return@runCatching Triple(file.readBytes(), resolvedMime, file.name)
        }
        if (resolvedMime.startsWith("image/") && maxCloudBytes <= Int.MAX_VALUE) {
            val compressed = compressImageFileToMaxBytes(file, maxCloudBytes.toInt(), maxDim = 2560)
            val jpegName = file.nameWithoutExtension.ifBlank { "photo_omissi" } + ".jpg"
            return@runCatching Triple(compressed, "image/jpeg", jpegName)
        }
        error("Ce fichier (${formatBytesFr(file.length())}) dépasse ${formatBytesFr(maxCloudBytes)} pour cet envoi.")
    }

    override fun prepareUriForPersonalCloud(
        uri: Uri,
        maxCloudBytes: Long,
    ): Result<Triple<ByteArray, String, String>> = runCatching {
        val resolver = appContext.contentResolver
        var displayName: String? = null
        var reportedSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
            }
        }
        val rawMime = resolver.getType(uri)
        val fallbackExt = rawMime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val cleanName = sanitizeFileName(
            displayName ?: "cloud_${System.currentTimeMillis()}${if (!fallbackExt.isNullOrBlank()) ".$fallbackExt" else ""}",
        )
        val resolvedMime = rawMime
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(cleanName.substringAfterLast('.', "").lowercase(Locale.ROOT))
            ?: "application/octet-stream"
        val readableCap = maxOf(25_000_000L, maxCloudBytes)

        if (reportedSize > readableCap && !resolvedMime.startsWith("image/")) {
            error("$cleanName (${formatBytesFr(reportedSize)}) dépasse la limite de ${formatBytesFr(maxCloudBytes)}.")
        }

        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > readableCap) {
                    error("$cleanName dépasse la taille maximale lisible (${formatBytesFr(readableCap)}).")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: error("Impossible de lire le fichier sélectionné")

        require(rawBytes.isNotEmpty()) { "Le fichier sélectionné est vide" }
        if (rawBytes.size <= maxCloudBytes) {
            return@runCatching Triple(rawBytes, resolvedMime, cleanName)
        }
        if (resolvedMime.startsWith("image/") && maxCloudBytes <= Int.MAX_VALUE) {
            val compressed = compressImageBytesToMaxBytes(rawBytes, maxCloudBytes.toInt(), maxDim = 2560)
            val jpegName = cleanName.substringBeforeLast('.', cleanName).ifBlank { "photo_omissi" } + ".jpg"
            return@runCatching Triple(compressed, "image/jpeg", jpegName)
        }
        error("$cleanName (${formatBytesFr(rawBytes.size.toLong())}) dépasse ${formatBytesFr(maxCloudBytes)}.")
    }

    private fun compressImageFileToMaxBytes(file: File, maxBytes: Int, maxDim: Int): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            ?: error("Impossible de compresser l'image pour Mon Cloud Personnel")
        return compressBitmapToMaxBytes(bitmap, maxBytes)
    }

    private fun compressImageBytesToMaxBytes(raw: ByteArray, maxBytes: Int, maxDim: Int): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            ?: error("Impossible de compresser l'image pour Mon Cloud Personnel")
        return compressBitmapToMaxBytes(bitmap, maxBytes)
    }

    private fun compressBitmapToMaxBytes(bitmap: Bitmap, maxBytes: Int): ByteArray {
        try {
            var quality = 90
            var compressed: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                compressed = baos.toByteArray()
                quality -= 15
            } while (compressed.size > maxBytes && quality >= 40)
            require(compressed.size <= maxBytes) {
                "Image trop volumineuse après compression (> 5 Mo) pour Mon Cloud Personnel."
            }
            return compressed
        } finally {
            bitmap.recycle()
        }
    }

    private fun prependRecord(record: VirtualFileRecord) {
        val existing = readIndex().filterNot { it.localPath == record.localPath }
        writeIndex(listOf(record) + existing)
    }

    private fun readIndex(): List<VirtualFileRecord> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val raw = indexFile.readText()
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        VirtualFileRecord(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            category = obj.optString("category", "Documents"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            sizeLabel = obj.optString("sizeLabel", "0 Ko"),
                            dateLabel = obj.optString("dateLabel", "Aujourd'hui"),
                            localPath = obj.optString("localPath"),
                            mimeType = obj.optString("mimeType", "application/octet-stream"),
                            durationSec = obj.optInt("durationSec", 0),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeIndex(records: List<VirtualFileRecord>) {
        runCatching {
            val arr = JSONArray()
            records.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("id", rec.id)
                        put("name", rec.name)
                        put("category", rec.category)
                        put("sizeBytes", rec.sizeBytes)
                        put("sizeLabel", rec.sizeLabel)
                        put("dateLabel", rec.dateLabel)
                        put("localPath", rec.localPath)
                        put("mimeType", rec.mimeType)
                        put("durationSec", rec.durationSec)
                        put("createdAtMs", rec.createdAtMs)
                    },
                )
            }
            indexFile.writeText(arr.toString())
        }
    }

    private fun uniqueTargetFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val base = desiredName.substringBeforeLast('.', desiredName)
        val ext = desiredName.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists() && index < 500) {
            val suffix = if (ext.isNotEmpty()) "${base}_$index.$ext" else "${base}_$index"
            candidate = File(dir, suffix)
            index++
        }
        return candidate
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
        return cleaned.ifBlank { "fichier_${System.currentTimeMillis()}" }.take(96)
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += dirSize(child)
        }
        return total
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                deleteChildren(child)
            }
            runCatching { child.delete() }
        }
    }
}

class OmissiAudioController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    fun startRecording(outputFile: File): Result<Unit> = runCatching {
        stopRecording()
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context.applicationContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }
        recorder = rec
    }

    fun pauseRecording() {
        runCatching { recorder?.pause() }
    }

    fun resumeRecording() {
        runCatching { recorder?.resume() }
    }

    fun pollAmplitudeNormalized(): Float {
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        return (raw / 24000f).coerceIn(0f, 1f)
    }

    fun stopRecording() {
        val rec = recorder ?: return
        recorder = null
        runCatching { rec.stop() }
        runCatching { rec.reset() }
        runCatching { rec.release() }
    }

    fun playFile(
        path: String,
        onPrepared: (durationMs: Int) -> Unit = {},
        onCompletion: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        stopPlayback()
        val file = File(path)
        if (!file.exists()) {
            onError("Fichier audio introuvable")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onError("Lecture audio impossible")
                    true
                }
                prepare()
                start()
            }
            player = mp
            onPrepared(mp.duration.coerceAtLeast(1000))
        }.onFailure { err ->
            stopPlayback()
            onError(err.localizedMessage ?: "Erreur lecture audio")
        }
    }

    fun playbackPositionMs(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)

    fun isPlaying(): Boolean = runCatching { player?.isPlaying == true }.getOrDefault(false)

    fun stopPlayback() {
        val mp = player ?: return
        player = null
        runCatching { if (mp.isPlaying) mp.stop() }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }

    fun releaseAll() {
        stopRecording()
        stopPlayback()
    }
}

fun openVirtualFileExternally(context: Context, localPath: String, mimeType: String?) {
    val file = File(localPath)
    if (!file.exists()) {
        Toast.makeText(context, "Fichier introuvable sur l'appareil", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Ouvrir avec"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aucune application compatible installée", Toast.LENGTH_SHORT).show()
    }
}

fun shareVirtualFileExternally(
    context: Context,
    localPath: String,
    title: String,
    mimeType: String?,
) {
    val file = File(localPath)
    if (!file.exists()) {
        Toast.makeText(context, "Fichier introuvable sur l'appareil", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType ?: "*/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Partager $title"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Partage indisponible", Toast.LENGTH_SHORT).show()
    }
}

fun openAppPermissionSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

fun openRealPhoneDialer(context: Context, rawNumber: String) {
    val clean = rawNumber.trim()
    val uri = if (clean.isEmpty()) Uri.parse("tel:") else Uri.parse("tel:${Uri.encode(clean)}")
    val intent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aucune application Téléphone disponible", Toast.LENGTH_SHORT).show()
    }
}

fun openRealSmsComposer(context: Context, rawNumber: String, body: String = "") {
    val clean = rawNumber.trim()
    val uri = if (clean.isEmpty()) Uri.parse("smsto:") else Uri.parse("smsto:${Uri.encode(clean)}")
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        if (body.isNotBlank()) putExtra("sms_body", body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aucune application SMS installée", Toast.LENGTH_SHORT).show()
    }
}

fun createPickPhoneContactIntent(): Intent =
    Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

fun resolvePickedPhoneContact(context: Context, uri: Uri?): Pair<String, String>? {
    if (uri == null) return null
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
    )
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
            val number = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
            if (number.isBlank() && name.isBlank()) null
            else (name.ifBlank { number }) to number
        }
    }.getOrNull()
}

fun openGooglePlayStore(context: Context, query: String = "") {
    val cleanQuery = query.trim()
    val marketUri = if (cleanQuery.isEmpty()) {
        Uri.parse("market://search?c=apps&q=apps")
    } else {
        Uri.parse("market://search?c=apps&q=${Uri.encode(cleanQuery)}")
    }
    val webUri = if (cleanQuery.isEmpty()) {
        Uri.parse("https://play.google.com/store/apps")
    } else {
        Uri.parse("https://play.google.com/store/search?q=${Uri.encode(cleanQuery)}&c=apps")
    }
    val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Google Play Store indisponible sur cet appareil", Toast.LENGTH_SHORT).show()
        }
    }
}

fun isDeviceBiometricReady(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val bm = context.getSystemService(BiometricManager::class.java) ?: return false
        return runCatching {
            @Suppress("DEPRECATION")
            bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }
    return false
}

fun authenticateWithDeviceBiometrics(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onFailure("Biométrie non prise en charge sur cette version Android")
        return
    }
    val executor = ContextCompat.getMainExecutor(context)
    val cancelSignal = CancellationSignal()
    val prompt = BiometricPrompt.Builder(context)
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButton("Utiliser le PIN", executor) { _, _ -> }
        .build()

    prompt.authenticate(
        cancelSignal,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    onFailure(errString?.toString() ?: "Vérification biométrique annulée")
                }
            }
        },
    )
}

private fun getLegacyOrModernVibrator(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}

fun triggerHapticTestPulse(context: Context): Boolean {
    val vibrator = getLegacyOrModernVibrator(context) ?: return false
    if (!runCatching { vibrator.hasVibrator() }.getOrDefault(false)) return false
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(140L)
        }
        true
    }.getOrDefault(false)
}

fun hasRuntimePermissionGranted(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

fun formatBytesFr(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe o"
        safe < 1024L * 1024L -> "${(safe / 1024L).coerceAtLeast(1L)} Ko"
        safe < 1024L * 1024L * 1024L ->
            "${String.format(Locale.FRANCE, "%.1f", safe / (1024f * 1024f))} Mo"
        else -> {
            val gb = safe / (1024f * 1024f * 1024f)
            if (gb >= 10f && kotlin.math.abs(gb - gb.toInt().toFloat()) < 0.01f) {
                "${gb.toInt()} Go"
            } else {
                "${String.format(Locale.FRANCE, "%.2f", gb)} Go"
            }
        }
    }
}

fun categorizeMimeType(mimeType: String?, fileName: String): String {
    val lowerMime = mimeType.orEmpty().lowercase(Locale.ROOT)
    val lowerName = fileName.lowercase(Locale.ROOT)
    return when {
        lowerMime.startsWith("image/") ||
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".png") || lowerName.endsWith(".webp") -> "Images"
        lowerMime.startsWith("audio/") ||
            lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a") ||
            lowerName.endsWith(".wav") || lowerName.endsWith(".ogg") -> "Audio"
        lowerName.endsWith(".apk") ||
            lowerMime == "application/vnd.android.package-archive" -> "Installations"
        else -> "Documents"
    }
}

object OmissiBase64 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val DECODE_TABLE = IntArray(128) { -1 }.apply {
        for (i in ALPHABET.indices) this[ALPHABET[i].code] = i
    }

    fun encode(data: ByteArray): String {
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val has1 = i + 1 < data.size
            val has2 = i + 2 < data.size
            val b1 = if (has1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (has2) data[i + 2].toInt() and 0xFF else 0
            sb.append(ALPHABET[b0 shr 2])
            sb.append(ALPHABET[((b0 and 0x03) shl 4) or (b1 shr 4)])
            sb.append(if (has1) ALPHABET[((b1 and 0x0F) shl 2) or (b2 shr 6)] else '=')
            sb.append(if (has2) ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun decode(input: String): ByteArray {
        val clean = input.filterNot { it.isWhitespace() }
        require(clean.length % 4 == 0) { "Données Base64 invalides" }
        if (clean.isEmpty()) return ByteArray(0)
        val padding = clean.takeLast(2).count { it == '=' }
        val out = ByteArray((clean.length / 4) * 3 - padding)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = charVal(clean[i])
            val c1 = charVal(clean[i + 1])
            val ch2 = clean[i + 2]
            val ch3 = clean[i + 3]
            val c2 = if (ch2 == '=') 0 else charVal(ch2)
            val c3 = if (ch3 == '=') 0 else charVal(ch3)
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out[outIdx++] = ((triple shr 16) and 0xFF).toByte()
            if (ch2 != '=' && outIdx < out.size) out[outIdx++] = ((triple shr 8) and 0xFF).toByte()
            if (ch3 != '=' && outIdx < out.size) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun charVal(c: Char): Int {
        val v = if (c.code < 128) DECODE_TABLE[c.code] else -1
        require(v >= 0) { "Caractère Base64 invalide" }
        return v
    }
}
