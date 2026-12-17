package com.example.ui.phone

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.web.WebAppScreen

@Composable
fun PhoneAppPane(
    appId: PhoneAppId,
    uiState: PhoneUiState,
    viewModel: PhoneViewModel,
    onSignOut: () -> Unit,
    onShareVoiceNote: (FileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (appId) {
        PhoneAppId.VAULT -> AppVaultScreen(
            uiState = uiState,
            onDigitPress = viewModel::enterVaultDigit,
            onBackspace = viewModel::backspaceVaultPin,
            onClear = viewModel::clearVaultPin,
            onLock = viewModel::lockVault,
            onUpdatePin = viewModel::updateVaultPin,
            onAddSecret = viewModel::addVaultSecret,
            onBiometricUnlock = viewModel::unlockVaultWithBiometrics,
            modifier = modifier,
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
            modifier = modifier,
        )

        PhoneAppId.PHONE -> PhoneAppScreen(
            uiState = uiState,
            onAppendDigit = viewModel::appendDialDigit,
            onBackspace = viewModel::backspaceDialDigit,
            onStartCall = viewModel::startCall,
            onEndCall = viewModel::endCall,
            onSetDialNumber = viewModel::setDialNumber,
            onMessageContact = viewModel::openChatWithContact,
            modifier = modifier,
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
            modifier = modifier,
        )

        PhoneAppId.CAMERA -> CameraAppScreen(
            latestPhoto = uiState.galleryPhotos.firstOrNull(),
            onCreatePhotoFile = viewModel::createPhotoOutputFile,
            onPhotoCaptured = viewModel::registerCapturedPhotoFile,
            onFallbackCapture = viewModel::capturePhoto,
            onImportFromPhone = viewModel::importPhysicalUris,
            onOpenGallery = { viewModel.openApp(PhoneAppId.GALLERY) },
            modifier = modifier,
        )

        PhoneAppId.RECORDER -> VoiceStudioScreen(
            uiState = uiState,
            onCreateAudioFile = viewModel::createAudioOutputFile,
            onSaveAudioRecording = viewModel::registerAudioRecording,
            onDeleteVoiceNote = viewModel::deleteFile,
            onExportVoiceNote = viewModel::exportVirtualFile,
            onSaveDictationAsNote = viewModel::addNote,
            onShareVoiceNoteInOmissi = { note ->
                val file = uiState.files.find { it.id == note.id } ?: FileEntry(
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
                onShareVoiceNote(file)
            },
            modifier = modifier,
        )

        PhoneAppId.MUSIC -> MusicAppScreen(
            uiState = uiState,
            onTogglePlay = viewModel::toggleMusicPlay,
            onNext = viewModel::nextTrack,
            onPrev = viewModel::prevTrack,
            onSeek = viewModel::seekMusic,
            modifier = modifier,
        )

        PhoneAppId.WEATHER -> WeatherAppScreen(modifier = modifier)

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
            modifier = modifier,
        )

        PhoneAppId.CONTACTS -> ContactsAppScreen(
            uiState = uiState,
            onCallContact = { contact -> viewModel.startCall(contact.phone, contact.name) },
            onMessageContact = viewModel::openChatWithContact,
            onImportPhoneContact = { name, phone -> viewModel.importContactPerson(name, phone) },
            modifier = modifier,
        )

        PhoneAppId.CALENDAR -> CalendarAppScreen(modifier = modifier)

        PhoneAppId.TASKS -> TasksAppScreen(
            uiState = uiState,
            onToggleTask = viewModel::toggleTask,
            onAddTask = viewModel::addTask,
            onDeleteTask = viewModel::deleteTask,
            modifier = modifier,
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
            onToggleAod = viewModel::toggleAod,
            onToggleAutoRotate = viewModel::toggleAutoRotate,
            onTogglePowerSaving = viewModel::togglePowerSaving,
            onSelectGalaxyMode = viewModel::setGalaxyMode,
            onOpenPersonalCloud = { viewModel.openApp(PhoneAppId.CLOUD) },
            modifier = modifier,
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
            modifier = modifier,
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
            onOpenCloudExtensions = { viewModel.openApp(PhoneAppId.MEMORY) },
            modifier = modifier,
        )

        PhoneAppId.HARDWARE -> DeviceDiagnosticsScreen(
            uiState = uiState,
            onRefreshTelemetry = viewModel::refreshHardwareAndVirtualStorage,
            onToggleFlashlight = viewModel::toggleFlashlight,
            onOpenCamera = { viewModel.openApp(PhoneAppId.CAMERA) },
            onOpenVoiceStudio = { viewModel.openApp(PhoneAppId.RECORDER) },
            onOpenMemory = { viewModel.openApp(PhoneAppId.MEMORY) },
            onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
            onOpenPersonalCloud = { viewModel.openApp(PhoneAppId.CLOUD) },
            modifier = modifier,
        )

        PhoneAppId.CALCULATOR -> CalculatorAppScreen(
            uiState = uiState,
            onKeyPress = viewModel::onCalcKey,
            modifier = modifier,
        )

        PhoneAppId.NOTES -> NotesAppScreen(
            uiState = uiState,
            onAddNote = viewModel::addNote,
            onDeleteNote = viewModel::deleteNote,
            modifier = modifier,
        )

        PhoneAppId.CLOCK -> ClockAppScreen(
            uiState = uiState,
            onToggleAlarm = viewModel::toggleAlarm,
            onToggleStopwatch = viewModel::toggleStopwatch,
            onResetStopwatch = viewModel::resetStopwatch,
            modifier = modifier,
        )

        PhoneAppId.STORE -> OmissiStoreScreen(
            uiState = uiState,
            onInstallCatalogApp = viewModel::installVirtualApp,
            onInstallCustomApp = viewModel::installCustomVirtualApp,
            onUninstallApp = viewModel::uninstallVirtualApp,
            onOpenVirtualApp = viewModel::openVirtualApp,
            onDismissStatus = viewModel::dismissVirtualStatusMessage,
            modifier = modifier,
        )

        PhoneAppId.SHOP -> NeoLifeShopScreen(
            uiState = uiState,
            onAddToCart = viewModel::addToShopCart,
            onDecrementCart = viewModel::decrementShopCart,
            onClearCart = viewModel::clearShopCart,
            onSubmitOrder = viewModel::submitShopOrder,
            onUpdateOrderStatus = viewModel::updateShopOrderStatus,
            onDeleteOrder = viewModel::deleteShopOrder,
            onSaveProduct = viewModel::saveShopProduct,
            onDeleteProduct = viewModel::deleteShopProduct,
            onRestoreDefaults = viewModel::restoreDefaultNeoLifeCatalog,
            onSaveProfile = viewModel::saveDistributorProfile,
            onOpenOfficialPortal = viewModel::openWebPortalUrl,
            onOpenWebsiteBuilder = { viewModel.openApp(PhoneAppId.SITE_BUILDER) },
            onDismissStatus = viewModel::dismissShopStatusMessage,
            modifier = modifier,
        )

        PhoneAppId.SITE_BUILDER -> WebsiteBuilderScreen(
            uiState = uiState,
            onApplyTemplate = viewModel::applySiteTemplate,
            onSaveProject = viewModel::saveWebsiteProject,
            onAddHighlight = viewModel::addSiteHighlight,
            onRemoveHighlight = viewModel::removeSiteHighlight,
            onSyncWithNeoLifeShop = viewModel::syncWebsiteWithNeoLifeShop,
            onPublishLocally = viewModel::publishWebsiteLocally,
            onOpenPublishedInWebApp = viewModel::openPublishedSiteInWebApp,
            onOpenExternalPortal = viewModel::openWebPortalUrl,
            onDismissStatus = viewModel::dismissSiteStatusMessage,
            modifier = modifier,
        )

        PhoneAppId.ANTI_THEFT -> AntiTheftScreen(
            uiState = uiState,
            onRefreshPermissions = viewModel::refreshAntiTheftPermissions,
            onToggleProtection = viewModel::toggleCurrentDeviceProtection,
            onRegisterOrRefreshGps = { viewModel.registerOrRefreshAntiTheftGps(enableProtection = true) },
            onSaveConfig = viewModel::saveCurrentDeviceAntiTheftConfig,
            onOpenLocationSettings = viewModel::openAntiTheftLocationSettings,
            onSelectTrackedDevice = viewModel::selectTrackedDevice,
            onSetRemoteLostMode = { id, enabled -> viewModel.setRemoteLostMode(id, enabled) },
            onSetRemoteRingAlarm = viewModel::setRemoteRingAlarm,
            onDeleteDevice = viewModel::deleteProtectedDevice,
            onOpenInAppMap = viewModel::openTrackedDeviceOnInAppMap,
            onOpenInMaps = viewModel::openTrackedDeviceInMaps,
            onShareLocation = viewModel::shareTrackedDeviceLocation,
            onDialImeiHelper = viewModel::dialEmergencyContact,
            onDismissStatus = viewModel::dismissAntiTheftStatus,
            modifier = modifier,
        )

        PhoneAppId.WEB_APP -> WebAppScreen(
            includeSystemBarsPadding = false,
            initialUrl = uiState.webLaunchUrl,
            initialTitle = uiState.webLaunchTitle,
            isPortalMode = uiState.webPortalMode,
            onExitToMemory = { viewModel.openApp(PhoneAppId.MEMORY) },
            modifier = modifier,
        )
    }
}
