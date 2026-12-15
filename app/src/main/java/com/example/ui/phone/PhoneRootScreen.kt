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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import com.example.ui.web.WebAppScreen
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
            uiState.activeApp != null ||
            uiState.showRecents ||
            uiState.isQuickSettingsOpen ||
            uiState.isAppDrawerOpen,
    ) {
        if (isEdgePanelOpen) {
            isEdgePanelOpen = false
        } else {
            viewModel.handleSystemBack()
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
                AnimatedContent(
                    targetState = uiState.activeApp,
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
                    when (activeApp) {
                        null -> LauncherHomeScreen(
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
                        )

                        PhoneAppId.VAULT -> AppVaultScreen(
                            uiState = uiState,
                            onDigitPress = viewModel::enterVaultDigit,
                            onBackspace = viewModel::backspaceVaultPin,
                            onClear = viewModel::clearVaultPin,
                            onLock = viewModel::lockVault,
                            onUpdatePin = viewModel::updateVaultPin,
                            onAddSecret = viewModel::addVaultSecret,
                            onBiometricUnlock = viewModel::unlockVaultWithBiometrics,
                        )

                        PhoneAppId.MESSAGES -> MessagesAppScreen(
                            uiState = uiState,
                            onOpenThread = viewModel::openThread,
                            onCloseThread = viewModel::closeThread,
                            onSendMessage = viewModel::sendMessage,
                            onNewChat = { name, phone -> viewModel.openNewChatThread(name, phone) },
                            onAttachVirtualFile = { threadId, file -> viewModel.shareVirtualFileToThread(threadId, file) },
                            onOpenAttachment = viewModel::openAttachmentInOmissi,
                            onImportPhysicalUris = viewModel::importPhysicalUris,
                            onReceiveCloudCode = viewModel::receiveCloudShareCode,
                            onDismissStatus = viewModel::dismissVirtualStatusMessage,
                        )

                        PhoneAppId.PHONE -> PhoneAppScreen(
                            uiState = uiState,
                            onAppendDigit = viewModel::appendDialDigit,
                            onBackspace = viewModel::backspaceDialDigit,
                            onStartCall = viewModel::startCall,
                            onEndCall = viewModel::endCall,
                            onSetDialNumber = viewModel::setDialNumber,
                        )

                        PhoneAppId.GALLERY -> GalleryAppScreen(
                            uiState = uiState,
                            onOpenPhoto = viewModel::openPhoto,
                            onClosePhoto = viewModel::closePhoto,
                            onImportPhotos = viewModel::importPhysicalUris,
                            onDeletePhoto = viewModel::deleteFile,
                            onExportPhoto = viewModel::exportVirtualFile,
                            onShareToThread = { threadId, file, note -> viewModel.shareVirtualFileToThread(threadId, file, note) },
                            onShareToNewRecipient = { name, phone, file, note ->
                                val tid = viewModel.openNewChatThread(name, phone)
                                if (tid != null) viewModel.shareVirtualFileToThread(tid, file, note)
                            },
                            onShareToVault = viewModel::shareVirtualFileToVault,
                            onCreateCloudShareCode = viewModel::createCloudShareCode,
                            onClearShareCode = viewModel::clearLastShareCode,
                            onOpenCloudExtensions = { viewModel.openApp(PhoneAppId.MEMORY) },
                        )

                        PhoneAppId.CAMERA -> CameraAppScreen(
                            latestPhoto = uiState.galleryPhotos.firstOrNull(),
                            onCreatePhotoFile = viewModel::createPhotoOutputFile,
                            onPhotoCaptured = viewModel::registerCapturedPhotoFile,
                            onFallbackCapture = viewModel::capturePhoto,
                            onImportFromPhone = viewModel::importPhysicalUris,
                            onOpenGallery = { viewModel.openApp(PhoneAppId.GALLERY) },
                        )

                        PhoneAppId.RECORDER -> VoiceStudioScreen(
                            uiState = uiState,
                            onCreateAudioFile = viewModel::createAudioOutputFile,
                            onSaveAudioRecording = viewModel::registerAudioRecording,
                            onDeleteVoiceNote = viewModel::deleteFile,
                            onExportVoiceNote = viewModel::exportVirtualFile,
                            onSaveDictationAsNote = viewModel::addNote,
                            onShareVoiceNoteInOmissi = { note ->
                                pendingShareVoiceFile = uiState.files.find { it.id == note.id } ?: FileEntry(
                                    id = note.id,
                                    name = "${note.title}.m4a",
                                    category = "Audio",
                                    sizeLabel = note.sizeLabel,
                                    dateLabel = note.dateLabel,
                                    localPath = note.localPath,
                                    mimeType = "audio/mp4",
                                    durationSec = note.durationSec,
                                    isVirtualDeviceFile = true,
                                )
                            },
                        )

                        PhoneAppId.MUSIC -> MusicAppScreen(
                            uiState = uiState,
                            onTogglePlay = viewModel::toggleMusicPlay,
                            onNext = viewModel::nextTrack,
                            onPrev = viewModel::prevTrack,
                            onSeek = viewModel::seekMusic,
                        )

                        PhoneAppId.WEATHER -> WeatherAppScreen()

                        PhoneAppId.FILES -> FilesAppScreen(
                            uiState = uiState,
                            onCleanCache = viewModel::cleanStorageCache,
                            onDeleteFile = viewModel::deleteFile,
                            onAddFile = viewModel::addFile,
                            onImportPhysicalUris = viewModel::importPhysicalUris,
                            onExportFile = viewModel::exportVirtualFile,
                            onDismissStatus = viewModel::dismissVirtualStatusMessage,
                            onOpenCamera = { viewModel.openApp(PhoneAppId.CAMERA) },
                            onOpenRecorder = { viewModel.openApp(PhoneAppId.RECORDER) },
                            onOpenCloudExtensions = { viewModel.openApp(PhoneAppId.CLOUD) },
                            onUploadToPersonalCloud = viewModel::uploadVirtualFileToPersonalCloud,
                            onShareToThread = { threadId, file, note -> viewModel.shareVirtualFileToThread(threadId, file, note) },
                            onShareToNewRecipient = { name, phone, file, note ->
                                val tid = viewModel.openNewChatThread(name, phone)
                                if (tid != null) viewModel.shareVirtualFileToThread(tid, file, note)
                            },
                            onShareToVault = viewModel::shareVirtualFileToVault,
                            onCreateCloudShareCode = viewModel::createCloudShareCode,
                            onReceiveCloudCode = viewModel::receiveCloudShareCode,
                            onClearShareCode = viewModel::clearLastShareCode,
                        )

                        PhoneAppId.CONTACTS -> ContactsAppScreen(
                            uiState = uiState,
                            onCallContact = { contact -> viewModel.startCall(contact.phone, contact.name) },
                            onMessageContact = viewModel::openChatWithContact,
                            onImportPhoneContact = { name, phone -> viewModel.importContactPerson(name, phone) },
                        )

                        PhoneAppId.CALENDAR -> CalendarAppScreen()

                        PhoneAppId.TASKS -> TasksAppScreen(
                            uiState = uiState,
                            onToggleTask = viewModel::toggleTask,
                            onAddTask = viewModel::addTask,
                            onDeleteTask = viewModel::deleteTask,
                        )

                        PhoneAppId.SETTINGS -> SettingsAppScreen(
                            uiState = uiState,
                            onToggleWifi = viewModel::toggleWifi,
                            onToggleBluetooth = viewModel::toggleBluetooth,
                            onToggleDarkTheme = viewModel::toggleDarkTheme,
                            onBrightnessChange = viewModel::setBrightness,
                            onSelectSpace = viewModel::selectSpace,
                            onOpenMemory = { viewModel.openApp(PhoneAppId.MEMORY) },
                            onOpenDiagnostics = { viewModel.openApp(PhoneAppId.HARDWARE) },
                            onCheckForUpdates = { viewModel.checkForAppUpdates(silent = false) },
                            onVerifyAndUpdatePin = viewModel::verifyAndUpdateVaultPin,
                            onSignOut = onSignOut,
                        )

                        PhoneAppId.MEMORY -> AppMemoryScreen(
                            uiState = uiState,
                            onOptimizeMemory = viewModel::optimizeMemory,
                            onCleanCache = viewModel::cleanStorageCache,
                            onStopProcess = viewModel::stopMemoryProcess,
                            onRefreshTelemetry = viewModel::refreshHardwareAndVirtualStorage,
                            onImportPhysicalUris = viewModel::importPhysicalUris,
                            onOpenFilesApp = { viewModel.openApp(PhoneAppId.FILES) },
                            onOpenPersonalCloud = { viewModel.openApp(PhoneAppId.CLOUD) },
                            onOpenCameraApp = { viewModel.openApp(PhoneAppId.CAMERA) },
                            onOpenVoiceApp = { viewModel.openApp(PhoneAppId.RECORDER) },
                            onOpenDiagnostics = { viewModel.openApp(PhoneAppId.HARDWARE) },
                            onToggleCloudProvider = viewModel::toggleCloudProvider,
                            onOpenCloudProvider = viewModel::openCloudPortal,
                            onDismissCloudError = viewModel::dismissCloudError,
                        )

                        PhoneAppId.CLOUD -> PersonalCloudScreen(
                            uiState = uiState,
                            onUploadPhysicalUris = viewModel::uploadPhysicalUrisToPersonalCloud,
                            onUploadVirtualFile = viewModel::uploadVirtualFileToPersonalCloud,
                            onCreateCloudDocument = viewModel::createAndUploadTextNoteToCloud,
                            onDownloadToDevice = viewModel::downloadPersonalCloudFileToDevice,
                            onDeleteCloudFile = viewModel::deletePersonalCloudFile,
                            onDismissStatus = viewModel::dismissVirtualStatusMessage,
                            onOpenFilesApp = { viewModel.openApp(PhoneAppId.FILES) },
                            onConfigureSelfHostedServer = viewModel::configureSelfHostedServer,
                            onToggleSelfHostedServer = viewModel::toggleSelfHostedServer,
                            onRefreshSelfHostedCloud = { viewModel.refreshSelfHostedCloud(silent = false) },
                        )

                        PhoneAppId.HARDWARE -> DeviceDiagnosticsScreen(
                            uiState = uiState,
                            onRefreshTelemetry = viewModel::refreshHardwareAndVirtualStorage,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onOpenCamera = { viewModel.openApp(PhoneAppId.CAMERA) },
                            onOpenVoiceStudio = { viewModel.openApp(PhoneAppId.RECORDER) },
                            onOpenMemory = { viewModel.openApp(PhoneAppId.MEMORY) },
                            onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
                        )

                        PhoneAppId.CALCULATOR -> CalculatorAppScreen(
                            uiState = uiState,
                            onKeyPress = viewModel::onCalcKey,
                        )

                        PhoneAppId.NOTES -> NotesAppScreen(
                            uiState = uiState,
                            onAddNote = viewModel::addNote,
                            onDeleteNote = viewModel::deleteNote,
                        )

                        PhoneAppId.CLOCK -> ClockAppScreen(
                            uiState = uiState,
                            onToggleAlarm = viewModel::toggleAlarm,
                            onToggleStopwatch = viewModel::toggleStopwatch,
                            onResetStopwatch = viewModel::resetStopwatch,
                        )

                        PhoneAppId.STORE -> OmissiStoreScreen(
                            uiState = uiState,
                            onInstallCatalogApp = viewModel::installVirtualApp,
                            onInstallCustomApp = viewModel::installCustomVirtualApp,
                            onUninstallApp = viewModel::uninstallVirtualApp,
                            onOpenVirtualApp = viewModel::openVirtualApp,
                            onDismissStatus = viewModel::dismissVirtualStatusMessage,
                        )

                        PhoneAppId.WEB_APP -> WebAppScreen(
                            includeSystemBarsPadding = false,
                            initialUrl = uiState.webLaunchUrl,
                            initialTitle = uiState.webLaunchTitle,
                            isPortalMode = uiState.webPortalMode,
                            onExitToMemory = { viewModel.openApp(PhoneAppId.MEMORY) },
                        )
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
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onOptimizeMemory = viewModel::optimizeMemory,
                        onLockScreen = viewModel::lockScreen,
                        onDismiss = { isEdgePanelOpen = false },
                    )
                }
            }

            AndroidSystemNavBar(
                isLightContent = isLauncherLightContent,
                onBack = {
                    if (isEdgePanelOpen) {
                        isEdgePanelOpen = false
                    } else {
                        viewModel.handleSystemBack()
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
