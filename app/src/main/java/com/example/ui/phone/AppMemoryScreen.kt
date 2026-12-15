package com.example.ui.phone

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.formatBytesFr
import java.util.Locale

@Composable
fun AppMemoryScreen(
    uiState: PhoneUiState,
    onOptimizeMemory: () -> Unit,
    onCleanCache: () -> Unit,
    onStopProcess: (String) -> Unit,
    onRefreshTelemetry: () -> Unit = {},
    onImportPhysicalUris: (List<android.net.Uri>) -> Unit = {},
    onOpenFilesApp: () -> Unit = {},
    onOpenPersonalCloud: () -> Unit = {},
    onOpenCameraApp: () -> Unit = {},
    onOpenVoiceApp: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onToggleCloudProvider: (String) -> Unit = {},
    onOpenCloudProvider: (CloudStorageProvider) -> Unit = {},
    onDismissCloudError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedCloudCategory by remember { mutableStateOf(CloudStorageCategory.ALL) }
    var showExternalCloudSites by remember { mutableStateOf(false) }
    val filteredCloudProviders = remember(selectedCloudCategory) {
        if (selectedCloudCategory == CloudStorageCategory.ALL) {
            SamplePhoneData.reliableCloudProviders
        } else {
            SamplePhoneData.reliableCloudProviders.filter { selectedCloudCategory in it.categories }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportPhysicalUris(uris)
        }
    }

    val tel = uiState.physicalTelemetry
    val vStats = uiState.virtualStorageStats
    val activatedCloudGb = SamplePhoneData.reliableCloudProviders
        .filter { it.id in uiState.activeCloudProviderIds }
        .sumOf { it.freeGb }

    val ramUsedGb = uiState.ramUsedMb / 1024f
    val ramFraction by animateFloatAsState(
        targetValue = (ramUsedGb / uiState.ramTotalGb.coerceAtLeast(1f)).coerceIn(0.06f, 1f),
        animationSpec = tween(420),
        label = "ram_progress",
    )

    val physicalTotalGb = if (tel.isLiveHardware) tel.physicalStorageTotalGb else uiState.storageTotalGb
    val physicalUsedGb = if (tel.isLiveHardware) {
        tel.physicalStorageUsedGb
    } else {
        uiState.storageSystemGb + uiState.storageAppsGb + uiState.storageMediaGb + uiState.storageDocsGb + (uiState.storageCacheMb / 1024f)
    }
    val physicalFreeGb = (physicalTotalGb - physicalUsedGb).coerceAtLeast(0f)
    val physicalFraction by animateFloatAsState(
        targetValue = (physicalUsedGb / physicalTotalGb.coerceAtLeast(1f)).coerceIn(0.05f, 1f),
        animationSpec = tween(420),
        label = "physical_storage_progress",
    )

    val virtualFraction by animateFloatAsState(
        targetValue = (vStats.totalUsedBytes.toFloat() / vStats.virtualQuotaBytes.coerceAtLeast(1L).toFloat()).coerceIn(0.03f, 1f),
        animationSpec = tween(420),
        label = "virtual_storage_progress",
    )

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
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = Color(0xFF10B981))
                    Column {
                        Text("Mémoire & Stockage", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (tel.isLiveHardware) "Capteurs téléphone en temps réel" else "Système OMISSI",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10B981),
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.cloudSyncError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x26EF4444),
                        border = BorderStroke(1.dp, Color(0x66EF4444)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                            Text(
                                text = uiState.cloudSyncError,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissCloudError,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fermer l'alerte cloud", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(visible = uiState.lastMemoryCleanupLabel != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_cleanup_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1F10B981),
                        border = BorderStroke(1.dp, Color(0x5510B981)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                            Text(
                                text = uiState.lastMemoryCleanupLabel.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            // 0. Samsung One UI Maintenance de l'appareil (Device Care Score Ring)
            item {
                val ramLoadPenalty = ((ramUsedGb / uiState.ramTotalGb.coerceAtLeast(1f)) * 16f).toInt()
                val cachePenalty = (uiState.storageCacheMb / 400).coerceAtMost(14)
                val deviceCareScore = (100 - ramLoadPenalty - cachePenalty + if (uiState.isPowerSaving) 4 else 0)
                    .coerceIn(58, 99)
                val scoreFraction by animateFloatAsState(
                    targetValue = deviceCareScore / 100f,
                    animationSpec = tween(600),
                    label = "device_care_score",
                )
                val scoreColor = when {
                    deviceCareScore >= 85 -> Color(0xFF10B981)
                    deviceCareScore >= 72 -> Color(0xFF0381FE)
                    else -> Color(0xFFF59E0B)
                }
                val scoreLabel = when {
                    deviceCareScore >= 85 -> "Excellent"
                    deviceCareScore >= 72 -> "Bon"
                    else -> "À optimiser"
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("galaxy_device_care_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(86.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 9.dp.toPx()
                                    drawArc(
                                        color = scoreColor.copy(alpha = 0.18f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    )
                                    drawArc(
                                        color = scoreColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * scoreFraction,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$deviceCareScore",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColor,
                                    )
                                    Text(
                                        text = "/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Maintenance Galaxy", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$scoreLabel • ${uiState.activeGalaxyMode.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scoreColor,
                                )
                                Text(
                                    text = "RAM libre : ${String.format(Locale.FRANCE, "%.1f", (uiState.ramTotalGb - ramUsedGb).coerceAtLeast(0f))} Go • Cache : ${uiState.storageCacheMb} Mo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DeviceCareMiniTile(
                                icon = Icons.Rounded.BatteryStd,
                                label = "Batterie",
                                value = "${uiState.batteryLevel}%",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.weight(1f),
                            )
                            DeviceCareMiniTile(
                                icon = Icons.Rounded.Storage,
                                label = "Stockage",
                                value = "${String.format(Locale.FRANCE, "%.0f", physicalFreeGb)} Go libre",
                                tint = Color(0xFF0381FE),
                                modifier = Modifier.weight(1f),
                            )
                            DeviceCareMiniTile(
                                icon = Icons.Rounded.Memory,
                                label = "RAM",
                                value = "${String.format(Locale.FRANCE, "%.1f", ramUsedGb)} Go",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.weight(1f),
                            )
                            DeviceCareMiniTile(
                                icon = Icons.Rounded.Security,
                                label = "Knox",
                                value = "Protégé",
                                tint = Color(0xFF818CF8),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Button(
                            onClick = onOptimizeMemory,
                            enabled = !uiState.isOptimizingMemory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("memory_device_care_optimize_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(if (uiState.isOptimizingMemory) "Optimisation Galaxy en cours…" else "Optimiser maintenant")
                        }
                    }
                }
            }

            // 1. OMISSI Virtual Storage Card (Clearly fixed & comfortable for users)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF13192C),
                    border = BorderStroke(1.dp, Color(0x5538BDF8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("virtual_storage_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF131E36), Color(0xFF0E2530))))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = Color(0xFF38BDF8))
                                Column {
                                    Text("Stockage Virtuel OMISSI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = "${vStats.totalFilesCount} fichiers actifs • ${if (uiState.cloudSyncActive) "Synchronisé Cloud" else "Local sécurisé"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFBAE6FD),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x2A38BDF8),
                            ) {
                                Text(
                                    text = formatBytesFr(vStats.totalUsedBytes),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF7DD3FC),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Text(
                            text = "Plafond virtuel OMISSI configuré à 1 000 Go (1 To) : vos photos CaméraX, mémos micro et fichiers importés restent stockés dans la limite de l'espace libre réel de votre téléphone (${String.format(Locale.FRANCE, "%.1f", physicalFreeGb)} Go dispo) ou du Cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )

                        LinearProgressIndicator(
                            progress = { virtualFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.14f),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Volume virtuel : ${formatBytesFr(vStats.totalUsedBytes)} / ${formatBytesFr(vStats.virtualQuotaBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                            Text(
                                text = if (activatedCloudGb > 0) "+$activatedCloudGb Go Cloud actifs" else "112 Go Cloud dispo",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6EE7B7),
                            )
                        }

                        StorageCategoryRowDark("Photos & Caméra", formatBytesFr(vStats.photosBytes), Color(0xFFF59E0B))
                        StorageCategoryRowDark("Mémos Audio & Micro", formatBytesFr(vStats.audioBytes), Color(0xFFEF4444))
                        StorageCategoryRowDark("Documents & Imports tél.", formatBytesFr(vStats.docsBytes + vStats.otherBytes), Color(0xFF14B8A6))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF081520)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("memory_import_file_button"),
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Importer tél.", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = onOpenFilesApp,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("memory_open_files_button"),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Mes fichiers", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // 2. Real Physical RAM Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF151829),
                    border = BorderStroke(1.dp, Color(0x4410B981)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF141B2D), Color(0xFF0E221D))))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("RAM du Téléphone Physique", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "${uiState.ramUsedMb} Mo utilisés • ${tel.ramAvailableMb} Mo libres",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0),
                                )
                            }
                            Text(
                                text = "${(ramFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp),
                                color = Color(0xFF34D399),
                            )
                        }

                        LinearProgressIndicator(
                            progress = { ramFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = Color(0xFF10B981),
                            trackColor = Color.White.copy(alpha = 0.14f),
                        )

                        Button(
                            onClick = onOptimizeMemory,
                            enabled = !uiState.isOptimizingMemory,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF091310)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("optimize_memory_button"),
                        ) {
                            if (uiState.isOptimizingMemory) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF091310))
                                Spacer(Modifier.size(8.dp))
                                Text("Optimisation en cours…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Optimiser RAM & Cache réel")
                            }
                        }
                    }
                }
            }

            // 3. Real Physical Phone Storage & Live Sensors Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Stockage Téléphone Physique", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${String.format(Locale.FRANCE, "%.1f", physicalUsedGb)} / ${String.format(Locale.FRANCE, "%.0f", physicalTotalGb)} Go",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        LinearProgressIndicator(
                            progress = { physicalFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                        )

                        StorageCategoryRow(
                            label = "Espace libre sur le téléphone",
                            value = "${String.format(Locale.FRANCE, "%.1f", physicalFreeGb)} Go",
                            dotColor = Color(0xFF10B981),
                        )
                        StorageCategoryRow(
                            label = "Espace occupé (Système & Apps)",
                            value = "${String.format(Locale.FRANCE, "%.1f", physicalUsedGb)} Go",
                            dotColor = Color(0xFF6366F1),
                        )
                        StorageCategoryRow(
                            label = "Cache OMISSI nettoyable",
                            value = if (tel.appCacheBytes > 0L) formatBytesFr(tel.appCacheBytes) else "${uiState.storageCacheMb} Mo",
                            dotColor = Color(0xFFEF4444),
                        )

                        // Live Hardware Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HardwareBadgePill(
                                icon = if (uiState.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                label = "${uiState.batteryLevel}%",
                                modifier = Modifier.weight(1f),
                            )
                            HardwareBadgePill(
                                icon = Icons.Rounded.Wifi,
                                label = tel.networkLabel,
                                modifier = Modifier.weight(1.3f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onOpenCameraApp,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (tel.hasCamera) "Caméra prête" else "Caméra", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenVoiceApp,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (tel.hasMicrophone) "Micro prêt" else "Micro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        FilledTonalButton(
                            onClick = onCleanCache,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("clean_cache_button"),
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Nettoyer le cache (${uiState.storageCacheMb} Mo)")
                        }

                        OutlinedButton(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("memory_open_diagnostics_button"),
                        ) {
                            Text("Inspecter SoC, Capteurs live & OS (${tel.hardwareSpecs.sensorCount}) →")
                        }
                    }
                }
            }

            // 4. Mon Cloud Personnel OMISSI (Serveur privé Firebase ou Serveur Indépendant)
            item(key = "memory_personal_cloud_card") {
                val personalCount = uiState.personalCloudFiles.size
                val personalUsed = uiState.personalCloudFiles.sumOf { it.sizeBytes }
                val isSelfHosted = uiState.customServerEnabled && uiState.customServerUrl.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF101D33),
                    border = BorderStroke(1.dp, Color(0x5538BDF8)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFF38BDF8))
                                Column {
                                    Text("Mon Cloud Personnel OMISSI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = if (isSelfHosted) {
                                            val cap = uiState.customServerTotalBytes?.let { formatBytesFr(it) } ?: "Disque propre"
                                            "$personalCount fichier(s) • ${formatBytesFr(uiState.customServerUsedBytes ?: personalUsed)} / $cap (${uiState.customServerName ?: "Indépendant"})"
                                        } else {
                                            "$personalCount fichier(s) • ${formatBytesFr(personalUsed)} / Cible ${formatBytesFr(uiState.personalCloudQuotaBytes)} (Spark : ${formatBytesFr(uiState.personalCloudServerSparkLimitBytes)} réels)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFBAE6FD),
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isSelfHosted) {
                                "Connecté directement à votre serveur indépendant (${uiState.customServerUrl}) sans passer par Firebase ni sites tiers."
                            } else {
                                "Votre serveur de fichiers intégré (cible commerciale 1 000 Go ; plan Spark gratuit limité à 1 Go réel, ou branchez votre propre Serveur Indépendant)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                        Button(
                            onClick = onOpenPersonalCloud,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF06131F)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("memory_open_personal_cloud_button"),
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Ouvrir Mon Cloud Personnel")
                        }
                    }
                }
            }

            item(key = "external_cloud_toggle") {
                OutlinedButton(
                    onClick = { showExternalCloudSites = !showExternalCloudSites },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_external_cloud_sites_button"),
                ) {
                    Text(
                        text = if (showExternalCloudSites) {
                            "Masquer les extensions externes optionnelles"
                        } else {
                            "Extensions externes optionnelles (${SamplePhoneData.reliableCloudProviders.size} sites tiers)"
                        },
                    )
                }
            }

            if (showExternalCloudSites) {
                reliableCloudProvidersSection(
                    providers = filteredCloudProviders,
                    activeProviderIds = uiState.activeCloudProviderIds,
                    selectedCategory = selectedCloudCategory,
                    onSelectCategory = { selectedCloudCategory = it },
                    onToggleProvider = onToggleCloudProvider,
                    onOpenInOmissi = onOpenCloudProvider,
                )
            }

            item {
                Text(
                    text = "Applications en mémoire (${uiState.memoryProcesses.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(uiState.memoryProcesses, key = { it.id }) { proc ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proc.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (proc.isSystem) "Processus système protégé • ${proc.ramMb} Mo" else "Actif en arrière-plan • ${proc.ramMb} Mo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!proc.isSystem) {
                            IconButton(
                                onClick = { onStopProcess(proc.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Arrêter ${proc.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareBadgePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StorageCategoryRow(
    label: String,
    value: String,
    dotColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StorageCategoryRowDark(
    label: String,
    value: String,
    dotColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
        )
    }
}

@Composable
private fun DeviceCareMiniTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
