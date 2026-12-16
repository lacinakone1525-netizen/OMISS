package com.example.ui.phone

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.formatBytesFr

@Composable
fun PersonalCloudScreen(
    uiState: PhoneUiState,
    onUploadPhysicalUris: (List<Uri>) -> Unit,
    onUploadVirtualFile: (FileEntry) -> Unit,
    onCreateCloudDocument: (title: String, content: String) -> Unit,
    onDownloadToDevice: (PersonalCloudFile) -> Unit,
    onDeleteCloudFile: (String) -> Unit,
    onDismissStatus: () -> Unit,
    onOpenFilesApp: () -> Unit,
    onConfigureSelfHostedServer: (url: String, token: String, enable: Boolean, clearToken: Boolean) -> Unit = { _, _, _, _ -> },
    onToggleSelfHostedServer: (Boolean) -> Unit = {},
    onRefreshSelfHostedCloud: () -> Unit = {},
    onOpenCloudExtensions: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val categories = listOf("Tous", "Images", "Audio", "Documents", "Installations")
    var selectedCategory by remember { mutableStateOf("Tous") }
    var showCreateDocDialog by remember { mutableStateOf(false) }
    var showPickOmissiFileDialog by remember { mutableStateOf(false) }
    var showServerConfigDialog by remember { mutableStateOf(false) }
    var showApiGuideDialog by remember { mutableStateOf(false) }
    var docTitleDraft by remember { mutableStateOf("") }
    var docContentDraft by remember { mutableStateOf("") }

    val openPhoneFilesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUploadPhysicalUris(uris)
        }
    }

    val isSelfHostedMode = uiState.customServerEnabled && uiState.customServerUrl.isNotBlank()
    val isPersonalCloudReady = isSelfHostedMode || uiState.cloudSyncActive

    val usedBytes = remember(uiState.personalCloudFiles) {
        uiState.personalCloudFiles.sumOf { it.sizeBytes }
    }
    val quotaBytes = uiState.personalCloudQuotaBytes.coerceAtLeast(1L)
    val serverSparkLimitBytes = uiState.personalCloudServerSparkLimitBytes.coerceAtLeast(1L)
    val activeUsedBytes = if (isSelfHostedMode) (uiState.customServerUsedBytes ?: usedBytes) else usedBytes
    val activeCapacityBytes = if (isSelfHostedMode) {
        uiState.customServerTotalBytes ?: quotaBytes
    } else {
        serverSparkLimitBytes
    }
    val usageFraction by animateFloatAsState(
        targetValue = (activeUsedBytes.toFloat() / activeCapacityBytes.toFloat()).coerceIn(0.02f, 1f),
        animationSpec = tween(420),
        label = "personal_cloud_usage",
    )

    val visibleCloudFiles = remember(uiState.personalCloudFiles, selectedCategory) {
        if (selectedCategory == "Tous") {
            uiState.personalCloudFiles
        } else {
            uiState.personalCloudFiles.filter { it.category == selectedCategory }
        }
    }

    val uploadableLocalFiles = remember(uiState.files) {
        uiState.files.filter { it.localPath != null }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
        val statusBadgeTint = when {
            isSelfHostedMode && uiState.customServerConnected ->
                if (isLightSurface) Color(0xFF047857) else Color(0xFF34D399)
            isSelfHostedMode ->
                if (isLightSurface) Color(0xFF92400E) else Color(0xFFFDE68A)
            uiState.cloudSyncActive ->
                if (isLightSurface) Color(0xFF047857) else Color(0xFF34D399)
            else ->
                if (isLightSurface) Color(0xFF991B1B) else Color(0xFFFCA5A5)
        }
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
                        imageVector = if (isSelfHostedMode) Icons.Rounded.Dns else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isSelfHostedMode && uiState.customServerConnected) {
                            Color(0xFF10B981)
                        } else if (isSelfHostedMode) {
                            if (isLightSurface) Color(0xFFB45309) else Color(0xFFFBBF24)
                        } else {
                            Color(0xFF38BDF8)
                        },
                    )
                    Column {
                        Text(
                            text = "Mon Cloud",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isSelfHostedMode) {
                                "Serveur indépendant • ${uiState.customServerName ?: uiState.customServerUrl}"
                            } else {
                                uiState.cloudAccountEmail?.let { "Serveur privé • $it" }
                                    ?: "Connectez Google ou Serveur Indépendant"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusBadgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isSelfHostedMode) {
                        IconButton(
                            onClick = onRefreshSelfHostedCloud,
                            enabled = !uiState.isPersonalCloudBusy,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Synchroniser mon serveur")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isSelfHostedMode && uiState.customServerConnected -> Color(0x2610B981)
                            isSelfHostedMode -> Color(0x2EF59E0B)
                            uiState.cloudSyncActive -> Color(0x2610B981)
                            else -> Color(0x26EF4444)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = statusBadgeTint,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = when {
                                    isSelfHostedMode && uiState.customServerConnected -> "Indépendant"
                                    isSelfHostedMode -> "À démarrer"
                                    uiState.cloudSyncActive -> "Privé"
                                    else -> "Hors ligne"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusBadgeTint,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.isPersonalCloudBusy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF38BDF8),
            )
        }

        AnimatedVisibility(visible = uiState.virtualStatusMessage != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0x1F10B981),
                border = BorderStroke(1.dp, Color(0x5510B981)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                    Text(
                        text = uiState.virtualStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissStatus) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (uiState.cloudSyncError != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = uiState.cloudSyncError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sélecteur direct de source : Mon Serveur Indépendant vs Firebase
            item(key = "personal_cloud_backend_switcher") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelfHostedMode) Color(0xFF10B981) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (uiState.customServerUrl.isBlank()) {
                                    showServerConfigDialog = true
                                } else if (!isSelfHostedMode) {
                                    onToggleSelfHostedServer(true)
                                }
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("personal_cloud_mode_self_hosted_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = if (isSelfHostedMode) Color(0xFF042116) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = "Mon Propre Serveur",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelfHostedMode) Color(0xFF042116) else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (!isSelfHostedMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (isSelfHostedMode) {
                                    onToggleSelfHostedServer(false)
                                }
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("personal_cloud_mode_firebase_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (!isSelfHostedMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = "Cloud Firebase",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isSelfHostedMode) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Serveur Indépendant (Mon propre VPS / PC / Termux) Card — visible dès l'ouverture sans défilement
            item(key = "personal_cloud_self_hosted_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSelfHostedMode) Color(0x8810B981) else Color(0x3338BDF8),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_cloud_self_hosted_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                Icon(
                                    imageVector = Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = if (isSelfHostedMode) Color(0xFF10B981) else Color(0xFF38BDF8),
                                )
                                Column {
                                    Text(
                                        text = "Serveur Indépendant (Local / VPS)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (uiState.customServerUrl.isNotBlank()) {
                                            uiState.customServerUrl
                                        } else {
                                            "Non configuré — branchez votre serveur 1 To+"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Switch(
                                checked = isSelfHostedMode,
                                onCheckedChange = { enable ->
                                    if (enable && uiState.customServerUrl.isBlank()) {
                                        showServerConfigDialog = true
                                    } else {
                                        onToggleSelfHostedServer(enable)
                                    }
                                },
                                modifier = Modifier.testTag("personal_cloud_self_hosted_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showServerConfigDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("personal_cloud_config_server_btn"),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = if (uiState.customServerUrl.isBlank()) "Connecter" else "Modifier URL",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = { showApiGuideDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("personal_cloud_api_guide_btn"),
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = "Créer Node.js",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Hero Storage Card
            item(key = "personal_cloud_hero") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF11182B),
                    border = BorderStroke(1.dp, Color(0x5538BDF8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_cloud_summary_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0F1B33), Color(0xFF102A3A)),
                                ),
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Espace Cloud Indépendant OMISSI",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = "${uiState.personalCloudFiles.size} fichier(s) sur votre serveur • Zéro site tiers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBAE6FD),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x2A38BDF8),
                            ) {
                                Text(
                                    text = formatBytesFr(usedBytes),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF7DD3FC),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { usageFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.14f),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when {
                                    isSelfHostedMode && uiState.customServerConnected -> {
                                        val totalText = uiState.customServerTotalBytes?.let { formatBytesFr(it) }
                                            ?: formatBytesFr(quotaBytes)
                                        "Serveur : ${formatBytesFr(activeUsedBytes)} / $totalText"
                                    }
                                    isSelfHostedMode ->
                                        "Cible : ${formatBytesFr(activeUsedBytes)} / ${formatBytesFr(quotaBytes)}"
                                    else ->
                                        "Cible Pro : ${formatBytesFr(usedBytes)} / ${formatBytesFr(quotaBytes)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = when {
                                    isSelfHostedMode && !uiState.customServerConnected -> "Serveur arrêté"
                                    isSelfHostedMode -> "Max 50 Mo / fichier"
                                    else -> "Max 5 Mo / fichier"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelfHostedMode && !uiState.customServerConnected) {
                                    Color(0xFFFDE68A)
                                } else {
                                    Color(0xFF6EE7B7)
                                },
                            )
                        }

                        if (isSelfHostedMode && uiState.customServerConnected) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x2610B981),
                                border = BorderStroke(1.dp, Color(0x6610B981)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("personal_cloud_self_hosted_notice"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (uiState.customServerTotalBytes != null) {
                                            "Serveur Indépendant connecté : ${formatBytesFr(activeUsedBytes)} / ${formatBytesFr(uiState.customServerTotalBytes)}"
                                        } else {
                                            "Serveur Indépendant connecté (${uiState.customServerUrl})"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF6EE7B7),
                                    )
                                    val isLoopback = uiState.customServerUrl.contains("127.0.0.1") ||
                                        uiState.customServerUrl.contains("localhost")
                                    Text(
                                        text = if (isLoopback) {
                                            "Serveur HTTP actif sur votre téléphone (capacité réelle de votre disque). Pour obtenir 1 000 Go (1 To) hors appareil, hébergez « server.js » via « Créer Node.js » sur un VPS/PC 1 To+."
                                        } else {
                                            "Vos fichiers sont stockés directement sur votre propre serveur sans passer par Firebase ni sites tiers."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        } else if (isSelfHostedMode) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x26F59E0B),
                                border = BorderStroke(1.dp, Color(0x66F59E0B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("personal_cloud_self_hosted_offline_notice"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Serveur configuré (${uiState.customServerUrl}) — hors ligne",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFDE68A),
                                    )
                                    Text(
                                        text = "Aucun serveur Node.js ne répond encore sur cette adresse. Pour obtenir vos 1 000 Go réels, lancez « server.js » sur un VPS/PC équipé d'un disque 1 To+ (ou dans Termux via « Créer Node.js » ci-dessus), puis appuyez sur ↻.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x26F59E0B),
                                border = BorderStroke(1.dp, Color(0x66F59E0B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("personal_cloud_spark_honesty_notice"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Capacité serveur active : ${formatBytesFr(usedBytes)} / ${formatBytesFr(serverSparkLimitBytes)} (Firebase Spark gratuit)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFDE68A),
                                    )
                                    Text(
                                        text = "Le plafond logiciel OMISSI est à 1 000 Go (1 To), mais Firebase gratuit est limité à 1 Go réel. Pour être 100 % indépendant, branchez votre propre serveur ci-dessus.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.86f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { openPhoneFilesLauncher.launch(arrayOf("*/*")) },
                                enabled = isPersonalCloudReady && !uiState.isPersonalCloudBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF38BDF8),
                                    contentColor = Color(0xFF06131F),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("personal_cloud_upload_phone_btn"),
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Envoyer fichier", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = { showCreateDocDialog = true },
                                enabled = isPersonalCloudReady && !uiState.isPersonalCloudBusy,
                                border = BorderStroke(1.dp, Color(0x667DD3FC)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("personal_cloud_create_doc_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Créer doc", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        OutlinedButton(
                            onClick = { showPickOmissiFileDialog = true },
                            enabled = isPersonalCloudReady && !uiState.isPersonalCloudBusy && uploadableLocalFiles.isNotEmpty(),
                            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBAE6FD)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("personal_cloud_from_omissi_btn"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (uploadableLocalFiles.isNotEmpty()) {
                                    "Sauvegarder un fichier déjà dans OMISSI (${uploadableLocalFiles.size})"
                                } else {
                                    "Aucun fichier local OMISSI à sauvegarder"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Category Filter Chips
            item(key = "personal_cloud_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }

            if (visibleCloudFiles.isEmpty()) {
                item(key = "personal_cloud_empty") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = if (selectedCategory == "Tous") {
                                    "Votre Cloud personnel est prêt"
                                } else {
                                    "Aucun fichier dans « $selectedCategory »"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Appuyez sur « Envoyer fichier » ou « Créer doc » ci-dessus pour stocker vos vrais fichiers en ligne, indépendamment de votre téléphone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = onOpenFilesApp) {
                                Text("Voir mes fichiers locaux OMISSI →")
                            }
                            TextButton(
                                onClick = onOpenCloudExtensions,
                                modifier = Modifier.testTag("personal_cloud_external_providers_btn"),
                            ) {
                                Text("Sites Cloud en ligne (Drive, MEGA, pCloud…) →")
                            }
                        }
                    }
                }
            } else {
                items(visibleCloudFiles, key = { it.id }) { cloudFile ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = BorderStroke(1.dp, Color(0x3338BDF8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("personal_cloud_item_${cloudFile.id}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = when (cloudFile.category) {
                                        "Images" -> Icons.Rounded.Image
                                        "Audio" -> Icons.Rounded.AudioFile
                                        "Installations" -> Icons.Rounded.Folder
                                        else -> Icons.Rounded.Description
                                    },
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cloudFile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${cloudFile.category} • ${cloudFile.sizeLabel} • ${cloudFile.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelfHostedMode) Color(0x2610B981) else Color(0x2638BDF8),
                                ) {
                                    Text(
                                        text = if (isSelfHostedMode) "Mon serveur" else "Serveur privé",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (isSelfHostedMode) Color(0xFF6EE7B7) else Color(0xFF7DD3FC),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = { onDownloadToDevice(cloudFile) },
                                    enabled = !uiState.isPersonalCloudBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF10B981),
                                        contentColor = Color(0xFF061610),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("cloud_download_${cloudFile.id}"),
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Restaurer sur OMISSI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = { onDeleteCloudFile(cloudFile.id) },
                                    enabled = !uiState.isPersonalCloudBusy,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cloud_delete_${cloudFile.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Supprimer ${cloudFile.name} de Mon Cloud",
                                        tint = Color(0xFFFCA5A5),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDocDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDocDialog = false },
            title = { Text("Créer un document sur Mon Cloud") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = docTitleDraft,
                        onValueChange = { docTitleDraft = it },
                        label = { Text("Nom du document (ex: contrat)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = docContentDraft,
                        onValueChange = { docContentDraft = it },
                        label = { Text("Contenu texte") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = docTitleDraft.isNotBlank() || docContentDraft.isNotBlank(),
                    onClick = {
                        onCreateCloudDocument(docTitleDraft, docContentDraft)
                        docTitleDraft = ""
                        docContentDraft = ""
                        showCreateDocDialog = false
                    },
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Sauvegarder")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDocDialog = false }) { Text("Annuler") }
            },
        )
    }

    if (showPickOmissiFileDialog) {
        AlertDialog(
            onDismissRequest = { showPickOmissiFileDialog = false },
            title = { Text("Choisir un fichier OMISSI") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(uploadableLocalFiles.take(20), key = { it.id }) { file ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUploadVirtualFile(file)
                                    showPickOmissiFileDialog = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                                    Text("${file.category} • ${file.sizeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickOmissiFileDialog = false }) { Text("Fermer") }
            },
        )
    }

    if (showServerConfigDialog) {
        SelfHostedConfigDialog(
            initialUrl = uiState.customServerUrl,
            hasSavedToken = uiState.customServerHasToken,
            onDismiss = { showServerConfigDialog = false },
            onSaveAndConnect = onConfigureSelfHostedServer,
            onOpenNodeJsWizard = {
                showServerConfigDialog = false
                showApiGuideDialog = true
            },
        )
    }

    if (showApiGuideDialog) {
        SelfHostedApiGuideDialog(
            onDismiss = { showApiGuideDialog = false },
            onQuickConnectNodeJs = { url, token ->
                onConfigureSelfHostedServer(url, token, true, false)
            },
        )
    }
}
