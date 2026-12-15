package com.example.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private val ONE_UI_BLUE = Color(0xFF0381FE)

@Composable
fun AndroidStatusBar(
    timeText: String,
    batteryLevel: Int,
    isWifiEnabled: Boolean,
    isMobileDataEnabled: Boolean,
    isDoNotDisturb: Boolean,
    signalBars: Int,
    isLightContent: Boolean,
    unreadCount: Int,
    activeSpace: PhoneSpace = PhoneSpace.PERSONAL,
    onOpenQuickSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (isLightContent) Color.White else MaterialTheme.colorScheme.onSurface
    val barBg = if (isLightContent) Color(0x440D0B18) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .displayCutoutPadding()
            .clickable(onClick = onOpenQuickSettings)
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .testTag("status_bar_touch"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                ),
                color = tint,
                modifier = Modifier.testTag("status_bar_clock"),
            )
            if (unreadCount > 0) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = Color(0xFF60A5FA),
                    modifier = Modifier.size(14.dp),
                )
            }
            if (isDoNotDisturb) {
                Icon(
                    imageVector = Icons.Rounded.DoNotDisturbOn,
                    contentDescription = null,
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(13.dp),
                )
            }
            if (activeSpace != PhoneSpace.PERSONAL) {
                Icon(
                    imageVector = if (activeSpace == PhoneSpace.WORK) Icons.Rounded.Work else Icons.Rounded.Shield,
                    contentDescription = activeSpace.label,
                    tint = activeSpace.accentColor,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isMobileDataEnabled) {
                Text(
                    text = "5G",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = tint.copy(alpha = 0.92f),
                )
            }

            SignalStrengthBars(
                bars = if (isMobileDataEnabled) signalBars else 1,
                tint = tint,
            )

            Icon(
                imageVector = if (isWifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = if (isWifiEnabled) tint else tint.copy(alpha = 0.45f),
                modifier = Modifier.size(15.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$batteryLevel%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                    ),
                    color = tint,
                    modifier = Modifier.testTag("status_bar_battery"),
                )
                BatteryIndicator(
                    level = batteryLevel,
                    tint = tint,
                )
            }
        }
    }
}

@Composable
fun QuickSettingsShade(
    uiState: PhoneUiState,
    onToggleWifi: () -> Unit,
    onToggleMobileData: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onOpenSettings: () -> Unit,
    onLockScreen: () -> Unit,
    onSelectSpace: (PhoneSpace) -> Unit,
    onOpenThread: (String) -> Unit,
    onDismiss: () -> Unit,
    onToggleAutoRotate: () -> Unit = {},
    onTogglePowerSaving: () -> Unit = {},
    onToggleAod: () -> Unit = {},
    onSelectGalaxyMode: (GalaxyMode) -> Unit = {},
    onToggleMusicPlay: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val unreadThreads = uiState.messageThreads.filter { it.unreadCount > 0 }
    val currentTrack = uiState.tracks.getOrElse(uiState.currentTrackIndex) { uiState.tracks.first() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC6050811))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(30.dp),
            color = Color(0xF5101522),
            tonalElevation = 10.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // One UI Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "${uiState.currentTimeText} • ${uiState.currentDateText}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "One UI 7 Galaxy • Mode ${uiState.activeGalaxyMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7CC4FF),
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onLockScreen,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Verrouiller", tint = Color.White)
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Paramètres", tint = Color.White)
                        }
                    }
                }

                // Espaces quick switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhoneSpace.entries.forEach { space ->
                        val selected = uiState.activeSpace == space
                        val icon = when (space) {
                            PhoneSpace.PERSONAL -> Icons.Rounded.Person
                            PhoneSpace.WORK -> Icons.Rounded.Work
                            PhoneSpace.PRIVATE -> Icons.Rounded.Shield
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    onSelectSpace(space)
                                    onDismiss()
                                },
                            color = if (selected) space.accentColor else Color.White.copy(alpha = 0.09f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFF151321) else Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = space.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color(0xFF151321) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // One UI Circular 3x3 Quick Settings Tiles
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            OneUiCircleTile(
                                icon = Icons.Rounded.Wifi,
                                label = "Wi-Fi",
                                sub = if (uiState.isWifiEnabled) "Studio-5G" else "Désactivé",
                                active = uiState.isWifiEnabled,
                                onClick = onToggleWifi,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.SignalCellularAlt,
                                label = "Données 5G",
                                sub = if (uiState.isMobileDataEnabled) "Actif" else "Désactivé",
                                active = uiState.isMobileDataEnabled,
                                onClick = onToggleMobileData,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.Bluetooth,
                                label = "Bluetooth",
                                sub = if (uiState.isBluetoothEnabled) "Activé" else "Désactivé",
                                active = uiState.isBluetoothEnabled,
                                onClick = onToggleBluetooth,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            OneUiCircleTile(
                                icon = Icons.Rounded.DarkMode,
                                label = "Mode sombre",
                                sub = if (uiState.isDarkTheme) "Activé" else "Clair",
                                active = uiState.isDarkTheme,
                                onClick = onToggleDarkTheme,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.FlashlightOn,
                                label = "Torche",
                                sub = if (uiState.isFlashlightOn) "Allumée" else "Éteinte",
                                active = uiState.isFlashlightOn,
                                onClick = onToggleFlashlight,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.DoNotDisturbOn,
                                label = "Ne pas dér.",
                                sub = if (uiState.isDoNotDisturb) "Silence" else "Désactivé",
                                active = uiState.isDoNotDisturb,
                                onClick = onToggleDnd,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            OneUiCircleTile(
                                icon = Icons.Rounded.ScreenRotation,
                                label = "Rotation",
                                sub = if (uiState.isAutoRotate) "Auto" else "Portrait",
                                active = uiState.isAutoRotate,
                                onClick = onToggleAutoRotate,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.BatterySaver,
                                label = "Éco. batt.",
                                sub = if (uiState.isPowerSaving) "Activée" else "Standard",
                                active = uiState.isPowerSaving,
                                onClick = onTogglePowerSaving,
                                modifier = Modifier.weight(1f),
                            )
                            OneUiCircleTile(
                                icon = Icons.Rounded.Visibility,
                                label = "Always On",
                                sub = if (uiState.isAodEnabled) "Activé" else "Off",
                                active = uiState.isAodEnabled,
                                onClick = onToggleAod,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // One UI Rounded Pill Brightness Slider
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.BrightnessHigh, contentDescription = "Luminosité", tint = Color(0xFF7CC4FF))
                        Slider(
                            value = uiState.brightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.2f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = ONE_UI_BLUE,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // One UI Media Output & Playback Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(currentTrack.accentColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Sortie média : Haut-parleur Galaxy",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color(0xFF7CC4FF),
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = onToggleMusicPlay,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = if (uiState.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (uiState.isMusicPlaying) "Pause" else "Lecture",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Suivant", tint = Color.White)
                        }
                    }
                }

                // Samsung Modes & Routines Strip
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Modes & Routines Galaxy",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GalaxyMode.entries) { mode ->
                            val selected = mode == uiState.activeGalaxyMode
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) mode.accentColor else Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectGalaxyMode(mode) }
                                    .testTag("quick_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // Notifications
                if (unreadThreads.isNotEmpty()) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    unreadThreads.take(2).forEach { thread ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenThread(thread.id) },
                            color = Color.White.copy(alpha = 0.09f),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(thread.avatarColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(thread.avatarInitials, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(thread.contactName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text(
                                        thread.messages.lastOrNull()?.text.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.signature_credit),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDE68A),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.ExpandLess, contentDescription = "Fermer", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiCircleTile(
    icon: ImageVector,
    label: String,
    sub: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) ONE_UI_BLUE else Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (active) Color(0xFF7CC4FF) else Color.White.copy(alpha = 0.58f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AndroidLockScreen(
    uiState: PhoneUiState,
    onUnlock: () -> Unit,
    onOpenCamera: () -> Unit = {},
    onOpenPhone: () -> Unit = {},
    onToggleMusicPlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var aodPreviewMode by remember { mutableStateOf(false) }
    val currentTrack = uiState.tracks.getOrElse(uiState.currentTrackIndex) { uiState.tracks.first() }
    val unreadCount = uiState.messageThreads.sumOf { it.unreadCount }
    val batteryStatusText = if (uiState.isCharging) {
        "Charge rapide • ${uiState.batteryLevel}%"
    } else {
        "Batterie ${uiState.batteryLevel}%"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -28f) {
                        onUnlock()
                    }
                }
            },
    ) {
        if (!aodPreviewMode) {
            AsyncDrawableImage(
                resId = R.drawable.img_phone_wallpaper_1796910324951,
                contentDescription = null,
                maxDimensionPx = 1080,
                placeholderColors = listOf(Color(0xFF1A1633), Color(0xFF151321), Color(0xFF0E0C17)),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (aodPreviewMode) {
                        Brush.verticalGradient(listOf(Color.Black, Color(0xFF03050B), Color.Black))
                    } else {
                        Brush.verticalGradient(listOf(Color(0x88070B16), Color(0x440A1020), Color(0xCC060912)))
                    },
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            if (uiState.isAodEnabled) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (aodPreviewMode) Color(0xFF0381FE) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { aodPreviewMode = !aodPreviewMode }
                        .testTag("lock_aod_toggle"),
                ) {
                    Text(
                        text = if (aodPreviewMode) "AOD actif" else "Mode AOD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (aodPreviewMode) 84.dp else 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (aodPreviewMode) 0.55f else 0.85f),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = uiState.currentTimeText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 72.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-2).sp,
                    ),
                    color = if (aodPreviewMode) Color(0xFF9ED0FF) else Color.White,
                )
                Text(
                    text = uiState.currentDateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = if (aodPreviewMode) 0.68f else 0.88f),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    ) {
                        Text(
                            text = batteryStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7CC4FF),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    if (unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x330381FE),
                            border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "$unreadCount msg",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.signature_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFDE68A),
                )

                Button(
                    onClick = onUnlock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lock_unlock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Déverrouiller OMISSI")
                }

                // One UI 7 Bottom Row: Phone Shortcut + Now Bar Pill + Camera Shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenPhone)
                            .testTag("lock_shortcut_phone"),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Ouvrir Téléphone",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lock_now_bar"),
                        shape = RoundedCornerShape(50),
                        color = Color(0xD8151E32),
                        border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.55f)),
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(currentTrack.accentColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentTrack.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (uiState.isMusicPlaying) "Now Bar • En lecture" else "Now Bar • ${uiState.batteryLevel}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF7CC4FF),
                                    maxLines = 1,
                                )
                            }
                            IconButton(
                                onClick = onToggleMusicPlay,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (uiState.isMusicPlaying) "Pause" else "Lecture",
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenCamera)
                            .testTag("lock_shortcut_camera"),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Ouvrir Caméra",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalStrengthBars(
    bars: Int,
    tint: Color,
) {
    Canvas(modifier = Modifier.size(width = 16.dp, height = 12.dp)) {
        val barWidth = size.width / 5.5f
        val gap = (size.width - barWidth * 4) / 3f
        for (i in 0 until 4) {
            val heightFraction = 0.35f + i * 0.21f
            val h = size.height * heightFraction
            val x = i * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                color = if (i < bars) tint else tint.copy(alpha = 0.3f),
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(1.5f, 1.5f),
            )
        }
    }
}

@Composable
private fun BatteryIndicator(
    level: Int,
    tint: Color,
) {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 12.dp)) {
        val bodyWidth = size.width - 3.dp.toPx()
        val bodyHeight = size.height - 2.dp.toPx()
        val topOffset = 1.dp.toPx()
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(0f, topOffset),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.3.dp.toPx()),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyWidth + 1.dp.toPx(), size.height * 0.3f),
            size = Size(2.dp.toPx(), size.height * 0.4f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
        )
        val fillPadding = 2.dp.toPx()
        val maxFillWidth = (bodyWidth - fillPadding * 2).coerceAtLeast(0f)
        val fillWidth = maxFillWidth * (level.coerceIn(0, 100) / 100f)
        val fillColor = if (level <= 20) Color(0xFFEF4444) else tint
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(fillPadding, topOffset + fillPadding),
            size = Size(fillWidth, (bodyHeight - fillPadding * 2).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
        )
    }
}

@Composable
fun AndroidSystemNavBar(
    isLightContent: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconColor = if (isLightContent) Color.White else MaterialTheme.colorScheme.onSurface
    val bgColor = if (isLightContent) Color(0xB8090C16) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    // Samsung Galaxy One UI 3-button layout: Recents (|||) | Home (squircle) | Back (<)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .navigationBarsPadding()
            .height(48.dp)
            .padding(horizontal = 32.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavBarButton(
            contentDescription = stringResource(R.string.nav_recents_cd),
            testTag = "system_nav_recents",
            onClick = onRecents,
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val strokeWidth = 2.dp.toPx()
                val top = size.height * 0.14f
                val bottom = size.height * 0.86f
                listOf(0.22f, 0.50f, 0.78f).forEach { xf ->
                    drawLine(
                        color = iconColor,
                        start = Offset(size.width * xf, top),
                        end = Offset(size.width * xf, bottom),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        NavBarButton(
            contentDescription = stringResource(R.string.nav_home_cd),
            testTag = "system_nav_home",
            onClick = onHome,
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                    cornerRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        NavBarButton(
            contentDescription = stringResource(R.string.nav_back_cd),
            testTag = "system_nav_back",
            onClick = onBack,
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.68f, size.height * 0.16f)
                    lineTo(size.width * 0.26f, size.height * 0.50f)
                    lineTo(size.width * 0.68f, size.height * 0.84f)
                }
                drawPath(
                    path = path,
                    color = iconColor,
                    style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun NavBarButton(
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(modifier = Modifier.width(56.dp))
        icon()
    }
}
