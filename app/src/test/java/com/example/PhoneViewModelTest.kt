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
        vm.openApp(PhoneAppId.MESSAGES)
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
}
