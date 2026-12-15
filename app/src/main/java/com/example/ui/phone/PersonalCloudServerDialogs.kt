package com.example.ui.phone

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SelfHostedConfigDialog(
    initialUrl: String,
    hasSavedToken: Boolean,
    onDismiss: () -> Unit,
    onSaveAndConnect: (url: String, token: String, enable: Boolean, clearToken: Boolean) -> Unit,
) {
    var urlDraft by remember(initialUrl) { mutableStateOf(initialUrl) }
    var tokenDraft by remember { mutableStateOf("") }
    var clearSavedToken by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Dns, contentDescription = null, tint = Color(0xFF38BDF8)) },
        title = { Text("Mon Serveur Indépendant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Branchez votre propre serveur VPS, PC ou NAS pour remplacer Firebase et gérer votre propre capacité (1 To+).",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Adresse HTTPS du serveur") },
                    placeholder = { Text("https://cloud.mondomaine.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("self_hosted_url_input"),
                )
                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = {
                        tokenDraft = it
                        if (it.isNotEmpty()) clearSavedToken = false
                    },
                    label = {
                        Text(
                            if (hasSavedToken) {
                                "Jeton Bearer (laisser vide pour garder l'actuel)"
                            } else {
                                "Jeton secret Bearer (optionnel)"
                            },
                        )
                    },
                    placeholder = { Text("omissi_secret_...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("self_hosted_token_input"),
                )
                if (hasSavedToken) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = clearSavedToken,
                            onCheckedChange = {
                                clearSavedToken = it
                                if (it) tokenDraft = ""
                            },
                        )
                        Text(
                            text = "Effacer le jeton enregistré",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Text(
                    text = "Sécurité : HTTPS obligatoire pour tout serveur public (http:// autorisé uniquement en réseau local).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = urlDraft.isNotBlank(),
                onClick = {
                    onSaveAndConnect(urlDraft, tokenDraft, true, clearSavedToken)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_self_hosted_server_btn"),
            ) {
                Text("Tester & Activer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun SelfHostedApiGuideDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val apiSpecText = remember {
        """
# 5 routes HTTP attendues par OMISSI (Node.js / Python / Go)
# En-tête optionnel : Authorization: Bearer VOTRE_JETON

1. GET /health
   -> { "serverName": "Mon Cloud 1 To", "usedBytes": 0, "totalBytes": 1073741824000 }

2. GET /files
   -> { "files": [ { "id": "1", "name": "doc.pdf", "mimeType": "application/pdf", "category": "Documents", "sizeBytes": 1024, "dateLabel": "Aujourd'hui" } ] }

3. POST /files
   En-têtes : Content-Type, X-File-Name (URL-encodé), X-File-Category
   Corps : octets bruts du fichier
   -> 201 JSON { "id": "...", "name": "...", "mimeType": "...", "category": "...", "sizeBytes": ... }

4. GET /files/:id
   -> Flux binaire brut du fichier

5. DELETE /files/:id
   -> 200 { "ok": true }
        """.trimIndent()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = Color(0xFF10B981)) },
        title = { Text("Guide API — Serveur Indépendant") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Pour devenir 100 % indépendant de Firebase, votre serveur (Node.js, Python ou Go sur un VPS 1 To) doit simplement exposer ces 5 routes HTTP derrière HTTPS :",
                    style = MaterialTheme.typography.bodySmall,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0B1220),
                    border = BorderStroke(1.dp, Color(0x4438BDF8)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = apiSpecText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("OMISSI API Serveur", apiSpecText))
                    Toast.makeText(context, "Spécification API copiée !", Toast.LENGTH_SHORT).show()
                },
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Copier la spec")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}
