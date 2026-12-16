package com.example.ui.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.update.AppUpdateStatus
import com.example.update.GitHubReleaseUpdateChecker
import com.example.update.readInstalledPackageIdentity

@Composable
fun SettingsAppScreen(
    uiState: PhoneUiState,
    onToggleWifi: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onSelectSpace: (PhoneSpace) -> Unit,
    onOpenMemory: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onVerifyAndUpdatePin: (String, String) -> Boolean = { _, _ -> false },
    onSignOut: () -> Unit = {},
    onToggleAod: () -> Unit = {},
    onToggleAutoRotate: () -> Unit = {},
    onTogglePowerSaving: () -> Unit = {},
    onSelectGalaxyMode: (GalaxyMode) -> Unit = {},
    onOpenPersonalCloud: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Paramètres", style = MaterialTheme.typography.headlineSmall)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsToggleCard(
                icon = Icons.Rounded.Wifi,
                title = "Wi-Fi",
                subtitle = if (uiState.isWifiEnabled) "Connecté à Studio-5G" else "Désactivé",
                checked = uiState.isWifiEnabled,
                onCheckedChange = { onToggleWifi() },
            )

            SettingsToggleCard(
                icon = Icons.Rounded.Bluetooth,
                title = "Bluetooth",
                subtitle = if (uiState.isBluetoothEnabled) "Activé • 2 appareils prêts" else "Désactivé",
                checked = uiState.isBluetoothEnabled,
                onCheckedChange = { onToggleBluetooth() },
            )

            SettingsToggleCard(
                icon = Icons.Rounded.DarkMode,
                title = "Thème sombre",
                subtitle = if (uiState.isDarkTheme) "Activé" else "Mode clair actif",
                checked = uiState.isDarkTheme,
                onCheckedChange = { onToggleDarkTheme() },
                testTag = "settings_dark_mode_switch",
            )

            SettingsToggleCard(
                icon = Icons.Rounded.Visibility,
                title = "Always On Display (AOD)",
                subtitle = if (uiState.isAodEnabled) "Horloge et icônes OLED actifs sur écran verrouillé" else "Désactivé",
                checked = uiState.isAodEnabled,
                onCheckedChange = { onToggleAod() },
                testTag = "settings_aod_switch",
            )

            SettingsToggleCard(
                icon = Icons.Rounded.ScreenRotation,
                title = "Rotation automatique",
                subtitle = if (uiState.isAutoRotate) "Portrait & Paysage automatiques" else "Verrouillé en portrait",
                checked = uiState.isAutoRotate,
                onCheckedChange = { onToggleAutoRotate() },
                testTag = "settings_autorotate_switch",
            )

            SettingsToggleCard(
                icon = Icons.Rounded.BatterySaver,
                title = "Économie d'énergie",
                subtitle = if (uiState.isPowerSaving) "Luminosité optimisée et autonomie prolongée" else "Performance Galaxy standard",
                checked = uiState.isPowerSaving,
                onCheckedChange = { onTogglePowerSaving() },
                testTag = "settings_power_saving_switch",
            )

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = uiState.activeGalaxyMode.accentColor,
                        )
                        Column {
                            Text("Modes & Routines Galaxy", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Mode actif : ${uiState.activeGalaxyMode.label} • ${uiState.activeGalaxyMode.subtitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GalaxyMode.entries, key = { it.name }) { mode ->
                            val selected = uiState.activeGalaxyMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) mode.accentColor else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectGalaxyMode(mode) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.BrightnessHigh, contentDescription = null)
                        Text("Luminosité", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${(uiState.brightness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Slider(
                        value = uiState.brightness,
                        onValueChange = onBrightnessChange,
                        valueRange = 0.2f..1f,
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Espaces & Profils", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Espace actif : ${uiState.activeSpace.label} (${uiState.activeSpace.subtitle})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PhoneSpace.entries.forEach { space ->
                            val selected = uiState.activeSpace == space
                            val icon = when (space) {
                                PhoneSpace.PERSONAL -> Icons.Rounded.Person
                                PhoneSpace.WORK -> Icons.Rounded.Work
                                PhoneSpace.PRIVATE -> Icons.Rounded.Shield
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectSpace(space) },
                                color = if (selected) space.accentColor else MaterialTheme.colorScheme.surface,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF151321) else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = space.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = if (selected) Color(0xFF151321) else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val ramUsedGb = uiState.ramUsedMb / 1024f
            val storageUsedGb = uiState.storageSystemGb + uiState.storageAppsGb +
                uiState.storageMediaGb + uiState.storageDocsGb + (uiState.storageCacheMb / 1024f)
            val storageProgress = (storageUsedGb / uiState.storageTotalGb).coerceIn(0.05f, 1f)

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier.clickable(onClick = onOpenMemory),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = Color(0xFF10B981))
                        Text("Mémoire & Stockage", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${String.format(java.util.Locale.FRANCE, "%.1f", ramUsedGb)} / ${uiState.ramTotalGb.toInt()} Go RAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10B981),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { storageProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Stockage : ${String.format(java.util.Locale.FRANCE, "%.1f", storageUsedGb)} / ${uiState.storageTotalGb.toInt()} Go",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Gérer →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.BatteryStd, contentDescription = null, tint = Color(0xFF10B981))
                    Column {
                        Text("Batterie", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (uiState.isCharging) {
                                "${uiState.batteryLevel}% • En charge secteur"
                            } else {
                                "${uiState.batteryLevel}% • Autonomie active"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier.clickable(onClick = onOpenPersonalCloud),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = if (uiState.customServerEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mon Serveur Indépendant & Cloud", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (uiState.customServerEnabled && uiState.customServerUrl.isNotBlank()) {
                                "Actif • ${uiState.customServerUrl}"
                            } else {
                                "Configurer votre propre serveur 1 To+ ou Firebase"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenPersonalCloud,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_open_personal_cloud_button"),
                    ) {
                        Text("Ouvrir")
                    }
                }
            }

            if (uiState.cloudSyncActive) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFF10B981))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compte & Stockage Cloud", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = uiState.cloudAccountEmail ?: "Session Google active",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Mémoire & données indépendantes de l'appareil",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF10B981),
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("Se déconnecter du compte")
                        }
                    }
                }
            }

            val context = LocalContext.current
            var showPinDialog by remember { mutableStateOf(false) }
            var currentPinInput by remember { mutableStateOf("") }
            var newPinInput by remember { mutableStateOf("") }
            var confirmPinInput by remember { mutableStateOf("") }
            var pinDialogError by remember { mutableStateOf<String?>(null) }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sécurité & Code PIN", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (uiState.isPinConfigured) {
                                    "Votre code personnel à 4 chiffres est actif."
                                } else {
                                    "Aucun code défini — choisissez votre propre code à 4 chiffres."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            currentPinInput = ""
                            newPinInput = ""
                            confirmPinInput = ""
                            pinDialogError = null
                            showPinDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_pin_button"),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (uiState.isPinConfigured) "Modifier mon code PIN" else "Choisir mon code PIN",
                        )
                    }
                }
            }

            if (showPinDialog) {
                AlertDialog(
                    onDismissRequest = { showPinDialog = false },
                    title = {
                        Text(if (uiState.isPinConfigured) "Modifier mon code PIN" else "Choisir mon code PIN")
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.isPinConfigured) {
                                OutlinedTextField(
                                    value = currentPinInput,
                                    onValueChange = { input ->
                                        if (input.length <= 4 && input.all(Char::isDigit)) {
                                            currentPinInput = input
                                            pinDialogError = null
                                        }
                                    },
                                    label = { Text("Code actuel (4 chiffres)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                )
                            }
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { input ->
                                    if (input.length <= 4 && input.all(Char::isDigit)) {
                                        newPinInput = input
                                        pinDialogError = null
                                    }
                                },
                                label = { Text("Nouveau code à 4 chiffres") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            )
                            OutlinedTextField(
                                value = confirmPinInput,
                                onValueChange = { input ->
                                    if (input.length <= 4 && input.all(Char::isDigit)) {
                                        confirmPinInput = input
                                        pinDialogError = null
                                    }
                                },
                                label = { Text("Confirmer le nouveau code") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            )
                            if (pinDialogError != null) {
                                Text(
                                    text = pinDialogError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = newPinInput.length == 4 && confirmPinInput.length == 4 &&
                                (!uiState.isPinConfigured || currentPinInput.length == 4),
                            onClick = {
                                if (newPinInput != confirmPinInput) {
                                    pinDialogError = "Les deux codes ne correspondent pas."
                                } else if (!onVerifyAndUpdatePin(currentPinInput, newPinInput)) {
                                    pinDialogError = "Code PIN actuel incorrect."
                                } else {
                                    showPinDialog = false
                                    Toast.makeText(context, "Code PIN personnel enregistré", Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) {
                            Text("Enregistrer")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showPinDialog = false }) {
                            Text("Annuler")
                        }
                    },
                )
            }

            val updateStatus = uiState.appUpdateStatus
            val packageIdentity = remember(context) { readInstalledPackageIdentity(context) }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ),
                border = if (updateStatus is AppUpdateStatus.UpdateAvailable) {
                    BorderStroke(1.dp, Color(0xFFF59E0B))
                } else null,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = if (updateStatus is AppUpdateStatus.UpdateAvailable) Color(0xFFF59E0B) else Color(0xFF38BDF8),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mise à jour sans désinstallation", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Version installée : ${uiState.appVersionLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${packageIdentity.channelLabel} • ${packageIdentity.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Signature SHA-256 : ${packageIdentity.signatureSha256Short}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Utilisez toujours le même canal (Téléchargement APK Debug ou GitHub Releases) : Android affichera « Mettre à jour » sans rien désinstaller ni effacer vos données.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    val statusText = when (updateStatus) {
                        AppUpdateStatus.Idle -> "OMISSI Web se met à jour en direct. Vérifiez aussi la dernière version Android."
                        AppUpdateStatus.Checking -> "Vérification des mises à jour en cours…"
                        AppUpdateStatus.UpToDate -> "Votre application OMISSI est à jour."
                        is AppUpdateStatus.UpdateAvailable ->
                            "Nouvelle version ${updateStatus.info.versionName} prête (mise à jour directe sans désinstaller) !"
                        is AppUpdateStatus.Error ->
                            "Vérification indisponible (${updateStatus.message})"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (updateStatus) {
                            is AppUpdateStatus.UpdateAvailable -> Color(0xFFFBBF24)
                            AppUpdateStatus.UpToDate -> Color(0xFF10B981)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )

                    if (updateStatus is AppUpdateStatus.UpdateAvailable) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateStatus.info.apkUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "Aucun navigateur disponible", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_download_update_button"),
                        ) {
                            Text("Mettre à jour (${updateStatus.info.versionName}) sans désinstaller")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            enabled = updateStatus !is AppUpdateStatus.Checking,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_check_updates_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Vérifier")
                        }
                        OutlinedButton(
                            onClick = {
                                val shareUrl = (updateStatus as? AppUpdateStatus.UpdateAvailable)?.info?.releaseUrl
                                    ?: GitHubReleaseUpdateChecker.DEFAULT_RELEASE_PAGE_URL
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Installez OMISSI sur Android :\n$shareUrl",
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Partager OMISSI"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_share_app_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Partager OMISSI")
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                ),
                modifier = Modifier
                    .clickable(onClick = onOpenDiagnostics)
                    .testTag("settings_about_diagnostics_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("À propos, Composants & Capteurs", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.signature_credit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "${uiState.physicalTelemetry.hardwareSpecs.socName} • Android ${uiState.physicalTelemetry.hardwareSpecs.androidVersionRelease} • ${uiState.appVersionLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Inspecter →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            )
        }
    }
}

@Composable
fun CalculatorAppScreen(
    uiState: PhoneUiState,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "−"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ".", "", ""),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF111827))
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = uiState.calcExpression.ifEmpty { "0" },
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp),
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.End,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.calcResult,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("calculator_result"),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val isOperator = key in listOf("÷", "×", "−", "+", "=")
                            val isUtility = key in listOf("C", "⌫")
                            val bg = when {
                                key == "=" -> Color(0xFFF97316)
                                isOperator -> Color(0xFF334155)
                                isUtility -> Color(0xFF475569)
                                else -> Color(0xFF1F2937)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(if (key == "0") 2f else 1f)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        val mapped = if (key == "−") "-" else key
                                        onKeyPress(mapped)
                                    }
                                    .testTag("calc_key_$key"),
                                color = bg,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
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
fun NotesAppScreen(
    uiState: PhoneUiState,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var titleDraft by remember { mutableStateOf("") }
    var contentDraft by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Notes", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${uiState.notes.size} notes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.notes, key = { it.id }) { note ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(note.tagColor),
                                    )
                                    Text(note.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = note.updatedAt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteNote(note.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nouvelle note")
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nouvelle note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Titre") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = contentDraft,
                        onValueChange = { contentDraft = it },
                        label = { Text("Contenu") },
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddNote(titleDraft, contentDraft)
                        titleDraft = ""
                        contentDraft = ""
                        showAddDialog = false
                    },
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Annuler")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockAppScreen(
    uiState: PhoneUiState,
    onToggleAlarm: (String) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Alarmes") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Chronomètre") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${uiState.currentTimeText}:${uiState.currentSecondsText}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "${uiState.currentDateText} • Abidjan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                items(uiState.alarms, key = { it.id }) { alarm ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = alarm.time,
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    text = "${alarm.label} • ${alarm.days}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = alarm.enabled,
                                onCheckedChange = { onToggleAlarm(alarm.id) },
                            )
                        }
                    }
                }
            }
        } else {
            val totalSecs = uiState.stopwatchMillis / 1000
            val mins = totalSecs / 60
            val secs = totalSecs % 60
            val hundredths = (uiState.stopwatchMillis % 1000) / 10
            val formatted = String.format("%02d:%02d.%02d", mins, secs, hundredths)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = Modifier.height(32.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = onToggleStopwatch,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = if (uiState.isStopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(if (uiState.isStopwatchRunning) "Pause" else "Démarrer")
                    }
                    FilledTonalButton(
                        onClick = onResetStopwatch,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Réinitialiser")
                    }
                }
            }
        }
    }
}
