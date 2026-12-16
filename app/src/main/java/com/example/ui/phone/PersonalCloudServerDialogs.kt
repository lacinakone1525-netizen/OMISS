package com.example.ui.phone

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.SelfHostedUrlValidator

@Composable
fun SelfHostedConfigDialog(
    initialUrl: String,
    hasSavedToken: Boolean,
    onDismiss: () -> Unit,
    onSaveAndConnect: (url: String, token: String, enable: Boolean, clearToken: Boolean) -> Unit,
    onOpenNodeJsWizard: (() -> Unit)? = null,
) {
    var urlDraft by remember(initialUrl) {
        mutableStateOf(
            TextFieldValue(
                text = initialUrl,
                selection = TextRange(initialUrl.length),
            ),
        )
    }
    var tokenDraft by remember { mutableStateOf("") }
    var clearSavedToken by remember { mutableStateOf(false) }
    val urlFocusRequester = remember { FocusRequester() }

    val trimmedUrl = urlDraft.text.trim()
    val isIncompletePrefix = trimmedUrl.equals("https://", ignoreCase = true) ||
        trimmedUrl.equals("http://", ignoreCase = true)
    val validationResult = remember(trimmedUrl) {
        SelfHostedUrlValidator.normalizeAndValidate(trimmedUrl)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Dns, contentDescription = null, tint = Color(0xFF38BDF8)) },
        title = { Text("Mon Serveur Indépendant") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Utilisez le serveur local du téléphone ou entrez l'adresse HTTPS de votre propre VPS 1 To.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = trimmedUrl.startsWith("http://127.0.0.1"),
                        onClick = {
                            val local = "http://127.0.0.1:8787"
                            urlDraft = TextFieldValue(local, selection = TextRange(local.length))
                        },
                        label = { Text("Téléphone (:8787)", fontSize = 11.sp) },
                        modifier = Modifier.testTag("self_hosted_preset_local_chip"),
                    )
                    FilterChip(
                        selected = trimmedUrl.startsWith("https://", ignoreCase = true),
                        onClick = {
                            if (!trimmedUrl.startsWith("https://", ignoreCase = true)) {
                                urlDraft = TextFieldValue("https://", selection = TextRange(8))
                            }
                            runCatching { urlFocusRequester.requestFocus() }
                        },
                        label = { Text("VPS HTTPS", fontSize = 11.sp) },
                        modifier = Modifier.testTag("self_hosted_preset_vps_chip"),
                    )
                }
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Adresse du serveur") },
                    placeholder = { Text("mon-vps.com ou http://127.0.0.1:8787") },
                    singleLine = true,
                    isError = trimmedUrl.isNotEmpty() && !isIncompletePrefix && validationResult.isFailure,
                    supportingText = {
                        when {
                            isIncompletePrefix -> Text(
                                text = "Nécessite votre propre VPS 1 To en ligne. Sans VPS, touchez « Téléphone (:8787) ».",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            trimmedUrl.isEmpty() -> Text(
                                text = "Touchez « Téléphone (:8787) » ci-dessus ou entrez votre domaine VPS.",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            validationResult.isFailure -> Text(
                                text = validationResult.exceptionOrNull()?.localizedMessage ?: "Adresse invalide.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            else -> Text(
                                text = "Prêt : ${validationResult.getOrNull()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF10B981),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(urlFocusRequester)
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
                                "Jeton Bearer (vide = garder)"
                            } else {
                                "Jeton Bearer (optionnel)"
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
                if (onOpenNodeJsWizard != null) {
                    OutlinedButton(
                        onClick = onOpenNodeJsWizard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("self_hosted_open_nodejs_wizard_btn"),
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Code Node.js / Déployer 1 To")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = validationResult.isSuccess,
                onClick = {
                    onSaveAndConnect(trimmedUrl, tokenDraft, true, clearSavedToken)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfHostedApiGuideDialog(
    onDismiss: () -> Unit,
    onQuickConnectNodeJs: (url: String, token: String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var customToken by remember { mutableStateOf("") }

    val nodeScriptText = remember {
        """
// OMISSI Serveur Node.js Independant (0 dependance externe)
// Lancement : node server.js
const http = require("http");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const PORT = process.env.PORT || 8787;
const TOKEN = process.env.OMISSI_TOKEN || "";
const DATA_DIR = path.join(__dirname, "omissi_storage");
const DB_FILE = path.join(DATA_DIR, "index.json");
const FALLBACK_CAP = Number(process.env.OMISSI_CAP_GB || 1000) * 1024 * 1024 * 1024;
fs.mkdirSync(DATA_DIR, { recursive: true });

function getRealDiskTotalBytes() {
  try {
    if (typeof fs.statfsSync === "function") {
      const s = fs.statfsSync(DATA_DIR);
      const total = Number(s.blocks) * Number(s.bsize);
      if (total > 0) return total;
    }
  } catch {}
  return FALLBACK_CAP;
}

function loadIndex() {
  try { return JSON.parse(fs.readFileSync(DB_FILE, "utf8")); }
  catch { return []; }
}
function saveIndex(list) {
  fs.writeFileSync(DB_FILE, JSON.stringify(list, null, 2));
}
function sendJson(res, code, obj) {
  res.writeHead(code, {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, X-File-Name, X-File-Category"
  });
  res.end(JSON.stringify(obj));
}

http.createServer((req, res) => {
  if (req.method === "OPTIONS") return sendJson(res, 204, {});
  const url = req.url.split("?")[0];
  if (req.method === "GET" && url === "/") {
    const files = loadIndex();
    res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
    return res.end(
      "<h1>Serveur OMISSI Node.js actif</h1><p>" + files.length +
      " fichier(s) stocke(s) — Concu par KONE LACINA</p>"
    );
  }
  if (TOKEN && req.headers.authorization !== "Bearer " + TOKEN) {
    return sendJson(res, 401, { error: "Token invalide" });
  }
  if (req.method === "GET" && url === "/health") {
    const files = loadIndex();
    const usedBytes = files.reduce((s, f) => s + (f.sizeBytes || 0), 0);
    return sendJson(res, 200, {
      serverName: "Mon Serveur Node.js OMISSI",
      usedBytes,
      totalBytes: getRealDiskTotalBytes()
    });
  }
  if (req.method === "GET" && url === "/files") {
    return sendJson(res, 200, { files: loadIndex() });
  }
  if (req.method === "POST" && url === "/files") {
    const chunks = [];
    req.on("data", c => chunks.push(c));
    req.on("end", () => {
      const buf = Buffer.concat(chunks);
      const id = crypto.randomUUID();
      const name = decodeURIComponent(req.headers["x-file-name"] || ("fichier_" + id));
      const category = decodeURIComponent(req.headers["x-file-category"] || "Documents");
      const mimeType = req.headers["content-type"] || "application/octet-stream";
      fs.writeFileSync(path.join(DATA_DIR, id), buf);
      const item = {
        id, name, mimeType, category,
        sizeBytes: buf.length,
        dateLabel: new Date().toLocaleDateString("fr-FR")
      };
      const files = [item, ...loadIndex()];
      saveIndex(files);
      sendJson(res, 201, item);
    });
    return;
  }
  if (url.startsWith("/files/")) {
    const id = decodeURIComponent(url.slice(7));
    const filePath = path.join(DATA_DIR, path.basename(id));
    if (req.method === "GET" && fs.existsSync(filePath)) {
      res.writeHead(200, { "Content-Type": "application/octet-stream" });
      return fs.createReadStream(filePath).pipe(res);
    }
    if (req.method === "DELETE") {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
      saveIndex(loadIndex().filter(f => f.id !== id));
      return sendJson(res, 200, { ok: true });
    }
    return sendJson(res, 404, { error: "Introuvable" });
  }
  sendJson(res, 404, { error: "Route inconnue" });
}).listen(PORT, "0.0.0.0", () => {
  console.log("OMISSI Node.js pret sur http://127.0.0.1:" + PORT);
});
        """.trimIndent()
    }

    val termuxOneLiner = remember(customToken, nodeScriptText) {
        val tokenEnv = if (customToken.isNotBlank()) "OMISSI_TOKEN='${customToken.trim()}' " else ""
        "pkg update -y && pkg install -y nodejs && mkdir -p ~/omissi-server && " +
            "cat << 'OMISSIEOF' > ~/omissi-server/server.js\n$nodeScriptText\nOMISSIEOF\n" +
            "${tokenEnv}node ~/omissi-server/server.js"
    }

    val apiSpecText = remember {
        """
# Déployer en HTTPS sur votre VPS / PC 1 To+ :
# Option A (domaine VPS avec SSL auto Caddy) :
caddy reverse-proxy --from votre-domaine.com --to 127.0.0.1:8787
# Option B (HTTPS gratuit sans nom de domaine via Cloudflare) :
cloudflared tunnel --url http://127.0.0.1:8787

# 5 routes HTTP attendues par OMISSI (Node.js / Python / Go)
# En-tête optionnel : Authorization: Bearer VOTRE_JETON

1. GET /health
   -> { "serverName": "Mon Serveur Node.js OMISSI", "usedBytes": 0, "totalBytes": 1073741824000 }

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

    val exportJsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/javascript"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(nodeScriptText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "server.js enregistré sur votre téléphone !", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Impossible d'enregistrer server.js", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val activeText = when (selectedTab) {
        0 -> termuxOneLiner
        1 -> nodeScriptText
        else -> apiSpecText
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = Color(0xFF10B981)) },
        title = { Text("Créer mon serveur Node.js") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Termux 1-clic") },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("server.js") },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("API") },
                    )
                }

                if (selectedTab == 0) {
                    Text(
                        text = "1. En local : cliquez directement sur « Connecter Node.js (:8787) » ci-dessous (OMISSI inclut déjà le serveur).\n" +
                            "2. Pour 1 000 Go en HTTPS : lancez la commande sur votre VPS/PC puis exposez-le en HTTPS (Caddy, Nginx ou cloudflared tunnel --url http://127.0.0.1:8787).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = customToken,
                        onValueChange = { customToken = it },
                        label = { Text("Mot de passe serveur optionnel (OMISSI_TOKEN)") },
                        placeholder = { Text("Ex: mon_secret_2026") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = if (selectedTab == 1) {
                            "Fichier server.js complet (port 8787, 0 dépendance). Vous pouvez l'exporter directement sur votre téléphone :"
                        } else {
                            "Contrat minimal des 5 routes HTTP :"
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0B1220),
                        border = BorderStroke(1.dp, Color(0x4438BDF8)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = activeText,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("OMISSI Node.js", activeText))
                            Toast.makeText(
                                context,
                                when (selectedTab) {
                                    0 -> "Commande Termux copiée !"
                                    1 -> "Script server.js copié !"
                                    else -> "Spec API copiée !"
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nodejs_copy_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Copier", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { exportJsLauncher.launch("server.js") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nodejs_export_file_btn"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Exporter .js", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onQuickConnectNodeJs("http://127.0.0.1:8787", customToken.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("nodejs_connect_local_btn"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Connecter Node.js (:8787)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}
