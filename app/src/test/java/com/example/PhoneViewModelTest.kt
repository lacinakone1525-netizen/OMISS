package com.example

import com.example.ui.phone.PhoneAppId
import com.example.ui.phone.PhoneViewModel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneViewModelTest {

    @Test
    fun `vault lets user choose custom pin, rejects mismatch and wrong pin, and unlocks`() {
        val fakeStore = FakePinStore()
        val vm = PhoneViewModel(updateChecker = null, localPinStore = fakeStore)

        assertFalse(vm.uiState.value.isPinConfigured)
        assertEquals("", vm.uiState.value.vaultPin)

        // Step 1: enter 4829, Step 2: enter mismatched 0000 -> resets setup with error
        listOf("4", "8", "2", "9").forEach { vm.enterVaultDigit(it) }
        assertTrue(vm.uiState.value.setupPinConfirming)
        assertFalse(vm.uiState.value.isVaultUnlocked)

        repeat(4) { vm.enterVaultDigit("0") }
        assertFalse(vm.uiState.value.isPinConfigured)
        assertFalse(vm.uiState.value.setupPinConfirming)
        assertFalse(vm.uiState.value.isVaultUnlocked)
        assertNotNull(vm.uiState.value.vaultError)
        assertEquals(1, vm.uiState.value.vaultShakeTick)

        // Confirm matching custom PIN 7391 -> saves and unlocks
        listOf("7", "3", "9", "1").forEach { vm.enterVaultDigit(it) }
        assertTrue(vm.uiState.value.setupPinConfirming)
        listOf("7", "3", "9", "1").forEach { vm.enterVaultDigit(it) }
        assertTrue(vm.uiState.value.isPinConfigured)
        assertTrue(vm.uiState.value.isVaultUnlocked)
        assertEquals("7391", vm.uiState.value.vaultPin)
        assertEquals("7391", fakeStore.savedPin)
        assertTrue(fakeStore.savedConfigured)

        // Lock, reject wrong PIN (e.g. 1234), unlock with 7391
        vm.lockVault()
        assertFalse(vm.uiState.value.isVaultUnlocked)
        listOf("1", "2", "3", "4").forEach { vm.enterVaultDigit(it) }
        assertFalse(vm.uiState.value.isVaultUnlocked)
        assertNotNull(vm.uiState.value.vaultError)

        listOf("7", "3", "9", "1").forEach { vm.enterVaultDigit(it) }
        assertTrue(vm.uiState.value.isVaultUnlocked)
        assertNull(vm.uiState.value.vaultError)

        // Re-creating ViewModel with same LocalPinStore remembers configured PIN
        val reloadedVm = PhoneViewModel(updateChecker = null, localPinStore = fakeStore)
        assertTrue(reloadedVm.uiState.value.isPinConfigured)
        assertEquals("7391", reloadedVm.uiState.value.vaultPin)
    }

    @Test
    fun `calculator evaluates basic arithmetic`() {
        val vm = PhoneViewModel()
        listOf("1", "2", "+", "8").forEach { vm.onCalcKey(it) }
        assertEquals("20", vm.uiState.value.calcResult)
        vm.onCalcKey("×")
        vm.onCalcKey("3")
        assertEquals("36", vm.uiState.value.calcResult)
        vm.onCalcKey("C")
        assertEquals("0", vm.uiState.value.calcResult)
    }

    @Test
    fun `opening app updates recents and back returns home`() {
        val vm = PhoneViewModel()
        vm.openAppDrawer()
        assertTrue(vm.uiState.value.isAppDrawerOpen)
        assertTrue(vm.handleSystemBack())
        assertFalse(vm.uiState.value.isAppDrawerOpen)

        vm.openAppDrawer()
        vm.openApp(PhoneAppId.MESSAGES)
        assertFalse(vm.uiState.value.isAppDrawerOpen)
        assertEquals(PhoneAppId.MESSAGES, vm.uiState.value.activeApp)
        assertTrue(vm.uiState.value.recentApps.contains(PhoneAppId.MESSAGES))

        val consumed = vm.handleSystemBack()
        assertTrue(consumed)
        assertNull(vm.uiState.value.activeApp)
    }

    @Test
    fun `switching spaces lets user set custom pin in private space and rejects wrong pin without leaking`() {
        val vm = PhoneViewModel(updateChecker = null)
        assertEquals(com.example.ui.phone.PhoneSpace.PERSONAL, vm.uiState.value.activeSpace)

        vm.selectSpace(com.example.ui.phone.PhoneSpace.WORK)
        assertEquals(com.example.ui.phone.PhoneSpace.WORK, vm.uiState.value.activeSpace)
        vm.toggleWorkProfilePaused()
        assertTrue(vm.uiState.value.isWorkProfilePaused)

        vm.selectSpace(com.example.ui.phone.PhoneSpace.PRIVATE)
        assertEquals(com.example.ui.phone.PhoneSpace.PRIVATE, vm.uiState.value.activeSpace)
        assertFalse(vm.uiState.value.isPrivateSpaceUnlocked)
        assertFalse(vm.uiState.value.isPinConfigured)

        // Create and confirm custom PIN 6042
        listOf("6", "0", "4", "2").forEach { vm.enterPrivateSpaceDigit(it) }
        assertTrue(vm.uiState.value.setupPinConfirming)
        listOf("6", "0", "4", "2").forEach { vm.enterPrivateSpaceDigit(it) }
        assertTrue(vm.uiState.value.isPinConfigured)
        assertTrue(vm.uiState.value.isPrivateSpaceUnlocked)
        assertNull(vm.uiState.value.privateSpaceError)

        vm.lockPrivateSpace()
        assertFalse(vm.uiState.value.isPrivateSpaceUnlocked)

        // Wrong PIN 9999 must fail and never leak the real PIN in the error message
        repeat(4) { vm.enterPrivateSpaceDigit("9") }
        assertFalse(vm.uiState.value.isPrivateSpaceUnlocked)
        val err = vm.uiState.value.privateSpaceError
        assertNotNull(err)
        assertFalse(err!!.contains("6042"))

        // VerifySettings PIN update rejects wrong current PIN and accepts correct one
        assertFalse(vm.verifyAndUpdateVaultPin("0000", "2580"))
        assertTrue(vm.verifyAndUpdateVaultPin("6042", "2580"))

        listOf("2", "5", "8", "0").forEach { vm.enterPrivateSpaceDigit(it) }
        assertTrue(vm.uiState.value.isPrivateSpaceUnlocked)
    }

    @Test
    fun `stopping memory process and cleaning cache frees ram and storage`() {
        val vm = PhoneViewModel()
        val initialRam = vm.uiState.value.ramUsedMb
        val initialCache = vm.uiState.value.storageCacheMb
        val removable = vm.uiState.value.memoryProcesses.first { !it.isSystem }

        vm.stopMemoryProcess(removable.id)
        assertEquals(initialRam - removable.ramMb, vm.uiState.value.ramUsedMb)
        assertFalse(vm.uiState.value.memoryProcesses.any { it.id == removable.id })

        vm.cleanStorageCache()
        assertTrue(vm.uiState.value.storageCacheMb < initialCache)
        assertNotNull(vm.uiState.value.lastMemoryCleanupLabel)

        val initialFiles = vm.uiState.value.files.size
        vm.deleteFile(vm.uiState.value.files.first().id)
        assertEquals(initialFiles - 1, vm.uiState.value.files.size)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `cloud sync mode persists notes tasks files and settings through repository`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_test_1",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]
            assertTrue(vm.uiState.value.cloudSyncActive)
            assertEquals("lacina@omissi.app", vm.uiState.value.cloudAccountEmail)

            vm.addNote("Test Cloud", "Contenu indépendant")
            vm.addFile("backup-cloud.json", "Documents", "256 Ko")
            vm.updateVaultPin("5678")
            vm.selectSpace(com.example.ui.phone.PhoneSpace.WORK)

            assertTrue(fakeRepo.addedNotes.any { it.title == "Test Cloud" })
            assertTrue(fakeRepo.addedFiles.any { it.name == "backup-cloud.json" })
            assertEquals("5678", fakeRepo.profileUpdates["vaultPin"])
            assertEquals(true, fakeRepo.profileUpdates["pinConfigured"])
            assertEquals("WORK", fakeRepo.profileUpdates["activeSpace"])
            assertTrue(fakeRepo.seedCompletedBeforeFirstUpdate)
            assertNull(vm.uiState.value.cloudSyncError)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `cloudSyncError clears on subsequent successful write and memory reports already optimal`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync(failNextUpdate = true)
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_test_2",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            // First write fails and surfaces cloudSyncError
            vm.toggleWifi()
            assertEquals("Simulated transient failure", vm.uiState.value.cloudSyncError)

            // Next write succeeds and clears cloudSyncError
            vm.toggleBluetooth()
            assertNull(vm.uiState.value.cloudSyncError)

            // Optimize memory twice: first frees RAM/cache, second reports already optimal (advance past 450ms delay)
            vm.optimizeMemory()
            dispatcher.scheduler.advanceTimeBy(500L)
            assertFalse(vm.uiState.value.isOptimizingMemory)
            assertTrue(vm.uiState.value.lastMemoryCleanupLabel?.contains("libérés") == true)

            vm.optimizeMemory()
            dispatcher.scheduler.advanceTimeBy(500L)
            assertTrue(vm.uiState.value.lastMemoryCleanupLabel?.startsWith("Mémoire déjà optimisée") == true)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `toggling cloud provider persists state and opening portal switches to web portal mode`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_test_3",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            val mega = com.example.ui.phone.SamplePhoneData.reliableCloudProviders.first { it.id == "mega" }
            assertEquals(
                112,
                com.example.ui.phone.SamplePhoneData.reliableCloudProviders.sumOf { it.freeGb },
            )

            vm.toggleCloudProvider("mega")
            assertTrue("mega" in vm.uiState.value.activeCloudProviderIds)
            assertEquals(true, fakeRepo.cloudProviderStates["mega"])

            vm.toggleCloudProvider("mega")
            assertFalse("mega" in vm.uiState.value.activeCloudProviderIds)
            assertEquals(false, fakeRepo.cloudProviderStates["mega"])

            vm.openCloudPortal(mega)
            assertEquals(PhoneAppId.WEB_APP, vm.uiState.value.activeApp)
            assertEquals(mega.url, vm.uiState.value.webLaunchUrl)
            assertEquals(mega.name, vm.uiState.value.webLaunchTitle)
            assertTrue(vm.uiState.value.webPortalMode)

            vm.openApp(PhoneAppId.WEB_APP)
            assertEquals(com.example.ui.web.WebAppUiState.HOME_URL, vm.uiState.value.webLaunchUrl)
            assertEquals("OMISSI Web", vm.uiState.value.webLaunchTitle)
            assertFalse(vm.uiState.value.webPortalMode)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `update checker detects newer build, reports up to date on equal build, and dismisses banner`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val remoteAvailable = com.example.update.AppUpdateInfo(
                versionCode = 5,
                versionName = "1.0.5",
                apkUrl = "https://example.com/OMISSI.apk",
                releaseUrl = "https://example.com/release",
                notes = "Nouvelle version",
            )
            var nextResult: Result<com.example.update.AppUpdateInfo?> = Result.success(remoteAvailable)
            val fakeChecker = object : com.example.update.AppUpdateChecker {
                override suspend fun fetchLatestUpdate(): Result<com.example.update.AppUpdateInfo?> = nextResult
            }
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            updateChecker = fakeChecker,
                            installedVersionCode = 2,
                            installedVersionName = "1.0.2",
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            assertEquals("v1.0.2 (build 2)", vm.uiState.value.appVersionLabel)
            assertEquals(
                com.example.update.AppUpdateStatus.UpdateAvailable(remoteAvailable),
                vm.uiState.value.appUpdateStatus,
            )
            assertFalse(vm.uiState.value.updateBannerDismissed)

            vm.dismissUpdateBanner()
            assertTrue(vm.uiState.value.updateBannerDismissed)

            // When remote version equals installed version, manual check transitions to UpToDate
            nextResult = Result.success(remoteAvailable.copy(versionCode = 2, versionName = "1.0.2"))
            vm.checkForAppUpdates(silent = false)
            assertEquals(com.example.update.AppUpdateStatus.UpToDate, vm.uiState.value.appUpdateStatus)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `hardware bridge populates real telemetry, photo capture, audio memos, virtual stats, torch, and biometrics`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeBridge = FakeHardwareBridge()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            updateChecker = null,
                            localPinStore = FakePinStore(),
                            hardwareBridge = fakeBridge,
                            ioDispatcher = dispatcher,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            // Telemetry loaded from physical bridge
            assertTrue(vm.uiState.value.physicalTelemetry.isLiveHardware)
            assertEquals(91, vm.uiState.value.batteryLevel)
            assertTrue(vm.uiState.value.isCharging)
            assertEquals(12.0f, vm.uiState.value.ramTotalGb, 0.01f)
            assertEquals(256.0f, vm.uiState.value.storageTotalGb, 0.01f)

            // Capture real photo & record voice memo
            val photoFile = vm.createPhotoOutputFile()!!
            vm.registerCapturedPhotoFile(photoFile, "Photo")
            val audioFile = vm.createAudioOutputFile("reunion")!!
            vm.registerAudioRecording(audioFile, "Note Réunion", 42)

            assertEquals(2, vm.uiState.value.virtualStorageStats.totalFilesCount)
            assertTrue(vm.uiState.value.galleryPhotos.any { it.localPath == photoFile.absolutePath })
            assertTrue(vm.uiState.value.voiceNotes.any { it.localPath == audioFile.absolutePath && it.durationSec == 42 })
            assertTrue(vm.uiState.value.files.any { it.isVirtualDeviceFile && it.category == "Audio" })

            // Deleting a virtual file deletes from bridge and updates stats
            val audioRecordId = vm.uiState.value.voiceNotes.first().id
            vm.deleteFile(audioRecordId)
            assertEquals(1, vm.uiState.value.virtualStorageStats.totalFilesCount)
            assertFalse(vm.uiState.value.voiceNotes.any { it.id == audioRecordId })

            // Torch delegates to hardware bridge
            vm.toggleFlashlight()
            assertTrue(vm.uiState.value.isFlashlightOn)
            assertTrue(fakeBridge.torchEnabled)

            // Biometric unlock works for Vault and Private Space
            vm.unlockVaultWithBiometrics()
            assertTrue(vm.uiState.value.isVaultUnlocked)
            vm.unlockPrivateSpaceWithBiometrics()
            assertTrue(vm.uiState.value.isPrivateSpaceUnlocked)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @Test
    fun `byte formatting and mime categorization handle common physical file types`() {
        assertEquals("512 o", com.example.device.formatBytesFr(512L))
        assertEquals("4 Ko", com.example.device.formatBytesFr(4096L))
        assertEquals("Images", com.example.device.categorizeMimeType("image/png", "photo.png"))
        assertEquals("Audio", com.example.device.categorizeMimeType("audio/mp4", "memo.m4a"))
        assertEquals("Documents", com.example.device.categorizeMimeType("application/pdf", "facture.pdf"))
        assertEquals("Installations", com.example.device.categorizeMimeType(null, "omissi.apk"))
        assertEquals("1000 Go", com.example.device.formatBytesFr(1000L * 1024L * 1024L * 1024L))
        assertEquals(1000L * 1024L * 1024L * 1024L, com.example.device.VirtualStorageStats.DEFAULT_VIRTUAL_QUOTA_BYTES)
    }

    @Test
    fun `omissi store installs catalog and custom virtual apps, persists across reload, launches, and uninstalls`() {
        val appStore = FakeVirtualAppStore()
        val vm = PhoneViewModel(updateChecker = null, localVirtualAppStore = appStore)

        val whatsapp = com.example.ui.phone.SamplePhoneData.storeCatalog.first { it.id == "wa_web" }
        vm.installVirtualApp(whatsapp)
        assertTrue(vm.uiState.value.installedVirtualApps.any { it.id == "wa_web" && it.url == "https://web.whatsapp.com" })

        val okCustom = vm.installCustomVirtualApp("Mon Portail", "exemple.org", "Productivité")
        assertTrue(okCustom)
        val customApp = vm.uiState.value.installedVirtualApps.first { it.name == "Mon Portail" }
        assertEquals("https://exemple.org", customApp.url)
        assertFalse(vm.installCustomVirtualApp("", "pas_une_url"))

        // Persisted across reload
        val reloaded = PhoneViewModel(updateChecker = null, localVirtualAppStore = appStore)
        assertEquals(2, reloaded.uiState.value.installedVirtualApps.size)

        // Launch inside isolated OMISSI Web portal
        reloaded.openVirtualApp(customApp)
        assertEquals(PhoneAppId.WEB_APP, reloaded.uiState.value.activeApp)
        assertTrue(reloaded.uiState.value.webPortalMode)
        assertEquals("https://exemple.org", reloaded.uiState.value.webLaunchUrl)
        assertEquals("Mon Portail", reloaded.uiState.value.webLaunchTitle)

        // Uninstall removes and persists
        reloaded.uninstallVirtualApp("wa_web")
        assertFalse(reloaded.uiState.value.installedVirtualApps.any { it.id == "wa_web" })
        assertEquals(1, appStore.loadApps().size)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `virtual sharing attaches files to omissi messages, saves to vault, and round-trips cloud drops`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeBridge = FakeHardwareBridge()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_share_1",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                            updateChecker = null,
                            hardwareBridge = fakeBridge,
                            ioDispatcher = dispatcher,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            // Capture a file so it exists in fakeBridge
            val docBytes = "Contenu confidentiel OMISSI 2026".toByteArray(Charsets.UTF_8)
            val savedRec = fakeBridge.saveVirtualBytes("contrat.txt", "text/plain", docBytes).getOrThrow()
            vm.refreshHardwareAndVirtualStorage()
            val targetFile = vm.uiState.value.files.first { it.id == savedRec.id }

            // 1. Share to Messages thread inside OMISSI
            vm.shareVirtualFileToThread("t1", targetFile, "Voici le document")
            val t1 = vm.uiState.value.messageThreads.first { it.id == "t1" }
            val lastMsg = t1.messages.last()
            assertEquals("Voici le document", lastMsg.text)
            assertEquals("contrat.txt", lastMsg.attachment?.name)

            // 2. Share to Vault
            val initialSecrets = vm.uiState.value.vaultSecrets.size
            vm.shareVirtualFileToVault(targetFile)
            assertEquals(initialSecrets + 1, vm.uiState.value.vaultSecrets.size)
            assertTrue(vm.uiState.value.vaultSecrets.first().title.contains("contrat.txt"))

            // 3. Create Cloud Drop code & receive it back into virtual storage
            vm.createCloudShareCode(targetFile)
            val generatedCode = vm.uiState.value.lastCreatedShareCode
            assertNotNull(generatedCode)
            assertFalse(vm.uiState.value.isSharingBusy)

            val filesBeforeReceive = fakeBridge.loadVirtualFiles().size
            vm.receiveCloudShareCode(generatedCode!!)
            assertFalse(vm.uiState.value.isSharingBusy)
            assertEquals(filesBeforeReceive + 1, fakeBridge.loadVirtualFiles().size)
            assertTrue(fakeBridge.lastSavedBytes.contentEquals(docBytes))

            // 4. Create new chat & import phone contact
            val createdTid = vm.openNewChatThread("Awa Traoré", "+225 07 11 22 33 44")
            assertNotNull(createdTid)
            assertEquals(createdTid, vm.uiState.value.activeThreadId)
            val imported = vm.importContactPerson("Awa Traoré", "+225 07 11 22 33 44")
            assertNotNull(imported)
            assertTrue(vm.uiState.value.contacts.any { it.name == "Awa Traoré" })

            // 5. SmartphoneHardwareSpecs propagates and Hardware diagnostics screen opens/returns cleanly
            assertEquals("Snapdragon Test SoC", vm.uiState.value.physicalTelemetry.hardwareSpecs.socName)
            assertEquals(18, vm.uiState.value.physicalTelemetry.hardwareSpecs.sensorCount)
            vm.openApp(PhoneAppId.HARDWARE)
            assertEquals(PhoneAppId.HARDWARE, vm.uiState.value.activeApp)
            assertTrue(vm.handleSystemBack())
            assertNull(vm.uiState.value.activeApp)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `personal cloud uploads real file, survives local deletion, restores exact bytes, and deletes cleanly`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeBridge = FakeHardwareBridge()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_pc_1",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                            updateChecker = null,
                            hardwareBridge = fakeBridge,
                            ioDispatcher = dispatcher,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]
            assertEquals(1000L * 1024L * 1024L * 1024L, vm.uiState.value.personalCloudQuotaBytes)
            assertEquals(1024L * 1024L * 1024L, vm.uiState.value.personalCloudServerSparkLimitBytes)

            // Save a real file locally, then upload it to Personal Cloud
            val originalBytes = "Archive personnelle OMISSI sans site tiers - 2026".toByteArray(Charsets.UTF_8)
            val savedRec = fakeBridge.saveVirtualBytes("archive_privee.txt", "text/plain", originalBytes).getOrThrow()
            vm.refreshHardwareAndVirtualStorage()
            val fileEntry = vm.uiState.value.files.first { it.id == savedRec.id }

            vm.uploadVirtualFileToPersonalCloud(fileEntry)
            assertFalse(vm.uiState.value.isPersonalCloudBusy)
            assertEquals(1, vm.uiState.value.personalCloudFiles.size)
            val cloudFile = vm.uiState.value.personalCloudFiles.first()
            assertEquals("archive_privee.txt", cloudFile.name)
            assertEquals(originalBytes.size.toLong(), cloudFile.sizeBytes)

            // Delete local file from virtual phone storage; Personal Cloud file must remain intact
            vm.deleteFile(savedRec.id)
            assertFalse(fakeBridge.loadVirtualFiles().any { it.id == savedRec.id })
            assertEquals(1, vm.uiState.value.personalCloudFiles.size)

            // Restore from Personal Cloud back to OMISSI and verify exact byte parity
            vm.downloadPersonalCloudFileToDevice(cloudFile)
            assertFalse(vm.uiState.value.isPersonalCloudBusy)
            assertTrue(fakeBridge.loadVirtualFiles().any { it.name == "archive_privee.txt" })
            assertTrue(fakeBridge.lastSavedBytes.contentEquals(originalBytes))

            // Create a document directly on Personal Cloud
            vm.createAndUploadTextNoteToCloud("Note_Cloud", "Contenu directement hébergé sur Firebase")
            assertEquals(2, vm.uiState.value.personalCloudFiles.size)

            // Delete from Personal Cloud removes it cleanly
            vm.deletePersonalCloudFile(cloudFile.id)
            assertEquals(1, vm.uiState.value.personalCloudFiles.size)
            assertFalse(vm.uiState.value.personalCloudFiles.any { it.id == cloudFile.id })
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `self hosted independent server connects, enforces https for public urls, uploads, restores, and switches back to firebase`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            // URL validator: rejects incomplete prefix or public http://, normalizes public domain to https://, allows local LAN http://
            assertTrue(com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("https://").isFailure)
            assertTrue(com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("http://moncloud.example.com").isFailure)
            assertEquals(
                "https://cloud.omissi.net",
                com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("cloud.omissi.net/").getOrThrow(),
            )
            assertEquals(
                "http://192.168.1.42:3000",
                com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("192.168.1.42:3000/").getOrThrow(),
            )
            assertEquals(
                "http://127.0.0.1:8787",
                com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("127.0.0.1:8787/").getOrThrow(),
            )
            assertEquals(
                "http://localhost:8787",
                com.example.cloud.SelfHostedUrlValidator.normalizeAndValidate("http://localhost:8787").getOrThrow(),
            )

            val fakeRepo = FakeCloudSync()
            val fakeBridge = FakeHardwareBridge()
            val fakeServerStore = FakeCustomServerStore()
            val fakeSelfHostedClient = FakeSelfHostedCloudClient(
                serverName = "VPS Lacina 1 To",
                totalBytes = 1000L * 1024L * 1024L * 1024L,
            )

            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_sh_1",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                            updateChecker = null,
                            hardwareBridge = fakeBridge,
                            ioDispatcher = dispatcher,
                            customServerStore = fakeServerStore,
                            selfHostedClient = fakeSelfHostedClient,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            // First upload a doc to Firebase so we verify switching keeps Firebase & Self-Hosted lists isolated
            vm.createAndUploadTextNoteToCloud("Note_Firebase", "Stockée sur Firebase")
            assertEquals(1, vm.uiState.value.personalCloudFiles.size)

            // Configure and activate independent self-hosted server
            vm.configureSelfHostedServer("https://cloud.lacina.dev/", "secret_token_2026", enable = true)
            assertTrue(vm.uiState.value.customServerEnabled)
            assertTrue(vm.uiState.value.customServerConnected)
            assertTrue(vm.uiState.value.customServerHasToken)
            assertEquals("https://cloud.lacina.dev", vm.uiState.value.customServerUrl)
            assertEquals("VPS Lacina 1 To", vm.uiState.value.customServerName)
            assertEquals(1000L * 1024L * 1024L * 1024L, vm.uiState.value.customServerTotalBytes)
            assertEquals(0, vm.uiState.value.personalCloudFiles.size)
            assertEquals("secret_token_2026", fakeServerStore.loadConfig().authToken)

            // Upload a local file & create a doc directly on the self-hosted server
            val payload = "Données 100% souveraines sur mon VPS OMISSI".toByteArray(Charsets.UTF_8)
            val localRec = fakeBridge.saveVirtualBytes("souverain.txt", "text/plain", payload).getOrThrow()
            vm.refreshHardwareAndVirtualStorage()
            val entry = vm.uiState.value.files.first { it.id == localRec.id }
            vm.uploadVirtualFileToPersonalCloud(entry)

            assertEquals(1, vm.uiState.value.personalCloudFiles.size)
            val remoteFile = vm.uiState.value.personalCloudFiles.first()
            assertEquals("souverain.txt", remoteFile.name)
            assertEquals(payload.size.toLong(), vm.uiState.value.customServerUsedBytes)

            // Restore from self-hosted server and verify exact bytes
            vm.deleteFile(localRec.id)
            vm.downloadPersonalCloudFileToDevice(remoteFile)
            assertTrue(fakeBridge.lastSavedBytes.contentEquals(payload))

            // Toggle off self-hosted -> immediately restores Firebase files list
            vm.toggleSelfHostedServer(false)
            assertFalse(vm.uiState.value.customServerEnabled)
            assertEquals(1, vm.uiState.value.personalCloudFiles.size)
            assertEquals("Note_Firebase.txt", vm.uiState.value.personalCloudFiles.first().name)

            // Toggle back on -> syncs self-hosted files again and supports delete
            vm.toggleSelfHostedServer(true)
            assertTrue(vm.uiState.value.customServerEnabled)
            assertEquals("souverain.txt", vm.uiState.value.personalCloudFiles.first().name)
            vm.deletePersonalCloudFile(remoteFile.id)
            assertEquals(0, vm.uiState.value.personalCloudFiles.size)
            assertEquals(0L, vm.uiState.value.customServerUsedBytes)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @Test
    fun `offline local node server failure reports cloudSyncError without polluting green status banner`() {
        val dispatcher = kotlinx.coroutines.Dispatchers.Unconfined
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val failingClient = FakeSelfHostedCloudClient(
                failHealthError = "Failed to connect to /127.0.0.1:8787",
            )
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = FakeCloudSync(),
                            updateChecker = null,
                            ioDispatcher = dispatcher,
                            customServerStore = FakeCustomServerStore(),
                            selfHostedClient = failingClient,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]
            vm.configureSelfHostedServer("http://127.0.0.1:8787", "", enable = true)

            assertTrue(vm.uiState.value.customServerEnabled)
            assertFalse(vm.uiState.value.customServerConnected)
            assertNull(vm.uiState.value.virtualStatusMessage)
            val err = vm.uiState.value.cloudSyncError
            assertNotNull(err)
            assertTrue(err!!.contains("Node.js", ignoreCase = true))
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @Test
    fun `galaxy modes, split screen multi window, aod, auto rotate and power saving update state consistently`() {
        val vm = PhoneViewModel(updateChecker = null)

        // Default Galaxy system toggles
        assertEquals(com.example.ui.phone.GalaxyMode.NORMAL, vm.uiState.value.activeGalaxyMode)
        assertTrue(vm.uiState.value.isAutoRotate)
        assertTrue(vm.uiState.value.isAodEnabled)
        assertFalse(vm.uiState.value.isPowerSaving)

        vm.toggleAutoRotate()
        assertFalse(vm.uiState.value.isAutoRotate)
        vm.toggleAod()
        assertFalse(vm.uiState.value.isAodEnabled)
        vm.togglePowerSaving()
        assertTrue(vm.uiState.value.isPowerSaving)
        assertEquals(com.example.ui.phone.GalaxyMode.POWER_SAVE, vm.uiState.value.activeGalaxyMode)
        assertTrue(vm.uiState.value.brightness <= 0.55f)

        // Switching Galaxy Modes updates related system settings
        vm.setGalaxyMode(com.example.ui.phone.GalaxyMode.SLEEP)
        assertEquals(com.example.ui.phone.GalaxyMode.SLEEP, vm.uiState.value.activeGalaxyMode)
        assertTrue(vm.uiState.value.isDoNotDisturb)
        assertTrue(vm.uiState.value.isDarkTheme)

        vm.setGalaxyMode(com.example.ui.phone.GalaxyMode.WORK)
        assertEquals(com.example.ui.phone.GalaxyMode.WORK, vm.uiState.value.activeGalaxyMode)
        assertEquals(com.example.ui.phone.PhoneSpace.WORK, vm.uiState.value.activeSpace)
        assertFalse(vm.uiState.value.isDoNotDisturb)

        vm.setGalaxyMode(com.example.ui.phone.GalaxyMode.NORMAL)
        assertEquals(com.example.ui.phone.GalaxyMode.NORMAL, vm.uiState.value.activeGalaxyMode)
        assertFalse(vm.uiState.value.isPowerSaving)

        // Multi-window Split Screen opens, swaps, and closes cleanly
        vm.openSplitScreen(PhoneAppId.MESSAGES, PhoneAppId.NOTES)
        assertEquals(PhoneAppId.MESSAGES, vm.uiState.value.activeApp)
        assertEquals(PhoneAppId.NOTES, vm.uiState.value.splitScreenSecondaryApp)

        vm.swapSplitScreen()
        assertEquals(PhoneAppId.NOTES, vm.uiState.value.activeApp)
        assertEquals(PhoneAppId.MESSAGES, vm.uiState.value.splitScreenSecondaryApp)

        // Back closes split-screen secondary pane before leaving primary app
        assertTrue(vm.handleSystemBack())
        assertEquals(PhoneAppId.NOTES, vm.uiState.value.activeApp)
        assertNull(vm.uiState.value.splitScreenSecondaryApp)

        // Second Back returns home
        assertTrue(vm.handleSystemBack())
        assertNull(vm.uiState.value.activeApp)

        // closeSplitScreen helper works directly
        vm.openSplitScreen(PhoneAppId.CLOUD, PhoneAppId.FILES)
        assertEquals(PhoneAppId.FILES, vm.uiState.value.splitScreenSecondaryApp)
        vm.closeSplitScreen()
        assertNull(vm.uiState.value.splitScreenSecondaryApp)
        assertEquals(PhoneAppId.CLOUD, vm.uiState.value.activeApp)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `neolife distributor shop manages catalog, cart, order stock deduction, status, and cloud sync`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeShopStore = FakeShopStore()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_dist_1",
                            currentUserEmail = "dist@neolife.example",
                            currentUserDisplayName = "KONE LACINA",
                            updateChecker = null,
                            localShopStore = fakeShopStore,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]
            assertTrue(vm.uiState.value.shopProducts.isNotEmpty())
            val firstProduct = vm.uiState.value.shopProducts.first()
            val initialStock = firstProduct.stockCount

            // Save distributor profile
            vm.saveDistributorProfile(
                com.example.ui.phone.DistributorProfile(
                    distributorName = "Lacina Nutrition",
                    distributorId = "NL-CI-9012",
                    whatsappPhone = "+2250701020304",
                    currency = "FCFA",
                    shopTagline = "Vitalité cellulaire",
                    officialPortalUrl = "https://shopneolife.com",
                ),
            )
            assertEquals("Lacina Nutrition", vm.uiState.value.shopProfile.distributorName)
            assertEquals("NL-CI-9012", fakeShopStore.savedProfile?.distributorId)

            // Add custom supplement product
            vm.saveShopProduct(
                id = null,
                name = "NeoLifeShake Vanille",
                category = "Énergie",
                description = "Protéines complètes",
                priceAmount = 28000L,
                unitLabel = "15 sachets",
                stockCount = 5,
                inStock = true,
            )
            val added = vm.uiState.value.shopProducts.first { it.name == "NeoLifeShake Vanille" }
            assertEquals(28000L, added.priceAmount)

            // Add 2 units of firstProduct to cart and 1 unit of added product
            vm.addToShopCart(firstProduct.id)
            vm.addToShopCart(firstProduct.id)
            vm.addToShopCart(added.id)
            assertEquals(2, vm.uiState.value.shopCartQuantities[firstProduct.id])
            assertEquals(1, vm.uiState.value.shopCartQuantities[added.id])

            // Decrement firstProduct to 1
            vm.decrementShopCart(firstProduct.id)
            assertEquals(1, vm.uiState.value.shopCartQuantities[firstProduct.id])

            // Submit order -> verifies total, stock decrement, cart cleared, cloud sync
            val order = vm.submitShopOrder(
                customerName = "Mariam Traoré",
                customerPhone = "+225 05 11 22 33 44",
                deliveryAddress = "Cocody, Abidjan",
            )
            assertNotNull(order)
            assertEquals(firstProduct.priceAmount + 28000L, order!!.totalAmount)
            assertTrue(vm.uiState.value.shopCartQuantities.isEmpty())
            assertEquals(1, vm.uiState.value.shopOrders.size)

            val updatedFirst = vm.uiState.value.shopProducts.first { it.id == firstProduct.id }
            assertEquals(initialStock - 1, updatedFirst.stockCount)
            assertTrue(fakeRepo.savedOrders.any { it.id == order.id })

            // Update order status & delete custom product
            vm.updateShopOrderStatus(order.id, com.example.ui.phone.ShopOrderStatus.CONFIRMED.code)
            assertEquals("CONFIRMED", vm.uiState.value.shopOrders.first { it.id == order.id }.status)

            vm.deleteShopProduct(added.id)
            assertFalse(vm.uiState.value.shopProducts.any { it.id == added.id })
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `website builder switches templates, adds blocks, syncs neolife catalog, publishes locally, and persists`() {
        val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeSiteStore = FakeSiteStore()
            val fakeServer = FakeEmbeddedServerController()
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_web_1",
                            currentUserEmail = "lacina@omissi.app",
                            currentUserDisplayName = "KONE LACINA",
                            updateChecker = null,
                            embeddedServerController = fakeServer,
                            localSiteStore = fakeSiteStore,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            // Apply BUSINESS template
            vm.applySiteTemplate(com.example.ui.phone.SiteTemplateType.BUSINESS)
            assertEquals(com.example.ui.phone.SiteTemplateType.BUSINESS, vm.uiState.value.websiteProject.templateType)
            assertFalse(vm.uiState.value.websiteProject.includeNeoLifeCatalog)
            assertEquals(com.example.ui.phone.SiteTemplateType.BUSINESS, fakeSiteStore.saved?.templateType)

            // Add and remove highlight block
            val beforeBlocks = vm.uiState.value.websiteProject.highlights.size
            vm.addSiteHighlight("Audit Express", "Analyse complète en 48h", "20 000 FCFA")
            assertEquals(beforeBlocks + 1, vm.uiState.value.websiteProject.highlights.size)
            val createdId = vm.uiState.value.websiteProject.highlights.last().id
            vm.removeSiteHighlight(createdId)
            assertEquals(beforeBlocks, vm.uiState.value.websiteProject.highlights.size)

            // Edit and save project details
            vm.saveWebsiteProject(
                vm.uiState.value.websiteProject.copy(
                    siteName = "Lacina Digital & Santé",
                    whatsappPhone = "+2250701020304",
                    themePreset = com.example.ui.phone.SiteThemePreset.MIDNIGHT_GOLD,
                ),
            )
            assertEquals("Lacina Digital & Santé", fakeRepo.savedSiteProject?.siteName)

            // Sync with NeoLife shop enables catalog
            vm.syncWebsiteWithNeoLifeShop()
            assertTrue(vm.uiState.value.websiteProject.includeNeoLifeCatalog)
            assertEquals(com.example.ui.phone.SiteTemplateType.NEOLIFE_SHOP, vm.uiState.value.websiteProject.templateType)

            // Publish locally writes static HTML and starts loopback server
            val liveUrl = vm.publishWebsiteLocally()
            assertEquals("http://127.0.0.1:8787/site", liveUrl)
            assertEquals(liveUrl, vm.uiState.value.siteLivePreviewUrl)
            assertTrue(fakeServer.publishedHtml?.contains("Pro Vitality+") == true)
            assertTrue(fakeServer.isRunning)

            // Open published site inside OMISSI Web
            vm.openPublishedSiteInWebApp()
            assertEquals(PhoneAppId.WEB_APP, vm.uiState.value.activeApp)
            assertEquals("http://127.0.0.1:8787/site", vm.uiState.value.webLaunchUrl)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun antiTheft_registerGps_syncsCloud_and_handlesRemoteAlarmAndLostMode() {
        val dispatcher = kotlinx.coroutines.Dispatchers.Unconfined
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeStore = FakeAntiTheftStore()
            val fakeLoc = FakeLocationProvider(
                hasPermission = true,
                gpsEnabled = true,
                nextFix = com.example.antitheft.CapturedGpsFix(
                    latitude = 5.3489,
                    longitude = -4.0273,
                    accuracyMeters = 12f,
                    source = "GPS",
                    timestampMs = 1_700_000_000_000L,
                ),
            )
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_lacina",
                            currentUserEmail = "lacina@example.com",
                            currentUserDisplayName = "Lacina",
                            updateChecker = null,
                            ioDispatcher = dispatcher,
                            localAntiTheftStore = fakeStore,
                            locationProvider = fakeLoc,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            vm.saveCurrentDeviceAntiTheftConfig(
                deviceName = "Honor CMA-AN00",
                lostMessage = "Téléphone perdu à Abidjan. Appelez le propriétaire.",
                emergencyPhone = "+225 07 00 00 01",
            )
            vm.registerOrRefreshAntiTheftGps(enableProtection = true)

            assertTrue(vm.uiState.value.currentAntiTheftProtectionEnabled)
            assertEquals(1, fakeRepo.protectedDevicesFlow.value.size)
            val savedDoc = fakeRepo.protectedDevicesFlow.value.first()
            assertEquals("Honor CMA-AN00", savedDoc.deviceName)
            assertEquals(5.3489, savedDoc.latitude, 0.0001)
            assertEquals(1, vm.uiState.value.selectedDevicePings.size)

            // Built-in interactive map works without Google Maps or geo intent hijacking
            val currentTracked = vm.uiState.value.protectedDevices.first()
            vm.openTrackedDeviceOnInAppMap(currentTracked)
            assertEquals(PhoneAppId.WEB_APP, vm.uiState.value.activeApp)
            assertEquals(
                "https://www.openstreetmap.org/?mlat=5.348900&mlon=-4.027300#map=17/5.348900/-4.027300",
                vm.uiState.value.webLaunchUrl,
            )

            // Simulate remote trigger from a second device on the same Google account
            fakeRepo.protectedDevicesFlow.value = listOf(
                savedDoc.copy(ringAlarm = true, lostMode = true),
            )
            assertTrue(vm.uiState.value.isLocalAntiTheftAlarmActive)
            assertTrue(vm.uiState.value.isLocalLostModeActive)

            // Owner stops alarm & unlocks Lost Mode
            vm.unlockLocalLostMode()
            assertFalse(vm.uiState.value.isLocalAntiTheftAlarmActive)
            assertFalse(vm.uiState.value.isLocalLostModeActive)
            assertFalse(fakeRepo.protectedDevicesFlow.value.first().lostMode)

            // Delete device removes it and disables local protection
            vm.deleteProtectedDevice(savedDoc.id)
            assertTrue(fakeRepo.protectedDevicesFlow.value.isEmpty())
            assertFalse(vm.uiState.value.currentAntiTheftProtectionEnabled)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun antiTheft_withoutPermission_showsGuidanceWithoutFakingCoordinates() {
        val dispatcher = kotlinx.coroutines.Dispatchers.Unconfined
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val fakeRepo = FakeCloudSync()
            val fakeStore = FakeAntiTheftStore()
            val fakeLoc = FakeLocationProvider(
                hasPermission = false,
                gpsEnabled = true,
                nextFix = null,
            )
            val provider = androidx.lifecycle.ViewModelProvider(
                store,
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return PhoneViewModel(
                            cloudRepository = fakeRepo,
                            currentUserId = "uid_lacina",
                            currentUserEmail = "lacina@example.com",
                            updateChecker = null,
                            ioDispatcher = dispatcher,
                            localAntiTheftStore = fakeStore,
                            locationProvider = fakeLoc,
                        ) as T
                    }
                },
            )
            val vm = provider[PhoneViewModel::class.java]

            vm.registerOrRefreshAntiTheftGps(enableProtection = true)
            assertFalse(vm.uiState.value.currentAntiTheftProtectionEnabled)
            assertTrue(fakeRepo.protectedDevicesFlow.value.isEmpty())
            assertTrue(vm.uiState.value.antiTheftStatusMessage?.contains("permission", ignoreCase = true) == true)
        } finally {
            store.clear()
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }
}

private class FakeHardwareBridge : com.example.device.DeviceHardwareBridge {
    private val records = mutableListOf<com.example.device.VirtualFileRecord>()
    private val payloadByPath = mutableMapOf<String, ByteArray>()
    var torchEnabled: Boolean = false
    var lastSavedBytes: ByteArray = ByteArray(0)

    override fun readPhysicalTelemetry() = com.example.device.PhysicalDeviceTelemetry(
        ramTotalGb = 12.0f,
        ramUsedMb = 4100,
        ramAvailableMb = 8188,
        physicalStorageTotalGb = 256.0f,
        physicalStorageUsedGb = 64.0f,
        physicalStorageFreeGb = 192.0f,
        appCacheBytes = 24L * 1024L * 1024L,
        appCacheMb = 24,
        batteryLevel = 91,
        isCharging = true,
        hasWifi = true,
        hasCellular = true,
        networkLabel = "Wi-Fi connecté",
        signalBars = 4,
        hasCamera = true,
        hasMicrophone = true,
        hasFlashlight = true,
        isBiometricReady = true,
        isLiveHardware = true,
        hardwareSpecs = com.example.device.SmartphoneHardwareSpecs(
            socName = "Snapdragon Test SoC",
            cpuCores = 8,
            sensorCount = 18,
            hasNfcHardware = true,
            isStorageEncrypted = true,
        ),
    )

    override fun setTorchEnabled(enabled: Boolean): Boolean {
        torchEnabled = enabled
        return true
    }

    override fun clearAppCache(): Long = 16L * 1024L * 1024L

    override fun loadVirtualFiles(): List<com.example.device.VirtualFileRecord> = records.toList()

    override fun computeVirtualStorageStats(files: List<com.example.device.VirtualFileRecord>) =
        com.example.device.VirtualStorageStats(
            totalFilesCount = files.size,
            totalUsedBytes = files.sumOf { it.sizeBytes },
            photosBytes = files.filter { it.category == "Images" }.sumOf { it.sizeBytes },
            audioBytes = files.filter { it.category == "Audio" }.sumOf { it.sizeBytes },
            docsBytes = files.filter { it.category == "Documents" }.sumOf { it.sizeBytes },
        )

    override fun importFromUri(uri: android.net.Uri): Result<com.example.device.VirtualFileRecord> {
        val rec = com.example.device.VirtualFileRecord(
            id = "imp_${records.size + 1}",
            name = uri.lastPathSegment ?: "document.pdf",
            category = "Documents",
            sizeBytes = 2048L,
            sizeLabel = "2 Ko",
            dateLabel = "Maintenant",
            localPath = "/tmp/imp_${records.size + 1}",
            mimeType = "application/pdf",
        )
        records.add(0, rec)
        return Result.success(rec)
    }

    override fun createPhotoOutputFile(): java.io.File = java.io.File("/tmp/omissi_test_photo.jpg")

    override fun registerCapturedPhoto(file: java.io.File, modeLabel: String): com.example.device.VirtualFileRecord {
        val rec = com.example.device.VirtualFileRecord(
            id = "photo_${records.size + 1}",
            name = "Photo_${modeLabel}.jpg",
            category = "Images",
            sizeBytes = 4096L,
            sizeLabel = "4 Ko",
            dateLabel = "Maintenant",
            localPath = file.absolutePath,
            mimeType = "image/jpeg",
        )
        records.add(0, rec)
        return rec
    }

    override fun createAudioOutputFile(prefix: String): java.io.File = java.io.File("/tmp/${prefix}_test.m4a")

    override fun registerAudioRecording(file: java.io.File, title: String, durationSec: Int): com.example.device.VirtualFileRecord {
        val rec = com.example.device.VirtualFileRecord(
            id = "audio_${records.size + 1}",
            name = "$title.m4a",
            category = "Audio",
            sizeBytes = 8192L,
            sizeLabel = "8 Ko",
            dateLabel = "Maintenant",
            localPath = file.absolutePath,
            mimeType = "audio/mp4",
            durationSec = durationSec,
        )
        records.add(0, rec)
        return rec
    }

    override fun deleteVirtualFile(localPath: String): Boolean {
        return records.removeAll { it.localPath == localPath }
    }

    override fun exportVirtualFile(localPath: String, destUri: android.net.Uri) = Result.success(Unit)

    override fun saveVirtualBytes(
        fileName: String,
        mimeType: String?,
        bytes: ByteArray,
    ): Result<com.example.device.VirtualFileRecord> {
        lastSavedBytes = bytes
        val path = "/tmp/${fileName}_${records.size + 1}"
        payloadByPath[path] = bytes
        val rec = com.example.device.VirtualFileRecord(
            id = "drop_${records.size + 1}",
            name = fileName,
            category = com.example.device.categorizeMimeType(mimeType, fileName),
            sizeBytes = bytes.size.toLong(),
            sizeLabel = com.example.device.formatBytesFr(bytes.size.toLong()),
            dateLabel = "Maintenant",
            localPath = path,
            mimeType = mimeType ?: "application/octet-stream",
        )
        records.add(0, rec)
        return Result.success(rec)
    }

    override fun prepareBytesForCloudDrop(
        localPath: String,
        mimeType: String?,
    ): Result<Pair<ByteArray, String>> {
        val bytes = payloadByPath[localPath] ?: "dummy".toByteArray()
        return Result.success(bytes to (mimeType ?: "application/octet-stream"))
    }

    override fun prepareBytesForPersonalCloud(
        localPath: String,
        mimeType: String?,
        maxCloudBytes: Long,
    ): Result<Triple<ByteArray, String, String>> {
        val bytes = payloadByPath[localPath] ?: "dummy".toByteArray()
        val name = records.find { it.localPath == localPath }?.name ?: "fichier_cloud.bin"
        return Result.success(Triple(bytes, mimeType ?: "application/octet-stream", name))
    }

    override fun prepareUriForPersonalCloud(
        uri: android.net.Uri,
        maxCloudBytes: Long,
    ): Result<Triple<ByteArray, String, String>> {
        val name = uri.lastPathSegment ?: "import_cloud.pdf"
        return Result.success(Triple("uri_payload".toByteArray(), "application/pdf", name))
    }
}

private class FakeVirtualAppStore : com.example.ui.phone.LocalVirtualAppStore {
    private var storedApps: List<com.example.ui.phone.VirtualInstalledApp> = emptyList()
    override fun loadApps() = storedApps
    override fun saveApps(apps: List<com.example.ui.phone.VirtualInstalledApp>) {
        storedApps = apps
    }
}

private class FakePinStore : com.example.ui.phone.LocalPinStore {
    var savedPin: String = ""
    var savedConfigured: Boolean = false

    override fun loadPinConfig(): com.example.ui.phone.StoredPinConfig? {
        return if (savedConfigured && savedPin.length == 4) {
            com.example.ui.phone.StoredPinConfig(savedPin, true)
        } else null
    }

    override fun savePinConfig(pin: String, configured: Boolean) {
        savedPin = pin
        savedConfigured = configured
    }
}

private class FakeCloudSync(
    private var failNextUpdate: Boolean = false,
) : com.example.cloud.OmissiCloudSync {
    val addedNotes = mutableListOf<com.example.ui.phone.NoteItem>()
    val addedFiles = mutableListOf<com.example.ui.phone.FileEntry>()
    val profileUpdates = mutableMapOf<String, Any>()
    val cloudProviderStates = mutableMapOf<String, Boolean>()
    private val sharedDrops = mutableMapOf<String, com.example.cloud.OmissiSharedDropDoc>()
    var seedCompleted = false
    var seedCompletedBeforeFirstUpdate = false

    override fun observeProfile(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<com.example.cloud.OmissiProfileDoc?>()

    override fun observeNotes(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiNoteDoc>>()

    override fun observeTasks(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiTaskDoc>>()

    override fun observeSecrets(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiSecretDoc>>()

    override fun observeFiles(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiFileDoc>>()

    override fun observeCloudProviders(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiCloudProviderDoc>>()

    private val personalCloudFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.cloud.OmissiPersonalCloudFileDoc>>(emptyList())
    private val personalCloudPayloads = mutableMapOf<String, ByteArray>()
    val savedShopProducts = mutableListOf<com.example.ui.phone.ShopSupplement>()
    val savedOrders = mutableListOf<com.example.ui.phone.ShopOrder>()
    var savedShopProfile: com.example.ui.phone.DistributorProfile? = null

    override fun observePersonalCloudFiles(userId: String) = personalCloudFlow

    override fun observeShopProfile(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<com.example.cloud.OmissiShopProfileDoc?>()

    override fun observeShopProducts(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiShopProductDoc>>()

    override fun observeShopOrders(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<List<com.example.cloud.OmissiShopOrderDoc>>()

    var savedSiteProject: com.example.ui.phone.WebsiteProject? = null
    var savedSiteHighlightsJson: String = "[]"
    val protectedDevicesFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.cloud.OmissiProtectedDeviceDoc>>(emptyList())
    private val pingsByDevice = mutableMapOf<String, kotlinx.coroutines.flow.MutableStateFlow<List<com.example.cloud.OmissiDevicePingDoc>>>()

    override fun observeSiteProject(userId: String) =
        kotlinx.coroutines.flow.emptyFlow<com.example.cloud.OmissiSiteProjectDoc?>()

    override fun observeProtectedDevices(userId: String) = protectedDevicesFlow

    override fun observeDevicePings(userId: String, deviceId: String) =
        pingsByDevice.getOrPut(deviceId) { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }

    override suspend fun ensureInitialWorkspace(
        userId: String,
        displayName: String?,
        initialNotes: List<com.example.ui.phone.NoteItem>,
        initialTasks: List<com.example.ui.phone.TodoTask>,
        initialSecrets: List<com.example.ui.phone.VaultSecret>,
        initialFiles: List<com.example.ui.phone.FileEntry>,
    ): Result<Unit> {
        seedCompleted = true
        return Result.success(Unit)
    }

    override suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        if (profileUpdates.isEmpty()) {
            seedCompletedBeforeFirstUpdate = seedCompleted
        }
        if (failNextUpdate) {
            failNextUpdate = false
            return Result.failure(IllegalStateException("Simulated transient failure"))
        }
        profileUpdates.putAll(fields)
        return Result.success(Unit)
    }

    override suspend fun addNote(userId: String, note: com.example.ui.phone.NoteItem): Result<Unit> {
        addedNotes.add(note)
        return Result.success(Unit)
    }

    override suspend fun deleteNote(userId: String, noteId: String) = Result.success(Unit)
    override suspend fun addTask(userId: String, task: com.example.ui.phone.TodoTask) = Result.success(Unit)
    override suspend fun toggleTask(userId: String, taskId: String, done: Boolean) = Result.success(Unit)
    override suspend fun deleteTask(userId: String, taskId: String) = Result.success(Unit)
    override suspend fun addSecret(userId: String, secret: com.example.ui.phone.VaultSecret) = Result.success(Unit)
    override suspend fun addFile(userId: String, file: com.example.ui.phone.FileEntry): Result<Unit> {
        addedFiles.add(file)
        return Result.success(Unit)
    }

    override suspend fun deleteFile(userId: String, fileId: String) = Result.success(Unit)

    override suspend fun setCloudProviderEnabled(userId: String, providerId: String, enabled: Boolean): Result<Unit> {
        cloudProviderStates[providerId] = enabled
        return Result.success(Unit)
    }

    override suspend fun uploadPersonalCloudFile(
        userId: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<com.example.cloud.OmissiPersonalCloudFileDoc> {
        val id = "pc_${personalCloudPayloads.size + 1}"
        personalCloudPayloads[id] = bytes
        val doc = com.example.cloud.OmissiPersonalCloudFileDoc(
            id = id,
            userId = userId,
            name = fileName,
            mimeType = mimeType,
            category = category,
            sizeBytes = bytes.size.toLong(),
            sizeLabel = com.example.device.formatBytesFr(bytes.size.toLong()),
            chunkCount = 1,
        )
        personalCloudFlow.value = listOf(doc) + personalCloudFlow.value
        return Result.success(doc)
    }

    override suspend fun downloadPersonalCloudFile(userId: String, cloudFileId: String): Result<ByteArray> {
        val bytes = personalCloudPayloads[cloudFileId]
            ?: return Result.failure(IllegalArgumentException("Fichier introuvable"))
        return Result.success(bytes)
    }

    override suspend fun deletePersonalCloudFile(userId: String, cloudFileId: String): Result<Unit> {
        personalCloudPayloads.remove(cloudFileId)
        personalCloudFlow.value = personalCloudFlow.value.filterNot { it.id == cloudFileId }
        return Result.success(Unit)
    }

    override suspend fun publishSharedDrop(
        userId: String,
        senderName: String,
        fileName: String,
        mimeType: String,
        category: String,
        sizeBytes: Long,
        payloadBase64: String,
    ): Result<String> {
        val code = "OM${1000 + sharedDrops.size}"
        sharedDrops[code] = com.example.cloud.OmissiSharedDropDoc(
            shareCode = code,
            senderUid = userId,
            senderName = senderName,
            fileName = fileName,
            mimeType = mimeType,
            category = category,
            sizeBytes = sizeBytes,
            payloadBase64 = payloadBase64,
        )
        return Result.success(code)
    }

    override suspend fun fetchSharedDrop(shareCode: String): Result<com.example.cloud.OmissiSharedDropDoc> {
        val doc = sharedDrops[shareCode]
            ?: return Result.failure(IllegalArgumentException("Code introuvable"))
        return Result.success(doc)
    }

    override suspend fun ensureInitialShopCatalog(
        userId: String,
        defaultProfile: com.example.ui.phone.DistributorProfile,
        defaultProducts: List<com.example.ui.phone.ShopSupplement>,
    ) = Result.success(Unit)

    override suspend fun upsertShopProfile(
        userId: String,
        profile: com.example.ui.phone.DistributorProfile,
    ): Result<Unit> {
        savedShopProfile = profile
        return Result.success(Unit)
    }

    override suspend fun saveShopProduct(
        userId: String,
        product: com.example.ui.phone.ShopSupplement,
    ): Result<Unit> {
        savedShopProducts.removeAll { it.id == product.id }
        savedShopProducts.add(product)
        return Result.success(Unit)
    }

    override suspend fun deleteShopProduct(userId: String, productId: String): Result<Unit> {
        savedShopProducts.removeAll { it.id == productId }
        return Result.success(Unit)
    }

    override suspend fun createShopOrder(
        userId: String,
        order: com.example.ui.phone.ShopOrder,
    ): Result<Unit> {
        savedOrders.add(order)
        return Result.success(Unit)
    }

    override suspend fun updateShopOrderStatus(userId: String, orderId: String, status: String): Result<Unit> {
        val idx = savedOrders.indexOfFirst { it.id == orderId }
        if (idx >= 0) savedOrders[idx] = savedOrders[idx].copy(status = status)
        return Result.success(Unit)
    }

    override suspend fun deleteShopOrder(userId: String, orderId: String): Result<Unit> {
        savedOrders.removeAll { it.id == orderId }
        return Result.success(Unit)
    }

    override suspend fun upsertSiteProject(
        userId: String,
        project: com.example.ui.phone.WebsiteProject,
        highlightsJson: String,
    ): Result<Unit> {
        savedSiteProject = project
        savedSiteHighlightsJson = highlightsJson
        return Result.success(Unit)
    }

    override suspend fun upsertProtectedDevice(
        userId: String,
        device: com.example.antitheft.ProtectedDevice,
    ): Result<Unit> {
        val doc = com.example.cloud.OmissiProtectedDeviceDoc(
            id = device.id,
            userId = userId,
            deviceName = device.deviceName,
            modelLabel = device.modelLabel,
            protectionEnabled = device.protectionEnabled,
            lostMode = device.lostMode,
            lostMessage = device.lostMessage,
            emergencyPhone = device.emergencyPhone,
            ringAlarm = device.ringAlarm,
            latitude = device.latitude,
            longitude = device.longitude,
            accuracyMeters = device.accuracyMeters.toDouble(),
            batteryLevel = device.batteryLevel,
            charging = device.charging,
            networkType = device.networkType,
            lastSeenLabel = device.lastSeenLabel,
        )
        protectedDevicesFlow.value = listOf(doc) + protectedDevicesFlow.value.filterNot { it.id == device.id }
        return Result.success(Unit)
    }

    override suspend fun updateProtectedDeviceFlags(
        userId: String,
        deviceId: String,
        fields: Map<String, Any>,
    ): Result<Unit> {
        protectedDevicesFlow.value = protectedDevicesFlow.value.map { doc ->
            if (doc.id != deviceId) {
                doc
            } else {
                doc.copy(
                    deviceName = (fields["deviceName"] as? String) ?: doc.deviceName,
                    protectionEnabled = (fields["protectionEnabled"] as? Boolean) ?: doc.protectionEnabled,
                    lostMode = (fields["lostMode"] as? Boolean) ?: doc.lostMode,
                    lostMessage = (fields["lostMessage"] as? String) ?: doc.lostMessage,
                    emergencyPhone = (fields["emergencyPhone"] as? String) ?: doc.emergencyPhone,
                    ringAlarm = (fields["ringAlarm"] as? Boolean) ?: doc.ringAlarm,
                )
            }
        }
        return Result.success(Unit)
    }

    override suspend fun recordDevicePing(
        userId: String,
        deviceId: String,
        ping: com.example.antitheft.DeviceLocationPing,
    ): Result<Unit> {
        val flow = pingsByDevice.getOrPut(deviceId) { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }
        val doc = com.example.cloud.OmissiDevicePingDoc(
            id = ping.id,
            userId = userId,
            latitude = ping.latitude,
            longitude = ping.longitude,
            accuracyMeters = ping.accuracyMeters.toDouble(),
            batteryLevel = ping.batteryLevel,
            charging = ping.charging,
            networkType = ping.networkType,
            source = ping.source,
            recordedLabel = ping.recordedLabel,
        )
        flow.value = listOf(doc) + flow.value
        return Result.success(Unit)
    }

    override suspend fun deleteProtectedDevice(
        userId: String,
        deviceId: String,
    ): Result<Unit> {
        protectedDevicesFlow.value = protectedDevicesFlow.value.filterNot { it.id == deviceId }
        pingsByDevice.remove(deviceId)
        return Result.success(Unit)
    }
}

private class FakeAntiTheftStore(
    private var config: com.example.antitheft.LocalAntiTheftConfig = com.example.antitheft.LocalAntiTheftConfig(
        deviceId = "dev_test_01",
        deviceName = "Téléphone Test",
    ),
) : com.example.antitheft.LocalAntiTheftStore {
    private var pings: List<com.example.antitheft.DeviceLocationPing> = emptyList()
    override fun getOrCreateDeviceId() = config.deviceId
    override fun loadConfig(defaultDeviceName: String) = config
    override fun saveConfig(config: com.example.antitheft.LocalAntiTheftConfig) {
        this.config = config
    }
    override fun loadLocalPings() = pings
    override fun saveLocalPings(pings: List<com.example.antitheft.DeviceLocationPing>) {
        this.pings = pings
    }
}

private class FakeLocationProvider(
    var hasPermission: Boolean = true,
    var gpsEnabled: Boolean = true,
    var nextFix: com.example.antitheft.CapturedGpsFix? = null,
) : com.example.antitheft.AntiTheftLocationProvider {
    override fun hasLocationPermission() = hasPermission
    override fun isLocationEnabled() = gpsEnabled
    override suspend fun captureCurrentLocation(): Result<com.example.antitheft.CapturedGpsFix> {
        val fix = nextFix ?: return Result.failure(IllegalStateException("Pas de signal GPS"))
        return Result.success(fix)
    }
    override fun currentNetworkType() = "Wi-Fi"
    override fun openLocationSettings() {}
    override fun openInExternalMaps(latitude: Double, longitude: Double, label: String) = true
    override fun shareLocationText(summary: String) = true
    override fun dialEmergencyNumber(phone: String) = phone.isNotBlank()
}

private class FakeSiteStore : com.example.web.LocalSiteStore {
    var saved: com.example.ui.phone.WebsiteProject? = null
    override fun loadSite() = saved
    override fun saveSite(project: com.example.ui.phone.WebsiteProject) {
        saved = project
    }
}

private class FakeEmbeddedServerController : com.example.cloud.LocalEmbeddedServerController {
    override var isRunning: Boolean = false
    override var boundPort: Int = 8787
    var publishedHtml: String? = null

    override fun ensureRunningForUrl(serverUrl: String, authToken: String): Boolean {
        isRunning = true
        return true
    }

    override fun publishStaticWebsite(html: String): Boolean {
        publishedHtml = html
        return true
    }

    override fun stop() {
        isRunning = false
    }
}

private class FakeShopStore : com.example.shop.LocalShopStore {
    var savedProfile: com.example.ui.phone.DistributorProfile? = null
    var savedProducts: List<com.example.ui.phone.ShopSupplement> = emptyList()
    var savedOrders: List<com.example.ui.phone.ShopOrder> = emptyList()

    override fun loadState(): com.example.shop.PersistedShopState? = null
    override fun saveProfile(profile: com.example.ui.phone.DistributorProfile) {
        savedProfile = profile
    }
    override fun saveProducts(products: List<com.example.ui.phone.ShopSupplement>) {
        savedProducts = products
    }
    override fun saveOrders(orders: List<com.example.ui.phone.ShopOrder>) {
        savedOrders = orders
    }
}

private class FakeCustomServerStore : com.example.cloud.CustomServerConfigStore {
    private var config = com.example.cloud.CustomServerConfig()
    override fun loadConfig() = config
    override fun saveConfig(config: com.example.cloud.CustomServerConfig) {
        this.config = config
    }
}

private class FakeSelfHostedCloudClient(
    private val serverName: String = "Serveur Test",
    private val totalBytes: Long = 1000L * 1024L * 1024L * 1024L,
    private val failHealthError: String? = null,
) : com.example.cloud.SelfHostedCloudClient {
    private val files = mutableListOf<com.example.cloud.SelfHostedCloudFile>()
    private val payloads = mutableMapOf<String, ByteArray>()

    override suspend fun testHealth(serverUrl: String, authToken: String): Result<com.example.cloud.SelfHostedHealth> =
        if (failHealthError != null) {
            Result.failure(java.io.IOException(failHealthError))
        } else {
            Result.success(
                com.example.cloud.SelfHostedHealth(
                    serverName = serverName,
                    usedBytes = payloads.values.sumOf { it.size.toLong() },
                    totalBytes = totalBytes,
                ),
            )
        }

    override suspend fun listFiles(serverUrl: String, authToken: String): Result<List<com.example.cloud.SelfHostedCloudFile>> =
        Result.success(files.toList())

    override suspend fun uploadFile(
        serverUrl: String,
        authToken: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<com.example.cloud.SelfHostedCloudFile> {
        val id = "sh_${payloads.size + 1}"
        payloads[id] = bytes
        val item = com.example.cloud.SelfHostedCloudFile(
            id = id,
            name = fileName,
            mimeType = mimeType,
            category = category,
            sizeBytes = bytes.size.toLong(),
            dateLabel = "À l'instant",
        )
        files.add(0, item)
        return Result.success(item)
    }

    override suspend fun downloadFile(serverUrl: String, authToken: String, fileId: String): Result<ByteArray> {
        val bytes = payloads[fileId] ?: return Result.failure(IllegalArgumentException("Introuvable"))
        return Result.success(bytes)
    }

    override suspend fun deleteFile(serverUrl: String, authToken: String, fileId: String): Result<Unit> {
        payloads.remove(fileId)
        files.removeAll { it.id == fileId }
        return Result.success(Unit)
    }
}
