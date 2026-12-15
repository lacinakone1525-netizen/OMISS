package com.example.ui.phone

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.createPickPhoneContactIntent
import com.example.device.resolvePickedPhoneContact
import com.example.device.shareVirtualFileExternally
import java.util.Locale

@Composable
fun VirtualShareDialog(
    file: FileEntry,
    uiState: PhoneUiState,
    onDismiss: () -> Unit,
    onShareToThread: (threadId: String, file: FileEntry, noteText: String) -> Unit,
    onShareToNewRecipient: (name: String, phone: String, file: FileEntry, noteText: String) -> Unit,
    onShareToVault: (FileEntry) -> Unit,
    onCreateCloudCode: (FileEntry) -> Unit,
    onOpenCloudExtensions: () -> Unit,
    onClearShareCode: () -> Unit = {},
) {
    val context = LocalContext.current
    var noteDraft by remember(file.id) { mutableStateOf("") }
    var showNewRecipient by remember { mutableStateOf(false) }
    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }

    val pickContactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = resolvePickedPhoneContact(context, result.data?.data)
            if (picked != null) {
                recipientName = picked.first
                recipientPhone = picked.second
                showNewRecipient = true
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            onClearShareCode()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x2610B981),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (file.category) {
                                "Images" -> Icons.Rounded.Image
                                "Audio" -> Icons.Rounded.AudioFile
                                "Installations" -> Icons.Rounded.Folder
                                else -> Icons.Rounded.Description
                            },
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Partage virtuel OMISSI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${file.name} • ${file.sizeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Envoyer dans Messages OMISSI",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Message d'accompagnement (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyRow(
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.messageThreads, key = { it.id }) { thread ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, thread.avatarColor.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clickable {
                                    onShareToThread(thread.id, file, noteDraft)
                                    onClearShareCode()
                                    onDismiss()
                                }
                                .testTag("virtual_share_thread_${thread.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(thread.avatarColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = thread.avatarInitials,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = thread.contactName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showNewRecipient = !showNewRecipient },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Destinataire", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { pickContactLauncher.launch(createPickPhoneContactIntent()) }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Contact tél.", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (showNewRecipient) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = { recipientName = it },
                                label = { Text("Nom") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = recipientPhone,
                                onValueChange = { recipientPhone = it },
                                label = { Text("Numéro (optionnel)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                enabled = recipientName.isNotBlank() || recipientPhone.isNotBlank(),
                                onClick = {
                                    onShareToNewRecipient(recipientName, recipientPhone, file, noteDraft)
                                    onClearShareCode()
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Envoyer dans OMISSI")
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Partager vers un autre téléphone OMISSI",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF38BDF8),
                )

                if (uiState.isSharingBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Génération du code Cloud sécurisé…", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (uiState.lastCreatedShareCode != null) {
                    val code = uiState.lastCreatedShareCode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x2638BDF8),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Code OMISSI prêt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7DD3FC),
                                )
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 2.sp,
                                    ),
                                    modifier = Modifier.testTag("virtual_share_generated_code"),
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Code OMISSI", code))
                                    Toast.makeText(context, "Code $code copié", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier le code")
                            }
                        }
                    }
                } else {
                    FilledTonalButton(
                        onClick = { onCreateCloudCode(file) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("virtual_share_cloud_code_button"),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Générer un code de transfert (OMXXXX)")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onShareToVault(file)
                            onClearShareCode()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("virtual_share_vault_button"),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Coffre-fort", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onClearShareCode()
                            onDismiss()
                            onOpenCloudExtensions()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("virtual_share_cloud_ext_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Cloud 112 Go", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (file.localPath != null) {
                    TextButton(
                        onClick = {
                            shareVirtualFileExternally(context, file.localPath, file.name, file.mimeType)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Exporter / partager via téléphone physique (optionnel)", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onClearShareCode()
                    onDismiss()
                },
            ) {
                Text("Fermer")
            }
        },
    )
}

@Composable
fun ReceiveShareCodeDialog(
    uiState: PhoneUiState,
    onDismiss: () -> Unit,
    onReceiveCode: (String) -> Unit,
) {
    var codeDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recevoir via code OMISSI") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saisissez le code partagé par un autre téléphone OMISSI (ex : OM4K92) pour importer directement le fichier dans votre stockage virtuel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = codeDraft,
                    onValueChange = { raw ->
                        codeDraft = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(12)
                    },
                    label = { Text("Code OMISSI (ex: OM4K92)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receive_cloud_code_input"),
                )
                if (uiState.isSharingBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Téléchargement dans votre espace virtuel…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = codeDraft.length >= 6 && !uiState.isSharingBusy,
                onClick = {
                    onReceiveCode(codeDraft)
                    onDismiss()
                },
                modifier = Modifier.testTag("receive_cloud_code_confirm_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Recevoir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
