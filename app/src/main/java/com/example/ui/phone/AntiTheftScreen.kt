package com.example.ui.phone

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.antitheft.DeviceLocationPing
import com.example.antitheft.ProtectedDevice
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AntiTheftScreen(
    uiState: PhoneUiState,
    onRefreshPermissions: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onRegisterOrRefreshGps: () -> Unit,
    onSaveConfig: (deviceName: String, lostMessage: String, emergencyPhone: String) -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSelectTrackedDevice: (String) -> Unit,
    onSetRemoteLostMode: (deviceId: String, enabled: Boolean) -> Unit,
    onSetRemoteRingAlarm: (deviceId: String, enabled: Boolean) -> Unit,
    onDeleteDevice: (String) -> Unit,
    onOpenInAppMap: (ProtectedDevice) -> Unit,
    onOpenInMaps: (ProtectedDevice) -> Unit,
    onShareLocation: (ProtectedDevice) -> Unit,
    onDialImeiHelper: (String) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var deviceNameDraft by remember(uiState.currentAntiTheftDeviceName) {
        mutableStateOf(uiState.currentAntiTheftDeviceName)
    }
    var lostMessageDraft by remember(uiState.currentAntiTheftLostMessage) {
        mutableStateOf(uiState.currentAntiTheftLostMessage)
    }
    var emergencyPhoneDraft by remember(uiState.currentAntiTheftEmergencyPhone) {
        mutableStateOf(uiState.currentAntiTheftEmergencyPhone)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        onRefreshPermissions()
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRegisterOrRefreshGps()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        onRefreshPermissions()
    }

    val requestLocationAndLocate = {
        if (uiState.hasAntiTheftLocationPermission) {
            onRegisterOrRefreshGps()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val currentDevice = uiState.protectedDevices.firstOrNull {
        it.id == uiState.currentAntiTheftDeviceId || it.isCurrentDevice
    }
    val trackedDevice = uiState.protectedDevices.firstOrNull {
        it.id == uiState.selectedTrackedDeviceId
    } ?: uiState.protectedDevices.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .widthIn(max = 680.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF064E3B), Color(0xFF0F172A)),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = stringResource(R.string.antitheft_app_title),
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.antitheft_app_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = if (uiState.cloudSyncActive) {
                            "Lié à ${uiState.cloudAccountEmail ?: "votre compte Google"}"
                        } else {
                            "Mode local • Enregistrement sur cet appareil"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA7F3D0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Cet appareil") },
                modifier = Modifier.testTag("antitheft_tab_this_device"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Mes appareils (${uiState.protectedDevices.size})") },
                modifier = Modifier.testTag("antitheft_tab_my_devices"),
            )
        }

        AnimatedVisibility(visible = uiState.antiTheftStatusMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = uiState.antiTheftStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissStatus) {
                        Text("OK", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.currentAntiTheftProtectionEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.currentAntiTheftProtectionEnabled) {
                                            "Protection active"
                                        } else {
                                            "Protection désactivée"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Enregistre la position GPS de VOTRE téléphone sur votre espace OMISSI.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.currentAntiTheftProtectionEnabled,
                                    onCheckedChange = { wantEnable ->
                                        if (wantEnable && !uiState.hasAntiTheftLocationPermission) {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                ),
                                            )
                                        } else {
                                            onToggleProtection(wantEnable)
                                        }
                                    },
                                    modifier = Modifier.testTag("antitheft_protection_switch"),
                                )
                            }

                            if (!uiState.isAntiTheftLocationEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0x33F59E0B),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "GPS Android désactivé dans les réglages.",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = onOpenLocationSettings,
                                            modifier = Modifier.testTag("antitheft_open_gps_settings"),
                                        ) {
                                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Activer")
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = requestLocationAndLocate,
                                enabled = !uiState.isAntiTheftCapturingLocation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF059669),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("antitheft_locate_now_button"),
                            ) {
                                if (uiState.isAntiTheftCapturingLocation) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text("Acquisition GPS en cours...")
                                } else {
                                    Icon(Icons.Rounded.GpsFixed, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("Localiser & synchroniser maintenant", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (currentDevice != null) {
                                val hasFix = currentDevice.latitude != 0.0 || currentDevice.longitude != 0.0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (hasFix) {
                                            "${String.format(Locale.US, "%.5f", currentDevice.latitude)}, ${String.format(Locale.US, "%.5f", currentDevice.longitude)} (±${currentDevice.accuracyMeters.toInt()} m)"
                                        } else {
                                            "Aucune position enregistrée"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = "${currentDevice.batteryLevel}% • ${currentDevice.networkType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Identité & Mode Perdu",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            OutlinedTextField(
                                value = deviceNameDraft,
                                onValueChange = { deviceNameDraft = it },
                                label = { Text("Nom de cet appareil") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("antitheft_device_name_input"),
                            )
                            OutlinedTextField(
                                value = emergencyPhoneDraft,
                                onValueChange = { emergencyPhoneDraft = it },
                                label = { Text("Numéro à appeler si retrouvé (ex: +225...)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("antitheft_emergency_phone_input"),
                            )
                            OutlinedTextField(
                                value = lostMessageDraft,
                                onValueChange = { lostMessageDraft = it },
                                label = { Text("Message affiché en Mode Perdu") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("antitheft_lost_message_input"),
                            )
                            FilledTonalButton(
                                onClick = {
                                    onSaveConfig(deviceNameDraft, lostMessageDraft, emergencyPhoneDraft)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("antitheft_save_config_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Enregistrer ces informations")
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x243B82F6),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, Color(0x553B82F6)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Conseil sécurité Honor / Côte d'Ivoire",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "• Gardez votre numéro IMEI (*#06#) en lieu sûr pour bloquer le téléphone auprès des opérateurs (Orange, MTN, Moov) et de la police en cas de vol.\n" +
                                    "• Installez OMISSI avec le même compte Google sur un autre téléphone ou celui d'un proche de confiance pour localiser et faire sonner votre appareil à distance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { onDialImeiHelper("*#06#") },
                                modifier = Modifier.testTag("antitheft_imei_helper_button"),
                            ) {
                                Text("Afficher mon IMEI (*#06#)")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.protectedDevices.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(36.dp))
                                Text(
                                    text = "Aucun téléphone enregistré sur ce compte",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Activez la protection dans l'onglet « Cet appareil » pour suivre vos téléphones sur la carte.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(onClick = { selectedTab = 0 }) {
                                    Text("Protéger cet appareil")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.protectedDevices, key = { it.id }) { dev ->
                                val selected = dev.id == trackedDevice?.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) Color(0xFF059669) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectTrackedDevice(dev.id) }
                                        .testTag("antitheft_device_chip_${dev.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhoneAndroid,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (dev.isCurrentDevice) "${dev.deviceName} (Ici)" else dev.deviceName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (trackedDevice != null) {
                        item {
                            AntiTheftRadarMap(
                                device = trackedDevice,
                                pings = uiState.selectedDevicePings,
                                onMapClick = { onOpenInAppMap(trackedDevice) },
                            )
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(
                                                    imageVector = if (trackedDevice.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                                    contentDescription = null,
                                                    tint = Color(0xFF10B981),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = "${trackedDevice.batteryLevel}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Wifi,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = trackedDevice.networkType,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                        if (trackedDevice.isCurrentDevice) {
                                            IconButton(
                                                onClick = requestLocationAndLocate,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("antitheft_refresh_device_gps"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = "Actualiser GPS",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { onOpenInAppMap(trackedDevice) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF0381FE),
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("antitheft_open_inapp_map_button"),
                                        ) {
                                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Voir carte")
                                        }
                                        FilledTonalButton(
                                            onClick = { onOpenInMaps(trackedDevice) },
                                            modifier = Modifier.testTag("antitheft_open_maps_button"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Ouvrir dans navigateur ou Maps", modifier = Modifier.size(16.dp))
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                val coords = "${String.format(Locale.US, "%.6f", trackedDevice.latitude)}, ${String.format(Locale.US, "%.6f", trackedDevice.longitude)}"
                                                val cb = context.getSystemService(ClipboardManager::class.java)
                                                cb?.setPrimaryClip(ClipData.newPlainText("GPS OMISSI", coords))
                                                Toast.makeText(context, "GPS copié : $coords", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.testTag("antitheft_copy_gps_button"),
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier GPS", modifier = Modifier.size(16.dp))
                                        }
                                        FilledTonalButton(
                                            onClick = { onShareLocation(trackedDevice) },
                                            modifier = Modifier.testTag("antitheft_share_gps_button"),
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Partager position", modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { onSetRemoteRingAlarm(trackedDevice.id, !trackedDevice.ringAlarm) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (trackedDevice.ringAlarm) Color(0xFFDC2626) else Color(0xFFEA580C),
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("antitheft_remote_ring_button"),
                                        ) {
                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (trackedDevice.ringAlarm) "Couper alarme" else "Faire sonner")
                                        }

                                        Button(
                                            onClick = { onSetRemoteLostMode(trackedDevice.id, !trackedDevice.lostMode) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (trackedDevice.lostMode) Color(0xFF059669) else Color(0xFF991B1B),
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("antitheft_remote_lost_button"),
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (trackedDevice.lostMode) "Déverrouiller" else "Mode Perdu")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        TextButton(
                                            onClick = { onDeleteDevice(trackedDevice.id) },
                                            modifier = Modifier.testTag("antitheft_delete_device_button"),
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Retirer cet appareil", color = Color(0xFFFCA5A5))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Historique récent des positions (${uiState.selectedDevicePings.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }

                        if (uiState.selectedDevicePings.isEmpty()) {
                            item {
                                Text(
                                    text = "Aucun point enregistré pour cet appareil.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(uiState.selectedDevicePings, key = { it.id }) { ping ->
                                PingHistoryRow(ping = ping)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PingHistoryRow(ping: DeviceLocationPing) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.GpsFixed,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${String.format(Locale.US, "%.5f", ping.latitude)}, ${String.format(Locale.US, "%.5f", ping.longitude)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${ping.recordedLabel} • ${ping.source} (±${ping.accuracyMeters.toInt()} m)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${ping.batteryLevel}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
