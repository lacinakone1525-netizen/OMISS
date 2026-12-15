package com.example.ui.phone

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.device.createPickPhoneContactIntent
import com.example.device.openRealPhoneDialer
import com.example.device.openRealSmsComposer
import com.example.device.resolvePickedPhoneContact
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MessagesAppScreen(
    uiState: PhoneUiState,
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onSendMessage: (String, String, VirtualAttachment?) -> Unit,
    onNewChat: (String, String?) -> Unit = { _, _ -> },
    onAttachVirtualFile: (String, FileEntry) -> Unit = { _, _ -> },
    onOpenAttachment: (VirtualAttachment) -> Unit = {},
    onImportPhysicalUris: (List<android.net.Uri>) -> Unit = {},
    onReceiveCloudCode: (String) -> Unit = {},
    onDismissStatus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activeThread = uiState.messageThreads.find { it.id == uiState.activeThreadId }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var newNameDraft by remember { mutableStateOf("") }
    var newPhoneDraft by remember { mutableStateOf("") }

    val pickContactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = resolvePickedPhoneContact(context, result.data?.data)
            if (picked != null) {
                newNameDraft = picked.first
                newPhoneDraft = picked.second
                showNewChatDialog = true
            }
        }
    }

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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Messages",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "${uiState.messageThreads.size} conversations • Partage virtuel & SMS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showReceiveDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("messages_receive_code_button"),
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Code")
                        }
                        FilledTonalButton(
                            onClick = { showNewChatDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("messages_new_chat_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Nouveau")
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
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                        Text(uiState.virtualStatusMessage, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissStatus) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp))
                        }
                    }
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
                                        text = lastMsg?.attachment?.let { "📎 ${it.name}" }
                                            ?: lastMsg?.text
                                            ?: (thread.phoneNumber ?: "Nouvelle discussion OMISSI"),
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
        var showAttachSheet by remember { mutableStateOf(false) }

        val pickImageLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
        ) { uris ->
            if (uris.isNotEmpty()) {
                onImportPhysicalUris(uris)
            }
        }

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
                    Spacer(modifier = Modifier.size(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeThread.contactName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeThread.phoneNumber ?: "En ligne • OMISSI Chat",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10B981),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { openRealPhoneDialer(context, activeThread.phoneNumber.orEmpty()) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Appel SIM réel", tint = Color(0xFF16A34A))
                    }
                    IconButton(
                        onClick = { openRealSmsComposer(context, activeThread.phoneNumber.orEmpty(), draft) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("message_real_sms_button"),
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = "Envoyer en SMS réel", tint = Color(0xFF38BDF8))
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
                            modifier = Modifier.widthIn(max = 288.dp),
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isFromMe) 18.dp else 4.dp,
                                bottomEnd = if (msg.isFromMe) 4.dp else 18.dp,
                            ),
                            color = if (msg.isFromMe) Color(0xFF2563EB) else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val att = msg.attachment
                                if (att != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.isFromMe) Color.Black.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenAttachment(att) }
                                            .testTag("message_attachment_${att.fileId}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (att.category == "Images" && !att.localPath.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = File(att.localPath),
                                                    contentDescription = att.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(132.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = when (att.category) {
                                                        "Images" -> Icons.Rounded.Image
                                                        "Audio" -> Icons.Rounded.AudioFile
                                                        "Installations" -> Icons.Rounded.Folder
                                                        else -> Icons.Rounded.Description
                                                    },
                                                    contentDescription = null,
                                                    tint = if (msg.isFromMe) Color(0xFFFDE68A) else Color(0xFF2563EB),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = att.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (msg.isFromMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${att.category} • ${att.sizeLabel} • Ouvrir",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (msg.isFromMe) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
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
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { showAttachSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("message_attach_button"),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Joindre un fichier virtuel")
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message OMISSI…") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_compose_input"),
                    )
                    FilledIconButton(
                        onClick = {
                            onSendMessage(activeThread.id, draft, null)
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

        if (showAttachSheet) {
            AlertDialog(
                onDismissRequest = { showAttachSheet = false },
                title = { Text("Partager un fichier virtuel") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Importer photo du téléphone")
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(uiState.files, key = { it.id }) { file ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onAttachVirtualFile(activeThread.id, file)
                                            showAttachSheet = false
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = when (file.category) {
                                                "Images" -> Icons.Rounded.Image
                                                "Audio" -> Icons.Rounded.AudioFile
                                                "Installations" -> Icons.Rounded.Folder
                                                else -> Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${file.category} • ${file.sizeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAttachSheet = false }) { Text("Fermer") }
                },
            )
        }
    }

    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("Nouvelle conversation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { pickContactLauncher.launch(createPickPhoneContactIntent()) } },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Choisir un contact du téléphone")
                    }
                    OutlinedTextField(
                        value = newNameDraft,
                        onValueChange = { newNameDraft = it },
                        label = { Text("Nom du contact") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPhoneDraft,
                        onValueChange = { newPhoneDraft = it },
                        label = { Text("Numéro de téléphone (optionnel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newNameDraft.isNotBlank() || newPhoneDraft.isNotBlank(),
                    onClick = {
                        onNewChat(newNameDraft, newPhoneDraft.takeIf { it.isNotBlank() })
                        newNameDraft = ""
                        newPhoneDraft = ""
                        showNewChatDialog = false
                    },
                ) {
                    Text("Ouvrir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Annuler") }
            },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAppScreen(
    uiState: PhoneUiState,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onStartCall: (String, String?) -> Unit,
    onEndCall: () -> Unit,
    onSetDialNumber: (String) -> Unit = {},
    onMessageContact: (ContactPerson) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val pickContactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = resolvePickedPhoneContact(context, result.data?.data)
            if (picked != null && picked.second.isNotBlank()) {
                onSetDialNumber(picked.second)
            }
        }
    }

    if (uiState.activeCallNumber != null) {
        ActiveCallOverlay(
            callee = uiState.activeCallNumber,
            rawNumber = uiState.dialerInput.ifBlank { uiState.activeCallNumber },
            onOpenRealDialer = { openRealPhoneDialer(context, uiState.dialerInput.ifBlank { uiState.activeCallNumber }) },
            onEndCall = onEndCall,
            modifier = modifier,
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var contactSearch by remember { mutableStateOf("") }

    val typedDigits = remember(uiState.dialerInput) {
        uiState.dialerInput.filter { it.isDigit() }
    }
    val matchingDialContacts = remember(uiState.contacts, typedDigits) {
        if (typedDigits.isBlank()) {
            emptyList()
        } else {
            uiState.contacts.filter { contact ->
                val phoneDigits = contact.phone.filter { it.isDigit() }
                val t9Name = contactNameToT9(contact.name)
                phoneDigits.contains(typedDigits) || t9Name.contains(typedDigits)
            }.take(2)
        }
    }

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
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Contacts") },
            )
        }

        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (matchingDialContacts.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_t9_suggestions"),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                matchingDialContacts.forEach { contact ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSetDialNumber(contact.phone)
                                                onStartCall(contact.phone, contact.name)
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = contact.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = contact.phone,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMessageContact(contact) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Sms,
                                                    contentDescription = "Message à ${contact.name}",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { runCatching { pickContactLauncher.launch(createPickPhoneContactIntent()) } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("phone_pick_contact_button"),
                            ) {
                                Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Contacts tél.")
                            }
                            OutlinedButton(
                                onClick = { openRealPhoneDialer(context, uiState.dialerInput) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("phone_real_dial_button"),
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Appel SIM réel")
                            }
                        }
                    }

                    val rows = listOf(
                        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                        listOf("*" to "", "0" to "+", "#" to ""),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                row.forEach { (key, letters) ->
                                    Surface(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .clickable { onAppendDigit(key) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.headlineSmall,
                                            )
                                            if (letters.isNotEmpty()) {
                                                Text(
                                                    text = letters,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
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
                        IconButton(
                            onClick = { openRealSmsComposer(context, uiState.dialerInput) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = "SMS réel", tint = Color(0xFF38BDF8))
                        }
                        FloatingActionButton(
                            onClick = {
                                if (uiState.dialerInput.isNotBlank()) {
                                    onStartCall(uiState.dialerInput, null)
                                    openRealPhoneDialer(context, uiState.dialerInput)
                                } else {
                                    openRealPhoneDialer(context, "")
                                }
                            },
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
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(uiState.callLogs, key = { it.id }) { log ->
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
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
                                Row {
                                    IconButton(
                                        onClick = { openRealSmsComposer(context, log.number) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.Sms, contentDescription = "SMS ${log.name}", tint = Color(0xFF38BDF8))
                                    }
                                    IconButton(
                                        onClick = {
                                            onStartCall(log.number, log.name)
                                            openRealPhoneDialer(context, log.number)
                                        },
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

            else -> {
                val filteredContacts = remember(uiState.contacts, contactSearch) {
                    val q = contactSearch.trim()
                    if (q.isEmpty()) {
                        uiState.contacts
                    } else {
                        uiState.contacts.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                it.phone.contains(q, ignoreCase = true) ||
                                it.role.contains(q, ignoreCase = true)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = contactSearch,
                        onValueChange = { contactSearch = it },
                        placeholder = { Text("Rechercher un contact Galaxy…") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_contacts_search"),
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredContacts, key = { it.id }) { contact ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = contact.color,
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = contact.initials,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${contact.role} • ${contact.phone}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMessageContact(contact) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sms,
                                            contentDescription = "Message OMISSI à ${contact.name}",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onStartCall(contact.phone, contact.name)
                                            openRealPhoneDialer(context, contact.phone)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Appeler ${contact.name}",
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
    }
}

private fun contactNameToT9(name: String): String = buildString {
    name.uppercase().forEach { ch ->
        when (ch) {
            'A', 'B', 'C', 'À', 'Â', 'Ä', 'Ç' -> append('2')
            'D', 'E', 'F', 'É', 'È', 'Ê', 'Ë' -> append('3')
            'G', 'H', 'I', 'Î', 'Ï' -> append('4')
            'J', 'K', 'L' -> append('5')
            'M', 'N', 'O', 'Ô', 'Ö' -> append('6')
            'P', 'Q', 'R', 'S' -> append('7')
            'T', 'U', 'V', 'Ù', 'Û', 'Ü' -> append('8')
            'W', 'X', 'Y', 'Z' -> append('9')
        }
    }
}

@Composable
private fun ActiveCallOverlay(
    callee: String,
    rawNumber: String,
    onOpenRealDialer: () -> Unit,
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
            OutlinedButton(onClick = onOpenRealDialer) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.size(6.dp))
                Text("Composer sur réseau SIM ($rawNumber)", color = Color.White)
            }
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
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Haut-parleur")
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
    onImportPhotos: (List<android.net.Uri>) -> Unit = {},
    onDeletePhoto: (String) -> Unit = {},
    onExportPhoto: (String, android.net.Uri) -> Unit = { _, _ -> },
    onShareToThread: (String, FileEntry, String) -> Unit = { _, _, _ -> },
    onShareToNewRecipient: (String, String, FileEntry, String) -> Unit = { _, _, _, _ -> },
    onShareToVault: (FileEntry) -> Unit = {},
    onCreateCloudShareCode: (FileEntry) -> Unit = {},
    onClearShareCode: () -> Unit = {},
    onOpenCloudExtensions: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val selectedPhoto = uiState.galleryPhotos.find { it.id == uiState.selectedPhotoId }
    var shareTargetFile by remember { mutableStateOf<FileEntry?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportPhotos(uris)
        }
    }

    var pendingExportPath by remember { mutableStateOf<String?>(null) }
    val exportPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg"),
    ) { destUri ->
        val src = pendingExportPath
        pendingExportPath = null
        if (destUri != null && src != null) {
            onExportPhoto(src, destUri)
        }
    }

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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        Column {
                            Text("Galerie", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${uiState.galleryPhotos.size} photos • Téléphone & OMISSI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("gallery_import_button"),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Importer")
                    }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedPhoto.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${selectedPhoto.location} • ${selectedPhoto.dateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
                IconButton(
                    onClick = {
                        shareTargetFile = uiState.files.find { it.id == selectedPhoto.id } ?: FileEntry(
                            id = selectedPhoto.id,
                            name = "${selectedPhoto.title}.jpg",
                            category = "Images",
                            sizeLabel = selectedPhoto.resolution,
                            dateLabel = selectedPhoto.dateLabel,
                            localPath = selectedPhoto.localPath,
                            mimeType = "image/jpeg",
                        )
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Partager dans OMISSI", tint = Color.White)
                }
                val localPath = selectedPhoto.localPath
                if (localPath != null) {
                    IconButton(
                        onClick = {
                            pendingExportPath = localPath
                            exportPhotoLauncher.launch("${selectedPhoto.title}.jpg")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Exporter vers téléphone", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            onClosePhoto()
                            onDeletePhoto(selectedPhoto.id)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = Color(0xFFFCA5A5))
                    }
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
                        text = if (selectedPhoto.localPath != null) "Fichier réel • Stockage OMISSI" else "HDR • Sauvegardé",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6EE7B7),
                    )
                }
            }
        }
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
}

@Composable
internal fun ScenicPhotoArtwork(
    photo: GalleryPhoto,
    modifier: Modifier = Modifier,
) {
    if (photo.localPath != null) {
        AsyncImage(
            model = File(photo.localPath),
            contentDescription = photo.title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
        return
    }
    if (photo.drawableRes != null) {
        AsyncDrawableImage(
            resId = photo.drawableRes,
            contentDescription = photo.title,
            maxDimensionPx = 800,
            placeholderColors = listOf(photo.gradientStart, photo.gradientEnd),
            modifier = modifier,
            contentScale = ContentScale.Crop,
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
fun ContactsAppScreen(
    uiState: PhoneUiState,
    onCallContact: (ContactPerson) -> Unit,
    onMessageContact: (ContactPerson) -> Unit,
    onImportPhoneContact: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("") }
    val filtered = uiState.contacts.filter {
        filter.isBlank() || it.name.contains(filter, ignoreCase = true) || it.role.contains(filter, ignoreCase = true) || it.phone.contains(filter, ignoreCase = true)
    }

    val pickContactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = resolvePickedPhoneContact(context, result.data?.data)
            if (picked != null) {
                onImportPhoneContact(picked.first, picked.second)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Contacts", style = MaterialTheme.typography.headlineSmall)
                    FilledTonalButton(
                        onClick = { runCatching { pickContactLauncher.launch(createPickPhoneContactIntent()) } },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("contacts_import_phone_button"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Importer")
                    }
                }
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Message OMISSI", tint = Color(0xFF3B82F6))
                        }
                        IconButton(onClick = { openRealSmsComposer(context, contact.phone) }) {
                            Icon(Icons.Rounded.Sms, contentDescription = "SMS réel", tint = Color(0xFF38BDF8))
                        }
                        IconButton(
                            onClick = {
                                onCallContact(contact)
                                openRealPhoneDialer(context, contact.phone)
                            },
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Appeler", tint = Color(0xFF16A34A))
                        }
                    }
                }
            }
        }
    }
}
