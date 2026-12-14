package com.example.ui.phone

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun MessagesAppScreen(
    uiState: PhoneUiState,
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeThread = uiState.messageThreads.find { it.id == uiState.activeThreadId }

    if (activeThread == null) {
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
                    Text(
                        text = "Messages",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${uiState.messageThreads.size} conversations",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.messageThreads, key = { it.id }) { thread ->
                    val lastMsg = thread.messages.lastOrNull()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenThread(thread.id) }
                            .testTag("message_thread_${thread.id}"),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(thread.avatarColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = thread.avatarInitials,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = thread.contactName,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = thread.lastTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = lastMsg?.text.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (thread.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 8.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF2563EB)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = thread.unreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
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
    } else {
        var draft by remember(activeThread.id) { mutableStateOf("") }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onCloseThread,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(activeThread.avatarColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = activeThread.avatarInitials,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    Column {
                        Text(
                            text = activeThread.contactName,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "En ligne • SMS / RCS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10B981),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(activeThread.messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 280.dp),
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isFromMe) 18.dp else 4.dp,
                                bottomEnd = if (msg.isFromMe) 4.dp else 18.dp,
                            ),
                            color = if (msg.isFromMe) Color(0xFF2563EB) else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.time,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (msg.isFromMe) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Écrire un message…") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_compose_input"),
                    )
                    FilledIconButton(
                        onClick = {
                            onSendMessage(activeThread.id, draft)
                            draft = ""
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("message_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Envoyer",
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAppScreen(
    uiState: PhoneUiState,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onStartCall: (String, String?) -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.activeCallNumber != null) {
        ActiveCallOverlay(
            callee = uiState.activeCallNumber,
            onEndCall = onEndCall,
            modifier = modifier,
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Clavier") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Récents") },
            )
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = uiState.dialerInput.ifEmpty { "Composer un numéro" },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = if (uiState.dialerInput.isEmpty()) 18.sp else 28.sp,
                        ),
                        color = if (uiState.dialerInput.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("*", "0", "#"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            row.forEach { key ->
                                Surface(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable { onAppendDigit(key) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.size(48.dp))
                    FloatingActionButton(
                        onClick = { onStartCall(uiState.dialerInput, null) },
                        containerColor = Color(0xFF16A34A),
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Appeler", modifier = Modifier.size(28.dp))
                    }
                    IconButton(
                        onClick = onBackspace,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Effacer")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.callLogs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val (icon, tint) = when (log.type) {
                                    CallType.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived to Color(0xFF10B981)
                                    CallType.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade to Color(0xFF3B82F6)
                                    CallType.MISSED -> Icons.AutoMirrored.Rounded.CallMissed to Color(0xFFEF4444)
                                }
                                Icon(icon, contentDescription = null, tint = tint)
                                Column {
                                    Text(log.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${log.number} • ${log.timeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onStartCall(log.number, log.name) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Rappeler ${log.name}",
                                    tint = Color(0xFF16A34A),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCallOverlay(
    callee: String,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var seconds by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            seconds++
        }
    }

    val mins = seconds / 60
    val secs = seconds % 60
    val timer = String.format("%02d:%02d", mins, secs)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1E1B2E), Color(0xFF0F172A))),
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 24.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(92.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            Text(
                text = callee,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Text(
                text = if (seconds < 2) "Appel en cours…" else timer,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF6EE7B7),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                FilledIconButton(
                    onClick = { muted = !muted },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (muted) Color.White else Color.White.copy(alpha = 0.16f),
                        contentColor = if (muted) Color.Black else Color.White,
                    ),
                    modifier = Modifier.size(60.dp),
                ) {
                    Icon(Icons.Rounded.MicOff, contentDescription = "Muet")
                }
                FilledIconButton(
                    onClick = { speaker = !speaker },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (speaker) Color.White else Color.White.copy(alpha = 0.16f),
                        contentColor = if (speaker) Color.Black else Color.White,
                    ),
                    modifier = Modifier.size(60.dp),
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Haut-parleur")
                }
            }

            FloatingActionButton(
                onClick = onEndCall,
                containerColor = Color(0xFFEF4444),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(72.dp),
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = "Raccrocher", modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
fun GalleryAppScreen(
    uiState: PhoneUiState,
    onOpenPhoto: (String) -> Unit,
    onClosePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedPhoto = uiState.galleryPhotos.find { it.id == uiState.selectedPhotoId }

    if (selectedPhoto == null) {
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
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Text("Galerie", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        text = "${uiState.galleryPhotos.size} photos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(uiState.galleryPhotos, key = { it.id }) { photo ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.9f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenPhoto(photo.id) }
                            .testTag("gallery_photo_${photo.id}"),
                    ) {
                        ScenicPhotoArtwork(photo = photo, modifier = Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                                    ),
                                )
                                .padding(10.dp),
                        ) {
                            Column {
                                Text(
                                    text = photo.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = photo.location,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0A0912)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onClosePhoto,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White,
                    )
                }
                Column {
                    Text(selectedPhoto.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "${selectedPhoto.location} • ${selectedPhoto.dateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                ScenicPhotoArtwork(photo = selectedPhoto, modifier = Modifier.fillMaxSize())
            }

            Surface(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = selectedPhoto.resolution,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    Text(
                        text = "HDR • Sauvegardé",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6EE7B7),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenicPhotoArtwork(
    photo: GalleryPhoto,
    modifier: Modifier = Modifier,
) {
    if (photo.drawableRes != null) {
        AsyncDrawableImage(
            resId = photo.drawableRes,
            contentDescription = photo.title,
            maxDimensionPx = 800,
            placeholderColors = listOf(photo.gradientStart, photo.gradientEnd),
            modifier = modifier,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
        return
    }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(photo.gradientStart, photo.gradientEnd),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        drawCircle(
            color = photo.accentColor.copy(alpha = 0.85f),
            radius = size.minDimension * 0.16f,
            center = Offset(size.width * 0.72f, size.height * 0.28f),
        )
        val hill1 = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height * 0.68f)
            lineTo(size.width * 0.34f, size.height * 0.48f)
            lineTo(size.width * 0.68f, size.height * 0.66f)
            lineTo(size.width, size.height * 0.54f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(hill1, color = Color.Black.copy(alpha = 0.28f))
        val hill2 = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height * 0.80f)
            lineTo(size.width * 0.45f, size.height * 0.62f)
            lineTo(size.width * 0.85f, size.height * 0.78f)
            lineTo(size.width, size.height * 0.72f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(hill2, color = Color.Black.copy(alpha = 0.44f))
    }
}

@Composable
fun CameraAppScreen(
    latestPhoto: GalleryPhoto?,
    onCapture: (String) -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeMode by remember { mutableStateOf("Photo") }
    var showGrid by remember { mutableStateOf(true) }
    var flashPulse by remember { mutableStateOf(false) }

    LaunchedEffect(flashPulse) {
        if (flashPulse) {
            delay(140L)
            flashPulse = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("HDR Auto", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFBBF24))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (showGrid) Color(0x33F59E0B) else Color.White.copy(alpha = 0.1f),
                modifier = Modifier.clickable { showGrid = !showGrid },
            ) {
                Text(
                    text = if (showGrid) "Grille : ON" else "Grille : OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF7C2D12))),
                ),
        ) {
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Color.White.copy(alpha = 0.2f)
                    drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                    drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                    drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                }
            }

            Text(
                text = "Viseur $activeMode • 50 MP",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp),
            )

            if (flashPulse) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.7f)),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Portrait", "Photo", "Nuit").forEach { mode ->
                val selected = mode == activeMode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) Color(0x33F59E0B) else Color.Transparent,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clickable { activeMode = mode },
                ) {
                    Text(
                        text = mode,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenGallery),
            ) {
                if (latestPhoto != null) {
                    ScenicPhotoArtwork(photo = latestPhoto, modifier = Modifier.fillMaxSize())
                }
            }

            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable {
                        flashPulse = true
                        onCapture(activeMode)
                    },
                shape = CircleShape,
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(4.dp, Color(0xFFFBBF24)),
            ) {}

            Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                Text("1×", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
    }
}

@Composable
fun ContactsAppScreen(
    uiState: PhoneUiState,
    onCallContact: (ContactPerson) -> Unit,
    onMessageContact: (ContactPerson) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf("") }
    val filtered = uiState.contacts.filter {
        filter.isBlank() || it.name.contains(filter, ignoreCase = true) || it.role.contains(filter, ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("Contacts", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Rechercher un contact…") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { contact ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(contact.color),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(contact.initials, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${contact.role} • ${contact.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onMessageContact(contact) }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Message", tint = Color(0xFF3B82F6))
                        }
                        IconButton(onClick = { onCallContact(contact) }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Appeler", tint = Color(0xFF16A34A))
                        }
                    }
                }
            }
        }
    }
}
