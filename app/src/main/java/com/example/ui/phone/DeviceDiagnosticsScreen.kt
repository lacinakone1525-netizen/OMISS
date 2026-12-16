package com.example.ui.phone

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.formatBytesFr
import com.example.device.hasRuntimePermissionGranted
import com.example.device.openAppPermissionSettings
import com.example.device.triggerHapticTestPulse
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class LiveSensorsSnapshot(
    val hasAccelerometer: Boolean = false,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val hasGyroscope: Boolean = false,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val hasMagnetometer: Boolean = false,
    val magX: Float = 0f,
    val magY: Float = 0f,
    val magZ: Float = 0f,
    val compassAzimuthDeg: Float? = null,
    val hasLight: Boolean = false,
    val lightLux: Float? = null,
    val hasProximity: Boolean = false,
    val proximityCm: Float? = null,
    val hasBarometer: Boolean = false,
    val pressureHpa: Float? = null,
    val hasTemperature: Boolean = false,
    val ambientTempC: Float? = null,
    val hasHeartRate: Boolean = false,
    val heartRateBpm: Float? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDiagnosticsScreen(
    uiState: PhoneUiState,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenMemory: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenPersonalCloud: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tel = uiState.physicalTelemetry
    val specs = tel.hardwareSpecs

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperBoard,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                    )
                    Column {
                        Text("Matériel & Architecture", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${specs.deviceManufacturer} ${specs.deviceModel} • ${specs.socName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("diagnostics_refresh_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser le matériel")
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Matériel") },
                modifier = Modifier.testTag("diag_tab_hardware"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Capteurs live") },
                modifier = Modifier.testTag("diag_tab_sensors"),
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Logiciel & OS") },
                modifier = Modifier.testTag("diag_tab_software"),
            )
        }

        when (selectedTab) {
            0 -> HardwareTabContent(
                uiState = uiState,
                onToggleFlashlight = onToggleFlashlight,
                onOpenCamera = onOpenCamera,
                onOpenVoiceStudio = onOpenVoiceStudio,
                onOpenMemory = onOpenMemory,
                onTestHaptics = {
                    val ok = triggerHapticTestPulse(context)
                    Toast.makeText(
                        context,
                        if (ok) "Impulsion haptique réelle exécutée" else "Moteur haptique indisponible sur cet appareil",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )

            1 -> LiveSensorsTabContent(
                sensorCount = specs.sensorCount,
                detectedSensorNames = specs.detectedSensorNames,
            )

            else -> SoftwareAndArchitectureTabContent(
                uiState = uiState,
                onCheckUpdates = onCheckUpdates,
                onOpenAppPermissions = { openAppPermissionSettings(context) },
                onOpenPersonalCloud = onOpenPersonalCloud,
            )
        }
    }
}

@Composable
private fun HardwareTabContent(
    uiState: PhoneUiState,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenMemory: () -> Unit,
    onTestHaptics: () -> Unit,
) {
    val tel = uiState.physicalTelemetry
    val specs = tel.hardwareSpecs

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("diagnostics_hardware_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Calcul et mémoire
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Memory,
                title = "Calcul & Mémoire",
                subtitle = "${specs.socName} • ${specs.cpuCores} cœurs CPU",
                accent = Color(0xFF38BDF8),
            ) {
                SpecRow("Processeur / SoC", specs.socName)
                SpecRow("Architecture CPU (ABI)", "${specs.cpuCores} cœurs • ${specs.supportedAbis}")
                SpecRow("Carte mère / Hardware", specs.hardwareBoard)
                SpecRow(
                    "RAM (mémoire de travail)",
                    "${tel.ramUsedMb} Mo utilisés / ${String.format(Locale.FRANCE, "%.1f", tel.ramTotalGb)} Go (${tel.ramAvailableMb} Mo libres)",
                )
                SpecRow(
                    "Stockage interne (UFS/NVMe)",
                    "${String.format(Locale.FRANCE, "%.1f", tel.physicalStorageUsedGb)} / ${String.format(Locale.FRANCE, "%.0f", tel.physicalStorageTotalGb)} Go (${String.format(Locale.FRANCE, "%.1f", tel.physicalStorageFreeGb)} Go libres)",
                )
                SpecRow("Carte mémoire / Volume SD", specs.secondaryStorageLabel)
                OutlinedButton(
                    onClick = onOpenMemory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Ouvrir Mémoire & Stockage Virtuel (${uiState.virtualStorageStats.totalFilesCount} fichiers)")
                }
            }
        }

        // 2. Énergie & protection thermique
        item {
            val tempText = specs.batteryTempCelsius?.let {
                "${String.format(Locale.FRANCE, "%.1f", it)} °C"
            } ?: "Capteur thermique standard"
            val voltText = specs.batteryVoltageMv?.let { "${it} mV" } ?: "Régulé PMIC"

            SectionHeroCard(
                icon = if (tel.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                title = "Énergie & Protection Thermique",
                subtitle = "${tel.batteryLevel}% • ${specs.chargeSourceLabel}",
                accent = Color(0xFF10B981),
            ) {
                SpecRow("Batterie", "${tel.batteryLevel}% (${specs.batteryTechnology})")
                SpecRow("Source d'alimentation", specs.chargeSourceLabel)
                SpecRow("Température batterie", tempText)
                SpecRow("Tension PMIC", voltText)
                SpecRow("Protection surchauffe", specs.batteryHealthLabel)
            }
        }

        // 3. Affichage & interaction
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Smartphone,
                title = "Affichage & Interaction",
                subtitle = "${specs.screenResolutionPx} • ${specs.refreshRateHz} Hz",
                accent = Color(0xFFA855F7),
            ) {
                SpecRow("Dalle & définition", "${specs.screenResolutionPx} (${specs.screenDensityDpi} dpi)")
                SpecRow("Fréquence d'affichage", "${specs.refreshRateHz} Hz")
                SpecRow(
                    "Capteur d'empreinte / Biométrie",
                    when {
                        tel.isBiometricReady -> "Actif et configuré"
                        specs.hasFingerprintHardware -> "Capteur détecté (à configurer)"
                        else -> "Non présent / verrou PIN actif"
                    },
                )
                SpecRow(
                    "Moteur de vibration (haptique)",
                    if (specs.hasVibratorHardware) "Présent et prêt" else "Absent sur cet appareil",
                )
                SpecRow("Boutons physiques", "Volume +/-, Alimentation & navigation système")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onTestHaptics,
                        enabled = specs.hasVibratorHardware,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("diag_test_haptic_button"),
                    ) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Tester vibration", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FilledTonalButton(
                        onClick = onToggleFlashlight,
                        enabled = tel.hasFlashlight,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("diag_test_flash_button"),
                    ) {
                        Icon(
                            if (uiState.isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(if (uiState.isFlashlightOn) "Flash ON" else "Flash LED", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 4. Photo & Audio
        item {
            SectionHeroCard(
                icon = Icons.Rounded.CameraAlt,
                title = "Photo & Audio",
                subtitle = "${specs.totalCameraCount} capteurs photo • Micro & Haut-parleurs",
                accent = Color(0xFFF59E0B),
            ) {
                SpecRow(
                    "Caméras physiques",
                    if (specs.totalCameraCount > 0) {
                        "${specs.totalCameraCount} modules (${specs.backCameraCount} arrière, ${specs.frontCameraCount} avant)"
                    } else if (tel.hasCamera) "Module caméra présent" else "Aucune caméra détectée",
                )
                SpecRow("Flash LED", if (tel.hasFlashlight) "Disponible" else "Non détecté")
                SpecRow("Microphones", if (tel.hasMicrophone) "Actifs (enregistrement & dictée)" else "Non détecté")
                SpecRow("Haut-parleur / Sortie audio", if (specs.hasAudioOutput) "Sortie audio & DAC actifs" else "Standard")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Ouvrir Caméra", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenVoiceStudio,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Tester Micro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 5. Connectivité et réseaux
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Router,
                title = "Connectivité & Réseaux",
                subtitle = tel.networkLabel,
                accent = Color(0xFF06B6D4),
            ) {
                SpecRow("Modem cellulaire (4G/5G)", presenceLabel(specs.hasTelephonyModem))
                SpecRow("Opérateur / SIM", specs.networkOperatorLabel)
                SpecRow("Wi-Fi", if (specs.hasWifiHardware) (if (tel.hasWifi) "Puce présente • Connecté" else "Puce présente") else "Non présent")
                SpecRow("Bluetooth", presenceLabel(specs.hasBluetoothHardware))
                SpecRow(
                    "NFC (sans contact)",
                    when {
                        specs.hasNfcHardware && specs.isNfcEnabled -> "Présent et activé"
                        specs.hasNfcHardware -> "Présent (désactivé)"
                        else -> "Non présent sur ce modèle"
                    },
                )
                SpecRow("GPS / GNSS", presenceLabel(specs.hasGpsHardware))
                SpecRow("Infrarouge (IR)", presenceLabel(specs.hasIrBlaster))
                SpecRow("UWB (Ultra-Wideband)", presenceLabel(specs.hasUwbHardware))
                SpecRow("Port USB-C / USB Host OTG", presenceLabel(specs.hasUsbHostOtg))
            }
        }

        // 6. Structure et protection
        item {
            SectionHeroCard(
                icon = Icons.Rounded.PhoneAndroid,
                title = "Structure & Protection",
                subtitle = "${specs.deviceManufacturer} ${specs.deviceModel}",
                accent = Color(0xFF64748B),
            ) {
                SpecRow("Fabricant & Modèle", "${specs.deviceManufacturer} ${specs.deviceModel}")
                SpecRow("Capteurs matériels détectés", "${specs.sensorCount} capteurs internes")
                SpecRow("Refroidissement & PMIC", "Surveillance thermique Android active")
            }
        }
    }
}

@Composable
private fun LiveSensorsTabContent(
    sensorCount: Int,
    detectedSensorNames: List<String>,
) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(LiveSensorsSnapshot()) }
    var showAllKernelSensors by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm == null) {
            onDispose { }
        } else {
            val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val gyroSensor = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
            val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            val lightSensor = sm.getDefaultSensor(Sensor.TYPE_LIGHT)
            val proxSensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            val baroSensor = sm.getDefaultSensor(Sensor.TYPE_PRESSURE)
            val tempSensor = sm.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)
            val hrSensor = sm.getDefaultSensor(Sensor.TYPE_HEART_RATE)

            snapshot = snapshot.copy(
                hasAccelerometer = accelSensor != null,
                hasGyroscope = gyroSensor != null,
                hasMagnetometer = magSensor != null,
                hasLight = lightSensor != null,
                hasProximity = proxSensor != null,
                hasBarometer = baroSensor != null,
                hasTemperature = tempSensor != null,
                hasHeartRate = hrSensor != null,
            )

            val lastGravity = FloatArray(3)
            val lastGeo = FloatArray(3)
            var hasGravSample = false
            var hasMagSample = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    if (event == null) return
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, lastGravity, 0, 3)
                            hasGravSample = true
                            val azimuth = computeCompassAzimuth(lastGravity, lastGeo, hasGravSample, hasMagSample)
                            snapshot = snapshot.copy(
                                accelX = event.values[0],
                                accelY = event.values[1],
                                accelZ = event.values[2],
                                compassAzimuthDeg = azimuth ?: snapshot.compassAzimuthDeg,
                            )
                        }

                        Sensor.TYPE_GYROSCOPE -> {
                            snapshot = snapshot.copy(
                                gyroX = event.values[0],
                                gyroY = event.values[1],
                                gyroZ = event.values[2],
                            )
                        }

                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, lastGeo, 0, 3)
                            hasMagSample = true
                            val azimuth = computeCompassAzimuth(lastGravity, lastGeo, hasGravSample, hasMagSample)
                            snapshot = snapshot.copy(
                                magX = event.values[0],
                                magY = event.values[1],
                                magZ = event.values[2],
                                compassAzimuthDeg = azimuth ?: snapshot.compassAzimuthDeg,
                            )
                        }

                        Sensor.TYPE_LIGHT -> {
                            snapshot = snapshot.copy(lightLux = event.values.firstOrNull())
                        }

                        Sensor.TYPE_PROXIMITY -> {
                            snapshot = snapshot.copy(proximityCm = event.values.firstOrNull())
                        }

                        Sensor.TYPE_PRESSURE -> {
                            snapshot = snapshot.copy(pressureHpa = event.values.firstOrNull())
                        }

                        Sensor.TYPE_AMBIENT_TEMPERATURE -> {
                            snapshot = snapshot.copy(ambientTempC = event.values.firstOrNull())
                        }

                        Sensor.TYPE_HEART_RATE -> {
                            snapshot = snapshot.copy(heartRateBpm = event.values.firstOrNull())
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            listOfNotNull(
                accelSensor,
                gyroSensor,
                magSensor,
                lightSensor,
                proxSensor,
                baroSensor,
                tempSensor,
                hrSensor,
            ).forEach { sensor ->
                runCatching { sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) }
            }

            onDispose {
                runCatching { sm.unregisterListener(listener) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("diagnostics_sensors_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Boussole / Magnétomètre réel
        item {
            val az = snapshot.compassAzimuthDeg
            val fieldStrength = sqrt(
                snapshot.magX * snapshot.magX +
                    snapshot.magY * snapshot.magY +
                    snapshot.magZ * snapshot.magZ,
            )
            SectionHeroCard(
                icon = Icons.Rounded.Explore,
                title = "Boussole & Magnétomètre",
                subtitle = if (snapshot.hasMagnetometer) {
                    az?.let { "${it.toInt()}° ${azimuthToCardinal(it)} • ${String.format(Locale.FRANCE, "%.1f", fieldStrength)} µT" }
                        ?: "Calibration en cours…"
                } else {
                    "Magnétomètre non présent sur cet appareil"
                },
                accent = Color(0xFF10B981),
            ) {
                if (snapshot.hasMagnetometer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CompassDialCanvas(azimuthDeg = az ?: 0f)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = az?.let { "${it.toInt()}° (${azimuthToCardinal(it)})" } ?: "— °",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF10B981),
                            )
                            Text(
                                text = "X: ${fmt1(snapshot.magX)}  Y: ${fmt1(snapshot.magY)}  Z: ${fmt1(snapshot.magZ)} µT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Aucun capteur magnétique matériel signalé par Android SensorManager.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Mouvement: Accéléromètre + Gyroscope
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Speed,
                title = "Mouvement (Accéléromètre & Gyroscope)",
                subtitle = "Flux temps réel SensorManager",
                accent = Color(0xFF38BDF8),
            ) {
                SpecRow(
                    "Accéléromètre (m/s²)",
                    if (snapshot.hasAccelerometer) {
                        "X ${fmt2(snapshot.accelX)} • Y ${fmt2(snapshot.accelY)} • Z ${fmt2(snapshot.accelZ)}"
                    } else "Non présent",
                )
                SpecRow(
                    "Gyroscope (rad/s)",
                    if (snapshot.hasGyroscope) {
                        "X ${fmt2(snapshot.gyroX)} • Y ${fmt2(snapshot.gyroY)} • Z ${fmt2(snapshot.gyroZ)}"
                    } else "Non présent",
                )
            }
        }

        // Environnement: Luminosité, Proximité, Baromètre, Température, Fréquence cardiaque
        item {
            SectionHeroCard(
                icon = Icons.Rounded.LightMode,
                title = "Environnement & Capteurs Spéciaux",
                subtitle = "Mesures physiques en direct",
                accent = Color(0xFFF59E0B),
            ) {
                SpecRow(
                    "Luminosité ambiante",
                    if (snapshot.hasLight) {
                        snapshot.lightLux?.let { "${it.toInt()} lux" } ?: "En attente…"
                    } else "Non présent sur ce modèle",
                )
                SpecRow(
                    "Capteur de proximité",
                    if (snapshot.hasProximity) {
                        snapshot.proximityCm?.let { "${fmt1(it)} cm" } ?: "En attente…"
                    } else "Non présent sur ce modèle",
                )
                SpecRow(
                    "Baromètre (pression)",
                    if (snapshot.hasBarometer) {
                        snapshot.pressureHpa?.let { "${fmt1(it)} hPa" } ?: "En attente…"
                    } else "Non présent sur ce modèle",
                )
                SpecRow(
                    "Température ambiante",
                    if (snapshot.hasTemperature) {
                        snapshot.ambientTempC?.let { "${fmt1(it)} °C" } ?: "En attente…"
                    } else "Non présent sur ce modèle",
                )
                SpecRow(
                    "Fréquence cardiaque",
                    if (snapshot.hasHeartRate) {
                        snapshot.heartRateBpm?.let { "${it.toInt()} BPM" } ?: "En attente…"
                    } else "Non présent sur ce modèle",
                )
            }
        }

        // Liste complète du noyau Android
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null, tint = Color(0xFF38BDF8))
                            Text("Inventaire noyau ($sensorCount capteurs)", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(onClick = { showAllKernelSensors = !showAllKernelSensors }) {
                            Text(if (showAllKernelSensors) "Masquer" else "Afficher")
                            Icon(
                                if (showAllKernelSensors) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAllKernelSensors) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            if (detectedSensorNames.isEmpty()) {
                                Text(
                                    text = "Aucun capteur matériel exposé.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                detectedSensorNames.forEachIndexed { idx, name ->
                                    Text(
                                        text = "${idx + 1}. $name",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoftwareAndArchitectureTabContent(
    uiState: PhoneUiState,
    onCheckUpdates: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenPersonalCloud: () -> Unit,
) {
    val context = LocalContext.current
    val tel = uiState.physicalTelemetry
    val specs = tel.hardwareSpecs
    val camGranted = hasRuntimePermissionGranted(context, Manifest.permission.CAMERA)
    val micGranted = hasRuntimePermissionGranted(context, Manifest.permission.RECORD_AUDIO)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("diagnostics_software_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 2.1 Système
        item {
            SectionHeroCard(
                icon = Icons.Rounded.SystemUpdate,
                title = "Système d'Exploitation & Noyau",
                subtitle = "Android ${specs.androidVersionRelease} (API ${specs.sdkInt}) • OMISSI OS",
                accent = Color(0xFF38BDF8),
            ) {
                SpecRow("OS & Interface", "Android ${specs.androidVersionRelease} + OMISSI ${uiState.appVersionLabel}")
                SpecRow("Noyau (Kernel)", "Linux ${specs.kernelVersion}")
                SpecRow("Bootloader", specs.bootloaderVersion)
                SpecRow("Build / Firmware", specs.buildDisplay)
                SpecRow("Correctif sécurité Android", specs.securityPatchLevel)
                SpecRow("Mises à jour OTA & Recovery", "Partition système gérée par Android + OTA OMISSI")
                OutlinedButton(
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("Vérifier les mises à jour OMISSI")
                }
            }
        }

        // 2.2 Sécurité
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Security,
                title = "Sécurité, Chiffrement & Permissions",
                subtitle = if (specs.isStorageEncrypted) "Stockage chiffré & vérifié" else "Protection logicielle",
                accent = Color(0xFF10B981),
            ) {
                SpecRow(
                    "Zone sécurisée (TEE / StrongBox)",
                    if (specs.hasStrongBoxTee) "StrongBox HSM + TEE actif" else "TEE Android (Keystore matériel)",
                )
                SpecRow("Chiffrement du stockage", specs.encryptionLabel)
                SpecRow(
                    "Verrouillage & Biométrie",
                    buildString {
                        append(if (specs.isDeviceSecureLock) "Écran appareil protégé" else "Écran standard")
                        append(" • PIN OMISSI ")
                        append(if (uiState.isPinConfigured) "configuré" else "à définir")
                    },
                )
                SpecRow("Permission Caméra", if (camGranted) "Accordée" else "À la demande")
                SpecRow("Permission Microphone", if (micGranted) "Accordée" else "À la demande")
                SpecRow("Sécurité Play Protect & Médias", "Sélecteur Photo sans permission large (conforme Play)")
                FilledTonalButton(
                    onClick = onOpenAppPermissions,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Rounded.GppGood, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Gérer les permissions Android")
                }
            }
        }

        // 2.3 Applications & Données stockées
        item {
            SectionHeroCard(
                icon = Icons.Rounded.Info,
                title = "Applications & Données Stockées",
                subtitle = "${uiState.installedVirtualApps.size} apps virtuelles + suite système",
                accent = Color(0xFFF59E0B),
            ) {
                SpecRow("Apps système OMISSI", "Téléphone, Messages, Caméra, Galerie, Horloge, Notes, Paramètres")
                SpecRow("Apps virtuelles (Play Store)", "${uiState.installedVirtualApps.size} installées + accès Google Play Store")
                SpecRow("Contacts, SMS & Appels", "${uiState.contacts.size} contacts • ${uiState.messageThreads.size} fils • ${uiState.callLogs.size} appels")
                SpecRow("Photos, Audio & Documents", "${uiState.virtualStorageStats.totalFilesCount} fichiers (${formatBytesFr(uiState.virtualStorageStats.totalUsedBytes)})")
                SpecRow(
                    "Compte & Sauvegarde Cloud",
                    when {
                        uiState.customServerEnabled && uiState.customServerUrl.isNotBlank() ->
                            "Serveur indépendant (${uiState.customServerUrl})"
                        uiState.cloudAccountEmail != null -> uiState.cloudAccountEmail
                        else -> "Mode local chiffré sur l'appareil"
                    },
                )
            }
        }

        // 3. Ce qu'un smartphone ne contient pas
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diag_exclusions_card"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = "Ce qu'un smartphone ne contient pas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "• Pas de base de données centralisée de milliers d'usagers\n" +
                            "• Pas de back-office administratif\n" +
                            "• Pas de serveur web public hébergé sur l'appareil\n" +
                            "• Pas d'infrastructure réseau à l'échelle d'une ville",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Pour vendre du stockage (1 000 Go) ou héberger plusieurs clients, le smartphone reste votre poste de pilotage : les données des usagers doivent être stockées dans « Mon Cloud » (Firebase ou votre Serveur Indépendant).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FilledTonalButton(
                        onClick = onOpenPersonalCloud,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("diag_open_personal_cloud_button"),
                    ) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Ouvrir Mon Serveur Indépendant →")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeroCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f),
        )
    }
}

@Composable
private fun CompassDialCanvas(azimuthDeg: Float) {
    Canvas(modifier = Modifier.size(68.dp)) {
        val r = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x3310B981), Color(0x1110B981))),
            radius = r,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = Color(0xFF10B981),
            radius = r - 2.dp.toPx(),
            center = Offset(cx, cy),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
        )
        val rad = (-azimuthDeg - 90f) * (PI.toFloat() / 180f)
        val nx = cx + cos(rad) * (r * 0.68f)
        val ny = cy + sin(rad) * (r * 0.68f)
        val sx = cx - cos(rad) * (r * 0.35f)
        val sy = cy - sin(rad) * (r * 0.35f)
        drawLine(Color(0xFFEF4444), Offset(cx, cy), Offset(nx, ny), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.7f), Offset(cx, cy), Offset(sx, sy), 2.5.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White, 3.dp.toPx(), Offset(cx, cy))
    }
}

private fun presenceLabel(present: Boolean): String = if (present) "Présent" else "Non présent sur ce modèle"

private fun fmt1(v: Float): String = String.format(Locale.FRANCE, "%.1f", v)

private fun fmt2(v: Float): String = String.format(Locale.FRANCE, "%.2f", v)

private fun computeCompassAzimuth(
    gravity: FloatArray,
    geomagnetic: FloatArray,
    hasGrav: Boolean,
    hasMag: Boolean,
): Float? {
    if (!hasGrav || !hasMag) return null
    val rMat = FloatArray(9)
    val iMat = FloatArray(9)
    val ok = SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)
    if (!ok) return null
    val orientation = FloatArray(3)
    SensorManager.getOrientation(rMat, orientation)
    val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
    return ((deg + 360f) % 360f)
}

private fun azimuthToCardinal(deg: Float): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    val index = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return dirs[index]
}
