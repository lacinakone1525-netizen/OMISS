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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.math.roundToInt

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput

private val HOME_FAVORITE_APPS = listOf(
    PhoneAppId.ANTI_THEFT,
    PhoneAppId.SHOP,
    PhoneAppId.SITE_BUILDER,
    PhoneAppId.CAMERA,
    PhoneAppId.CLOUD,
    PhoneAppId.FILES,
    PhoneAppId.STORE,
    PhoneAppId.WEB_APP,
    PhoneAppId.SETTINGS,
)

private val WORK_SPACE_APPS = listOf(
    PhoneAppId.ANTI_THEFT,
    PhoneAppId.SHOP,
    PhoneAppId.SITE_BUILDER,
    PhoneAppId.CLOUD,
    PhoneAppId.FILES,
    PhoneAppId.CONTACTS,
    PhoneAppId.TASKS,
    PhoneAppId.WEB_APP,
    PhoneAppId.SETTINGS,
)

private val PRIVATE_SPACE_APPS = listOf(
    PhoneAppId.ANTI_THEFT,
    PhoneAppId.VAULT,
    PhoneAppId.GALLERY,
    PhoneAppId.NOTES,
    PhoneAppId.MESSAGES,
    PhoneAppId.FILES,
    PhoneAppId.SETTINGS,
)

private enum class DrawerCategory(val label: String) {
    ALL("Toutes"),
    SYSTEM("Système & Outils"),
    MEDIA_COMMS("Médias & Coms"),
    VIRTUAL("Play Store"),
}

private val SYSTEM_APP_IDS = setOf(
    PhoneAppId.ANTI_THEFT,
    PhoneAppId.SETTINGS,
    PhoneAppId.MEMORY,
    PhoneAppId.CLOUD,
    PhoneAppId.HARDWARE,
    PhoneAppId.FILES,
    PhoneAppId.STORE,
    PhoneAppId.CALCULATOR,
    PhoneAppId.CLOCK,
    PhoneAppId.CALENDAR,
    PhoneAppId.TASKS,
    PhoneAppId.NOTES,
    PhoneAppId.VAULT,
)

@Composable
fun LauncherHomeScreen(
    uiState: PhoneUiState,
    onAppClick: (PhoneAppId) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleMusicPlay: () -> Unit,
    onNextTrack: () -> Unit,
    onSelectSpace: (PhoneSpace) -> Unit,
    onToggleWorkProfilePaused: () -> Unit,
    onPrivateSpaceDigit: (String) -> Unit,
    onPrivateSpaceBackspace: () -> Unit,
    onPrivateSpaceClear: () -> Unit,
    onLockPrivateSpace: () -> Unit,
    onPrivateSpaceBiometricUnlock: () -> Unit = {},
    onVirtualAppClick: (VirtualInstalledApp) -> Unit = {},
    onOpenStore: () -> Unit = {},
    onOpenAppDrawer: () -> Unit = {},
    onCloseAppDrawer: () -> Unit = {},
    onOpenQuickSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val unreadMessages = uiState.messageThreads.sumOf { it.unreadCount }
    val dockApps = PhoneAppId.entries.filter { it.isDockApp }
    val currentTrack = uiState.tracks[uiState.currentTrackIndex]
    val totalAllAppsCount = PhoneAppId.entries.size + uiState.installedVirtualApps.size

    val activeSpaceApps = when (uiState.activeSpace) {
        PhoneSpace.PERSONAL -> HOME_FAVORITE_APPS
        PhoneSpace.WORK -> WORK_SPACE_APPS
        PhoneSpace.PRIVATE -> PRIVATE_SPACE_APPS
    }

    val filteredApps = if (uiState.searchQuery.isBlank()) {
        activeSpaceApps
    } else {
        val searchPool = if (uiState.activeSpace == PhoneSpace.PERSONAL) PhoneAppId.entries else activeSpaceApps
        searchPool.filter {
            it.title.contains(uiState.searchQuery.trim(), ignoreCase = true)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AsyncDrawableImage(
            resId = R.drawable.img_phone_wallpaper_1796910324951,
            contentDescription = stringResource(R.string.cd_phone_wallpaper),
            maxDimensionPx = 1080,
            placeholderColors = listOf(Color(0xFF1A1633), Color(0xFF151321), Color(0xFF0E0C17)),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        when (uiState.activeSpace) {
                            PhoneSpace.PERSONAL -> listOf(Color(0x550B0A14), Color(0x220B0A14), Color(0x880B0A14))
                            PhoneSpace.WORK -> listOf(Color(0x66061A2B), Color(0x330B1726), Color(0x9907101C))
                            PhoneSpace.PRIVATE -> listOf(Color(0x77071A14), Color(0x44081411), Color(0xAA060D0B))
                        },
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // At-a-Glance Clock & Weather Widget
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = uiState.currentTimeText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1).sp,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = uiState.currentDateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.clickable { onAppClick(PhoneAppId.WEATHER) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text("29°C", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Abidjan", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = uiState.activeGalaxyMode.accentColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, uiState.activeGalaxyMode.accentColor.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenQuickSettings)
                                .testTag("home_galaxy_mode_badge"),
                        ) {
                            Text(
                                text = "Mode ${uiState.activeGalaxyMode.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // One UI 7 Device Care (Maintenance Galaxy) Quick Health Pill
                val usedRamGb = uiState.ramUsedMb / 1024f
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0x660D1526),
                    border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onAppClick(PhoneAppId.MEMORY) }
                        .testTag("galaxy_device_care_pill"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "RAM ${String.format(java.util.Locale.FRANCE, "%.1f", usedRamGb)}/${uiState.ramTotalGb.toInt()} Go",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${uiState.batteryLevel}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFA7F3D0),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF0381FE),
                            ) {
                                Text(
                                    text = "Maintenance",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Espaces Switcher Bar (Personnel / Travail / Privé)
                SpacesSwitcherBar(
                    activeSpace = uiState.activeSpace,
                    isPrivateUnlocked = uiState.isPrivateSpaceUnlocked,
                    onSelectSpace = onSelectSpace,
                )

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = uiState.activeSpace,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    },
                    label = "launcher_space_content",
                ) { currentSpace ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        when (currentSpace) {
                            PhoneSpace.PERSONAL -> {
                                if (uiState.searchQuery.isEmpty()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onAppClick(PhoneAppId.MUSIC) },
                                        shape = RoundedCornerShape(22.dp),
                                        color = Color(0x66151321),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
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
                                                    text = currentTrack.artist,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.72f),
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
                                                Icon(
                                                    imageVector = Icons.Rounded.SkipNext,
                                                    contentDescription = "Suivant",
                                                    tint = Color.White,
                                                )
                                            }
                                        }
                                    }
                                }

                                LauncherAppGrid(
                                    apps = filteredApps,
                                    unreadMessages = unreadMessages,
                                    showWorkBadge = false,
                                    showPrivateBadge = false,
                                    onAppClick = onAppClick,
                                )

                                val filteredVirtualApps = if (uiState.searchQuery.isBlank()) {
                                    uiState.installedVirtualApps
                                } else {
                                    uiState.installedVirtualApps.filter {
                                        it.name.contains(uiState.searchQuery.trim(), ignoreCase = true) ||
                                            it.category.contains(uiState.searchQuery.trim(), ignoreCase = true)
                                    }
                                }
                                if (filteredVirtualApps.isNotEmpty() || uiState.searchQuery.isBlank()) {
                                    InstalledVirtualAppsSection(
                                        apps = filteredVirtualApps,
                                        onVirtualAppClick = onVirtualAppClick,
                                        onOpenStore = onOpenStore,
                                    )
                                }
                            }

                            PhoneSpace.WORK -> {
                                val pendingTasks = uiState.tasks.count { !it.done }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color(0x880B253A),
                                    border = BorderStroke(1.dp, Color(0x6638BDF8)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF0284C7)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Work, contentDescription = null, tint = Color.White)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (uiState.isWorkProfilePaused) "Espace Travail en pause" else "Espace Travail • Profil Pro",
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "$pendingTasks tâches actives • ${uiState.files.size} documents",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFBAE6FD),
                                            )
                                        }
                                        Switch(
                                            checked = !uiState.isWorkProfilePaused,
                                            onCheckedChange = { onToggleWorkProfilePaused() },
                                            modifier = Modifier.testTag("work_profile_switch"),
                                        )
                                    }
                                }

                                if (uiState.isWorkProfilePaused) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color(0x77151321),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Work,
                                                contentDescription = null,
                                                tint = Color(0xFF7DD3FC),
                                                modifier = Modifier.size(34.dp),
                                            )
                                            Text(
                                                text = "Applications professionnelles en pause",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = "Les notifications et données professionnelles sont suspendues pour préserver votre tranquillité.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.72f),
                                                textAlign = TextAlign.Center,
                                            )
                                            Button(
                                                onClick = onToggleWorkProfilePaused,
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Text("Réactiver l'espace Travail")
                                            }
                                        }
                                    }
                                } else {
                                    LauncherAppGrid(
                                        apps = filteredApps,
                                        unreadMessages = unreadMessages,
                                        showWorkBadge = true,
                                        showPrivateBadge = false,
                                        onAppClick = onAppClick,
                                    )
                                }
                            }

                            PhoneSpace.PRIVATE -> {
                                if (!uiState.isPrivateSpaceUnlocked) {
                                    PrivateSpaceLockCard(
                                        enteredLength = uiState.privateSpaceEnteredPin.length,
                                        isPinConfigured = uiState.isPinConfigured,
                                        setupPinConfirming = uiState.setupPinConfirming,
                                        isBiometricReady = uiState.physicalTelemetry.isBiometricReady,
                                        errorMessage = uiState.privateSpaceError,
                                        shakeTick = uiState.privateSpaceShakeTick,
                                        onDigitPress = onPrivateSpaceDigit,
                                        onBackspace = onPrivateSpaceBackspace,
                                        onClear = onPrivateSpaceClear,
                                        onBiometricUnlock = onPrivateSpaceBiometricUnlock,
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(22.dp),
                                        color = Color(0x88062C22),
                                        border = BorderStroke(1.dp, Color(0x6610B981)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF059669)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Espace Privé déverrouillé",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                                    color = Color.White,
                                                )
                                                Text(
                                                    text = "${uiState.vaultSecrets.size} secrets protégés • Profil isolé",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFA7F3D0),
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = onLockPrivateSpace,
                                                modifier = Modifier.testTag("private_space_lock_button"),
                                            ) {
                                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text("Verrouiller")
                                            }
                                        }
                                    }

                                    LauncherAppGrid(
                                        apps = filteredApps,
                                        unreadMessages = unreadMessages,
                                        showWorkBadge = false,
                                        showPrivateBadge = true,
                                        onAppClick = onAppClick,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Galaxy Finder Search Pill (bottom one-handed placement like One UI 7)
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xFF7CC4FF),
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = "Finder • ${stringResource(R.string.search_placeholder)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color(0xFF0381FE)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("launcher_search_input"),
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Effacer",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { onAppClick(PhoneAppId.CAMERA) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("finder_camera_shortcut"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Ouvrir Caméra",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // App Drawer Handle (tap or swipe up to open Galaxy Écran Applis)
            if (uiState.activeSpace == PhoneSpace.PERSONAL) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -18f) onOpenAppDrawer()
                            }
                        }
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAppDrawer)
                        .testTag("open_app_drawer_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = Color(0xFF7CC4FF),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Écran Applis ($totalAllAppsCount)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Ouvrir le tiroir d'applications",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Signature Badge: Conçu par KONE LACINA
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0x66151321),
                border = BorderStroke(1.dp, Color(0x77F59E0B)),
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .testTag("signature_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.signature_credit),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = Color.White,
                    )
                }
            }

            // Frosted Glass Dock (Swipe up from Dock also opens App Drawer)
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -20f) onOpenAppDrawer()
                        }
                    },
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockApps.forEach { app ->
                        InteractiveAppIcon(
                            appId = app,
                            badgeCount = if (app == PhoneAppId.MESSAGES) unreadMessages else 0,
                            showLabel = true,
                            iconSize = 54.dp,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Slide-up All Apps Drawer (Tiroir d'applications)
        AnimatedVisibility(
            visible = uiState.isAppDrawerOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
        ) {
            AppDrawerOverlay(
                uiState = uiState,
                unreadMessages = unreadMessages,
                onAppClick = onAppClick,
                onVirtualAppClick = onVirtualAppClick,
                onOpenStore = onOpenStore,
                onDismiss = onCloseAppDrawer,
            )
        }
    }
}

@Composable
private fun AppDrawerOverlay(
    uiState: PhoneUiState,
    unreadMessages: Int,
    onAppClick: (PhoneAppId) -> Unit,
    onVirtualAppClick: (VirtualInstalledApp) -> Unit,
    onOpenStore: () -> Unit,
    onDismiss: () -> Unit,
) {
    var drawerQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DrawerCategory.ALL) }

    val matchingNativeApps = remember(drawerQuery, selectedCategory) {
        val base = when (selectedCategory) {
            DrawerCategory.ALL -> PhoneAppId.entries
            DrawerCategory.SYSTEM -> PhoneAppId.entries.filter { it in SYSTEM_APP_IDS }
            DrawerCategory.MEDIA_COMMS -> PhoneAppId.entries.filter { it !in SYSTEM_APP_IDS }
            DrawerCategory.VIRTUAL -> emptyList()
        }
        val clean = drawerQuery.trim()
        if (clean.isEmpty()) base else base.filter { it.title.contains(clean, ignoreCase = true) }
    }

    val matchingVirtualApps = remember(drawerQuery, selectedCategory, uiState.installedVirtualApps) {
        if (selectedCategory == DrawerCategory.SYSTEM) {
            emptyList()
        } else {
            val clean = drawerQuery.trim()
            if (clean.isEmpty()) {
                uiState.installedVirtualApps
            } else {
                uiState.installedVirtualApps.filter {
                    it.name.contains(clean, ignoreCase = true) ||
                        it.category.contains(clean, ignoreCase = true)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF5100F1E), Color(0xFA14182B), Color(0xFC0A0D16)),
                ),
            )
            .testTag("app_drawer_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Drag/Close Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount > 20f) onDismiss()
                        }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color(0xFF0381FE))
                    Text(
                        text = "Écran Applis • Galaxy",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_app_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Fermer le tiroir",
                        tint = Color.White,
                    )
                }
            }

            // Drawer Search Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (drawerQuery.isEmpty()) {
                            Text(
                                text = "Rechercher dans toutes les applications…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = drawerQuery,
                            onValueChange = { drawerQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color(0xFFFBBF24)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_drawer_search_input"),
                        )
                    }
                    if (drawerQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Effacer",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { drawerQuery = "" },
                        )
                    }
                }
            }

            // Category Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DrawerCategory.entries) { cat ->
                    val selected = cat == selectedCategory
                    val label = if (cat == DrawerCategory.VIRTUAL) {
                        "${cat.label} (${uiState.installedVirtualApps.size})"
                    } else cat.label
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) Color(0xFF0381FE) else Color.White.copy(alpha = 0.11f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategory = cat },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Scrollable All Apps Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (matchingNativeApps.isNotEmpty()) {
                    Text(
                        text = "Applications OMISSI (${matchingNativeApps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    LauncherAppGrid(
                        apps = matchingNativeApps,
                        unreadMessages = unreadMessages,
                        showWorkBadge = false,
                        showPrivateBadge = false,
                        onAppClick = onAppClick,
                    )
                }

                if (matchingVirtualApps.isNotEmpty()) {
                    Text(
                        text = "Applications installées (${matchingVirtualApps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF34D399),
                    )
                    val vRows = matchingVirtualApps.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        vRows.forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowApps.forEach { vApp ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onVirtualAppClick(vApp) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(vApp.accentColorArgb))
                                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = vApp.iconLetter,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White,
                                            )
                                        }
                                        Text(
                                            text = vApp.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                                repeat(4 - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (matchingNativeApps.isEmpty() && matchingVirtualApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Aucune application trouvée.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        FilledTonalButton(onClick = onOpenStore) {
                            Text("Rechercher sur Play Store")
                        }
                    }
                }
            }

            Button(
                onClick = onOpenStore,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF061B12)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
            ) {
                Text("Télécharger d'autres applications (Play Store)")
            }
        }
    }
}

@Composable
private fun SpacesSwitcherBar(
    activeSpace: PhoneSpace,
    isPrivateUnlocked: Boolean,
    onSelectSpace: (PhoneSpace) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0x7712101D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PhoneSpace.entries.forEach { space ->
                val selected = space == activeSpace
                val icon = when (space) {
                    PhoneSpace.PERSONAL -> Icons.Rounded.Person
                    PhoneSpace.WORK -> Icons.Rounded.Work
                    PhoneSpace.PRIVATE -> if (isPrivateUnlocked) Icons.Rounded.Shield else Icons.Rounded.Lock
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(17.dp))
                        .clickable { onSelectSpace(space) }
                        .testTag("space_tab_${space.name.lowercase()}"),
                    shape = RoundedCornerShape(17.dp),
                    color = if (selected) space.accentColor else Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF151321) else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = space.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) Color(0xFF151321) else Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherAppGrid(
    apps: List<PhoneAppId>,
    unreadMessages: Int,
    showWorkBadge: Boolean,
    showPrivateBadge: Boolean,
    onAppClick: (PhoneAppId) -> Unit,
) {
    val rows = apps.chunked(4)
    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        rows.forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowApps.forEach { app ->
                    InteractiveAppIcon(
                        appId = app,
                        badgeCount = if (app == PhoneAppId.MESSAGES) unreadMessages else 0,
                        showWorkBadge = showWorkBadge,
                        showPrivateBadge = showPrivateBadge,
                        onClick = { onAppClick(app) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun InstalledVirtualAppsSection(
    apps: List<VirtualInstalledApp>,
    onVirtualAppClick: (VirtualInstalledApp) -> Unit,
    onOpenStore: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0x5512101D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (apps.isEmpty()) "Apps Virtuelles OMISSI" else "Apps installées (${apps.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
                Text(
                    text = "+ Play Store →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF34D399),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenStore)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("launcher_open_store_link"),
                )
            }

            if (apps.isEmpty()) {
                Text(
                    text = "Installez WhatsApp Web, TikTok, YouTube, Gmail ou n'importe quel portail dans votre espace virtuel indépendant.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.74f),
                    modifier = Modifier.clickable(onClick = onOpenStore),
                )
            } else {
                val rows = apps.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowApps.forEach { app ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onVirtualAppClick(app) }
                                        .testTag("virtual_app_icon_${app.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(app.accentColorArgb))
                                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = app.iconLetter,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                        )
                                    }
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            repeat(4 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateSpaceLockCard(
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTick) {
        if (shakeTick > 0) {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(40))
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("private_space_lock_card"),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xAA0B1714),
        border = BorderStroke(1.dp, Color(0x5510B981)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x2610B981),
                border = BorderStroke(1.dp, Color(0xFF10B981)),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                    )
                }
            }

            Text(
                text = when {
                    !isPinConfigured && setupPinConfirming -> "Confirmez votre code PIN"
                    !isPinConfigured -> "Choisissez votre code PIN"
                    else -> "Espace Privé verrouillé"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                text = when {
                    !isPinConfigured && setupPinConfirming -> "Saisissez à nouveau vos 4 chiffres"
                    !isPinConfigured -> "Créez votre code personnel à 4 chiffres"
                    else -> "Entrez votre code PIN personnel"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA7F3D0),
            )

            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                repeat(4) { index ->
                    val filled = index < enteredLength
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "private_dot_$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorMessage != null -> Color(0xFFEF4444)
                                    filled -> Color(0xFF10B981)
                                    else -> Color.Transparent
                                },
                            )
                            .border(
                                width = 1.8.dp,
                                color = when {
                                    errorMessage != null -> Color(0xFFEF4444)
                                    filled -> Color(0xFF10B981)
                                    else -> Color.White.copy(alpha = 0.5f)
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFCA5A5),
                    textAlign = TextAlign.Center,
                )
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("Effacer", "0", "⌫"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { key ->
                            Surface(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        when (key) {
                                            "Effacer" -> onClear()
                                            "⌫" -> onBackspace()
                                            else -> onDigitPress(key)
                                        }
                                    }
                                    .testTag("private_pin_key_$key"),
                                shape = CircleShape,
                                color = if (key in listOf("Effacer", "⌫")) Color.Transparent else Color.White.copy(alpha = 0.12f),
                                border = if (key in listOf("Effacer", "⌫")) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Supprimer",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = if (key == "Effacer") {
                                                MaterialTheme.typography.labelSmall
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isBiometricReady && isPinConfigured) {
                TextButton(
                    onClick = {
                        com.example.device.authenticateWithDeviceBiometrics(
                            context = context,
                            title = "Espace Privé OMISSI",
                            subtitle = "Déverrouiller avec votre empreinte",
                            onSuccess = onBiometricUnlock,
                            onFailure = {},
                        )
                    },
                    modifier = Modifier.testTag("private_space_biometric_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Déverrouiller par empreinte", color = Color(0xFFA7F3D0))
                }
            }
        }
    }
}

@Composable
fun RecentsOverlay(
    recentApps: List<PhoneAppId>,
    ramUsedMb: Int,
    ramTotalGb: Float,
    onSelectApp: (PhoneAppId) -> Unit,
    onCloseApp: (PhoneAppId) -> Unit,
    onClearAll: () -> Unit,
    onOptimizeMemory: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSplitWithApp: (PhoneAppId) -> Unit = onSelectApp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC0D0B18))
            .clickable(onClick = onDismiss)
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.recents_title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )

            Spacer(modifier = Modifier.height(6.dp))

            val ramGb = ramUsedMb / 1024f
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0x3310B981),
                border = BorderStroke(1.dp, Color(0x6610B981)),
            ) {
                Text(
                    text = "Mémoire vive : ${String.format(java.util.Locale.FRANCE, "%.1f", ramGb)} / ${ramTotalGb.toInt()} Go RAM",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA7F3D0),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (recentApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.recents_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(recentApps, key = { it.name }) { app ->
                        Surface(
                            modifier = Modifier
                                .size(width = 216.dp, height = 310.dp)
                                .clickable { onSelectApp(app) },
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp,
                            shadowElevation = 12.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        AppIconArtwork(appId = app, size = 32.dp)
                                        Text(
                                            text = app.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onCloseApp(app) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Fermer ${app.title}")
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIconArtwork(appId = app, size = 72.dp)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onSelectApp(app) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Ouvrir")
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenSplitWithApp(app) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Splitscreen,
                                            contentDescription = "Écran scindé",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onOptimizeMemory,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x3310B981),
                            contentColor = Color(0xFFA7F3D0),
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Libérer RAM")
                    }
                    Button(
                        onClick = onClearAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0381FE),
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(text = stringResource(R.string.recents_clear_all))
                    }
                }
            }
        }
    }
}
