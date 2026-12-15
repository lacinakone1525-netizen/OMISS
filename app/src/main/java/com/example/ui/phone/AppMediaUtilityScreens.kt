package com.example.ui.phone

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.formatBytesFr
import com.example.device.openVirtualFileExternally

@Composable
fun MusicAppScreen(
    uiState: PhoneUiState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = uiState.tracks[uiState.currentTrackIndex]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F102E), Color(0xFF12101E))))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Musique OMISSI", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.85f))

        Surface(
            modifier = Modifier.size(210.dp),
            shape = RoundedCornerShape(32.dp),
            color = track.accentColor.copy(alpha = 0.25f),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, track.accentColor),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(92.dp))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(track.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = uiState.musicProgressSec.toFloat(),
                onValueChange = { onSeek(it.toInt()) },
                valueRange = 0f..track.durationSec.toFloat(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatSec(uiState.musicProgressSec), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Text(formatSec(track.durationSec), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Précédent", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlay),
                shape = CircleShape,
                color = track.accentColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (uiState.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (uiState.isMusicPlaying) "Pause" else "Lecture",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Suivant", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            uiState.tracks.forEachIndexed { idx, item ->
                val active = idx == uiState.currentTrackIndex
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(item.title, color = if (active) Color(0xFFFBBF24) else Color.White, style = MaterialTheme.typography.labelLarge)
                        Text(formatSec(item.durationSec), color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private fun formatSec(sec: Int): String = String.format("%d:%02d", sec / 60, sec % 60)

@Composable
fun WeatherAppScreen(modifier: Modifier = Modifier) {
    val hourly = listOf("Maintenant" to "29°", "12h" to "31°", "15h" to "32°", "18h" to "28°", "21h" to "26°")
    val weekly = listOf(
        Triple("Aujourd'hui", "Ensoleillé", "32° / 24°"),
        Triple("Lundi", "Éclaircies", "31° / 24°"),
        Triple("Mardi", "Averses légères", "28° / 23°"),
        Triple("Mercredi", "Ensoleillé", "30° / 24°"),
        Triple("Jeudi", "Ciel dégagé", "31° / 25°"),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF0F172A)))),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Abidjan", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(56.dp))
                Text("29°C", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 54.sp, fontWeight = FontWeight.Bold), color = Color.White)
                Text("Ensoleillé • Ressenti 31°", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.14f)) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = Color(0xFF7DD3FC))
                        Column {
                            Text("Humidité", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            Text("68%", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.14f)) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Air, contentDescription = null, tint = Color(0xFF7DD3FC))
                        Column {
                            Text("Vent", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            Text("14 km/h", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(hourly) { (hour, temp) ->
                    Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.14f)) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(hour, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            Spacer(Modifier.height(6.dp))
                            Text(temp, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        items(weekly) { (day, cond, range) ->
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = 0.12f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(day, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(cond, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
                    Text(range, style = MaterialTheme.typography.labelLarge, color = Color(0xFFFDE68A))
                }
            }
        }
    }
}

@Composable
fun FilesAppScreen(
    uiState: PhoneUiState,
    onCleanCache: () -> Unit,
    onDeleteFile: (String) -> Unit,
    onAddFile: (String, String, String) -> Unit = { _, _, _ -> },
    onImportPhysicalUris: (List<android.net.Uri>) -> Unit = {},
    onExportFile: (String, android.net.Uri) -> Unit = { _, _ -> },
    onDismissStatus: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenRecorder: () -> Unit = {},
    onOpenCloudExtensions: () -> Unit = {},
    onUploadToPersonalCloud: (FileEntry) -> Unit = {},
    onShareToThread: (String, FileEntry, String) -> Unit = { _, _, _ -> },
    onShareToNewRecipient: (String, String, FileEntry, String) -> Unit = { _, _, _, _ -> },
    onShareToVault: (FileEntry) -> Unit = {},
    onCreateCloudShareCode: (FileEntry) -> Unit = {},
    onReceiveCloudCode: (String) -> Unit = {},
    onClearShareCode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("Tout") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var shareTargetFile by remember { mutableStateOf<FileEntry?>(null) }
    var fileNameDraft by remember { mutableStateOf("") }
    var fileCategoryDraft by remember { mutableStateOf("Documents") }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportPhysicalUris(uris)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportPhysicalUris(uris)
        }
    }

    var pendingExportRecord by remember { mutableStateOf<FileEntry?>(null) }
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { destUri ->
        val record = pendingExportRecord
        pendingExportRecord = null
        val path = record?.localPath
        if (destUri != null && path != null) {
            onExportFile(path, destUri)
        }
    }

    val categories = listOf("Tout", "Documents", "Images", "Audio", "Installations")
    val visibleFiles = uiState.files.filter { selectedCategory == "Tout" || it.category == selectedCategory }

    val stats = uiState.virtualStorageStats
    val activatedCloudGb = SamplePhoneData.reliableCloudProviders
        .filter { it.id in uiState.activeCloudProviderIds }
        .sumOf { it.freeGb }
    val quotaBytes = stats.virtualQuotaBytes.coerceAtLeast(1L)
    val virtualRatio = (stats.totalUsedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0.03f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fichiers & Téléphone", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = if (uiState.cloudSyncActive) {
                                    "Stockage Virtuel OMISSI • Synchronisé Cloud"
                                } else {
                                    "Stockage Virtuel OMISSI • Hors ligne"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF10B981),
                            )
                        }
                        TextButton(onClick = onCleanCache) {
                            Text("Vider cache (${uiState.storageCacheMb} Mo)")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { virtualRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Espace virtuel : ${formatBytesFr(stats.totalUsedBytes)} / ${formatBytesFr(stats.virtualQuotaBytes)} (${stats.totalFilesCount} fichiers réels)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (activatedCloudGb > 0) {
                            Text(
                                text = "+$activatedCloudGb Go Cloud",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF38BDF8),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("files_import_physical_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Fichier", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("files_import_photos_button"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { showReceiveDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("files_receive_code_button"),
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Recevoir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (uiState.virtualStatusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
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
                            text = uiState.virtualStatusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismissStatus) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenCamera,
                        leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Photo") },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenRecorder,
                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Micro") },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "files_cloud_extensions_banner") {
                    val personalCount = uiState.personalCloudFiles.size
                    val personalBytes = uiState.personalCloudFiles.sumOf { it.sizeBytes }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x1F38BDF8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCloudExtensions)
                            .testTag("files_personal_cloud_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mon Cloud Personnel OMISSI",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "$personalCount fichier(s) • ${formatBytesFr(personalBytes)} en ligne (sans site tiers)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "Ouvrir →",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF38BDF8),
                            )
                        }
                    }
                }

                items(visibleFiles, key = { it.id }) { file ->
                    val localPath = file.localPath
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (localPath != null) 0.72f else 0.48f,
                            ),
                        ),
                        border = if (localPath != null) BorderStroke(1.dp, Color(0x4414B8A6)) else null,
                        modifier = Modifier.clickable(enabled = localPath != null) {
                            if (localPath != null) {
                                openVirtualFileExternally(context, localPath, file.mimeType)
                            }
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = when (file.category) {
                                        "Images" -> Icons.Rounded.Image
                                        "Audio" -> Icons.Rounded.AudioFile
                                        "Installations" -> Icons.Rounded.Folder
                                        else -> Icons.Rounded.Description
                                    },
                                    contentDescription = null,
                                    tint = if (localPath != null) Color(0xFF10B981) else Color(0xFF14B8A6),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${file.category} • ${file.sizeLabel} • ${file.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (localPath != null) Color(0x2610B981) else Color(0x1F38BDF8),
                                ) {
                                    Text(
                                        text = if (localPath != null) "Sur l'appareil" else "Cloud",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (localPath != null) Color(0xFF34D399) else Color(0xFF7DD3FC),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (localPath != null) {
                                    IconButton(
                                        onClick = { openVirtualFileExternally(context, localPath, file.mimeType) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.FileOpen, contentDescription = "Ouvrir ${file.name}")
                                    }
                                }
                                IconButton(
                                    onClick = { onUploadToPersonalCloud(file) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("file_upload_cloud_${file.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudUpload,
                                        contentDescription = "Sauvegarder ${file.name} sur Mon Cloud",
                                        tint = Color(0xFF38BDF8),
                                    )
                                }
                                IconButton(
                                    onClick = { shareTargetFile = file },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("file_share_${file.id}"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Partager dans OMISSI ${file.name}")
                                }
                                if (localPath != null) {
                                    IconButton(
                                        onClick = {
                                            pendingExportRecord = file
                                            exportDocumentLauncher.launch(file.name)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Exporter ${file.name}")
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteFile(file.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer ${file.name}")
                                }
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
            Icon(Icons.Rounded.Add, contentDescription = "Ajouter une note ou référence fichier")
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Ajouter ou importer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showAddDialog = false
                            openDocumentLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Choisir un vrai fichier du téléphone")
                    }
                    OutlinedTextField(
                        value = fileNameDraft,
                        onValueChange = { fileNameDraft = it },
                        label = { Text("Ou créer une entrée cloud") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = fileCategoryDraft,
                        onValueChange = { fileCategoryDraft = it },
                        label = { Text("Catégorie") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = fileNameDraft.isNotBlank(),
                    onClick = {
                        onAddFile(fileNameDraft, fileCategoryDraft, "1,2 Mo")
                        fileNameDraft = ""
                        showAddDialog = false
                    },
                ) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Annuler") }
            },
        )
    }

    val pendingShare = shareTargetFile
    if (pendingShare != null) {
        VirtualShareDialog(
            file = pendingShare,
            uiState = uiState,
            onDismiss = { shareTargetFile = null },
            onShareToThread = onShareToThread,
            onShareToNewRecipient = onShareToNewRecipient,
            onShareToVault = onShareToVault,
            onCreateCloudCode = onCreateCloudShareCode,
            onOpenCloudExtensions = onOpenCloudExtensions,
            onClearShareCode = onClearShareCode,
        )
    }

    if (showReceiveDialog) {
        ReceiveShareCodeDialog(
            uiState = uiState,
            onDismiss = { showReceiveDialog = false },
            onReceiveCode = onReceiveCloudCode,
        )
    }
}

@Composable
fun CalendarAppScreen(modifier: Modifier = Modifier) {
    val days = (1..31).toList()
    val events = mapOf(
        10 to "Lancement PWA OMISSI",
        13 to "Mise à jour OMISSI OS",
        18 to "Revue Design Studio",
        24 to "Livraison APK finale",
    )
    var selectedDay by remember { mutableStateOf(13) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Décembre 2026", style = MaterialTheme.typography.headlineSmall)
                Text("Aujourd'hui : 13", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
        }

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }

            days.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    week.forEach { day ->
                        val isSelected = day == selectedDay
                        val hasEvent = events.containsKey(day)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> Color(0xFF2563EB)
                                        hasEvent -> Color(0x33F59E0B)
                                        else -> Color.Transparent
                                    },
                                )
                                .clickable { selectedDay = day },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.toString(),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                                fontWeight = if (isSelected || hasEvent) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("$selectedDay Décembre 2026", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = events[selectedDay] ?: "Aucun événement prévu pour cette journée.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun TasksAppScreen(
    uiState: PhoneUiState,
    onToggleTask: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAdd by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tâches", style = MaterialTheme.typography.headlineSmall)
                    Text("${uiState.tasks.count { !it.done }} à faire", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.tasks, key = { it.id }) { task ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = task.done, onCheckedChange = { onToggleTask(task.id) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                )
                                Text(task.dueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Ajouter une tâche")
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nouvelle tâche") },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text("Intitulé") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = { onAddTask(draft); draft = ""; showAdd = false }) { Text("Ajouter") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Annuler") }
            },
        )
    }
}
