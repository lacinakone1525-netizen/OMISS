package com.example.ui.phone

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.device.OmissiAudioController
import com.example.device.openAppPermissionSettings
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceStudioScreen(
    uiState: PhoneUiState,
    onCreateAudioFile: (String) -> File?,
    onSaveAudioRecording: (File, String, Int) -> Unit,
    onDeleteVoiceNote: (String) -> Unit,
    onExportVoiceNote: (String, android.net.Uri) -> Unit,
    onSaveDictationAsNote: (String, String) -> Unit,
    onShareVoiceNoteInOmissi: (VoiceNote) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val audioController = remember(context) { OmissiAudioController(context) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        permissionRequested = true
    }

    var pendingExportPath by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mp4"),
    ) { destUri ->
        val src = pendingExportPath
        pendingExportPath = null
        if (destUri != null && src != null) {
            onExportVoiceNote(src, destUri)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var currentRecordFile by remember { mutableStateOf<File?>(null) }
    var memoTitleDraft by remember { mutableStateOf("") }
    val amplitudes = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.08f) } } }

    var playingNoteId by remember { mutableStateOf<String?>(null) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    // Speech-to-text dictation state
    val hasRecognitionService = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    val hasOnDeviceSpeech = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }
    val hasSystemSpeechActivity = remember(context) {
        val probe = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        context.packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY) != null
    }
    val speechAvailable = hasRecognitionService || hasOnDeviceSpeech || hasSystemSpeechActivity
    var isListeningSpeech by remember { mutableStateOf(false) }
    var dictationText by remember { mutableStateOf("") }
    var speechPartial by remember { mutableStateOf("") }
    var speechError by remember { mutableStateOf<String?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val recognized = matches?.firstOrNull().orEmpty().trim()
            if (recognized.isNotEmpty()) {
                dictationText = if (dictationText.isBlank()) recognized else "$dictationText\n$recognized"
                speechError = null
            } else {
                speechError = "Aucune parole détectée. Rapprochez-vous du micro."
            }
        }
    }

    fun launchSystemVoicePopup() {
        speechError = null
        audioController.releaseAll()
        if (isRecording) isRecording = false
        playingNoteId = null
        val popupIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parlez maintenant pour dicter dans OMISSI…")
        }
        try {
            systemSpeechLauncher.launch(popupIntent)
        } catch (_: ActivityNotFoundException) {
            speechError = "Installez ou activez Google / Reconnaissance vocale dans les paramètres Android."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(isRecording, isPaused) {
        if (!isRecording || isPaused) return@LaunchedEffect
        var tick = 0
        while (isRecording && !isPaused) {
            val amp = audioController.pollAmplitudeNormalized().coerceAtLeast(0.08f)
            if (amplitudes.size >= 28) amplitudes.removeAt(0)
            amplitudes.add(amp)
            delay(80L)
            tick += 80
            if (tick >= 1000) {
                tick -= 1000
                elapsedSec += 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioController.releaseAll()
            runCatching { speechRecognizer?.destroy() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFFEF4444))
                        Column {
                            Text("Studio Vocal", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Microphone réel & Dictée vocale",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "${uiState.voiceNotes.size} mémo(s)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFEF4444),
                    )
                }

                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Enregistreur") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dictée Vocale") })
                }
            }
        }

        if (!hasMicPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(shape = CircleShape, color = Color(0x26EF4444), modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(32.dp))
                            }
                        }
                        Text(stringResource(R.string.permission_mic_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Text(
                            stringResource(R.string.permission_mic_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("mic_grant_permission_button"),
                        ) {
                            Text("Autoriser le microphone")
                        }
                        if (permissionRequested) {
                            OutlinedButton(
                                onClick = { openAppPermissionSettings(context) },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Ouvrir les paramètres")
                            }
                        }
                    }
                }
            }
            return
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF171422),
                        border = BorderStroke(1.dp, Color(0x44EF4444)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(Color(0xFF1E1422), Color(0xFF121629))))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isRecording && !isPaused) Color(0xFFFCA5A5) else Color.White,
                            )

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp),
                            ) {
                                val count = amplitudes.size.coerceAtLeast(1)
                                val slotW = size.width / count
                                val barW = (slotW * 0.56f).coerceAtLeast(4f)
                                amplitudes.forEachIndexed { idx, amp ->
                                    val barH = (size.height * amp).coerceIn(8f, size.height)
                                    val x = idx * slotW + (slotW - barW) / 2f
                                    val y = (size.height - barH) / 2f
                                    drawRoundRect(
                                        color = if (isRecording && !isPaused) Color(0xFFEF4444) else Color(0xFF64748B),
                                        topLeft = Offset(x, y),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = memoTitleDraft,
                                onValueChange = { memoTitleDraft = it },
                                label = { Text("Nom du mémo vocal (optionnel)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!isRecording) {
                                    Button(
                                        onClick = {
                                            audioController.stopPlayback()
                                            playingNoteId = null
                                            val outFile = onCreateAudioFile(memoTitleDraft.ifBlank { "memo_vocal" })
                                            if (outFile == null) {
                                                Toast.makeText(context, "Stockage audio indisponible", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            audioController.startRecording(outFile).onSuccess {
                                                currentRecordFile = outFile
                                                elapsedSec = 0
                                                isPaused = false
                                                isRecording = true
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.localizedMessage ?: "Micro occupé ou indisponible",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("mic_start_record_button"),
                                    ) {
                                        Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(8.dp))
                                        Text("Enregistrer")
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = {
                                            if (isPaused) {
                                                audioController.resumeRecording()
                                                isPaused = false
                                            } else {
                                                audioController.pauseRecording()
                                                isPaused = true
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (isPaused) "Reprendre" else "Pause")
                                    }

                                    Button(
                                        onClick = {
                                            audioController.stopRecording()
                                            isRecording = false
                                            isPaused = false
                                            val savedFile = currentRecordFile
                                            currentRecordFile = null
                                            if (savedFile != null && savedFile.exists() && savedFile.length() > 0L) {
                                                val title = memoTitleDraft.ifBlank { "Mémo vocal ${uiState.currentTimeText}" }
                                                onSaveAudioRecording(savedFile, title, elapsedSec.coerceAtLeast(1))
                                                memoTitleDraft = ""
                                            }
                                            elapsedSec = 0
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF061611)),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("mic_stop_save_button"),
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null)
                                        Spacer(Modifier.size(6.dp))
                                        Text("Sauvegarder")
                                    }
                                }
                            }
                        }
                    }
                }

                if (playbackError != null) {
                    item {
                        Text(
                            text = playbackError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                item {
                    Text(
                        text = "Enregistrements dans le Stockage Virtuel (${uiState.voiceNotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (uiState.voiceNotes.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "Aucun mémo vocal enregistré pour le moment. Appuyez sur Enregistrer pour capturer un son réel depuis votre microphone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(uiState.voiceNotes, key = { it.id }) { note ->
                        val isPlaying = playingNoteId == note.id
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        playbackError = null
                                        if (isPlaying) {
                                            audioController.stopPlayback()
                                            playingNoteId = null
                                        } else {
                                            playingNoteId = note.id
                                            audioController.playFile(
                                                path = note.localPath,
                                                onCompletion = { playingNoteId = null },
                                                onError = { err ->
                                                    playingNoteId = null
                                                    playbackError = err
                                                },
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isPlaying) Color(0xFFEF4444) else Color(0xFF2563EB))
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Arrêter" else "Lire",
                                        tint = Color.White,
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${note.durationSec}s • ${note.sizeLabel} • ${note.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                IconButton(
                                    onClick = { onShareVoiceNoteInOmissi(note) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Partager ${note.title}")
                                }

                                IconButton(
                                    onClick = {
                                        pendingExportPath = note.localPath
                                        exportLauncher.launch("${note.title}.m4a")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Exporter vers téléphone")
                                }

                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            audioController.stopPlayback()
                                            playingNoteId = null
                                        }
                                        onDeleteVoiceNote(note.id)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer ${note.title}")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Dictation tab (Real SpeechRecognizer + API 31+ On-Device + System RecognizerIntent)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Dictée vocale réelle", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (speechAvailable) {
                                "Parlez clairement : utilisez la dictée en direct ou la fenêtre vocale du téléphone pour transcrire puis enregistrer dans Notes."
                            } else {
                                "Aucun moteur de dictée détecté sur cet appareil. Vérifiez Google / Reconnaissance vocale ou utilisez l'Enregistreur."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (speechError != null) {
                            Text(
                                text = speechError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = hasRecognitionService || hasOnDeviceSpeech,
                                onClick = {
                                    speechError = null
                                    if (isListeningSpeech) {
                                        runCatching { speechRecognizer?.stopListening() }
                                        isListeningSpeech = false
                                    } else {
                                        // Release any active audio capture/playback before claiming the microphone
                                        audioController.releaseAll()
                                        if (isRecording) isRecording = false
                                        playingNoteId = null
                                        runCatching { speechRecognizer?.destroy() }
                                        speechRecognizer = null

                                        val rec = runCatching {
                                            when {
                                                hasRecognitionService -> SpeechRecognizer.createSpeechRecognizer(context)
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasOnDeviceSpeech ->
                                                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                                                else -> null
                                            }
                                        }.getOrNull()

                                        if (rec == null) {
                                            launchSystemVoicePopup()
                                            return@Button
                                        }
                                        speechRecognizer = rec
                                        rec.setRecognitionListener(
                                            object : RecognitionListener {
                                                override fun onReadyForSpeech(params: Bundle?) {
                                                    isListeningSpeech = true
                                                }
                                                override fun onBeginningOfSpeech() {}
                                                override fun onRmsChanged(rmsdB: Float) {}
                                                override fun onBufferReceived(buffer: ByteArray?) {}
                                                override fun onEndOfSpeech() {
                                                    isListeningSpeech = false
                                                }
                                                override fun onError(error: Int) {
                                                    isListeningSpeech = false
                                                    speechPartial = ""
                                                    runCatching { speechRecognizer?.destroy() }
                                                    speechRecognizer = null
                                                    speechError = mapSpeechErrorFr(error)
                                                }
                                                override fun onResults(results: Bundle?) {
                                                    isListeningSpeech = false
                                                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                                    val text = matches?.firstOrNull().orEmpty().trim()
                                                    if (text.isNotBlank()) {
                                                        dictationText = if (dictationText.isBlank()) text else "$dictationText\n$text"
                                                    } else {
                                                        speechError = "Aucun mot reconnu. Réessayez."
                                                    }
                                                    speechPartial = ""
                                                }
                                                override fun onPartialResults(partialResults: Bundle?) {
                                                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                                                    if (!partial.isNullOrBlank()) speechPartial = partial
                                                }
                                                override fun onEvent(eventType: Int, params: Bundle?) {}
                                            },
                                        )
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                                            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                                            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                                        }
                                        runCatching {
                                            rec.startListening(intent)
                                            isListeningSpeech = true
                                        }.onFailure {
                                            runCatching { rec.destroy() }
                                            speechRecognizer = null
                                            launchSystemVoicePopup()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dictation_live_button"),
                            ) {
                                Icon(if (isListeningSpeech) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (isListeningSpeech) "Arrêter" else "Dictée directe",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            FilledTonalButton(
                                enabled = hasSystemSpeechActivity,
                                onClick = { launchSystemVoicePopup() },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dictation_system_popup_button"),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Voix Google", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (speechPartial.isNotBlank()) {
                    Text(
                        text = "En cours : $speechPartial",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF38BDF8),
                    )
                }

                OutlinedTextField(
                    value = dictationText,
                    onValueChange = { dictationText = it },
                    label = { Text("Texte dicté / éditable") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )

                Button(
                    enabled = dictationText.isNotBlank(),
                    onClick = {
                        onSaveDictationAsNote("Note vocale ${uiState.currentTimeText}", dictationText)
                        Toast.makeText(context, "Texte enregistré dans Notes", Toast.LENGTH_SHORT).show()
                        dictationText = ""
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Sauvegarder dans Notes")
                }
            }
        }
    }
}

private fun mapSpeechErrorFr(error: Int): String = when (error) {
    SpeechRecognizer.ERROR_AUDIO -> "Erreur audio du microphone. Fermez l'enregistreur et réessayez."
    SpeechRecognizer.ERROR_CLIENT -> "Service vocal interrompu. Utilisez le bouton « Voix Google »."
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Autorisation microphone requise."
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
        "Connexion internet requise pour ce moteur, ou essayez « Voix Google »."
    SpeechRecognizer.ERROR_NO_MATCH -> "Aucune parole reconnue. Parlez plus près du micro."
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Service vocal occupé. Patientez 2 secondes puis réessayez."
    SpeechRecognizer.ERROR_SERVER -> "Serveur vocal indisponible. Essayez « Voix Google »."
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Silence détecté. Appuyez sur Dictée directe et parlez."
    else -> "Reconnaissance interrompue (code $error). Essayez « Voix Google »."
}
