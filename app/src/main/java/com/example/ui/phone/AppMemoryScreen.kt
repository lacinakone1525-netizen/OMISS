package com.example.ui.phone

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun AppMemoryScreen(
    uiState: PhoneUiState,
    onOptimizeMemory: () -> Unit,
    onCleanCache: () -> Unit,
    onStopProcess: (String) -> Unit,
    onToggleCloudProvider: (String) -> Unit = {},
    onOpenCloudProvider: (CloudStorageProvider) -> Unit = {},
    onDismissCloudError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedCloudCategory by remember { mutableStateOf(CloudStorageCategory.ALL) }
    val filteredCloudProviders = remember(selectedCloudCategory) {
        if (selectedCloudCategory == CloudStorageCategory.ALL) {
            SamplePhoneData.reliableCloudProviders
        } else {
            SamplePhoneData.reliableCloudProviders.filter { selectedCloudCategory in it.categories }
        }
    }
    val ramUsedGb = uiState.ramUsedMb / 1024f
    val ramFraction by animateFloatAsState(
        targetValue = (ramUsedGb / uiState.ramTotalGb).coerceIn(0.08f, 1f),
        animationSpec = tween(420),
        label = "ram_progress",
    )

    val cacheGb = uiState.storageCacheMb / 1024f
    val storageUsedGb = uiState.storageSystemGb + uiState.storageAppsGb +
        uiState.storageMediaGb + uiState.storageDocsGb + cacheGb
    val storageFraction by animateFloatAsState(
        targetValue = (storageUsedGb / uiState.storageTotalGb).coerceIn(0.1f, 1f),
        animationSpec = tween(420),
        label = "storage_progress",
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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = Color(0xFF10B981))
                    Text("Mémoire & Stockage", style = MaterialTheme.typography.headlineSmall)
                }
                Text(
                    text = "${String.format(Locale.FRANCE, "%.1f", ramUsedGb)} / ${uiState.ramTotalGb.toInt()} Go",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF10B981),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.cloudSyncActive) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x1A38BDF8),
                        border = BorderStroke(1.dp, Color(0x4438BDF8)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cloud OMISSI indépendant actif",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "État mémoire, cache, notes, tâches et coffre sauvegardés dans votre compte Google.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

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
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Fermer l'alerte cloud",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp),
                                )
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

            // RAM Hero Card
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
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF141B2D), Color(0xFF0E221D)),
                                ),
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Mémoire vive (RAM)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "${uiState.ramUsedMb} Mo utilisés • ${((1f - ramFraction) * 100).toInt()}% disponible",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0),
                                )
                            }
                            Text(
                                text = "${(ramFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                ),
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color(0xFF091310),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("optimize_memory_button"),
                        ) {
                            if (uiState.isOptimizingMemory) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF091310),
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Optimisation en cours…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Optimiser la mémoire")
                            }
                        }
                    }
                }
            }

            // Storage Breakdown Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Stockage interne", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${String.format(Locale.FRANCE, "%.1f", storageUsedGb)} / ${uiState.storageTotalGb.toInt()} Go",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        // Multi-segment storage bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surface),
                        ) {
                            val total = uiState.storageTotalGb
                            Box(Modifier.weight((uiState.storageSystemGb / total).coerceAtLeast(0.01f)).height(10.dp).background(Color(0xFF6366F1)))
                            Box(Modifier.weight((uiState.storageAppsGb / total).coerceAtLeast(0.01f)).height(10.dp).background(Color(0xFF3B82F6)))
                            Box(Modifier.weight((uiState.storageMediaGb / total).coerceAtLeast(0.01f)).height(10.dp).background(Color(0xFFF59E0B)))
                            Box(Modifier.weight((uiState.storageDocsGb / total).coerceAtLeast(0.01f)).height(10.dp).background(Color(0xFF14B8A6)))
                            Box(Modifier.weight((cacheGb / total).coerceAtLeast(0.005f)).height(10.dp).background(Color(0xFFEF4444)))
                            Box(Modifier.weight((1f - storageFraction).coerceAtLeast(0.05f)).height(10.dp))
                        }

                        StorageCategoryRow("Système OMISSI", "${String.format(Locale.FRANCE, "%.1f", uiState.storageSystemGb)} Go", Color(0xFF6366F1))
                        StorageCategoryRow("Applications", "${String.format(Locale.FRANCE, "%.1f", uiState.storageAppsGb)} Go", Color(0xFF3B82F6))
                        StorageCategoryRow("Photos & Médias", "${String.format(Locale.FRANCE, "%.1f", uiState.storageMediaGb)} Go", Color(0xFFF59E0B))
                        StorageCategoryRow("Documents & APK", "${String.format(Locale.FRANCE, "%.1f", uiState.storageDocsGb)} Go", Color(0xFF14B8A6))
                        StorageCategoryRow("Cache temporaire", "${uiState.storageCacheMb} Mo", Color(0xFFEF4444))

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
                    }
                }
            }

            reliableCloudProvidersSection(
                providers = filteredCloudProviders,
                activeProviderIds = uiState.activeCloudProviderIds,
                selectedCategory = selectedCloudCategory,
                onSelectCategory = { selectedCloudCategory = it },
                onToggleProvider = onToggleCloudProvider,
                onOpenInOmissi = onOpenCloudProvider,
            )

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
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                    ),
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
