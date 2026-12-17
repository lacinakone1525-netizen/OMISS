package com.example.ui.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.antitheft.AntiTheftAlarmEffect
import com.example.update.AppUpdateStatus

@Composable
fun PhoneRootScreen(
    uiState: PhoneUiState,
    viewModel: PhoneViewModel,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val unreadMessages = uiState.messageThreads.sumOf { it.unreadCount }
    var pendingShareVoiceFile by remember { mutableStateOf<FileEntry?>(null) }
    var isEdgePanelOpen by remember { mutableStateOf(false) }
    val isLauncherLightContent = uiState.activeApp == null ||
        uiState.activeApp == PhoneAppId.VAULT ||
        uiState.activeApp == PhoneAppId.CALCULATOR ||
        uiState.activeApp == PhoneAppId.CAMERA ||
        uiState.activeApp == PhoneAppId.MUSIC ||
        uiState.activeApp == PhoneAppId.WEATHER ||
        (uiState.activeApp == PhoneAppId.GALLERY && uiState.selectedPhotoId != null) ||
        (uiState.activeApp == PhoneAppId.PHONE && uiState.activeCallNumber != null) ||
        uiState.showRecents ||
        uiState.isQuickSettingsOpen ||
        uiState.isDarkTheme

    BackHandler(
        enabled = isEdgePanelOpen ||
            uiState.splitScreenSecondaryApp != null ||
            uiState.activeApp != null ||
            uiState.showRecents ||
            uiState.isQuickSettingsOpen ||
            uiState.isAppDrawerOpen,
    ) {
        when {
            isEdgePanelOpen -> isEdgePanelOpen = false
            uiState.splitScreenSecondaryApp != null -> viewModel.closeSplitScreen()
            else -> viewModel.handleSystemBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AndroidStatusBar(
                timeText = uiState.currentTimeText,
                batteryLevel = uiState.batteryLevel,
                isWifiEnabled = uiState.isWifiEnabled,
                isMobileDataEnabled = uiState.isMobileDataEnabled,
                isDoNotDisturb = uiState.isDoNotDisturb,
                signalBars = uiState.signalBars,
                isLightContent = isLauncherLightContent,
                unreadCount = unreadMessages,
                activeSpace = uiState.activeSpace,
                onOpenQuickSettings = {
                    isEdgePanelOpen = false
                    viewModel.toggleQuickSettings()
                },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val secondarySplitApp = uiState.splitScreenSecondaryApp
                val primaryApp = uiState.activeApp

                if (primaryApp != null && secondarySplitApp != null) {
                    // Samsung One UI Multi-Window (Écran scindé)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            PhoneAppPane(
                                appId = primaryApp,
                                uiState = uiState,
                                viewModel = viewModel,
                                onSignOut = onSignOut,
                                onShareVoiceNote = { pendingShareVoiceFile = it },
                            )
                        }

                        Surface(
                            color = Color(0xFF0E1525),
                            border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("galaxy_split_divider"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${primaryApp.title} • ${secondarySplitApp.title}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF7CC4FF),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = viewModel::swapSplitScreen,
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.SwapVert, contentDescription = "Permuter", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = viewModel::closeSplitScreen,
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Plein écran", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = viewModel::goHome,
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Fermer l'écran scindé", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            PhoneAppPane(
                                appId = secondarySplitApp,
                                uiState = uiState,
                                viewModel = viewModel,
                                onSignOut = onSignOut,
                                onShareVoiceNote = { pendingShareVoiceFile = it },
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = primaryApp,
                        transitionSpec = {
                            if (targetState != null) {
                                (scaleIn(
                                    initialScale = 0.84f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                ) + fadeIn(tween(240))) togetherWith
                                    (scaleOut(targetScale = 0.94f, animationSpec = tween(180)) + fadeOut(tween(180)))
                            } else {
                                (scaleIn(initialScale = 1.04f, animationSpec = tween(220)) + fadeIn(tween(220))) togetherWith
                                    (scaleOut(targetScale = 0.86f, animationSpec = tween(200)) + fadeOut(tween(180)))
                            }
                        },
                        label = "phone_app_launch_transition",
                    ) { activeApp ->
                        if (activeApp == null) {
                            LauncherHomeScreen(
                                uiState = uiState,
                                onAppClick = viewModel::openApp,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onToggleMusicPlay = viewModel::toggleMusicPlay,
                                onNextTrack = viewModel::nextTrack,
                                onSelectSpace = viewModel::selectSpace,
                                onToggleWorkProfilePaused = viewModel::toggleWorkProfilePaused,
                                onPrivateSpaceDigit = viewModel::enterPrivateSpaceDigit,
                                onPrivateSpaceBackspace = viewModel::backspacePrivateSpacePin,
                                onPrivateSpaceClear = viewModel::clearPrivateSpacePin,
                                onLockPrivateSpace = viewModel::lockPrivateSpace,
                                onPrivateSpaceBiometricUnlock = viewModel::unlockPrivateSpaceWithBiometrics,
                                onVirtualAppClick = viewModel::openVirtualApp,
                                onOpenStore = { viewModel.openApp(PhoneAppId.STORE) },
                                onOpenAppDrawer = viewModel::openAppDrawer,
                                onCloseAppDrawer = viewModel::closeAppDrawer,
                                onOpenQuickSettings = viewModel::toggleQuickSettings,
                            )
                        } else {
                            PhoneAppPane(
                                appId = activeApp,
                                uiState = uiState,
                                viewModel = viewModel,
                                onSignOut = onSignOut,
                                onShareVoiceNote = { pendingShareVoiceFile = it },
                            )
                        }
                    }
                }

                val shareVoiceFile = pendingShareVoiceFile
                if (shareVoiceFile != null) {
                    VirtualShareDialog(
                        file = shareVoiceFile,
                        uiState = uiState,
                        onDismiss = { pendingShareVoiceFile = null },
                        onShareToThread = { threadId, file, note -> viewModel.shareVirtualFileToThread(threadId, file, note) },
                        onShareToNewRecipient = { name, phone, file, note ->
                            val tid = viewModel.openNewChatThread(name, phone)
                            if (tid != null) viewModel.shareVirtualFileToThread(tid, file, note)
                        },
                        onShareToVault = viewModel::shareVirtualFileToVault,
                        onCreateCloudCode = viewModel::createCloudShareCode,
                        onOpenCloudExtensions = { viewModel.openApp(PhoneAppId.MEMORY) },
                        onClearShareCode = viewModel::clearLastShareCode,
                    )
                }

                val updateAvailable = uiState.appUpdateStatus as? AppUpdateStatus.UpdateAvailable
                if (updateAvailable != null && !uiState.updateBannerDismissed && uiState.activeApp == null) {
                    val context = LocalContext.current
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xEE181A2C),
                        border = BorderStroke(1.dp, Color(0x99F59E0B)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Mise à jour OMISSI ${updateAvailable.info.versionName} (sans désinstaller)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateAvailable.info.apkUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: ActivityNotFoundException) {
                                        Toast.makeText(context, "Aucun navigateur disponible", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("home_update_banner_button"),
                            ) {
                                Text("Mettre à jour", color = Color(0xFFFBBF24))
                            }
                            IconButton(
                                onClick = viewModel::dismissUpdateBanner,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Fermer",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.showRecents,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
                    exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
                ) {
                    RecentsOverlay(
                        recentApps = uiState.recentApps,
                        ramUsedMb = uiState.ramUsedMb,
                        ramTotalGb = uiState.ramTotalGb,
                        onSelectApp = viewModel::openApp,
                        onOpenSplitWithApp = { app ->
                            val fallbackPartner = uiState.recentApps.firstOrNull { it != app }
                                ?: if (app == PhoneAppId.NOTES) PhoneAppId.CALCULATOR else PhoneAppId.NOTES
                            viewModel.openSplitScreen(app, fallbackPartner)
                        },
                        onCloseApp = viewModel::closeRecentApp,
                        onClearAll = viewModel::clearAllRecents,
                        onOptimizeMemory = viewModel::optimizeMemory,
                        onDismiss = { viewModel.toggleRecents() },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.isQuickSettingsOpen,
                    enter = slideInVertically { -it } + fadeIn(tween(180)),
                    exit = slideOutVertically { -it } + fadeOut(tween(160)),
                ) {
                    QuickSettingsShade(
                        uiState = uiState,
                        onToggleWifi = viewModel::toggleWifi,
                        onToggleMobileData = viewModel::toggleMobileData,
                        onToggleBluetooth = viewModel::toggleBluetooth,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onToggleDnd = viewModel::toggleDoNotDisturb,
                        onBrightnessChange = viewModel::setBrightness,
                        onOpenSettings = { viewModel.openApp(PhoneAppId.SETTINGS) },
                        onLockScreen = viewModel::lockScreen,
                        onSelectSpace = viewModel::selectSpace,
                        onOpenThread = viewModel::openThread,
                        onDismiss = viewModel::closeQuickSettings,
                        onToggleAutoRotate = viewModel::toggleAutoRotate,
                        onTogglePowerSaving = viewModel::togglePowerSaving,
                        onToggleAod = viewModel::toggleAod,
                        onSelectGalaxyMode = viewModel::setGalaxyMode,
                        onToggleMusicPlay = viewModel::toggleMusicPlay,
                        onNextTrack = viewModel::nextTrack,
                    )
                }

                if (!uiState.isScreenLocked &&
                    !uiState.isQuickSettingsOpen &&
                    !uiState.showRecents &&
                    !uiState.isAppDrawerOpen &&
                    !isEdgePanelOpen
                ) {
                    GalaxyEdgeHandle(
                        onOpenEdgePanel = { isEdgePanelOpen = true },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isEdgePanelOpen && !uiState.isScreenLocked && !uiState.isQuickSettingsOpen && !uiState.showRecents,
                    enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(180)),
                    exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(150)),
                ) {
                    GalaxyEdgePanelOverlay(
                        uiState = uiState,
                        onOpenApp = viewModel::openApp,
                        onOpenSplitScreen = viewModel::openSplitScreen,
                        onCallContact = { contact -> viewModel.startCall(contact.phone, contact.name) },
                        onMessageContact = viewModel::openChatWithContact,
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onTogglePowerSaving = viewModel::togglePowerSaving,
                        onToggleAutoRotate = viewModel::toggleAutoRotate,
                        onToggleAod = viewModel::toggleAod,
                        onOptimizeMemory = viewModel::optimizeMemory,
                        onLockScreen = viewModel::lockScreen,
                        onDismiss = { isEdgePanelOpen = false },
                    )
                }
            }

            AndroidSystemNavBar(
                isLightContent = isLauncherLightContent,
                onBack = {
                    when {
                        isEdgePanelOpen -> isEdgePanelOpen = false
                        uiState.splitScreenSecondaryApp != null -> viewModel.closeSplitScreen()
                        else -> viewModel.handleSystemBack()
                    }
                },
                onHome = {
                    isEdgePanelOpen = false
                    viewModel.goHome()
                },
                onRecents = {
                    isEdgePanelOpen = false
                    viewModel.toggleRecents()
                },
            )
        }

        AnimatedVisibility(
            visible = uiState.isScreenLocked,
            enter = fadeIn(tween(220)),
            exit = slideOutVertically { -it / 3 } + fadeOut(tween(240)),
        ) {
            AndroidLockScreen(
                uiState = uiState,
                onUnlock = viewModel::unlockScreen,
                onOpenCamera = {
                    viewModel.unlockScreen()
                    viewModel.openApp(PhoneAppId.CAMERA)
                },
                onOpenPhone = {
                    viewModel.unlockScreen()
                    viewModel.openApp(PhoneAppId.PHONE)
                },
                onToggleMusicPlay = viewModel::toggleMusicPlay,
            )
        }

        AntiTheftAlarmEffect(active = uiState.isLocalAntiTheftAlarmActive)

        if (uiState.isLocalAntiTheftAlarmActive && !uiState.isLocalLostModeActive) {
            RemoteAntiTheftAlarmBanner(
                onStopAlarm = viewModel::stopLocalAntiTheftAlarm,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp),
            )
        }

        AnimatedVisibility(
            visible = uiState.isLocalLostModeActive,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
        ) {
            LostModeFullScreenOverlay(
                deviceName = uiState.currentAntiTheftDeviceName,
                lostMessage = uiState.currentAntiTheftLostMessage,
                emergencyPhone = uiState.currentAntiTheftEmergencyPhone,
                isPinConfigured = uiState.isPinConfigured,
                expectedPin = uiState.vaultPin,
                isAlarmActive = uiState.isLocalAntiTheftAlarmActive,
                onCallOwner = viewModel::dialEmergencyContact,
                onStopAlarm = viewModel::stopLocalAntiTheftAlarm,
                onUnlockSuccess = viewModel::unlockLocalLostMode,
            )
        }

        val dimAlpha = ((1f - uiState.brightness) * 0.55f).coerceIn(0f, 0.45f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha)),
            )
        }
    }
}
