package com.example.ui.phone

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.device.authenticateWithDeviceBiometrics
import kotlin.math.roundToInt

@Composable
fun AppVaultScreen(
    uiState: PhoneUiState,
    onDigitPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onLock: () -> Unit,
    onUpdatePin: (String) -> Unit,
    onAddSecret: (String, String, String) -> Unit,
    onBiometricUnlock: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = uiState.isVaultUnlocked,
        transitionSpec = {
            fadeIn(tween(260)) togetherWith fadeOut(tween(200))
        },
        label = "vault_lock_state",
        modifier = modifier.fillMaxSize(),
    ) { unlocked ->
        if (!unlocked) {
            VaultPinLockContent(
                enteredLength = uiState.enteredPin.length,
                isPinConfigured = uiState.isPinConfigured,
                setupPinConfirming = uiState.setupPinConfirming,
                isBiometricReady = uiState.physicalTelemetry.isBiometricReady,
                errorMessage = uiState.vaultError,
                shakeTick = uiState.vaultShakeTick,
                onDigitPress = onDigitPress,
                onBackspace = onBackspace,
                onClear = onClear,
                onBiometricUnlock = onBiometricUnlock,
            )
        } else {
            VaultUnlockedContent(
                secrets = uiState.vaultSecrets,
                isCloudSynced = uiState.cloudSyncActive,
                onLock = onLock,
                onUpdatePin = onUpdatePin,
                onAddSecret = onAddSecret,
            )
        }
    }
}

@Composable
private fun VaultPinLockContent(
    enteredLength: Int,
    isPinConfigured: Boolean,
    setupPinConfirming: Boolean,
    isBiometricReady: Boolean,
    errorMessage: String?,
    shakeTick: Int,
    onDigitPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    val context = LocalContext.current
    val shakeOffset = remember { Animatable(0f) }
    var bioHintMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(shakeTick) {
        if (shakeTick > 0) {
            val sequence = listOf(-22f, 22f, -16f, 16f, -8f, 8f, 0f)
            sequence.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B2E)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x26F59E0B),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFF59E0B)),
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                Text(
                    text = when {
                        !isPinConfigured && setupPinConfirming -> stringResource(R.string.vault_confirm_title)
                        !isPinConfigured -> stringResource(R.string.vault_setup_title)
                        else -> stringResource(R.string.vault_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = when {
                        !isPinConfigured && setupPinConfirming -> stringResource(R.string.vault_confirm_subtitle)
                        !isPinConfigured -> stringResource(R.string.vault_setup_subtitle)
                        else -> stringResource(R.string.vault_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .testTag("vault_pin_dots"),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { index ->
                        val isFilled = index < enteredLength
                        val dotScale by animateFloatAsState(
                            targetValue = if (isFilled) 1.22f else 1.0f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "pin_dot_scale_$index",
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(
                                    when {
                                        errorMessage != null -> Color(0xFFEF4444)
                                        isFilled -> Color(0xFFFBBF24)
                                        else -> Color.Transparent
                                    },
                                )
                                .border(
                                    width = 2.dp,
                                    color = when {
                                        errorMessage != null -> Color(0xFFEF4444)
                                        isFilled -> Color(0xFFFBBF24)
                                        else -> Color.White.copy(alpha = 0.5f)
                                    },
                                    shape = CircleShape,
                                ),
                        )
                    }
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x33EF4444),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x88EF4444)),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("vault_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = errorMessage ?: stringResource(R.string.vault_pin_error),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = Color(0xFFFECACA),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                ) {
                    Text(
                        text = when {
                            !isPinConfigured && setupPinConfirming -> "Étape 2/2 : confirmez votre code"
                            !isPinConfigured -> "Étape 1/2 : choisissez votre code"
                            bioHintMessage != null -> bioHintMessage!!
                            isBiometricReady -> "Entrez votre PIN ou utilisez l'empreinte"
                            else -> stringResource(R.string.vault_default_hint)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            val keypadRows = listOf(
                listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                keypadRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { (digit, letters) ->
                            PinDigitKey(
                                digit = digit,
                                letters = letters,
                                onClick = {
                                    bioHintMessage = null
                                    onDigitPress(digit)
                                },
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PinActionKey(
                        label = "Effacer",
                        testTag = "pin_key_clear",
                        onClick = onClear,
                    )
                    PinDigitKey(
                        digit = "0",
                        letters = "+",
                        onClick = {
                            bioHintMessage = null
                            onDigitPress("0")
                        },
                    )
                    PinBackspaceKey(onClick = onBackspace)
                }
            }

            IconButton(
                onClick = {
                    if (!isPinConfigured) {
                        bioHintMessage = "Définissez d'abord votre code PIN personnel"
                    } else if (!isBiometricReady) {
                        bioHintMessage = "Aucune empreinte enregistrée sur ce téléphone"
                    } else {
                        authenticateWithDeviceBiometrics(
                            context = context,
                            title = "Coffre-fort OMISSI",
                            subtitle = "Déverrouiller par empreinte ou reconnaissance faciale",
                            onSuccess = {
                                bioHintMessage = null
                                onBiometricUnlock()
                            },
                            onFailure = { err -> bioHintMessage = err },
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("vault_biometric_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = "Empreinte",
                    tint = Color(0xFFFBBF24).copy(alpha = if (isBiometricReady) 0.95f else 0.55f),
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    letters: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "pin_key_$digit",
    )

    Surface(
        modifier = Modifier
            .size(70.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick,
            )
            .testTag("pin_key_$digit"),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }
    }
}

@Composable
private fun PinActionKey(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = Color.White.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun PinBackspaceKey(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("pin_key_backspace"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Supprimer",
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun VaultUnlockedContent(
    secrets: List<VaultSecret>,
    isCloudSynced: Boolean,
    onLock: () -> Unit,
    onUpdatePin: (String) -> Unit,
    onAddSecret: (String, String, String) -> Unit,
) {
    var revealedIds by remember { mutableStateOf(setOf<String>()) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showAddSecretDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var secretTitle by remember { mutableStateOf("") }
    var secretCategory by remember { mutableStateOf("Personnel") }
    var secretVal by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.vault_unlocked_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Chiffrement actif",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF10B981),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = "Changer le PIN")
                        }
                        FilledTonalButton(
                            onClick = onLock,
                            modifier = Modifier.testTag("vault_lock_button"),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.vault_lock_action))
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x1A10B981),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4410B981)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF10B981))
                            Column {
                                Text("Espace protégé OMISSI", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isCloudSynced) {
                                        "${secrets.size} éléments sécurisés et synchronisés dans votre cloud."
                                    } else {
                                        "${secrets.size} éléments sensibles sécurisés hors ligne."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                items(secrets, key = { it.id }) { secret ->
                    val isRevealed = secret.id in revealedIds
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = secret.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(secret.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isRevealed) secret.secretValue else "••••••••••••••••••••",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = secret.updatedAt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            }

                            IconButton(
                                onClick = {
                                    revealedIds = if (isRevealed) revealedIds - secret.id else revealedIds + secret.id
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isRevealed) "Masquer" else "Afficher",
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSecretDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Ajouter un secret")
        }
    }

    if (showChangePinDialog) {
        val pinsMismatch = confirmPinInput.length == 4 && newPinInput != confirmPinInput
        AlertDialog(
            onDismissRequest = {
                showChangePinDialog = false
                newPinInput = ""
                confirmPinInput = ""
            },
            title = { Text("Modifier le code PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) newPinInput = input
                        },
                        label = { Text("Nouveau code à 4 chiffres") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) confirmPinInput = input
                        },
                        label = { Text("Confirmer le nouveau code") },
                        singleLine = true,
                        isError = pinsMismatch,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    if (pinsMismatch) {
                        Text(
                            text = "Les deux codes ne correspondent pas.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newPinInput.length == 4 && newPinInput == confirmPinInput,
                    onClick = {
                        onUpdatePin(newPinInput)
                        showChangePinDialog = false
                        newPinInput = ""
                        confirmPinInput = ""
                    },
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Valider")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showChangePinDialog = false
                        newPinInput = ""
                        confirmPinInput = ""
                    },
                ) {
                    Text("Annuler")
                }
            },
        )
    }

    if (showAddSecretDialog) {
        AlertDialog(
            onDismissRequest = { showAddSecretDialog = false },
            title = { Text("Ajouter un secret") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = secretTitle, onValueChange = { secretTitle = it }, label = { Text("Titre") }, singleLine = true)
                    OutlinedTextField(value = secretCategory, onValueChange = { secretCategory = it }, label = { Text("Catégorie") }, singleLine = true)
                    OutlinedTextField(value = secretVal, onValueChange = { secretVal = it }, label = { Text("Valeur confidentielle") })
                }
            },
            confirmButton = {
                Button(
                    enabled = secretTitle.isNotBlank() && secretVal.isNotBlank(),
                    onClick = {
                        onAddSecret(secretTitle, secretCategory, secretVal)
                        secretTitle = ""
                        secretVal = ""
                        showAddSecretDialog = false
                    },
                ) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSecretDialog = false }) { Text("Annuler") }
            },
        )
    }
}
