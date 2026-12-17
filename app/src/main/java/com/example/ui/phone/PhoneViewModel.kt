package com.example.ui.phone

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.cloud.CustomServerConfig
import com.example.cloud.CustomServerConfigStore
import com.example.cloud.HttpSelfHostedCloudClient
import com.example.cloud.LocalEmbeddedServerController
import com.example.cloud.OmissiCloudSync
import com.example.cloud.SelfHostedCloudClient
import com.example.cloud.SelfHostedCloudFile
import com.example.cloud.SelfHostedUrlValidator
import com.example.device.DeviceHardwareBridge
import com.example.device.OmissiBase64
import com.example.device.VirtualFileRecord
import com.example.device.categorizeMimeType
import com.example.device.formatBytesFr
import com.example.shop.LocalShopStore
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateStatus
import com.example.update.GitHubReleaseUpdateChecker
import com.example.web.LocalSiteStore
import com.example.web.WebsiteHtmlGenerator
import com.example.web.WebsiteSerialization
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StoredPinConfig(
    val pin: String,
    val configured: Boolean,
)

interface LocalPinStore {
    fun loadPinConfig(): StoredPinConfig?
    fun savePinConfig(pin: String, configured: Boolean)
}

class SharedPreferencesPinStore(
    context: Context,
    private val scopeKey: String = "local",
) : LocalPinStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "omissi_pin_prefs",
        Context.MODE_PRIVATE,
    )

    override fun loadPinConfig(): StoredPinConfig? {
        val configured = prefs.getBoolean("${scopeKey}_configured", false)
        val pin = prefs.getString("${scopeKey}_pin", null).orEmpty()
        if (!configured || pin.length != 4 || !pin.all(Char::isDigit)) return null
        return StoredPinConfig(pin = pin, configured = true)
    }

    override fun savePinConfig(pin: String, configured: Boolean) {
        prefs.edit()
            .putString("${scopeKey}_pin", pin)
            .putBoolean("${scopeKey}_configured", configured)
            .apply()
    }
}

interface LocalVirtualAppStore {
    fun loadApps(): List<VirtualInstalledApp>
    fun saveApps(apps: List<VirtualInstalledApp>)
}

class SharedPreferencesVirtualAppStore(
    context: Context,
    private val scopeKey: String = "local",
) : LocalVirtualAppStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "omissi_virtual_apps_prefs",
        Context.MODE_PRIVATE,
    )

    override fun loadApps(): List<VirtualInstalledApp> {
        val raw = prefs.getString("${scopeKey}_apps", null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val url = obj.optString("url")
                    if (id.isNotBlank() && name.isNotBlank() && url.isNotBlank()) {
                        add(
                            VirtualInstalledApp(
                                id = id,
                                name = name,
                                url = url,
                                category = obj.optString("category", "Web"),
                                accentColorArgb = obj.optLong("accentColorArgb", 0xFF2563EB),
                                iconLetter = obj.optString("iconLetter", name.take(1).uppercase(Locale.ROOT)),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveApps(apps: List<VirtualInstalledApp>) {
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(
                JSONObject().apply {
                    put("id", app.id)
                    put("name", app.name)
                    put("url", app.url)
                    put("category", app.category)
                    put("accentColorArgb", app.accentColorArgb)
                    put("iconLetter", app.iconLetter)
                },
            )
        }
        prefs.edit().putString("${scopeKey}_apps", arr.toString()).apply()
    }
}

class PhoneViewModel(
    private val cloudRepository: OmissiCloudSync? = null,
    private val currentUserId: String? = null,
    private val currentUserEmail: String? = null,
    private val currentUserDisplayName: String? = null,
    private val updateChecker: AppUpdateChecker? = GitHubReleaseUpdateChecker(),
    private val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    private val installedVersionName: String = BuildConfig.VERSION_NAME,
    private val localPinStore: LocalPinStore? = null,
    private val hardwareBridge: DeviceHardwareBridge? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val localVirtualAppStore: LocalVirtualAppStore? = null,
    private val customServerStore: CustomServerConfigStore? = null,
    private val selfHostedClient: SelfHostedCloudClient? = HttpSelfHostedCloudClient(),
    private val embeddedServerController: LocalEmbeddedServerController? = null,
    private val localShopStore: LocalShopStore? = null,
    private val localSiteStore: LocalSiteStore? = null,
    private val localAntiTheftStore: com.example.antitheft.LocalAntiTheftStore? = null,
    private val locationProvider: com.example.antitheft.AntiTheftLocationProvider? = null,
) : ViewModel() {

    private val initialPinConfig = localPinStore?.loadPinConfig()
        ?.takeIf { it.configured && it.pin.length == 4 && it.pin.all(Char::isDigit) }
    private val initialInstalledVirtualApps = localVirtualAppStore?.loadApps().orEmpty()
    private val initialShopState = localShopStore?.loadState()
    private val initialSiteOwnerName = initialShopState?.profile?.distributorName?.takeIf { it.isNotBlank() }
        ?: currentUserDisplayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: SampleNeoLifeData.defaultProfile.distributorName
    private val initialWebsiteProject = localSiteStore?.loadSite() ?: SampleWebsiteData.presetFor(
        template = SiteTemplateType.NEOLIFE_SHOP,
        ownerName = initialSiteOwnerName,
        whatsappPhone = initialShopState?.profile?.whatsappPhone.orEmpty(),
        email = currentUserEmail.orEmpty(),
    )
    private var currentCustomServerConfig: CustomServerConfig = customServerStore?.loadConfig() ?: CustomServerConfig()
    private val defaultPhysicalModelName: String = runCatching {
        listOfNotNull(android.os.Build.MANUFACTURER, android.os.Build.MODEL)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("unknown", ignoreCase = true) }
            .distinct()
            .joinToString(" ")
    }.getOrDefault("").ifBlank { "Mon Téléphone OMISSI" }
    private var currentAntiTheftConfig: com.example.antitheft.LocalAntiTheftConfig =
        localAntiTheftStore?.loadConfig(defaultPhysicalModelName)
            ?: com.example.antitheft.LocalAntiTheftConfig(
                deviceId = "dev_local_omissi",
                deviceName = defaultPhysicalModelName,
            )
    private var localAntiTheftPings: List<com.example.antitheft.DeviceLocationPing> =
        localAntiTheftStore?.loadLocalPings().orEmpty()
    private var cloudProtectedDevices: List<com.example.antitheft.ProtectedDevice> = emptyList()

    private val _uiState = MutableStateFlow(
        PhoneUiState(
            cloudAccountEmail = currentUserEmail,
            cloudSyncActive = cloudRepository != null && !currentUserId.isNullOrBlank(),
            appVersionLabel = "v$installedVersionName (build $installedVersionCode)",
            vaultPin = initialPinConfig?.pin.orEmpty(),
            isPinConfigured = initialPinConfig != null,
            installedVirtualApps = initialInstalledVirtualApps,
            customServerEnabled = currentCustomServerConfig.enabled && currentCustomServerConfig.serverUrl.isNotBlank(),
            customServerUrl = currentCustomServerConfig.serverUrl,
            customServerHasToken = currentCustomServerConfig.authToken.isNotBlank(),
            shopProfile = initialShopState?.profile ?: SampleNeoLifeData.defaultProfile.copy(
                distributorName = currentUserDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: SampleNeoLifeData.defaultProfile.distributorName,
            ),
            shopProducts = initialShopState?.products ?: SampleNeoLifeData.defaultProducts,
            shopOrders = initialShopState?.orders.orEmpty(),
            websiteProject = initialWebsiteProject,
            currentAntiTheftDeviceId = currentAntiTheftConfig.deviceId,
            currentAntiTheftDeviceName = currentAntiTheftConfig.deviceName,
            currentAntiTheftProtectionEnabled = currentAntiTheftConfig.protectionEnabled,
            currentAntiTheftLostMode = currentAntiTheftConfig.lostMode,
            currentAntiTheftLostMessage = currentAntiTheftConfig.lostMessage,
            currentAntiTheftEmergencyPhone = currentAntiTheftConfig.emergencyPhone,
            isLocalLostModeActive = currentAntiTheftConfig.lostMode,
            hasAntiTheftLocationPermission = locationProvider?.hasLocationPermission() ?: false,
            isAntiTheftLocationEnabled = locationProvider?.isLocationEnabled() ?: false,
            protectedDevices = buildLocalProtectedFallback(currentAntiTheftConfig),
            selectedTrackedDeviceId = currentAntiTheftConfig.deviceId,
            selectedDevicePings = localAntiTheftPings,
        ),
    )
    val uiState: StateFlow<PhoneUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.FRANCE)
    private val secondsFormat = SimpleDateFormat("ss", Locale.FRANCE)
    private val dateFormat = SimpleDateFormat("EEEE d MMM", Locale.FRANCE)
    private var workspaceSeedJob: Job? = null
    private var shopSeedJob: Job? = null
    private var pingsObserverJob: Job? = null
    private var latestCloudFiles: List<FileEntry> = emptyList()
    private var firebasePersonalCloudFiles: List<PersonalCloudFile> = emptyList()
    private var selfHostedCloudFiles: List<PersonalCloudFile> = emptyList()

    init {
        startLiveClock()
        startStopwatchTicker()
        startMusicTicker()
        if (hardwareBridge != null) {
            refreshHardwareAndVirtualStorage()
            startHardwareTelemetryLoop()
        }
        startCloudSync()
        startAntiTheftHeartbeatLoop()
        if (currentCustomServerConfig.enabled && currentCustomServerConfig.serverUrl.isNotBlank()) {
            refreshSelfHostedCloud(silent = true)
        }
        checkForAppUpdates(silent = true)
    }

    override fun onCleared() {
        embeddedServerController?.stop()
        super.onCleared()
    }

    fun dismissVirtualStatusMessage() {
        _uiState.update { it.copy(virtualStatusMessage = null) }
    }

    fun refreshHardwareAndVirtualStorage() {
        val bridge = hardwareBridge ?: return
        viewModelScope.launch {
            val (telemetry, records, stats) = withContext(ioDispatcher) {
                val tel = bridge.readPhysicalTelemetry()
                val files = bridge.loadVirtualFiles()
                val vStats = bridge.computeVirtualStorageStats(files)
                Triple(tel, files, vStats)
            }
            applyVirtualRecordsAndTelemetry(telemetry, records, stats)
        }
    }

    private fun startHardwareTelemetryLoop() {
        val bridge = hardwareBridge ?: return
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val telemetry = withContext(ioDispatcher) { bridge.readPhysicalTelemetry() }
                _uiState.update { state ->
                    state.copy(
                        physicalTelemetry = telemetry,
                        ramTotalGb = telemetry.ramTotalGb,
                        ramUsedMb = telemetry.ramUsedMb,
                        storageTotalGb = telemetry.physicalStorageTotalGb,
                        storageCacheMb = telemetry.appCacheMb,
                        batteryLevel = telemetry.batteryLevel,
                        isCharging = telemetry.isCharging,
                        signalBars = telemetry.signalBars,
                    )
                }
            }
        }
    }

    private fun applyVirtualRecordsAndTelemetry(
        telemetry: com.example.device.PhysicalDeviceTelemetry,
        records: List<VirtualFileRecord>,
        stats: com.example.device.VirtualStorageStats,
    ) {
        val virtualFileEntries = records.map { rec ->
            FileEntry(
                id = rec.id,
                name = rec.name,
                category = rec.category,
                sizeLabel = rec.sizeLabel,
                dateLabel = rec.dateLabel,
                localPath = rec.localPath,
                mimeType = rec.mimeType,
                sizeBytes = rec.sizeBytes,
                durationSec = rec.durationSec,
                isVirtualDeviceFile = true,
            )
        }
        val virtualIds = virtualFileEntries.mapTo(mutableSetOf()) { it.id }
        val mergedFiles = if (latestCloudFiles.isEmpty()) {
            val baseSamples = SamplePhoneData.files.filterNot { it.id in virtualIds }
            virtualFileEntries + baseSamples
        } else {
            virtualFileEntries + latestCloudFiles.filterNot { it.id in virtualIds }
        }
        val virtualPhotos = records
            .filter { it.category == "Images" }
            .map { rec ->
                GalleryPhoto(
                    id = rec.id,
                    title = rec.name.substringBeforeLast('.'),
                    location = "Téléphone / OMISSI",
                    dateLabel = rec.dateLabel,
                    resolution = rec.sizeLabel,
                    gradientStart = Color(0xFF1E1B4B),
                    gradientEnd = Color(0xFFF59E0B),
                    accentColor = Color(0xFFFDE68A),
                    localPath = rec.localPath,
                )
            }
        val voiceNotes = records
            .filter { it.category == "Audio" }
            .map { rec ->
                VoiceNote(
                    id = rec.id,
                    title = rec.name.substringBeforeLast('.'),
                    durationSec = rec.durationSec.coerceAtLeast(1),
                    sizeLabel = rec.sizeLabel,
                    dateLabel = rec.dateLabel,
                    localPath = rec.localPath,
                )
            }
        _uiState.update { state ->
            state.copy(
                physicalTelemetry = telemetry,
                virtualStorageStats = stats,
                ramTotalGb = telemetry.ramTotalGb,
                ramUsedMb = telemetry.ramUsedMb,
                storageTotalGb = telemetry.physicalStorageTotalGb,
                storageCacheMb = telemetry.appCacheMb,
                batteryLevel = telemetry.batteryLevel,
                isCharging = telemetry.isCharging,
                signalBars = telemetry.signalBars,
                files = mergedFiles,
                galleryPhotos = virtualPhotos + SamplePhoneData.photos,
                voiceNotes = voiceNotes,
            )
        }
    }

    fun dismissCloudError() {
        _uiState.update { it.copy(cloudSyncError = null) }
    }

    fun dismissUpdateBanner() {
        _uiState.update { it.copy(updateBannerDismissed = true) }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        val checker = updateChecker ?: return
        if (!silent) {
            _uiState.update { it.copy(appUpdateStatus = AppUpdateStatus.Checking) }
        }
        viewModelScope.launch {
            val result = checker.fetchLatestUpdate()
            result.onSuccess { remote ->
                if (remote != null && remote.versionCode > installedVersionCode) {
                    _uiState.update {
                        it.copy(
                            appUpdateStatus = AppUpdateStatus.UpdateAvailable(remote),
                            updateBannerDismissed = false,
                        )
                    }
                } else if (!silent) {
                    _uiState.update { it.copy(appUpdateStatus = AppUpdateStatus.UpToDate) }
                }
            }.onFailure { err ->
                if (!silent) {
                    _uiState.update {
                        it.copy(
                            appUpdateStatus = AppUpdateStatus.Error(
                                err.localizedMessage ?: "Vérification impossible hors ligne",
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun startCloudSync() {
        val repo = cloudRepository ?: return
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return

        workspaceSeedJob = viewModelScope.launch {
            val seedResult = repo.ensureInitialWorkspace(
                userId = uid,
                displayName = currentUserDisplayName,
                initialNotes = SamplePhoneData.notes,
                initialTasks = SamplePhoneData.tasks,
                initialSecrets = SamplePhoneData.vaultSecrets,
                initialFiles = SamplePhoneData.files,
            )
            seedResult.onSuccess {
                _uiState.update { it.copy(cloudSyncError = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(cloudSyncError = err.localizedMessage ?: "Synchronisation cloud indisponible")
                }
            }
        }

        repo.observeProfile(uid)
            .onEach { profile ->
                if (profile != null) {
                    val space = enumValues<PhoneSpace>().firstOrNull { it.name == profile.activeSpace }
                        ?: PhoneSpace.PERSONAL
                    val validRemotePin = profile.vaultPin.takeIf { it.length == 4 && it.all(Char::isDigit) }
                    val remoteConfigured = profile.pinConfigured
                        ?: (validRemotePin != null && validRemotePin != "1234" && validRemotePin != "0000")
                    if (remoteConfigured && validRemotePin != null) {
                        localPinStore?.savePinConfig(validRemotePin, true)
                    }
                    _uiState.update { state ->
                        val resolvedConfigured = remoteConfigured || state.isPinConfigured
                        val resolvedPin = when {
                            remoteConfigured && validRemotePin != null -> validRemotePin
                            state.isPinConfigured && state.vaultPin.length == 4 -> state.vaultPin
                            else -> ""
                        }
                        state.copy(
                            vaultPin = resolvedPin,
                            isPinConfigured = resolvedConfigured,
                            activeSpace = space,
                            isWorkProfilePaused = profile.workProfilePaused,
                            isDarkTheme = profile.darkTheme,
                            isWifiEnabled = profile.wifiEnabled,
                            isBluetoothEnabled = profile.bluetoothEnabled,
                            brightness = profile.brightness.toFloat().coerceIn(0.2f, 1.0f),
                            ramUsedMb = if (hardwareBridge != null) state.ramUsedMb else profile.ramUsedMb.toInt().coerceIn(1000, 8192),
                            storageCacheMb = if (hardwareBridge != null) state.storageCacheMb else profile.storageCacheMb.toInt().coerceIn(0, 16384),
                            storageDocsGb = profile.storageDocsGb.toFloat().coerceIn(0f, 128f),
                            lastMemoryCleanupLabel = profile.lastCleanupLabel ?: state.lastMemoryCleanupLabel,
                            cloudSyncActive = true,
                            cloudSyncError = null,
                        )
                    }
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeNotes(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        NoteItem(
                            id = doc.id,
                            title = doc.title,
                            content = doc.content,
                            updatedAt = doc.updatedLabel,
                            tagColor = Color(doc.tagColorArgb.toInt()),
                        )
                    }
                _uiState.update { it.copy(notes = mapped) }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeTasks(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        TodoTask(
                            id = doc.id,
                            title = doc.title,
                            dueLabel = doc.dueLabel,
                            done = doc.done,
                        )
                    }
                _uiState.update { it.copy(tasks = mapped) }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeSecrets(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        VaultSecret(
                            id = doc.id,
                            title = doc.title,
                            category = doc.category,
                            secretValue = doc.secretValue,
                            updatedAt = doc.updatedLabel,
                        )
                    }
                _uiState.update { it.copy(vaultSecrets = mapped) }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeFiles(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        FileEntry(
                            id = doc.id,
                            name = doc.name,
                            category = doc.category,
                            sizeLabel = doc.sizeLabel,
                            dateLabel = doc.dateLabel,
                        )
                    }
                latestCloudFiles = mapped
                _uiState.update { state ->
                    val localVirtual = state.files.filter { it.isVirtualDeviceFile }
                    val localIds = localVirtual.mapTo(mutableSetOf()) { it.id }
                    state.copy(files = localVirtual + mapped.filterNot { it.id in localIds })
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeCloudProviders(uid)
            .onEach { docs ->
                val enabledIds = docs.filter { it.enabled }.map { it.providerId }.toSet()
                _uiState.update { it.copy(activeCloudProviderIds = enabledIds) }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        val cloudDateFormatter = SimpleDateFormat("dd MMM • HH:mm", Locale.FRANCE)
        repo.observePersonalCloudFiles(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        val dateLabel = doc.createdAt?.toDate()?.let { cloudDateFormatter.format(it) } ?: "À l'instant"
                        PersonalCloudFile(
                            id = doc.id,
                            name = doc.name,
                            mimeType = doc.mimeType,
                            category = doc.category,
                            sizeBytes = doc.sizeBytes,
                            sizeLabel = doc.sizeLabel,
                            dateLabel = dateLabel,
                            chunkCount = doc.chunkCount,
                        )
                    }
                firebasePersonalCloudFiles = mapped
                _uiState.update { state ->
                    if (state.customServerEnabled) state else state.copy(personalCloudFiles = mapped)
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        shopSeedJob = viewModelScope.launch {
            repo.ensureInitialShopCatalog(
                userId = uid,
                defaultProfile = _uiState.value.shopProfile,
                defaultProducts = _uiState.value.shopProducts,
            )
        }

        repo.observeShopProfile(uid)
            .onEach { doc ->
                if (doc != null) {
                    val mapped = DistributorProfile(
                        distributorName = doc.distributorName.ifBlank { "Distributeur Indépendant" },
                        distributorId = doc.distributorId,
                        whatsappPhone = doc.whatsappPhone,
                        currency = doc.currency.ifBlank { "FCFA" },
                        shopTagline = doc.shopTagline,
                        officialPortalUrl = doc.officialPortalUrl,
                    )
                    localShopStore?.saveProfile(mapped)
                    _uiState.update { it.copy(shopProfile = mapped) }
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeShopProducts(uid)
            .onEach { docs ->
                if (docs.isEmpty() && shopSeedJob?.isActive == true) return@onEach
                val mapped = docs
                    .sortedWith(compareBy<com.example.cloud.OmissiShopProductDoc> { it.category }.thenBy { it.name })
                    .map { doc ->
                        ShopSupplement(
                            id = doc.id,
                            name = doc.name,
                            category = doc.category,
                            description = doc.description,
                            priceAmount = doc.priceAmount,
                            unitLabel = doc.unitLabel,
                            stockCount = doc.stockCount,
                            inStock = doc.inStock,
                            accentArgb = doc.accentArgb,
                        )
                    }
                if (mapped.isNotEmpty() || docs.isEmpty()) {
                    localShopStore?.saveProducts(mapped)
                    _uiState.update { it.copy(shopProducts = mapped) }
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeShopOrders(uid)
            .onEach { docs ->
                val mapped = docs
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .map { doc ->
                        ShopOrder(
                            id = doc.id,
                            customerName = doc.customerName,
                            customerPhone = doc.customerPhone,
                            deliveryAddress = doc.deliveryAddress,
                            itemsSummary = doc.itemsSummary,
                            totalAmount = doc.totalAmount,
                            currency = doc.currency,
                            status = doc.status,
                            dateLabel = doc.dateLabel,
                        )
                    }
                localShopStore?.saveOrders(mapped)
                _uiState.update { it.copy(shopOrders = mapped) }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeSiteProject(uid)
            .onEach { doc ->
                if (doc != null) {
                    val template = enumValues<SiteTemplateType>()
                        .firstOrNull { it.code == doc.templateType }
                        ?: SiteTemplateType.NEOLIFE_SHOP
                    val theme = enumValues<SiteThemePreset>()
                        .firstOrNull { it.code == doc.themePreset }
                        ?: SiteThemePreset.EMERALD
                    val mapped = WebsiteProject(
                        id = doc.id.ifBlank { "main_site" },
                        siteName = doc.siteName.ifBlank { "Mon Site Web" },
                        templateType = template,
                        headline = doc.headline,
                        subheadline = doc.subheadline,
                        aboutText = doc.aboutText,
                        ctaLabel = doc.ctaLabel.ifBlank { "Me contacter" },
                        whatsappPhone = doc.whatsappPhone,
                        contactEmail = doc.contactEmail,
                        cityCountry = doc.cityCountry,
                        themePreset = theme,
                        highlights = WebsiteSerialization.parseHighlightsJson(doc.highlightsJson),
                        includeNeoLifeCatalog = doc.includeNeoLifeCatalog,
                    )
                    localSiteStore?.saveSite(mapped)
                    _uiState.update { it.copy(websiteProject = mapped) }
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)

        repo.observeProtectedDevices(uid)
            .onEach { docs ->
                val currentId = currentAntiTheftConfig.deviceId
                val mapped = docs.map { doc ->
                    val epochMs = doc.updatedAt?.toDate()?.time
                        ?: doc.createdAt?.toDate()?.time
                        ?: 0L
                    com.example.antitheft.ProtectedDevice(
                        id = doc.id,
                        deviceName = doc.deviceName.ifBlank { "Téléphone OMISSI" },
                        modelLabel = doc.modelLabel.ifBlank { "Android" },
                        protectionEnabled = doc.protectionEnabled,
                        lostMode = doc.lostMode,
                        lostMessage = doc.lostMessage.ifBlank {
                            com.example.antitheft.LocalAntiTheftConfig.DEFAULT_LOST_MESSAGE
                        },
                        emergencyPhone = doc.emergencyPhone,
                        ringAlarm = doc.ringAlarm,
                        latitude = doc.latitude,
                        longitude = doc.longitude,
                        accuracyMeters = doc.accuracyMeters.toFloat(),
                        batteryLevel = doc.batteryLevel,
                        charging = doc.charging,
                        networkType = doc.networkType.ifBlank { "Inconnu" },
                        lastSeenLabel = doc.lastSeenLabel.ifBlank { "À l'instant" },
                        lastSeenEpochMs = epochMs,
                        isCurrentDevice = doc.id == currentId,
                    )
                }.sortedWith(
                    compareByDescending<com.example.antitheft.ProtectedDevice> { it.isCurrentDevice }
                        .thenByDescending { it.lastSeenEpochMs },
                )
                cloudProtectedDevices = mapped
                val currentRemote = mapped.firstOrNull { it.id == currentId }
                if (currentRemote != null) {
                    currentAntiTheftConfig = currentAntiTheftConfig.copy(
                        deviceName = currentRemote.deviceName,
                        protectionEnabled = currentRemote.protectionEnabled,
                        lostMode = currentRemote.lostMode,
                        lostMessage = currentRemote.lostMessage,
                        emergencyPhone = currentRemote.emergencyPhone,
                    )
                    localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
                }
                val prevSelected = _uiState.value.selectedTrackedDeviceId
                val nextSelected = mapped.firstOrNull { it.id == prevSelected }?.id
                    ?: mapped.firstOrNull()?.id
                    ?: currentId
                _uiState.update { state ->
                    state.copy(
                        protectedDevices = if (mapped.isNotEmpty()) mapped else buildLocalProtectedFallback(currentAntiTheftConfig),
                        selectedTrackedDeviceId = nextSelected,
                        currentAntiTheftDeviceName = currentAntiTheftConfig.deviceName,
                        currentAntiTheftProtectionEnabled = currentAntiTheftConfig.protectionEnabled,
                        currentAntiTheftLostMode = currentRemote?.lostMode ?: currentAntiTheftConfig.lostMode,
                        currentAntiTheftLostMessage = currentRemote?.lostMessage ?: currentAntiTheftConfig.lostMessage,
                        currentAntiTheftEmergencyPhone = currentRemote?.emergencyPhone ?: currentAntiTheftConfig.emergencyPhone,
                        isLocalAntiTheftAlarmActive = currentRemote?.ringAlarm ?: false,
                        isLocalLostModeActive = currentRemote?.lostMode ?: currentAntiTheftConfig.lostMode,
                    )
                }
                if (nextSelected != prevSelected || pingsObserverJob == null) {
                    observePingsForDevice(repo, uid, nextSelected)
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)
    }

    private fun handleCloudFlowError(error: Throwable) {
        if (error !is com.example.cloud.OmissiCloudSyncException) {
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        val message = error.localizedMessage
            ?: generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()?.localizedMessage
            ?: "Erreur de synchronisation cloud"
        _uiState.update {
            it.copy(cloudSyncError = message)
        }
    }

    private fun launchCloudWrite(block: suspend (OmissiCloudSync, String) -> Result<Unit>) {
        val repo = cloudRepository ?: return
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            workspaceSeedJob?.join()
            val result = block(repo, uid)
            result.onSuccess {
                _uiState.update { it.copy(cloudSyncError = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(cloudSyncError = err.localizedMessage ?: "Échec d'enregistrement cloud")
                }
            }
        }
    }

    private fun startLiveClock() {
        viewModelScope.launch {
            while (true) {
                val now = Date()
                val rawDate = dateFormat.format(now)
                val formattedDate = rawDate.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.FRANCE) else it.toString()
                }
                _uiState.update { state ->
                    state.copy(
                        currentTimeText = timeFormat.format(now),
                        currentSecondsText = secondsFormat.format(now),
                        currentDateText = formattedDate,
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun startStopwatchTicker() {
        viewModelScope.launch {
            while (true) {
                delay(50L)
                if (_uiState.value.isStopwatchRunning) {
                    _uiState.update { it.copy(stopwatchMillis = it.stopwatchMillis + 50L) }
                }
            }
        }
    }

    private fun startMusicTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                if (state.isMusicPlaying) {
                    val track = state.tracks[state.currentTrackIndex]
                    val nextSec = state.musicProgressSec + 1
                    if (nextSec >= track.durationSec) {
                        val nextIdx = (state.currentTrackIndex + 1) % state.tracks.size
                        _uiState.update { it.copy(currentTrackIndex = nextIdx, musicProgressSec = 0) }
                    } else {
                        _uiState.update { it.copy(musicProgressSec = nextSec) }
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openApp(appId: PhoneAppId) {
        _uiState.update { state ->
            val updatedRecents = (listOf(appId) + state.recentApps.filterNot { it == appId }).take(6)
            state.copy(
                activeApp = appId,
                splitScreenSecondaryApp = null,
                recentApps = updatedRecents,
                showRecents = false,
                isQuickSettingsOpen = false,
                isAppDrawerOpen = false,
                webLaunchUrl = if (appId == PhoneAppId.WEB_APP) com.example.ui.web.WebAppUiState.HOME_URL else state.webLaunchUrl,
                webLaunchTitle = if (appId == PhoneAppId.WEB_APP) "OMISSI Web" else state.webLaunchTitle,
                webPortalMode = if (appId == PhoneAppId.WEB_APP) false else state.webPortalMode,
                activeVirtualApp = if (appId == PhoneAppId.WEB_APP) null else state.activeVirtualApp,
            )
        }
    }

    fun openCloudPortal(provider: CloudStorageProvider) {
        _uiState.update { state ->
            val updatedRecents = (listOf(PhoneAppId.WEB_APP) + state.recentApps.filterNot { it == PhoneAppId.WEB_APP }).take(6)
            state.copy(
                activeApp = PhoneAppId.WEB_APP,
                recentApps = updatedRecents,
                showRecents = false,
                isQuickSettingsOpen = false,
                webLaunchUrl = provider.url,
                webLaunchTitle = provider.name,
                webPortalMode = true,
                activeVirtualApp = null,
            )
        }
    }

    fun openWebPortalUrl(url: String, title: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) return
        _uiState.update { state ->
            val updatedRecents = (listOf(PhoneAppId.WEB_APP) + state.recentApps.filterNot { it == PhoneAppId.WEB_APP }).take(6)
            state.copy(
                activeApp = PhoneAppId.WEB_APP,
                recentApps = updatedRecents,
                showRecents = false,
                isQuickSettingsOpen = false,
                webLaunchUrl = cleanUrl,
                webLaunchTitle = title.ifBlank { "Portail Web" },
                webPortalMode = false,
                activeVirtualApp = null,
            )
        }
    }

    fun installVirtualApp(catalogApp: StoreCatalogApp) {
        val normalizedUrl = normalizeVirtualAppUrl(catalogApp.url) ?: return
        val newApp = VirtualInstalledApp(
            id = catalogApp.id,
            name = catalogApp.name,
            url = normalizedUrl,
            category = catalogApp.category,
            accentColorArgb = catalogApp.accentColorArgb,
            iconLetter = catalogApp.iconLetter,
        )
        persistVirtualAppInstall(newApp)
    }

    fun installCustomVirtualApp(name: String, rawUrl: String, category: String = "Web"): Boolean {
        val cleanName = name.trim().take(28)
        val normalizedUrl = normalizeVirtualAppUrl(rawUrl) ?: return false
        if (cleanName.isEmpty()) return false
        val id = "vapp_${normalizedUrl.lowercase(Locale.ROOT).hashCode().toUInt()}"
        val letter = cleanName.take(2).uppercase(Locale.ROOT)
        val palette = listOf(0xFF2563EB, 0xFF10B981, 0xFFF59E0B, 0xFF8B5CF6, 0xFFEC4899, 0xFF0EA5E9)
        val color = palette[kotlin.math.abs(cleanName.hashCode()) % palette.size]
        val newApp = VirtualInstalledApp(
            id = id,
            name = cleanName,
            url = normalizedUrl,
            category = category.trim().ifBlank { "Web" },
            accentColorArgb = color,
            iconLetter = letter,
        )
        persistVirtualAppInstall(newApp)
        return true
    }

    private fun persistVirtualAppInstall(app: VirtualInstalledApp) {
        var nextApps: List<VirtualInstalledApp> = emptyList()
        _uiState.update { state ->
            val filtered = state.installedVirtualApps.filterNot {
                it.id == app.id || it.url.equals(app.url, ignoreCase = true)
            }
            nextApps = listOf(app) + filtered
            state.copy(
                installedVirtualApps = nextApps,
                virtualStatusMessage = "${app.name} installée dans votre téléphone virtuel OMISSI.",
            )
        }
        localVirtualAppStore?.saveApps(nextApps)
    }

    fun uninstallVirtualApp(appId: String) {
        var removedName: String? = null
        var nextApps: List<VirtualInstalledApp> = emptyList()
        _uiState.update { state ->
            removedName = state.installedVirtualApps.find { it.id == appId }?.name
            nextApps = state.installedVirtualApps.filterNot { it.id == appId }
            state.copy(
                installedVirtualApps = nextApps,
                activeVirtualApp = if (state.activeVirtualApp?.id == appId) null else state.activeVirtualApp,
                virtualStatusMessage = removedName?.let { "$it désinstallée d'OMISSI." },
            )
        }
        localVirtualAppStore?.saveApps(nextApps)
    }

    fun openVirtualApp(app: VirtualInstalledApp) {
        _uiState.update { state ->
            val updatedRecents = (listOf(PhoneAppId.WEB_APP) + state.recentApps.filterNot { it == PhoneAppId.WEB_APP }).take(6)
            state.copy(
                activeApp = PhoneAppId.WEB_APP,
                recentApps = updatedRecents,
                showRecents = false,
                isQuickSettingsOpen = false,
                isAppDrawerOpen = false,
                webLaunchUrl = app.url,
                webLaunchTitle = app.name,
                webPortalMode = true,
                activeVirtualApp = app,
            )
        }
    }

    private fun normalizeVirtualAppUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        return if (withScheme.contains('.') && !withScheme.contains(' ')) withScheme else null
    }

    fun toggleCloudProvider(providerId: String) {
        val currentlyEnabled = providerId in _uiState.value.activeCloudProviderIds
        val nextEnabled = !currentlyEnabled
        _uiState.update { state ->
            val nextSet = if (nextEnabled) {
                state.activeCloudProviderIds + providerId
            } else {
                state.activeCloudProviderIds - providerId
            }
            state.copy(activeCloudProviderIds = nextSet)
        }
        launchCloudWrite { repo, uid ->
            repo.setCloudProviderEnabled(uid, providerId, nextEnabled)
        }
    }

    fun goHome() {
        _uiState.update { state ->
            state.copy(
                activeApp = null,
                splitScreenSecondaryApp = null,
                showRecents = false,
                isQuickSettingsOpen = false,
                isAppDrawerOpen = false,
                activeThreadId = null,
                selectedPhotoId = null,
                activeCallNumber = null,
            )
        }
    }

    fun openAppDrawer() {
        _uiState.update {
            it.copy(
                isAppDrawerOpen = true,
                isQuickSettingsOpen = false,
                showRecents = false,
            )
        }
    }

    fun closeAppDrawer() {
        _uiState.update { it.copy(isAppDrawerOpen = false) }
    }

    fun toggleAppDrawer() {
        _uiState.update {
            it.copy(
                isAppDrawerOpen = !it.isAppDrawerOpen,
                isQuickSettingsOpen = false,
                showRecents = false,
            )
        }
    }

    fun toggleRecents() {
        _uiState.update { state ->
            state.copy(
                showRecents = !state.showRecents,
                isQuickSettingsOpen = false,
            )
        }
    }

    fun toggleQuickSettings() {
        _uiState.update { state ->
            state.copy(
                isQuickSettingsOpen = !state.isQuickSettingsOpen,
                showRecents = false,
            )
        }
    }

    fun closeQuickSettings() {
        _uiState.update { it.copy(isQuickSettingsOpen = false) }
    }

    fun lockScreen() {
        _uiState.update {
            it.copy(
                isScreenLocked = true,
                isQuickSettingsOpen = false,
                showRecents = false,
                isAppDrawerOpen = false,
                isPrivateSpaceUnlocked = false,
                privateSpaceEnteredPin = "",
                privateSpaceError = null,
            )
        }
    }

    fun unlockScreen() {
        _uiState.update { it.copy(isScreenLocked = false) }
    }

    // Espaces (Personnel / Travail / Privé)
    fun selectSpace(space: PhoneSpace) {
        _uiState.update { state ->
            state.copy(
                activeSpace = space,
                searchQuery = "",
                isAppDrawerOpen = false,
                privateSpaceError = null,
            )
        }
        launchCloudWrite { repo, uid ->
            repo.updateProfileFields(uid, mapOf("activeSpace" to space.name))
        }
    }

    fun toggleWorkProfilePaused() {
        val nextPaused = !_uiState.value.isWorkProfilePaused
        _uiState.update { it.copy(isWorkProfilePaused = nextPaused) }
        launchCloudWrite { repo, uid ->
            repo.updateProfileFields(uid, mapOf("workProfilePaused" to nextPaused))
        }
    }

    fun enterPrivateSpaceDigit(digit: String) {
        val current = _uiState.value
        if (current.isPrivateSpaceUnlocked || current.privateSpaceEnteredPin.length >= 4) return
        val nextPin = current.privateSpaceEnteredPin + digit
        if (nextPin.length < 4) {
            _uiState.update {
                it.copy(privateSpaceEnteredPin = nextPin, privateSpaceError = null)
            }
            return
        }
        if (!current.isPinConfigured) {
            if (!current.setupPinConfirming) {
                _uiState.update {
                    it.copy(
                        setupPinDraft = nextPin,
                        setupPinConfirming = true,
                        privateSpaceEnteredPin = "",
                        privateSpaceError = null,
                    )
                }
            } else if (nextPin == current.setupPinDraft) {
                _uiState.update {
                    it.copy(
                        vaultPin = nextPin,
                        isPinConfigured = true,
                        setupPinDraft = "",
                        setupPinConfirming = false,
                        privateSpaceEnteredPin = "",
                        isPrivateSpaceUnlocked = true,
                        privateSpaceError = null,
                    )
                }
                persistCustomPin(nextPin)
            } else {
                _uiState.update {
                    it.copy(
                        setupPinDraft = "",
                        setupPinConfirming = false,
                        privateSpaceEnteredPin = "",
                        privateSpaceError = "Les deux codes ne correspondent pas. Veuillez recommencer.",
                        privateSpaceShakeTick = it.privateSpaceShakeTick + 1,
                    )
                }
            }
        } else if (nextPin == current.vaultPin) {
            _uiState.update {
                it.copy(
                    privateSpaceEnteredPin = "",
                    isPrivateSpaceUnlocked = true,
                    privateSpaceError = null,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    privateSpaceEnteredPin = "",
                    privateSpaceError = "Code PIN incorrect. Veuillez réessayer.",
                    privateSpaceShakeTick = it.privateSpaceShakeTick + 1,
                )
            }
        }
    }

    fun backspacePrivateSpacePin() {
        _uiState.update {
            it.copy(
                privateSpaceEnteredPin = it.privateSpaceEnteredPin.dropLast(1),
                privateSpaceError = null,
            )
        }
    }

    fun clearPrivateSpacePin() {
        _uiState.update {
            it.copy(
                privateSpaceEnteredPin = "",
                privateSpaceError = null,
                setupPinDraft = if (!it.isPinConfigured) "" else it.setupPinDraft,
                setupPinConfirming = if (!it.isPinConfigured) false else it.setupPinConfirming,
            )
        }
    }

    fun lockPrivateSpace() {
        _uiState.update {
            it.copy(
                isPrivateSpaceUnlocked = false,
                privateSpaceEnteredPin = "",
                privateSpaceError = null,
            )
        }
    }

    fun unlockPrivateSpaceWithBiometrics() {
        _uiState.update {
            it.copy(
                isPrivateSpaceUnlocked = true,
                privateSpaceEnteredPin = "",
                privateSpaceError = null,
            )
        }
    }

    fun closeRecentApp(appId: PhoneAppId) {
        _uiState.update { state ->
            val nextRecents = state.recentApps.filterNot { it == appId }
            val nextActive = if (state.activeApp == appId) null else state.activeApp
            val nextSecondary = if (state.splitScreenSecondaryApp == appId) null else state.splitScreenSecondaryApp
            state.copy(
                recentApps = nextRecents,
                activeApp = nextActive,
                splitScreenSecondaryApp = nextSecondary,
            )
        }
    }

    fun clearAllRecents() {
        _uiState.update { state ->
            state.copy(
                recentApps = emptyList(),
                activeApp = null,
                splitScreenSecondaryApp = null,
                showRecents = false,
            )
        }
    }

    fun openSplitScreen(primary: PhoneAppId, secondary: PhoneAppId) {
        if (primary == secondary) {
            openApp(primary)
            return
        }
        _uiState.update { state ->
            val updatedRecents = (listOf(primary, secondary) +
                state.recentApps.filterNot { it == primary || it == secondary }).take(6)
            state.copy(
                activeApp = primary,
                splitScreenSecondaryApp = secondary,
                recentApps = updatedRecents,
                showRecents = false,
                isQuickSettingsOpen = false,
                isAppDrawerOpen = false,
            )
        }
    }

    fun swapSplitScreen() {
        _uiState.update { state ->
            val top = state.activeApp
            val bottom = state.splitScreenSecondaryApp
            if (top != null && bottom != null) {
                state.copy(activeApp = bottom, splitScreenSecondaryApp = top)
            } else {
                state
            }
        }
    }

    fun closeSplitScreen() {
        _uiState.update { it.copy(splitScreenSecondaryApp = null) }
    }

    fun handleSystemBack(): Boolean {
        val state = _uiState.value
        return when {
            state.isQuickSettingsOpen -> {
                _uiState.update { it.copy(isQuickSettingsOpen = false) }
                true
            }
            state.showRecents -> {
                _uiState.update { it.copy(showRecents = false) }
                true
            }
            state.activeApp == null && state.isAppDrawerOpen -> {
                _uiState.update { it.copy(isAppDrawerOpen = false) }
                true
            }
            state.activeApp == PhoneAppId.MESSAGES && state.activeThreadId != null -> {
                _uiState.update { it.copy(activeThreadId = null) }
                true
            }
            state.activeApp == PhoneAppId.GALLERY && state.selectedPhotoId != null -> {
                _uiState.update { it.copy(selectedPhotoId = null) }
                true
            }
            state.activeApp == PhoneAppId.PHONE && state.activeCallNumber != null -> {
                _uiState.update { it.copy(activeCallNumber = null) }
                true
            }
            state.splitScreenSecondaryApp != null -> {
                closeSplitScreen()
                true
            }
            state.activeApp != null -> {
                goHome()
                true
            }
            else -> false
        }
    }

    // Messages
    fun openThread(threadId: String) {
        _uiState.update { state ->
            val updated = state.messageThreads.map { thread ->
                if (thread.id == threadId) thread.copy(unreadCount = 0) else thread
            }
            state.copy(
                activeApp = PhoneAppId.MESSAGES,
                activeThreadId = threadId,
                messageThreads = updated,
                isQuickSettingsOpen = false,
            )
        }
    }

    fun openChatWithContact(contact: ContactPerson) {
        val existing = _uiState.value.messageThreads.find {
            it.contactName.equals(contact.name, ignoreCase = true) ||
                (!it.phoneNumber.isNullOrBlank() && it.phoneNumber == contact.phone)
        }
        if (existing != null) {
            openThread(existing.id)
        } else {
            val newId = "t_${System.currentTimeMillis()}"
            val newThread = MessageThread(
                id = newId,
                contactName = contact.name,
                avatarInitials = contact.initials,
                avatarColor = contact.color,
                lastTime = _uiState.value.currentTimeText,
                unreadCount = 0,
                phoneNumber = contact.phone,
                messages = listOf(
                    ChatMessage("init_$newId", "Bonjour ${contact.name} !", _uiState.value.currentTimeText, true),
                ),
            )
            _uiState.update { state ->
                state.copy(
                    activeApp = PhoneAppId.MESSAGES,
                    activeThreadId = newId,
                    messageThreads = listOf(newThread) + state.messageThreads,
                )
            }
        }
    }

    fun openNewChatThread(contactName: String, phoneNumber: String?): String? {
        val cleanName = contactName.trim()
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanName.isEmpty() && cleanPhone == null) return null
        val displayName = cleanName.ifBlank { cleanPhone.orEmpty() }
        val existing = _uiState.value.messageThreads.find {
            it.contactName.equals(displayName, ignoreCase = true) ||
                (cleanPhone != null && it.phoneNumber == cleanPhone)
        }
        if (existing != null) {
            openThread(existing.id)
            return existing.id
        }
        val newId = "t_${System.currentTimeMillis()}"
        val initials = displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "OM" }
        val palette = listOf(Color(0xFF2563EB), Color(0xFF10B981), Color(0xFFD97706), Color(0xFFDB2777), Color(0xFF8B5CF6))
        val newThread = MessageThread(
            id = newId,
            contactName = displayName,
            avatarInitials = initials,
            avatarColor = palette[kotlin.math.abs(displayName.hashCode()) % palette.size],
            lastTime = _uiState.value.currentTimeText,
            unreadCount = 0,
            phoneNumber = cleanPhone,
            messages = emptyList(),
        )
        _uiState.update { state ->
            state.copy(
                activeApp = PhoneAppId.MESSAGES,
                activeThreadId = newId,
                messageThreads = listOf(newThread) + state.messageThreads,
            )
        }
        return newId
    }

    fun importContactPerson(name: String, phone: String, role: String = "Téléphone"): ContactPerson? {
        val cleanPhone = phone.trim()
        val cleanName = name.trim().ifBlank { cleanPhone }
        if (cleanName.isBlank()) return null
        val existing = _uiState.value.contacts.find {
            it.phone == cleanPhone || it.name.equals(cleanName, ignoreCase = true)
        }
        if (existing != null) return existing
        val initials = cleanName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "CT" }
        val palette = listOf(Color(0xFF2563EB), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFDB2777), Color(0xFF06B6D4))
        val person = ContactPerson(
            id = "ct_${System.currentTimeMillis()}",
            name = cleanName,
            role = role,
            phone = cleanPhone.ifBlank { "Numéro non renseigné" },
            initials = initials,
            color = palette[kotlin.math.abs(cleanName.hashCode()) % palette.size],
        )
        _uiState.update { state ->
            state.copy(
                contacts = listOf(person) + state.contacts,
                virtualStatusMessage = "Contact $cleanName importé dans OMISSI.",
            )
        }
        return person
    }

    fun closeThread() {
        _uiState.update { it.copy(activeThreadId = null) }
    }

    fun sendMessage(threadId: String, text: String, attachment: VirtualAttachment? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && attachment == null) return
        val time = _uiState.value.currentTimeText
        val msgText = if (trimmed.isNotEmpty()) trimmed else "Fichier partagé : ${attachment?.name.orEmpty()}"
        _uiState.update { state ->
            val updatedThreads = state.messageThreads.map { thread ->
                if (thread.id == threadId) {
                    val newMsg = ChatMessage(
                        id = "msg_${System.currentTimeMillis()}",
                        text = msgText,
                        time = time,
                        isFromMe = true,
                        attachment = attachment,
                    )
                    thread.copy(
                        lastTime = time,
                        messages = thread.messages + newMsg,
                    )
                } else {
                    thread
                }
            }
            state.copy(messageThreads = updatedThreads)
        }
    }

    fun shareVirtualFileToThread(
        threadId: String,
        file: FileEntry,
        noteText: String = "",
        openAfterSend: Boolean = false,
    ) {
        val attachment = VirtualAttachment(
            fileId = file.id,
            name = file.name,
            category = file.category,
            sizeLabel = file.sizeLabel,
            mimeType = file.mimeType,
            localPath = file.localPath,
        )
        sendMessage(threadId, noteText, attachment)
        val recipientName = _uiState.value.messageThreads.find { it.id == threadId }?.contactName ?: "Messages"
        _uiState.update { state ->
            state.copy(
                activeApp = if (openAfterSend) PhoneAppId.MESSAGES else state.activeApp,
                activeThreadId = if (openAfterSend) threadId else state.activeThreadId,
                virtualStatusMessage = "${file.name} envoyé dans OMISSI à $recipientName.",
            )
        }
    }

    fun shareVirtualFileToVault(file: FileEntry) {
        val secretInfo = buildString {
            append("Fichier : ${file.name} (${file.category} • ${file.sizeLabel})")
            if (!file.localPath.isNullOrBlank()) {
                append(" • Chemin OMISSI : ${file.localPath}")
            }
        }
        addVaultSecret(
            title = "Fichier • ${file.name}",
            category = "Fichier virtuel",
            secretValue = secretInfo,
        )
        _uiState.update {
            it.copy(virtualStatusMessage = "${file.name} sauvegardé dans le Coffre-fort OMISSI.")
        }
    }

    fun openAttachmentInOmissi(attachment: VirtualAttachment) {
        when (attachment.category) {
            "Images" -> {
                val matchingPhoto = _uiState.value.galleryPhotos.find {
                    it.id == attachment.fileId || (!attachment.localPath.isNullOrBlank() && it.localPath == attachment.localPath)
                }
                if (matchingPhoto != null) {
                    _uiState.update {
                        it.copy(activeApp = PhoneAppId.GALLERY, selectedPhotoId = matchingPhoto.id)
                    }
                    return
                }
            }
            "Audio" -> {
                _uiState.update { it.copy(activeApp = PhoneAppId.RECORDER) }
                return
            }
        }
        _uiState.update { it.copy(activeApp = PhoneAppId.FILES) }
    }

    fun clearLastShareCode() {
        _uiState.update { it.copy(lastCreatedShareCode = null) }
    }

    fun createCloudShareCode(file: FileEntry) {
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (repo == null || uid == null) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Connectez votre compte Google pour générer un code OMISSI Cloud.")
            }
            return
        }
        val bridge = hardwareBridge
        _uiState.update { it.copy(isSharingBusy = true, lastCreatedShareCode = null) }
        viewModelScope.launch {
            val payloadResult = withContext(ioDispatcher) {
                val localPath = file.localPath
                if (localPath != null && bridge != null) {
                    bridge.prepareBytesForCloudDrop(localPath, file.mimeType).map { (bytes, resolvedMime) ->
                        Triple(bytes, resolvedMime, file.name)
                    }
                } else {
                    val summary = "OMISSI Fichier Virtuel: ${file.name} (${file.category}, ${file.sizeLabel})".toByteArray(Charsets.UTF_8)
                    Result.success(Triple(summary, "text/plain", "${file.name}.txt"))
                }
            }

            payloadResult.onSuccess { (bytes, resolvedMime, sendName) ->
                val encoded = withContext(ioDispatcher) { OmissiBase64.encode(bytes) }
                val senderName = currentUserDisplayName?.takeIf { it.isNotBlank() }
                    ?: currentUserEmail?.substringBefore('@')
                    ?: "Utilisateur OMISSI"
                val res = repo.publishSharedDrop(
                    userId = uid,
                    senderName = senderName,
                    fileName = sendName,
                    mimeType = resolvedMime,
                    category = file.category,
                    sizeBytes = bytes.size.toLong(),
                    payloadBase64 = encoded,
                )
                res.onSuccess { code ->
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            lastCreatedShareCode = code,
                            virtualStatusMessage = "Code OMISSI prêt : $code (${formatBytesFr(bytes.size.toLong())})",
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            virtualStatusMessage = err.localizedMessage ?: "Échec d'envoi OMISSI Cloud",
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSharingBusy = false,
                        virtualStatusMessage = err.localizedMessage ?: "Fichier impossible à préparer",
                    )
                }
            }
        }
    }

    fun receiveCloudShareCode(rawCode: String) {
        val repo = cloudRepository
        val bridge = hardwareBridge
        val cleanCode = rawCode.trim().uppercase(Locale.US)
        if (cleanCode.length < 6) {
            _uiState.update { it.copy(virtualStatusMessage = "Entrez un code OMISSI valide (ex: OM4K92).") }
            return
        }
        if (repo == null) {
            _uiState.update { it.copy(virtualStatusMessage = "Connexion Cloud requise pour recevoir un fichier.") }
            return
        }
        _uiState.update { it.copy(isSharingBusy = true) }
        viewModelScope.launch {
            val dropResult = repo.fetchSharedDrop(cleanCode)
            dropResult.onSuccess { drop ->
                val decodeAndSave = withContext(ioDispatcher) {
                    runCatching {
                        val bytes = OmissiBase64.decode(drop.payloadBase64)
                        if (bridge != null) {
                            bridge.saveVirtualBytes(drop.fileName, drop.mimeType, bytes).getOrThrow()
                        } else {
                            VirtualFileRecord(
                                id = "drop_${System.currentTimeMillis()}",
                                name = drop.fileName,
                                category = drop.category.ifBlank { "Documents" },
                                sizeBytes = bytes.size.toLong(),
                                sizeLabel = formatBytesFr(bytes.size.toLong()),
                                dateLabel = "À l'instant",
                                localPath = "",
                                mimeType = drop.mimeType,
                            )
                        }
                    }
                }
                decodeAndSave.onSuccess { savedRec ->
                    if (bridge != null) {
                        refreshHardwareAndVirtualStorage()
                    } else {
                        val entry = FileEntry(
                            id = savedRec.id,
                            name = savedRec.name,
                            category = savedRec.category,
                            sizeLabel = savedRec.sizeLabel,
                            dateLabel = savedRec.dateLabel,
                            mimeType = savedRec.mimeType,
                            sizeBytes = savedRec.sizeBytes,
                        )
                        _uiState.update { it.copy(files = listOf(entry) + it.files) }
                    }
                    val cloudEntry = FileEntry(
                        id = savedRec.id,
                        name = savedRec.name,
                        category = savedRec.category,
                        sizeLabel = savedRec.sizeLabel,
                        dateLabel = savedRec.dateLabel,
                    )
                    launchCloudWrite { r, u -> r.addFile(u, cloudEntry) }
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            virtualStatusMessage = "Reçu de ${drop.senderName} : ${savedRec.name} (${savedRec.sizeLabel}) dans OMISSI !",
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            virtualStatusMessage = err.localizedMessage ?: "Fichier reçu corrompu",
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSharingBusy = false,
                        virtualStatusMessage = err.localizedMessage ?: "Code OMISSI introuvable",
                    )
                }
            }
        }
    }

    // Mon Cloud Personnel OMISSI (Firebase privé OU Serveur Indépendant auto-hébergé)
    private fun isUsingSelfHostedServer(): Boolean =
        _uiState.value.customServerEnabled &&
            _uiState.value.customServerUrl.isNotBlank() &&
            selfHostedClient != null

    fun configureSelfHostedServer(
        rawUrl: String,
        tokenInput: String,
        enable: Boolean = true,
        clearToken: Boolean = false,
    ) {
        val client = selfHostedClient ?: return
        val urlResult = SelfHostedUrlValidator.normalizeAndValidate(rawUrl)
        val normalizedUrl = urlResult.getOrElse { err ->
            _uiState.update {
                it.copy(virtualStatusMessage = err.localizedMessage ?: "Adresse de serveur invalide.")
            }
            return
        }
        val resolvedToken = when {
            clearToken -> ""
            tokenInput.isNotBlank() -> tokenInput.trim()
            else -> currentCustomServerConfig.authToken
        }
        val nextConfig = CustomServerConfig(
            enabled = enable,
            serverUrl = normalizedUrl,
            authToken = resolvedToken,
        )
        currentCustomServerConfig = nextConfig
        customServerStore?.saveConfig(nextConfig)

        _uiState.update {
            it.copy(
                customServerEnabled = enable,
                customServerUrl = normalizedUrl,
                customServerHasToken = resolvedToken.isNotBlank(),
                isPersonalCloudBusy = enable,
                cloudSyncError = null,
            )
        }

        if (!enable) {
            embeddedServerController?.stop()
            _uiState.update {
                it.copy(
                    isPersonalCloudBusy = false,
                    personalCloudFiles = firebasePersonalCloudFiles,
                    virtualStatusMessage = "Serveur enregistré. Mode Firebase actif.",
                )
            }
            return
        }

        viewModelScope.launch {
            val healthResult = withContext(ioDispatcher) {
                embeddedServerController?.ensureRunningForUrl(normalizedUrl, resolvedToken)
                client.testHealth(normalizedUrl, resolvedToken)
            }
            healthResult.onSuccess { health ->
                val filesResult = withContext(ioDispatcher) { client.listFiles(normalizedUrl, resolvedToken) }
                val mappedFiles = filesResult.getOrNull()?.map { it.toPersonalCloudFile() } ?: selfHostedCloudFiles
                selfHostedCloudFiles = mappedFiles
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        customServerConnected = true,
                        customServerName = health.serverName,
                        customServerUsedBytes = health.usedBytes,
                        customServerTotalBytes = health.totalBytes,
                        personalCloudFiles = mappedFiles,
                        cloudSyncError = filesResult.exceptionOrNull()?.localizedMessage,
                        virtualStatusMessage = "Connecté à votre serveur indépendant : ${health.serverName} !",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        customServerConnected = false,
                        cloudSyncError = formatSelfHostedConnectionError(normalizedUrl, err),
                        virtualStatusMessage = null,
                    )
                }
            }
        }
    }

    private fun formatSelfHostedConnectionError(serverUrl: String, err: Throwable?): String {
        val raw = err?.localizedMessage ?: err?.message.orEmpty()
        val isLocalLoopback = serverUrl.contains("127.0.0.1") || serverUrl.contains("localhost")
        val isRefused = raw.contains("Failed to connect", ignoreCase = true) ||
            raw.contains("ECONNREFUSED", ignoreCase = true) ||
            raw.contains("Connection refused", ignoreCase = true)
        return when {
            isLocalLoopback && isRefused ->
                "Serveur Node.js arrêté sur $serverUrl. Appuyez sur « Créer Node.js », lancez la commande dans Termux (ou sur un VPS 1 000 Go), puis appuyez sur Actualiser (↻)."
            isRefused ->
                "Serveur injoignable ($serverUrl). Vérifiez qu'il est bien démarré et accessible."
            raw.isNotBlank() -> raw
            else -> "Connexion au serveur indépendant impossible."
        }
    }

    fun toggleSelfHostedServer(enabled: Boolean) {
        if (enabled && currentCustomServerConfig.serverUrl.isBlank()) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Configurez d'abord l'adresse HTTPS de votre serveur indépendant.")
            }
            return
        }
        val nextConfig = currentCustomServerConfig.copy(enabled = enabled)
        currentCustomServerConfig = nextConfig
        customServerStore?.saveConfig(nextConfig)
        if (!enabled) {
            embeddedServerController?.stop()
            _uiState.update {
                it.copy(
                    customServerEnabled = false,
                    personalCloudFiles = firebasePersonalCloudFiles,
                    cloudSyncError = null,
                    virtualStatusMessage = "Basculé sur le serveur privé Firebase.",
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    customServerEnabled = true,
                    personalCloudFiles = selfHostedCloudFiles,
                    cloudSyncError = null,
                )
            }
            refreshSelfHostedCloud(silent = false)
        }
    }

    fun refreshSelfHostedCloud(silent: Boolean = false) {
        val client = selfHostedClient ?: return
        val cfg = currentCustomServerConfig
        if (!cfg.enabled || cfg.serverUrl.isBlank()) return
        if (!silent) {
            _uiState.update { it.copy(isPersonalCloudBusy = true) }
        }
        viewModelScope.launch {
            val (healthResult, filesResult) = withContext(ioDispatcher) {
                embeddedServerController?.ensureRunningForUrl(cfg.serverUrl, cfg.authToken)
                val h = client.testHealth(cfg.serverUrl, cfg.authToken)
                val f = client.listFiles(cfg.serverUrl, cfg.authToken)
                h to f
            }
            val mapped = filesResult.getOrNull()?.map { it.toPersonalCloudFile() }
            if (mapped != null) {
                selfHostedCloudFiles = mapped
            }
            _uiState.update { state ->
                val health = healthResult.getOrNull()
                val rawThrowable = filesResult.exceptionOrNull() ?: healthResult.exceptionOrNull()
                val errMsg = rawThrowable?.let { formatSelfHostedConnectionError(cfg.serverUrl, it) }
                state.copy(
                    isPersonalCloudBusy = false,
                    customServerConnected = healthResult.isSuccess || filesResult.isSuccess,
                    customServerName = health?.serverName ?: state.customServerName,
                    customServerUsedBytes = health?.usedBytes ?: state.customServerUsedBytes,
                    customServerTotalBytes = health?.totalBytes ?: state.customServerTotalBytes,
                    personalCloudFiles = if (state.customServerEnabled && mapped != null) mapped else state.personalCloudFiles,
                    cloudSyncError = if (state.customServerEnabled) errMsg else state.cloudSyncError,
                    virtualStatusMessage = when {
                        !silent && errMsg == null ->
                            "Serveur indépendant synchronisé (${mapped?.size ?: state.personalCloudFiles.size} fichier(s))."
                        errMsg != null -> null
                        else -> state.virtualStatusMessage
                    },
                )
            }
        }
    }

    private fun SelfHostedCloudFile.toPersonalCloudFile(): PersonalCloudFile = PersonalCloudFile(
        id = id,
        name = name,
        mimeType = mimeType,
        category = category,
        sizeBytes = sizeBytes,
        sizeLabel = formatBytesFr(sizeBytes),
        dateLabel = dateLabel,
        chunkCount = 1,
    )

    fun uploadVirtualFileToPersonalCloud(file: FileEntry) {
        val useSelfHosted = isUsingSelfHostedServer()
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (!useSelfHosted && (repo == null || uid == null)) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Connectez Google ou configurez votre Serveur Indépendant.")
            }
            return
        }
        val bridge = hardwareBridge
        val maxBytes = if (useSelfHosted) 50_000_000L else 5_000_000L
        _uiState.update { it.copy(isPersonalCloudBusy = true) }
        viewModelScope.launch {
            if (!useSelfHosted) workspaceSeedJob?.join()
            val prepared = withContext(ioDispatcher) {
                val localPath = file.localPath
                if (localPath != null && bridge != null) {
                    bridge.prepareBytesForPersonalCloud(localPath, file.mimeType, maxBytes)
                } else {
                    val summary = "OMISSI Cloud • ${file.name} (${file.category}, ${file.sizeLabel})".toByteArray(Charsets.UTF_8)
                    val safeName = if (file.name.contains('.')) "${file.name.substringBeforeLast('.')}.txt" else "${file.name}.txt"
                    Result.success(Triple(summary, "text/plain", safeName))
                }
            }
            prepared.onSuccess { (bytes, mime, finalName) ->
                val cat = categorizeMimeType(mime, finalName)
                if (useSelfHosted) {
                    val client = selfHostedClient!!
                    val cfg = currentCustomServerConfig
                    withContext(ioDispatcher) {
                        client.uploadFile(cfg.serverUrl, cfg.authToken, finalName, mime, cat, bytes)
                    }.onSuccess { uploaded ->
                        val item = uploaded.toPersonalCloudFile()
                        selfHostedCloudFiles = listOf(item) + selfHostedCloudFiles.filterNot { it.id == item.id }
                        _uiState.update {
                            it.copy(
                                isPersonalCloudBusy = false,
                                customServerConnected = true,
                                personalCloudFiles = selfHostedCloudFiles,
                                cloudSyncError = null,
                                virtualStatusMessage = "${item.name} enregistré sur votre serveur indépendant (${item.sizeLabel}) !",
                            )
                        }
                        refreshSelfHostedCloud(silent = true)
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isPersonalCloudBusy = false,
                                virtualStatusMessage = err.localizedMessage ?: "Échec d'envoi vers votre serveur",
                            )
                        }
                    }
                } else {
                    repo!!.uploadPersonalCloudFile(uid!!, finalName, mime, cat, bytes)
                        .onSuccess { doc ->
                            _uiState.update {
                                it.copy(
                                    isPersonalCloudBusy = false,
                                    cloudSyncError = null,
                                    virtualStatusMessage = "${doc.name} enregistré dans Mon Cloud Personnel (${doc.sizeLabel}) !",
                                )
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(
                                    isPersonalCloudBusy = false,
                                    virtualStatusMessage = err.localizedMessage ?: "Échec de l'envoi vers Mon Cloud Personnel",
                                )
                            }
                        }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        virtualStatusMessage = err.localizedMessage ?: "Fichier impossible à préparer",
                    )
                }
            }
        }
    }

    fun uploadPhysicalUrisToPersonalCloud(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        val useSelfHosted = isUsingSelfHostedServer()
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (!useSelfHosted && (repo == null || uid == null)) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Connectez Google ou configurez votre Serveur Indépendant.")
            }
            return
        }
        val bridge = hardwareBridge ?: return
        val maxBytes = if (useSelfHosted) 50_000_000L else 5_000_000L
        _uiState.update { it.copy(isPersonalCloudBusy = true) }
        viewModelScope.launch {
            if (!useSelfHosted) workspaceSeedJob?.join()
            var uploadedCount = 0
            var totalBytes = 0L
            var lastError: String? = null

            for (uri in uris) {
                val prepared = withContext(ioDispatcher) { bridge.prepareUriForPersonalCloud(uri, maxBytes) }
                prepared.onSuccess { (bytes, mime, finalName) ->
                    val cat = categorizeMimeType(mime, finalName)
                    if (useSelfHosted) {
                        val client = selfHostedClient!!
                        val cfg = currentCustomServerConfig
                        withContext(ioDispatcher) {
                            client.uploadFile(cfg.serverUrl, cfg.authToken, finalName, mime, cat, bytes)
                        }.onSuccess { uploaded ->
                            val item = uploaded.toPersonalCloudFile()
                            selfHostedCloudFiles = listOf(item) + selfHostedCloudFiles.filterNot { it.id == item.id }
                            uploadedCount++
                            totalBytes += item.sizeBytes
                        }.onFailure { err ->
                            lastError = err.localizedMessage
                        }
                    } else {
                        repo!!.uploadPersonalCloudFile(uid!!, finalName, mime, cat, bytes)
                            .onSuccess { doc ->
                                uploadedCount++
                                totalBytes += doc.sizeBytes
                            }
                            .onFailure { err ->
                                lastError = err.localizedMessage
                            }
                    }
                }.onFailure { err ->
                    lastError = err.localizedMessage
                }
            }

            _uiState.update {
                it.copy(
                    isPersonalCloudBusy = false,
                    customServerConnected = if (useSelfHosted && uploadedCount > 0) true else it.customServerConnected,
                    personalCloudFiles = if (useSelfHosted) selfHostedCloudFiles else it.personalCloudFiles,
                    cloudSyncError = if (uploadedCount > 0) null else it.cloudSyncError,
                    virtualStatusMessage = when {
                        uploadedCount > 0 && lastError == null ->
                            "$uploadedCount fichier(s) sauvegardé(s) (${formatBytesFr(totalBytes)})"
                        uploadedCount > 0 ->
                            "$uploadedCount fichier(s) sauvegardé(s) (${formatBytesFr(totalBytes)}). Note : $lastError"
                        else -> lastError ?: "Aucun fichier sauvegardé."
                    },
                )
            }
            if (useSelfHosted && uploadedCount > 0) {
                refreshSelfHostedCloud(silent = true)
            }
        }
    }

    fun createAndUploadTextNoteToCloud(title: String, content: String) {
        val useSelfHosted = isUsingSelfHostedServer()
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (!useSelfHosted && (repo == null || uid == null)) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Connectez Google ou configurez votre Serveur Indépendant.")
            }
            return
        }
        val cleanTitle = title.trim().ifBlank { "document_omissi" }
        val fileName = if (cleanTitle.endsWith(".txt", ignoreCase = true)) cleanTitle else "$cleanTitle.txt"
        val body = content.ifBlank { cleanTitle }.toByteArray(Charsets.UTF_8)
        _uiState.update { it.copy(isPersonalCloudBusy = true) }
        viewModelScope.launch {
            if (!useSelfHosted) workspaceSeedJob?.join()
            if (useSelfHosted) {
                val client = selfHostedClient!!
                val cfg = currentCustomServerConfig
                withContext(ioDispatcher) {
                    client.uploadFile(cfg.serverUrl, cfg.authToken, fileName, "text/plain", "Documents", body)
                }.onSuccess { uploaded ->
                    val item = uploaded.toPersonalCloudFile()
                    selfHostedCloudFiles = listOf(item) + selfHostedCloudFiles.filterNot { it.id == item.id }
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            customServerConnected = true,
                            personalCloudFiles = selfHostedCloudFiles,
                            cloudSyncError = null,
                            virtualStatusMessage = "${item.name} créé sur votre serveur indépendant (${item.sizeLabel}).",
                        )
                    }
                    refreshSelfHostedCloud(silent = true)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            virtualStatusMessage = err.localizedMessage ?: "Impossible de créer le fichier sur votre serveur",
                        )
                    }
                }
            } else {
                repo!!.uploadPersonalCloudFile(
                    userId = uid!!,
                    fileName = fileName,
                    mimeType = "text/plain",
                    category = "Documents",
                    bytes = body,
                ).onSuccess { doc ->
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            cloudSyncError = null,
                            virtualStatusMessage = "${doc.name} créé sur votre Cloud personnel (${doc.sizeLabel}).",
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            virtualStatusMessage = err.localizedMessage ?: "Impossible de créer le fichier Cloud",
                        )
                    }
                }
            }
        }
    }

    fun downloadPersonalCloudFileToDevice(cloudFile: PersonalCloudFile) {
        val useSelfHosted = isUsingSelfHostedServer()
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (!useSelfHosted && (repo == null || uid == null)) {
            _uiState.update {
                it.copy(virtualStatusMessage = "Connectez Google ou configurez votre Serveur Indépendant.")
            }
            return
        }
        val bridge = hardwareBridge
        _uiState.update { it.copy(isPersonalCloudBusy = true) }
        viewModelScope.launch {
            val downloadResult = if (useSelfHosted) {
                val client = selfHostedClient!!
                val cfg = currentCustomServerConfig
                withContext(ioDispatcher) {
                    client.downloadFile(cfg.serverUrl, cfg.authToken, cloudFile.id)
                }
            } else {
                repo!!.downloadPersonalCloudFile(uid!!, cloudFile.id)
            }
            downloadResult.onSuccess { bytes ->
                val savedResult = withContext(ioDispatcher) {
                    if (bridge != null) {
                        bridge.saveVirtualBytes(cloudFile.name, cloudFile.mimeType, bytes)
                    } else {
                        Result.success(
                            VirtualFileRecord(
                                id = "pc_restored_${System.currentTimeMillis()}",
                                name = cloudFile.name,
                                category = cloudFile.category,
                                sizeBytes = bytes.size.toLong(),
                                sizeLabel = formatBytesFr(bytes.size.toLong()),
                                dateLabel = "À l'instant",
                                localPath = "",
                                mimeType = cloudFile.mimeType,
                            ),
                        )
                    }
                }
                savedResult.onSuccess { savedRec ->
                    if (bridge != null) {
                        refreshHardwareAndVirtualStorage()
                    } else {
                        val entry = FileEntry(
                            id = savedRec.id,
                            name = savedRec.name,
                            category = savedRec.category,
                            sizeLabel = savedRec.sizeLabel,
                            dateLabel = savedRec.dateLabel,
                            mimeType = savedRec.mimeType,
                            sizeBytes = savedRec.sizeBytes,
                        )
                        _uiState.update { it.copy(files = listOf(entry) + it.files) }
                    }
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            virtualStatusMessage = "${savedRec.name} restauré dans OMISSI (${savedRec.sizeLabel}) !",
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isPersonalCloudBusy = false,
                            virtualStatusMessage = err.localizedMessage ?: "Échec de restauration locale",
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        virtualStatusMessage = err.localizedMessage ?: "Téléchargement Cloud impossible",
                    )
                }
            }
        }
    }

    fun deletePersonalCloudFile(cloudFileId: String) {
        val useSelfHosted = isUsingSelfHostedServer()
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (!useSelfHosted && (repo == null || uid == null)) return
        if (useSelfHosted) {
            selfHostedCloudFiles = selfHostedCloudFiles.filterNot { it.id == cloudFileId }
        }
        _uiState.update { state ->
            state.copy(
                personalCloudFiles = state.personalCloudFiles.filterNot { it.id == cloudFileId },
                isPersonalCloudBusy = true,
            )
        }
        viewModelScope.launch {
            val res = if (useSelfHosted) {
                val client = selfHostedClient!!
                val cfg = currentCustomServerConfig
                withContext(ioDispatcher) { client.deleteFile(cfg.serverUrl, cfg.authToken, cloudFileId) }
            } else {
                repo!!.deletePersonalCloudFile(uid!!, cloudFileId)
            }
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        virtualStatusMessage = "Fichier supprimé de votre serveur.",
                    )
                }
                if (useSelfHosted) refreshSelfHostedCloud(silent = true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPersonalCloudBusy = false,
                        virtualStatusMessage = err.localizedMessage ?: "Suppression Cloud impossible",
                    )
                }
            }
        }
    }

    // Gallery & Camera
    fun openPhoto(photoId: String) {
        _uiState.update { it.copy(selectedPhotoId = photoId) }
    }

    fun closePhoto() {
        _uiState.update { it.copy(selectedPhotoId = null) }
    }

    fun capturePhoto(mode: String) {
        val count = _uiState.value.galleryPhotos.size + 1
        val palette = listOf(
            Triple(Color(0xFF1E1B4B), Color(0xFFF59E0B), Color(0xFFFDE68A)),
            Triple(Color(0xFF064E3B), Color(0xFF10B981), Color(0xFFA7F3D0)),
            Triple(Color(0xFF311042), Color(0xFFEC4899), Color(0xFFFBCFE8)),
        )[count % 3]
        val newPhoto = GalleryPhoto(
            id = "cam_${System.currentTimeMillis()}",
            title = "Capture $mode #$count",
            location = "Appareil photo OMISSI",
            dateLabel = "À l'instant • ${_uiState.value.currentTimeText}",
            resolution = "4032 × 3024 • HDR",
            gradientStart = palette.first,
            gradientEnd = palette.second,
            accentColor = palette.third,
        )
        _uiState.update { state ->
            state.copy(galleryPhotos = listOf(newPhoto) + state.galleryPhotos)
        }
    }

    fun registerCapturedPhotoFile(file: File, modeLabel: String) {
        val bridge = hardwareBridge ?: run {
            capturePhoto(modeLabel)
            return
        }
        viewModelScope.launch {
            val record = withContext(ioDispatcher) {
                bridge.registerCapturedPhoto(file, modeLabel)
            }
            refreshHardwareAndVirtualStorage()
            val cloudEntry = FileEntry(
                id = record.id,
                name = record.name,
                category = record.category,
                sizeLabel = record.sizeLabel,
                dateLabel = record.dateLabel,
            )
            launchCloudWrite { repo, uid -> repo.addFile(uid, cloudEntry) }
            _uiState.update {
                it.copy(virtualStatusMessage = "Photo enregistrée : ${record.name} (${record.sizeLabel})")
            }
        }
    }

    fun createPhotoOutputFile(): File? = hardwareBridge?.createPhotoOutputFile()

    fun createAudioOutputFile(prefix: String = "vocal"): File? = hardwareBridge?.createAudioOutputFile(prefix)

    fun registerAudioRecording(file: File, title: String, durationSec: Int) {
        val bridge = hardwareBridge ?: return
        viewModelScope.launch {
            val record = withContext(ioDispatcher) {
                bridge.registerAudioRecording(file, title, durationSec)
            }
            refreshHardwareAndVirtualStorage()
            val cloudEntry = FileEntry(
                id = record.id,
                name = record.name,
                category = record.category,
                sizeLabel = record.sizeLabel,
                dateLabel = record.dateLabel,
            )
            launchCloudWrite { repo, uid -> repo.addFile(uid, cloudEntry) }
            _uiState.update {
                it.copy(virtualStatusMessage = "Mémo vocal sauvegardé : ${record.name} (${record.sizeLabel})")
            }
        }
    }

    fun importPhysicalUris(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        val bridge = hardwareBridge ?: return
        viewModelScope.launch {
            var importedCount = 0
            var totalBytes = 0L
            val importedRecords = mutableListOf<VirtualFileRecord>()
            withContext(ioDispatcher) {
                uris.forEach { uri ->
                    bridge.importFromUri(uri).onSuccess { rec ->
                        importedCount++
                        totalBytes += rec.sizeBytes
                        importedRecords += rec
                    }
                }
            }
            refreshHardwareAndVirtualStorage()
            importedRecords.forEach { rec ->
                val cloudEntry = FileEntry(
                    id = rec.id,
                    name = rec.name,
                    category = rec.category,
                    sizeLabel = rec.sizeLabel,
                    dateLabel = rec.dateLabel,
                )
                launchCloudWrite { repo, uid -> repo.addFile(uid, cloudEntry) }
            }
            _uiState.update {
                it.copy(
                    virtualStatusMessage = if (importedCount > 0) {
                        "$importedCount fichier(s) importé(s) dans le stockage OMISSI (${formatBytesFr(totalBytes)})"
                    } else {
                        "Aucun fichier importé."
                    },
                )
            }
        }
    }

    fun exportVirtualFile(localPath: String, destUri: android.net.Uri) {
        val bridge = hardwareBridge ?: return
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                bridge.exportVirtualFile(localPath, destUri)
            }
            _uiState.update {
                it.copy(
                    virtualStatusMessage = if (result.isSuccess) {
                        "Fichier exporté sur votre téléphone physique."
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Échec de l'exportation"
                    },
                )
            }
        }
    }

    // Phone Dialer
    fun appendDialDigit(digit: String) {
        _uiState.update { state ->
            if (state.dialerInput.length < 16) {
                state.copy(dialerInput = state.dialerInput + digit)
            } else state
        }
    }

    fun backspaceDialDigit() {
        _uiState.update { state ->
            state.copy(dialerInput = state.dialerInput.dropLast(1))
        }
    }

    fun setDialNumber(number: String) {
        val clean = number.trim().take(24)
        _uiState.update { state ->
            state.copy(dialerInput = clean)
        }
    }

    fun startCall(number: String, contactName: String? = null) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        val newLog = CallLogEntry(
            id = "call_${System.currentTimeMillis()}",
            name = contactName ?: clean,
            number = clean,
            timeLabel = "À l'instant",
            type = CallType.OUTGOING,
        )
        _uiState.update { state ->
            state.copy(
                activeApp = PhoneAppId.PHONE,
                activeCallNumber = contactName ?: clean,
                callLogs = listOf(newLog) + state.callLogs,
            )
        }
    }

    fun endCall() {
        _uiState.update { it.copy(activeCallNumber = null) }
    }

    // Vault (Coffre-fort)
    fun enterVaultDigit(digit: String) {
        val current = _uiState.value
        if (current.isVaultUnlocked || current.enteredPin.length >= 4) return
        val nextPin = current.enteredPin + digit
        if (nextPin.length < 4) {
            _uiState.update {
                it.copy(enteredPin = nextPin, vaultError = null)
            }
            return
        }
        if (!current.isPinConfigured) {
            if (!current.setupPinConfirming) {
                _uiState.update {
                    it.copy(
                        setupPinDraft = nextPin,
                        setupPinConfirming = true,
                        enteredPin = "",
                        vaultError = null,
                    )
                }
            } else if (nextPin == current.setupPinDraft) {
                _uiState.update {
                    it.copy(
                        vaultPin = nextPin,
                        isPinConfigured = true,
                        setupPinDraft = "",
                        setupPinConfirming = false,
                        enteredPin = "",
                        isVaultUnlocked = true,
                        vaultError = null,
                    )
                }
                persistCustomPin(nextPin)
            } else {
                _uiState.update {
                    it.copy(
                        setupPinDraft = "",
                        setupPinConfirming = false,
                        enteredPin = "",
                        vaultError = "Les deux codes ne correspondent pas. Veuillez recommencer.",
                        vaultShakeTick = it.vaultShakeTick + 1,
                    )
                }
            }
        } else if (nextPin == current.vaultPin) {
            _uiState.update {
                it.copy(
                    enteredPin = "",
                    isVaultUnlocked = true,
                    vaultError = null,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    enteredPin = "",
                    vaultError = "Code PIN incorrect. Veuillez réessayer.",
                    vaultShakeTick = it.vaultShakeTick + 1,
                )
            }
        }
    }

    fun backspaceVaultPin() {
        _uiState.update { state ->
            state.copy(
                enteredPin = state.enteredPin.dropLast(1),
                vaultError = null,
            )
        }
    }

    fun clearVaultPin() {
        _uiState.update { state ->
            state.copy(
                enteredPin = "",
                vaultError = null,
                setupPinDraft = if (!state.isPinConfigured) "" else state.setupPinDraft,
                setupPinConfirming = if (!state.isPinConfigured) false else state.setupPinConfirming,
            )
        }
    }

    fun lockVault() {
        _uiState.update { state ->
            state.copy(
                isVaultUnlocked = false,
                enteredPin = "",
                vaultError = null,
            )
        }
    }

    fun unlockVaultWithBiometrics() {
        _uiState.update { state ->
            state.copy(
                isVaultUnlocked = true,
                enteredPin = "",
                vaultError = null,
            )
        }
    }

    fun updateVaultPin(newPin: String) {
        if (newPin.length == 4 && newPin.all { it.isDigit() }) {
            _uiState.update {
                it.copy(
                    vaultPin = newPin,
                    isPinConfigured = true,
                    setupPinDraft = "",
                    setupPinConfirming = false,
                    vaultError = null,
                    privateSpaceError = null,
                )
            }
            persistCustomPin(newPin)
        }
    }

    fun verifyAndUpdateVaultPin(currentPin: String, newPin: String): Boolean {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return false
        val state = _uiState.value
        if (state.isPinConfigured && currentPin != state.vaultPin) {
            return false
        }
        updateVaultPin(newPin)
        return true
    }

    private fun persistCustomPin(newPin: String) {
        localPinStore?.savePinConfig(newPin, true)
        launchCloudWrite { repo, uid ->
            repo.updateProfileFields(
                uid,
                mapOf(
                    "vaultPin" to newPin,
                    "pinConfigured" to true,
                ),
            )
        }
    }

    fun addVaultSecret(title: String, category: String, secretValue: String) {
        if (title.isBlank() || secretValue.isBlank()) return
        val item = VaultSecret(
            id = "vs_${System.currentTimeMillis()}",
            title = title.trim(),
            category = category.trim().ifBlank { "Personnel" },
            secretValue = secretValue.trim(),
            updatedAt = "Ajouté à ${_uiState.value.currentTimeText}",
        )
        _uiState.update { it.copy(vaultSecrets = listOf(item) + it.vaultSecrets) }
        launchCloudWrite { repo, uid -> repo.addSecret(uid, item) }
    }

    // Notes
    fun addNote(title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        val note = NoteItem(
            id = "note_${System.currentTimeMillis()}",
            title = title.ifBlank { "Nouvelle note" },
            content = content,
            updatedAt = "Aujourd'hui, ${_uiState.value.currentTimeText}",
            tagColor = Color(0xFFF59E0B),
        )
        _uiState.update { it.copy(notes = listOf(note) + it.notes) }
        launchCloudWrite { repo, uid -> repo.addNote(uid, note) }
    }

    fun deleteNote(noteId: String) {
        _uiState.update { state ->
            state.copy(notes = state.notes.filterNot { it.id == noteId })
        }
        launchCloudWrite { repo, uid -> repo.deleteNote(uid, noteId) }
    }

    // Tasks
    fun toggleTask(taskId: String) {
        val current = _uiState.value.tasks.find { it.id == taskId } ?: return
        val nextDone = !current.done
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { if (it.id == taskId) it.copy(done = nextDone) else it },
            )
        }
        launchCloudWrite { repo, uid -> repo.toggleTask(uid, taskId, nextDone) }
    }

    fun addTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val newTask = TodoTask(
            id = "tk_${System.currentTimeMillis()}",
            title = trimmed,
            dueLabel = "Aujourd'hui",
            done = false,
        )
        _uiState.update { it.copy(tasks = listOf(newTask) + it.tasks) }
        launchCloudWrite { repo, uid -> repo.addTask(uid, newTask) }
    }

    fun deleteTask(taskId: String) {
        _uiState.update { state ->
            state.copy(tasks = state.tasks.filterNot { it.id == taskId })
        }
        launchCloudWrite { repo, uid -> repo.deleteTask(uid, taskId) }
    }

    // Music
    fun toggleMusicPlay() {
        _uiState.update { it.copy(isMusicPlaying = !it.isMusicPlaying) }
    }

    fun nextTrack() {
        _uiState.update { state ->
            val next = (state.currentTrackIndex + 1) % state.tracks.size
            state.copy(currentTrackIndex = next, musicProgressSec = 0, isMusicPlaying = true)
        }
    }

    fun prevTrack() {
        _uiState.update { state ->
            val prev = if (state.currentTrackIndex == 0) state.tracks.lastIndex else state.currentTrackIndex - 1
            state.copy(currentTrackIndex = prev, musicProgressSec = 0, isMusicPlaying = true)
        }
    }

    fun seekMusic(seconds: Int) {
        _uiState.update { it.copy(musicProgressSec = seconds.coerceAtLeast(0)) }
    }

    // Clock
    fun toggleAlarm(alarmId: String) {
        _uiState.update { state ->
            state.copy(
                alarms = state.alarms.map { alarm ->
                    if (alarm.id == alarmId) alarm.copy(enabled = !alarm.enabled) else alarm
                },
            )
        }
    }

    fun toggleStopwatch() {
        _uiState.update { it.copy(isStopwatchRunning = !it.isStopwatchRunning) }
    }

    fun resetStopwatch() {
        _uiState.update { it.copy(isStopwatchRunning = false, stopwatchMillis = 0L) }
    }

    // Calculator
    fun onCalcKey(key: String) {
        _uiState.update { state ->
            when (key) {
                "C" -> state.copy(calcExpression = "", calcResult = "0")
                "⌫" -> {
                    val trimmed = state.calcExpression.dropLast(1)
                    state.copy(
                        calcExpression = trimmed,
                        calcResult = evaluateSafe(trimmed) ?: "0",
                    )
                }
                "=" -> {
                    val eval = evaluateSafe(state.calcExpression)
                    if (eval != null) {
                        state.copy(calcExpression = eval, calcResult = eval)
                    } else {
                        state.copy(calcResult = "Erreur")
                    }
                }
                else -> {
                    val nextExpr = state.calcExpression + key
                    state.copy(
                        calcExpression = nextExpr,
                        calcResult = evaluateSafe(nextExpr) ?: state.calcResult,
                    )
                }
            }
        }
    }

    // Settings & Quick Tiles
    fun toggleWifi() {
        val next = !_uiState.value.isWifiEnabled
        _uiState.update { it.copy(isWifiEnabled = next) }
        launchCloudWrite { repo, uid -> repo.updateProfileFields(uid, mapOf("wifiEnabled" to next)) }
    }

    fun toggleMobileData() {
        _uiState.update { it.copy(isMobileDataEnabled = !it.isMobileDataEnabled) }
    }

    fun toggleBluetooth() {
        val next = !_uiState.value.isBluetoothEnabled
        _uiState.update { it.copy(isBluetoothEnabled = next) }
        launchCloudWrite { repo, uid -> repo.updateProfileFields(uid, mapOf("bluetoothEnabled" to next)) }
    }

    fun toggleFlashlight() {
        val next = !_uiState.value.isFlashlightOn
        val bridge = hardwareBridge
        val applied = bridge?.setTorchEnabled(next) ?: true
        _uiState.update {
            it.copy(
                isFlashlightOn = if (applied) next else false,
                virtualStatusMessage = if (!applied) {
                    "Lampe torche matérielle non disponible sur cet appareil"
                } else it.virtualStatusMessage,
            )
        }
    }

    fun toggleDoNotDisturb() {
        _uiState.update { it.copy(isDoNotDisturb = !it.isDoNotDisturb) }
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = next) }
        launchCloudWrite { repo, uid -> repo.updateProfileFields(uid, mapOf("darkTheme" to next)) }
    }

    fun toggleAutoRotate() {
        _uiState.update { it.copy(isAutoRotate = !it.isAutoRotate) }
    }

    fun toggleAod() {
        _uiState.update { it.copy(isAodEnabled = !it.isAodEnabled) }
    }

    fun togglePowerSaving() {
        _uiState.update { state ->
            val next = !state.isPowerSaving
            state.copy(
                isPowerSaving = next,
                activeGalaxyMode = if (next) GalaxyMode.POWER_SAVE else GalaxyMode.NORMAL,
                brightness = if (next) state.brightness.coerceAtMost(0.55f) else 0.88f,
            )
        }
    }

    fun setGalaxyMode(mode: GalaxyMode) {
        _uiState.update { state ->
            when (mode) {
                GalaxyMode.NORMAL -> state.copy(
                    activeGalaxyMode = mode,
                    isDoNotDisturb = false,
                    isPowerSaving = false,
                    brightness = 0.88f,
                )
                GalaxyMode.WORK -> state.copy(
                    activeGalaxyMode = mode,
                    activeSpace = PhoneSpace.WORK,
                    isWorkProfilePaused = false,
                    isDoNotDisturb = false,
                    isPowerSaving = false,
                    brightness = 0.90f,
                )
                GalaxyMode.SLEEP -> state.copy(
                    activeGalaxyMode = mode,
                    isDoNotDisturb = true,
                    isDarkTheme = true,
                    isPowerSaving = false,
                    brightness = 0.42f,
                )
                GalaxyMode.CINEMA -> state.copy(
                    activeGalaxyMode = mode,
                    isDoNotDisturb = true,
                    isPowerSaving = false,
                    brightness = 0.65f,
                )
                GalaxyMode.POWER_SAVE -> state.copy(
                    activeGalaxyMode = mode,
                    isPowerSaving = true,
                    isBluetoothEnabled = false,
                    brightness = 0.55f,
                )
            }
        }
    }

    fun setBrightness(value: Float) {
        val clamped = value.coerceIn(0.2f, 1f)
        _uiState.update { it.copy(brightness = clamped) }
        launchCloudWrite { repo, uid -> repo.updateProfileFields(uid, mapOf("brightness" to clamped.toDouble())) }
    }

    // Memory & Storage (Mémoire)
    fun optimizeMemory() {
        val current = _uiState.value
        if (current.isOptimizingMemory) return
        _uiState.update { it.copy(isOptimizingMemory = true) }
        viewModelScope.launch {
            delay(450L)
            val bridge = hardwareBridge
            if (bridge != null) {
                val (freedBytes, telemetry) = withContext(ioDispatcher) {
                    val freed = bridge.clearAppCache()
                    val tel = bridge.readPhysicalTelemetry()
                    freed to tel
                }
                val removableRam = current.memoryProcesses.filter { !it.isSystem }.sumOf { it.ramMb }
                val freedLabel = buildString {
                    append("Optimisation terminée : ")
                    if (freedBytes > 0L) append("${formatBytesFr(freedBytes)} de cache nettoyés")
                    else append("cache déjà propre")
                    if (removableRam > 0) append(" • $removableRam Mo libérés")
                }
                _uiState.update { state ->
                    state.copy(
                        isOptimizingMemory = false,
                        physicalTelemetry = telemetry,
                        ramTotalGb = telemetry.ramTotalGb,
                        ramUsedMb = telemetry.ramUsedMb,
                        storageTotalGb = telemetry.physicalStorageTotalGb,
                        storageCacheMb = telemetry.appCacheMb,
                        memoryProcesses = state.memoryProcesses.filter { it.isSystem },
                        lastMemoryCleanupLabel = freedLabel,
                    )
                }
                launchCloudWrite { repo, uid ->
                    repo.updateProfileFields(
                        uid,
                        mapOf(
                            "ramUsedMb" to telemetry.ramUsedMb.toLong(),
                            "storageCacheMb" to telemetry.appCacheMb.toLong(),
                            "lastCleanupLabel" to freedLabel.take(160),
                        ),
                    )
                }
                return@launch
            }

            var nextRam = 0
            var cleanupLabel = ""
            _uiState.update { state ->
                val removable = state.memoryProcesses.filter { !it.isSystem }
                val freedRamMb = removable.sumOf { it.ramMb } + (state.ramUsedMb - 1980).coerceAtLeast(0).coerceAtMost(320)
                nextRam = (state.ramUsedMb - freedRamMb).coerceAtLeast(1850)
                val freedCacheMb = (state.storageCacheMb - 48).coerceAtLeast(0)
                cleanupLabel = when {
                    freedRamMb == 0 && freedCacheMb == 0 ->
                        "Mémoire déjà optimisée (${nextRam} Mo RAM actifs)"
                    freedCacheMb == 0 ->
                        "Mémoire optimisée : $freedRamMb Mo de RAM libérés"
                    freedRamMb == 0 ->
                        "Cache nettoyé : $freedCacheMb Mo libérés"
                    else ->
                        "Mémoire optimisée : $freedRamMb Mo RAM et $freedCacheMb Mo de cache libérés"
                }
                state.copy(
                    isOptimizingMemory = false,
                    ramUsedMb = nextRam,
                    storageCacheMb = 48,
                    memoryProcesses = state.memoryProcesses.filter { it.isSystem },
                    lastMemoryCleanupLabel = cleanupLabel,
                )
            }
            launchCloudWrite { repo, uid ->
                repo.updateProfileFields(
                    uid,
                    mapOf(
                        "ramUsedMb" to nextRam.toLong(),
                        "storageCacheMb" to 48L,
                        "lastCleanupLabel" to cleanupLabel.take(160),
                    ),
                )
            }
        }
    }

    fun cleanStorageCache() {
        val bridge = hardwareBridge
        if (bridge != null) {
            viewModelScope.launch {
                val (freedBytes, telemetry) = withContext(ioDispatcher) {
                    val freed = bridge.clearAppCache()
                    val tel = bridge.readPhysicalTelemetry()
                    freed to tel
                }
                val label = if (freedBytes > 0L) {
                    "${formatBytesFr(freedBytes)} de cache réel nettoyés"
                } else {
                    "Le cache de l'appareil est déjà propre"
                }
                _uiState.update { state ->
                    state.copy(
                        physicalTelemetry = telemetry,
                        storageCacheMb = telemetry.appCacheMb,
                        lastMemoryCleanupLabel = label,
                    )
                }
                launchCloudWrite { repo, uid ->
                    repo.updateProfileFields(
                        uid,
                        mapOf(
                            "storageCacheMb" to telemetry.appCacheMb.toLong(),
                            "lastCleanupLabel" to label.take(160),
                        ),
                    )
                }
            }
            return
        }

        val freed = (_uiState.value.storageCacheMb - 48).coerceAtLeast(0)
        val label = if (freed > 0) {
            "$freed Mo de cache temporaire nettoyés"
        } else {
            "Le cache est déjà propre"
        }
        _uiState.update { state ->
            state.copy(
                storageCacheMb = 48,
                lastMemoryCleanupLabel = label,
            )
        }
        launchCloudWrite { repo, uid ->
            repo.updateProfileFields(
                uid,
                mapOf(
                    "storageCacheMb" to 48L,
                    "lastCleanupLabel" to label.take(160),
                ),
            )
        }
    }

    fun stopMemoryProcess(processId: String) {
        var nextRam: Int? = null
        var label = ""
        _uiState.update { state ->
            val target = state.memoryProcesses.find { it.id == processId } ?: return@update state
            if (target.isSystem) return@update state
            val updatedRam = (state.ramUsedMb - target.ramMb).coerceAtLeast(1750)
            nextRam = updatedRam
            label = "${target.name} fermé (${target.ramMb} Mo libérés)"
            state.copy(
                memoryProcesses = state.memoryProcesses.filterNot { it.id == processId },
                ramUsedMb = updatedRam,
                lastMemoryCleanupLabel = label,
            )
        }
        val persistedRam = nextRam ?: return
        launchCloudWrite { repo, uid ->
            repo.updateProfileFields(
                uid,
                mapOf(
                    "ramUsedMb" to persistedRam.toLong(),
                    "lastCleanupLabel" to label.take(160),
                ),
            )
        }
    }

    fun addFile(name: String, category: String = "Documents", sizeLabel: String = "1,4 Mo") {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newFile = FileEntry(
            id = "f_${System.currentTimeMillis()}",
            name = cleanName.take(120),
            category = category.trim().ifBlank { "Documents" }.take(60),
            sizeLabel = sizeLabel.trim().ifBlank { "1,4 Mo" }.take(40),
            dateLabel = "Aujourd'hui • ${_uiState.value.currentTimeText}",
        )
        _uiState.update { state ->
            state.copy(files = listOf(newFile) + state.files)
        }
        launchCloudWrite { repo, uid -> repo.addFile(uid, newFile) }
    }

    fun deleteFile(fileId: String) {
        val target = _uiState.value.files.find { it.id == fileId }
        val localPath = target?.localPath
        _uiState.update { state ->
            state.copy(
                files = state.files.filterNot { it.id == fileId },
                galleryPhotos = state.galleryPhotos.filterNot { it.id == fileId },
                voiceNotes = state.voiceNotes.filterNot { it.id == fileId },
            )
        }
        if (localPath != null && hardwareBridge != null) {
            viewModelScope.launch {
                withContext(ioDispatcher) { hardwareBridge.deleteVirtualFile(localPath) }
                refreshHardwareAndVirtualStorage()
            }
        }
        launchCloudWrite { repo, uid -> repo.deleteFile(uid, fileId) }
    }

    private fun evaluateSafe(expr: String): String? {
        if (expr.isBlank()) return "0"
        val normalized = expr
            .replace("×", "*")
            .replace("÷", "/")
            .replace(",", ".")
        return try {
            val tokens = tokenizeExpression(normalized) ?: return null
            val result = evaluateTokens(tokens) ?: return null
            if (result.isNaN() || result.isInfinite()) return null
            if (result % 1.0 == 0.0 && kotlin.math.abs(result) < 1e12) {
                result.toLong().toString()
            } else {
                String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun tokenizeExpression(input: String): List<String>? {
        val tokens = mutableListOf<String>()
        var current = StringBuilder()
        for (i in input.indices) {
            val ch = input[i]
            if (ch.isDigit() || ch == '.') {
                current.append(ch)
            } else if (ch in listOf('+', '-', '*', '/')) {
                if (ch == '-' && current.isEmpty() && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/"))) {
                    current.append(ch)
                } else {
                    if (current.isEmpty()) return null
                    tokens.add(current.toString())
                    current = StringBuilder()
                    tokens.add(ch.toString())
                }
            } else {
                return null
            }
        }
        if (current.isNotEmpty()) {
            tokens.add(current.toString())
        }
        return if (tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/")) null else tokens
    }

    private fun evaluateTokens(tokens: List<String>): Double? {
        val values = mutableListOf<Double>()
        val ops = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if (t == "*" || t == "/") {
                val left = values.removeAt(values.lastIndex)
                val right = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: return null
                val res = if (t == "*") left * right else {
                    if (right == 0.0) return null
                    left / right
                }
                values.add(res)
                i += 2
            } else if (t == "+" || t == "-") {
                ops.add(t)
                i++
            } else {
                values.add(t.toDoubleOrNull() ?: return null)
                i++
            }
        }
        var acc = values.firstOrNull() ?: return null
        for (j in ops.indices) {
            val next = values.getOrNull(j + 1) ?: return null
            acc = if (ops[j] == "+") acc + next else acc - next
        }
        return acc
    }

    // -------------------------------------------------------------------------
    // Boutique Distributeur Indépendant NeoLife International
    // -------------------------------------------------------------------------

    fun dismissShopStatusMessage() {
        _uiState.update { it.copy(shopStatusMessage = null) }
    }

    fun addToShopCart(productId: String) {
        _uiState.update { state ->
            val product = state.shopProducts.find { it.id == productId } ?: return@update state
            if (!product.inStock || product.stockCount <= 0) {
                return@update state.copy(shopStatusMessage = "${product.name} est actuellement en rupture de stock.")
            }
            val currentQty = state.shopCartQuantities[productId] ?: 0
            if (currentQty >= product.stockCount) {
                return@update state.copy(shopStatusMessage = "Stock maximum atteint pour ${product.name} (${product.stockCount}).")
            }
            val nextCart = state.shopCartQuantities.toMutableMap().apply {
                put(productId, currentQty + 1)
            }
            state.copy(
                shopCartQuantities = nextCart,
                shopStatusMessage = null,
            )
        }
    }

    fun decrementShopCart(productId: String) {
        _uiState.update { state ->
            val currentQty = state.shopCartQuantities[productId] ?: return@update state
            val nextCart = state.shopCartQuantities.toMutableMap()
            if (currentQty <= 1) {
                nextCart.remove(productId)
            } else {
                nextCart[productId] = currentQty - 1
            }
            state.copy(shopCartQuantities = nextCart)
        }
    }

    fun clearShopCart() {
        _uiState.update { it.copy(shopCartQuantities = emptyMap()) }
    }

    fun submitShopOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
    ): ShopOrder? {
        val cleanName = customerName.trim().take(100)
        val cleanPhone = customerPhone.trim().take(40)
        val cleanAddress = deliveryAddress.trim().take(240)
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) {
            _uiState.update {
                it.copy(shopStatusMessage = "Renseignez le nom et le numéro du client pour valider.")
            }
            return null
        }

        val state = _uiState.value
        val orderedLines = state.shopCartQuantities.entries.mapNotNull { (productId, qty) ->
            val product = state.shopProducts.find { it.id == productId } ?: return@mapNotNull null
            if (qty <= 0) return@mapNotNull null
            product to qty.coerceAtMost(product.stockCount.coerceAtLeast(1))
        }
        if (orderedLines.isEmpty()) {
            _uiState.update { it.copy(shopStatusMessage = "Votre panier est vide.") }
            return null
        }

        val total = orderedLines.sumOf { (p, qty) -> p.priceAmount * qty }
        val currency = state.shopProfile.currency
        val summary = orderedLines.joinToString(", ") { (p, qty) ->
            "${qty}x ${p.name} (${formatShopPrice(p.priceAmount * qty, currency)})"
        }.take(1000)

        val order = ShopOrder(
            id = "ord_${System.currentTimeMillis()}",
            customerName = cleanName,
            customerPhone = cleanPhone,
            deliveryAddress = cleanAddress,
            itemsSummary = summary,
            totalAmount = total,
            currency = currency,
            status = ShopOrderStatus.PENDING.code,
            dateLabel = "Aujourd'hui • ${state.currentTimeText}",
        )

        val qtyById = orderedLines.associate { (p, qty) -> p.id to qty }
        val changedProducts = mutableListOf<ShopSupplement>()
        val updatedProducts = state.shopProducts.map { product ->
            val bought = qtyById[product.id] ?: 0
            if (bought > 0) {
                val nextStock = (product.stockCount - bought).coerceAtLeast(0)
                val updated = product.copy(
                    stockCount = nextStock,
                    inStock = nextStock > 0 && product.inStock,
                )
                changedProducts.add(updated)
                updated
            } else {
                product
            }
        }
        val updatedOrders = listOf(order) + state.shopOrders

        localShopStore?.saveProducts(updatedProducts)
        localShopStore?.saveOrders(updatedOrders)

        _uiState.update {
            it.copy(
                shopProducts = updatedProducts,
                shopOrders = updatedOrders,
                shopCartQuantities = emptyMap(),
                shopStatusMessage = "Commande enregistrée (${formatShopPrice(total, currency)})",
            )
        }

        launchCloudWrite { repo, uid ->
            val orderRes = repo.createShopOrder(uid, order)
            changedProducts.forEach { updated ->
                repo.saveShopProduct(uid, updated)
            }
            orderRes
        }
        return order
    }

    fun updateShopOrderStatus(orderId: String, nextStatus: String) {
        val safeStatus = enumValues<ShopOrderStatus>().firstOrNull { it.code == nextStatus }?.code ?: return
        val updatedOrders = _uiState.value.shopOrders.map { order ->
            if (order.id == orderId) order.copy(status = safeStatus) else order
        }
        localShopStore?.saveOrders(updatedOrders)
        _uiState.update { it.copy(shopOrders = updatedOrders) }
        launchCloudWrite { repo, uid -> repo.updateShopOrderStatus(uid, orderId, safeStatus) }
    }

    fun deleteShopOrder(orderId: String) {
        val updatedOrders = _uiState.value.shopOrders.filterNot { it.id == orderId }
        localShopStore?.saveOrders(updatedOrders)
        _uiState.update { it.copy(shopOrders = updatedOrders) }
        launchCloudWrite { repo, uid -> repo.deleteShopOrder(uid, orderId) }
    }

    fun saveShopProduct(
        id: String? = null,
        name: String,
        category: String,
        description: String,
        priceAmount: Long,
        unitLabel: String,
        stockCount: Int,
        inStock: Boolean,
    ) {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) {
            _uiState.update { it.copy(shopStatusMessage = "Le nom du complément est obligatoire.") }
            return
        }
        val safeCategory = ShopCategory.entries
            .filter { it != ShopCategory.ALL }
            .firstOrNull { it.label == category }?.label ?: ShopCategory.ENERGY.label
        val cleanStock = stockCount.coerceIn(0, 99_999)
        val cleanPrice = priceAmount.coerceIn(0L, 50_000_000L)
        val cleanUnit = unitLabel.trim().ifBlank { "1 flacon" }.take(60)
        val existing = id?.let { targetId -> _uiState.value.shopProducts.find { it.id == targetId } }
        val productId = existing?.id ?: "nl_custom_${System.currentTimeMillis()}"
        val accentArgb = existing?.accentArgb ?: when (safeCategory) {
            ShopCategory.IMMUNITY.label -> 0xFFEA580CL
            ShopCategory.HEART.label -> 0xFF0284C7L
            ShopCategory.BONES.label -> 0xFF4F46E5L
            ShopCategory.DIGESTION.label -> 0xFF16A34AL
            else -> 0xFF059669L
        }

        val item = ShopSupplement(
            id = productId,
            name = cleanName,
            category = safeCategory,
            description = description.trim().take(500),
            priceAmount = cleanPrice,
            unitLabel = cleanUnit,
            stockCount = cleanStock,
            inStock = inStock && cleanStock > 0,
            accentArgb = accentArgb,
        )

        val current = _uiState.value.shopProducts
        val nextList = if (current.any { it.id == productId }) {
            current.map { if (it.id == productId) item else it }
        } else {
            listOf(item) + current
        }
        localShopStore?.saveProducts(nextList)
        _uiState.update {
            it.copy(
                shopProducts = nextList,
                shopStatusMessage = if (existing != null) "Produit mis à jour : ${item.name}" else "Produit ajouté : ${item.name}",
            )
        }
        launchCloudWrite { repo, uid -> repo.saveShopProduct(uid, item) }
    }

    fun deleteShopProduct(productId: String) {
        val nextList = _uiState.value.shopProducts.filterNot { it.id == productId }
        val nextCart = _uiState.value.shopCartQuantities - productId
        localShopStore?.saveProducts(nextList)
        _uiState.update {
            it.copy(
                shopProducts = nextList,
                shopCartQuantities = nextCart,
                shopStatusMessage = "Produit retiré du catalogue.",
            )
        }
        launchCloudWrite { repo, uid -> repo.deleteShopProduct(uid, productId) }
    }

    fun restoreDefaultNeoLifeCatalog() {
        val current = _uiState.value.shopProducts
        val currentIds = current.mapTo(mutableSetOf()) { it.id }
        val missingDefaults = SampleNeoLifeData.defaultProducts.filterNot { it.id in currentIds }
        if (missingDefaults.isEmpty()) {
            _uiState.update { it.copy(shopStatusMessage = "Tous les compléments NeoLife de base sont déjà présents.") }
            return
        }
        val merged = current + missingDefaults
        localShopStore?.saveProducts(merged)
        _uiState.update {
            it.copy(
                shopProducts = merged,
                shopStatusMessage = "${missingDefaults.size} produit(s) NeoLife restauré(s).",
            )
        }
        launchCloudWrite { repo, uid ->
            var lastRes: Result<Unit> = Result.success(Unit)
            missingDefaults.forEach { prod ->
                lastRes = repo.saveShopProduct(uid, prod)
            }
            lastRes
        }
    }

    fun saveDistributorProfile(profile: DistributorProfile) {
        val safeCurrency = ShopCurrency.entries.firstOrNull { it.code == profile.currency }?.code ?: "FCFA"
        val cleanProfile = DistributorProfile(
            distributorName = profile.distributorName.trim().ifBlank { "Distributeur Indépendant" }.take(100),
            distributorId = profile.distributorId.trim().take(40),
            whatsappPhone = profile.whatsappPhone.trim().take(32),
            currency = safeCurrency,
            shopTagline = profile.shopTagline.trim().take(180),
            officialPortalUrl = profile.officialPortalUrl.trim().take(260),
        )
        localShopStore?.saveProfile(cleanProfile)
        _uiState.update {
            it.copy(
                shopProfile = cleanProfile,
                shopStatusMessage = "Profil distributeur enregistré.",
            )
        }
        launchCloudWrite { repo, uid -> repo.upsertShopProfile(uid, cleanProfile) }
    }

    // -------------------------------------------------------------------------
    // Créateur de Site Web OMISSI
    // -------------------------------------------------------------------------

    fun dismissSiteStatusMessage() {
        _uiState.update { it.copy(siteStatusMessage = null) }
    }

    fun applySiteTemplate(template: SiteTemplateType) {
        val current = _uiState.value
        val owner = current.shopProfile.distributorName.ifBlank {
            currentUserDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: "KONE LACINA"
        }
        val waPhone = current.websiteProject.whatsappPhone.ifBlank { current.shopProfile.whatsappPhone }
        val email = current.websiteProject.contactEmail.ifBlank { currentUserEmail.orEmpty() }
        val preset = SampleWebsiteData.presetFor(
            template = template,
            ownerName = owner,
            whatsappPhone = waPhone,
            email = email,
        )
        persistWebsiteProject(
            project = preset,
            statusMessage = "Modèle « ${template.label} » appliqué.",
        )
    }

    fun saveWebsiteProject(project: WebsiteProject) {
        val clean = sanitizeWebsiteProject(project)
        persistWebsiteProject(
            project = clean,
            statusMessage = "Site « ${clean.siteName} » enregistré.",
        )
    }

    fun addSiteHighlight(
        title: String,
        description: String,
        priceTag: String,
    ) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            _uiState.update { it.copy(siteStatusMessage = "Le titre du bloc est obligatoire.") }
            return
        }
        val newBlock = SiteHighlight(
            id = "hl_${System.currentTimeMillis()}",
            title = cleanTitle,
            description = description.trim().take(260),
            priceTag = priceTag.trim().take(40),
        )
        val current = _uiState.value.websiteProject
        val updated = current.copy(highlights = (current.highlights + newBlock).take(12))
        persistWebsiteProject(
            project = updated,
            statusMessage = "Bloc « $cleanTitle » ajouté au site.",
        )
    }

    fun removeSiteHighlight(highlightId: String) {
        val current = _uiState.value.websiteProject
        val updated = current.copy(
            highlights = current.highlights.filterNot { it.id == highlightId },
        )
        persistWebsiteProject(
            project = updated,
            statusMessage = "Bloc retiré du site.",
        )
    }

    fun syncWebsiteWithNeoLifeShop() {
        val state = _uiState.value
        val shop = state.shopProfile
        val updated = state.websiteProject.copy(
            siteName = "Boutique Santé • ${shop.distributorName}".take(120),
            templateType = SiteTemplateType.NEOLIFE_SHOP,
            aboutText = shop.shopTagline.ifBlank { state.websiteProject.aboutText }.take(1500),
            whatsappPhone = shop.whatsappPhone.ifBlank { state.websiteProject.whatsappPhone }.take(32),
            includeNeoLifeCatalog = true,
        )
        persistWebsiteProject(
            project = updated,
            statusMessage = "Site synchronisé avec votre Boutique NeoLife (${state.shopProducts.size} produits).",
        )
    }

    fun buildCurrentWebsiteHtml(): String {
        val state = _uiState.value
        return WebsiteHtmlGenerator.buildWebsiteHtml(
            project = state.websiteProject,
            shopProfile = state.shopProfile,
            shopProducts = state.shopProducts,
        )
    }

    fun publishWebsiteLocally(): String? {
        val controller = embeddedServerController
        if (controller == null) {
            _uiState.update {
                it.copy(siteStatusMessage = "Serveur HTTP local indisponible dans cet environnement.")
            }
            return null
        }
        val html = buildCurrentWebsiteHtml()
        val wrote = controller.publishStaticWebsite(html)
        if (!wrote) {
            _uiState.update {
                it.copy(siteStatusMessage = "Impossible d'écrire le fichier du site web.")
            }
            return null
        }
        val serverReady = controller.isRunning || controller.ensureRunningForUrl("http://127.0.0.1:8787", "")
        val port = controller.boundPort.takeIf { it > 0 } ?: 8787
        val url = "http://127.0.0.1:$port/site"
        _uiState.update {
            it.copy(
                siteLivePreviewUrl = url,
                siteStatusMessage = if (serverReady) {
                    "Site publié en ligne sur $url"
                } else {
                    "Site préparé sur le port $port ($url)"
                },
            )
        }
        return url
    }

    fun openPublishedSiteInWebApp() {
        val url = _uiState.value.siteLivePreviewUrl ?: publishWebsiteLocally() ?: return
        openWebPortalUrl(url, _uiState.value.websiteProject.siteName)
    }

    private fun sanitizeWebsiteProject(project: WebsiteProject): WebsiteProject {
        return project.copy(
            id = "main_site",
            siteName = project.siteName.trim().ifBlank { "Mon Site Web" }.take(120),
            headline = project.headline.trim().ifBlank { project.siteName.trim().ifBlank { "Bienvenue" } }.take(180),
            subheadline = project.subheadline.trim().take(320),
            aboutText = project.aboutText.trim().take(1500),
            ctaLabel = project.ctaLabel.trim().ifBlank { "Me contacter" }.take(60),
            whatsappPhone = project.whatsappPhone.trim().take(32),
            contactEmail = project.contactEmail.trim().take(120),
            cityCountry = project.cityCountry.trim().take(100),
            highlights = project.highlights.take(12),
        )
    }

    private fun persistWebsiteProject(
        project: WebsiteProject,
        statusMessage: String,
    ) {
        val clean = sanitizeWebsiteProject(project)
        val highlightsJson = WebsiteSerialization.serializeHighlightsJson(clean.highlights)
        localSiteStore?.saveSite(clean)
        _uiState.update {
            it.copy(
                websiteProject = clean,
                siteStatusMessage = statusMessage,
            )
        }
        launchCloudWrite { repo, uid -> repo.upsertSiteProject(uid, clean, highlightsJson) }
    }

    // -------------------------------------------------------------------------
    // Protéger Mon Téléphone (Anti-Vol OMISSI)
    // -------------------------------------------------------------------------

    private fun buildLocalProtectedFallback(
        config: com.example.antitheft.LocalAntiTheftConfig,
    ): List<com.example.antitheft.ProtectedDevice> {
        val hasCoords = config.lastLatitude != null && config.lastLongitude != null
        if (!hasCoords && !config.protectionEnabled) return emptyList()
        return listOf(
            com.example.antitheft.ProtectedDevice(
                id = config.deviceId,
                deviceName = config.deviceName,
                modelLabel = defaultPhysicalModelName,
                protectionEnabled = config.protectionEnabled,
                lostMode = config.lostMode,
                lostMessage = config.lostMessage,
                emergencyPhone = config.emergencyPhone,
                ringAlarm = false,
                latitude = config.lastLatitude ?: 0.0,
                longitude = config.lastLongitude ?: 0.0,
                accuracyMeters = config.lastAccuracyMeters,
                batteryLevel = _uiState.value.batteryLevel,
                charging = _uiState.value.isCharging,
                networkType = locationProvider?.currentNetworkType() ?: "Wi-Fi",
                lastSeenLabel = config.lastSeenLabel,
                lastSeenEpochMs = config.lastSeenEpochMs,
                isCurrentDevice = true,
            ),
        )
    }

    private fun observePingsForDevice(
        repo: OmissiCloudSync,
        uid: String,
        deviceId: String,
    ) {
        pingsObserverJob?.cancel()
        if (deviceId.isBlank()) return
        pingsObserverJob = repo.observeDevicePings(uid, deviceId)
            .onEach { docs ->
                val mapped = docs.map { doc ->
                    val epochMs = doc.createdAt?.toDate()?.time ?: 0L
                    com.example.antitheft.DeviceLocationPing(
                        id = doc.id,
                        latitude = doc.latitude,
                        longitude = doc.longitude,
                        accuracyMeters = doc.accuracyMeters.toFloat(),
                        batteryLevel = doc.batteryLevel,
                        charging = doc.charging,
                        networkType = doc.networkType.ifBlank { "Inconnu" },
                        source = doc.source.ifBlank { "GPS" },
                        recordedLabel = doc.recordedLabel.ifBlank { "Position GPS" },
                        recordedEpochMs = epochMs,
                    )
                }.sortedByDescending { it.recordedEpochMs }
                if (deviceId == currentAntiTheftConfig.deviceId && mapped.isNotEmpty()) {
                    localAntiTheftPings = mapped
                    localAntiTheftStore?.saveLocalPings(mapped)
                }
                _uiState.update { state ->
                    if (state.selectedTrackedDeviceId == deviceId) {
                        state.copy(
                            selectedDevicePings = if (mapped.isNotEmpty() || deviceId != currentAntiTheftConfig.deviceId) {
                                mapped
                            } else {
                                localAntiTheftPings
                            },
                        )
                    } else {
                        state
                    }
                }
            }
            .catch { error -> handleCloudFlowError(error) }
            .launchIn(viewModelScope)
    }

    private fun startAntiTheftHeartbeatLoop() {
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val state = _uiState.value
                if (state.currentAntiTheftProtectionEnabled &&
                    locationProvider?.hasLocationPermission() == true &&
                    locationProvider.isLocationEnabled()
                ) {
                    captureAndSyncLocationInternal(
                        enableProtection = true,
                        recordHistoryPing = false,
                        silent = true,
                    )
                }
            }
        }
    }

    fun refreshAntiTheftPermissions() {
        val hasPerm = locationProvider?.hasLocationPermission() ?: false
        val enabled = locationProvider?.isLocationEnabled() ?: false
        _uiState.update {
            it.copy(
                hasAntiTheftLocationPermission = hasPerm,
                isAntiTheftLocationEnabled = enabled,
            )
        }
    }

    fun openAntiTheftLocationSettings() {
        locationProvider?.openLocationSettings()
    }

    fun dismissAntiTheftStatus() {
        _uiState.update { it.copy(antiTheftStatusMessage = null) }
    }

    fun selectTrackedDevice(deviceId: String) {
        val currentId = currentAntiTheftConfig.deviceId
        _uiState.update { state ->
            state.copy(
                selectedTrackedDeviceId = deviceId,
                selectedDevicePings = if (deviceId == currentId) localAntiTheftPings else emptyList(),
            )
        }
        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (repo != null && uid != null) {
            observePingsForDevice(repo, uid, deviceId)
        }
    }

    fun saveCurrentDeviceAntiTheftConfig(
        deviceName: String,
        lostMessage: String,
        emergencyPhone: String,
    ) {
        val cleanName = deviceName.trim().ifBlank { defaultPhysicalModelName }.take(80)
        val cleanMessage = lostMessage.trim().ifBlank {
            com.example.antitheft.LocalAntiTheftConfig.DEFAULT_LOST_MESSAGE
        }.take(240)
        val cleanPhone = emergencyPhone.trim().take(32)
        currentAntiTheftConfig = currentAntiTheftConfig.copy(
            deviceName = cleanName,
            lostMessage = cleanMessage,
            emergencyPhone = cleanPhone,
        )
        localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
        _uiState.update { state ->
            val updatedDevices = state.protectedDevices.map { dev ->
                if (dev.id == currentAntiTheftConfig.deviceId) {
                    dev.copy(
                        deviceName = cleanName,
                        lostMessage = cleanMessage,
                        emergencyPhone = cleanPhone,
                    )
                } else {
                    dev
                }
            }
            state.copy(
                currentAntiTheftDeviceName = cleanName,
                currentAntiTheftLostMessage = cleanMessage,
                currentAntiTheftEmergencyPhone = cleanPhone,
                protectedDevices = updatedDevices,
                antiTheftStatusMessage = "Paramètres de protection enregistrés.",
            )
        }
        if (cloudProtectedDevices.any { it.id == currentAntiTheftConfig.deviceId }) {
            launchCloudWrite { repo, uid ->
                repo.updateProtectedDeviceFlags(
                    userId = uid,
                    deviceId = currentAntiTheftConfig.deviceId,
                    fields = mapOf(
                        "deviceName" to cleanName,
                        "lostMessage" to cleanMessage,
                        "emergencyPhone" to cleanPhone,
                    ),
                )
            }
        }
    }

    fun toggleCurrentDeviceProtection(enabled: Boolean) {
        if (enabled) {
            registerOrRefreshAntiTheftGps(enableProtection = true)
            return
        }
        currentAntiTheftConfig = currentAntiTheftConfig.copy(protectionEnabled = false)
        localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
        _uiState.update { state ->
            state.copy(
                currentAntiTheftProtectionEnabled = false,
                protectedDevices = state.protectedDevices.map {
                    if (it.id == currentAntiTheftConfig.deviceId) it.copy(protectionEnabled = false) else it
                },
                antiTheftStatusMessage = "Protection GPS mise en pause sur cet appareil.",
            )
        }
        if (cloudProtectedDevices.any { it.id == currentAntiTheftConfig.deviceId }) {
            launchCloudWrite { repo, uid ->
                repo.updateProtectedDeviceFlags(
                    userId = uid,
                    deviceId = currentAntiTheftConfig.deviceId,
                    fields = mapOf("protectionEnabled" to false),
                )
            }
        }
    }

    fun registerOrRefreshAntiTheftGps(enableProtection: Boolean = true) {
        viewModelScope.launch {
            captureAndSyncLocationInternal(
                enableProtection = enableProtection,
                recordHistoryPing = true,
                silent = false,
            )
        }
    }

    private suspend fun captureAndSyncLocationInternal(
        enableProtection: Boolean,
        recordHistoryPing: Boolean,
        silent: Boolean,
    ) {
        val provider = locationProvider
        if (provider == null) {
            if (!silent) {
                _uiState.update {
                    it.copy(antiTheftStatusMessage = "Service GPS indisponible dans cet environnement.")
                }
            }
            return
        }
        refreshAntiTheftPermissions()
        if (!provider.hasLocationPermission()) {
            if (!silent) {
                _uiState.update {
                    it.copy(antiTheftStatusMessage = "Accordez d'abord la permission de localisation.")
                }
            }
            return
        }
        if (!provider.isLocationEnabled()) {
            if (!silent) {
                _uiState.update {
                    it.copy(antiTheftStatusMessage = "Activez la localisation (GPS) sur le téléphone puis réessayez.")
                }
            }
            return
        }

        if (!silent) {
            _uiState.update {
                it.copy(
                    isAntiTheftCapturingLocation = true,
                    antiTheftStatusMessage = null,
                )
            }
        }

        val fixResult = withContext(ioDispatcher) { provider.captureCurrentLocation() }
        val fix = fixResult.getOrNull()
        if (fix == null) {
            val errMsg = fixResult.exceptionOrNull()?.localizedMessage
                ?: "Impossible de capter une position GPS pour le moment."
            _uiState.update {
                it.copy(
                    isAntiTheftCapturingLocation = false,
                    antiTheftStatusMessage = if (silent) it.antiTheftStatusMessage else errMsg,
                )
            }
            return
        }

        val telemetry = withContext(ioDispatcher) { hardwareBridge?.readPhysicalTelemetry() }
        val battery = (telemetry?.batteryLevel ?: _uiState.value.batteryLevel).coerceIn(0, 100)
        val charging = telemetry?.isCharging ?: _uiState.value.isCharging
        val network = provider.currentNetworkType()
        val nowMs = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE)
        val seenLabel = "Aujourd'hui ${timeFmt.format(Date(nowMs))}"

        currentAntiTheftConfig = currentAntiTheftConfig.copy(
            protectionEnabled = enableProtection || currentAntiTheftConfig.protectionEnabled,
            lastLatitude = fix.latitude,
            lastLongitude = fix.longitude,
            lastAccuracyMeters = fix.accuracyMeters,
            lastSeenLabel = seenLabel,
            lastSeenEpochMs = nowMs,
        )
        localAntiTheftStore?.saveConfig(currentAntiTheftConfig)

        val currentRemote = cloudProtectedDevices.firstOrNull { it.id == currentAntiTheftConfig.deviceId }
        val deviceEntry = com.example.antitheft.ProtectedDevice(
            id = currentAntiTheftConfig.deviceId,
            deviceName = currentAntiTheftConfig.deviceName,
            modelLabel = defaultPhysicalModelName,
            protectionEnabled = currentAntiTheftConfig.protectionEnabled,
            lostMode = currentRemote?.lostMode ?: currentAntiTheftConfig.lostMode,
            lostMessage = currentAntiTheftConfig.lostMessage,
            emergencyPhone = currentAntiTheftConfig.emergencyPhone,
            ringAlarm = currentRemote?.ringAlarm ?: _uiState.value.isLocalAntiTheftAlarmActive,
            latitude = fix.latitude,
            longitude = fix.longitude,
            accuracyMeters = fix.accuracyMeters,
            batteryLevel = battery,
            charging = charging,
            networkType = network,
            lastSeenLabel = seenLabel,
            lastSeenEpochMs = nowMs,
            isCurrentDevice = true,
        )

        val newPing = com.example.antitheft.DeviceLocationPing(
            id = "ping_$nowMs",
            latitude = fix.latitude,
            longitude = fix.longitude,
            accuracyMeters = fix.accuracyMeters,
            batteryLevel = battery,
            charging = charging,
            networkType = network,
            source = fix.source,
            recordedLabel = seenLabel,
            recordedEpochMs = nowMs,
        )
        if (recordHistoryPing || localAntiTheftPings.isEmpty()) {
            localAntiTheftPings = (listOf(newPing) + localAntiTheftPings).take(40)
            localAntiTheftStore?.saveLocalPings(localAntiTheftPings)
        }

        _uiState.update { state ->
            val others = state.protectedDevices.filterNot { it.id == deviceEntry.id }
            val mergedDevices = listOf(deviceEntry) + others
            state.copy(
                isAntiTheftCapturingLocation = false,
                currentAntiTheftProtectionEnabled = deviceEntry.protectionEnabled,
                protectedDevices = mergedDevices,
                selectedTrackedDeviceId = state.selectedTrackedDeviceId ?: deviceEntry.id,
                selectedDevicePings = if (state.selectedTrackedDeviceId == null || state.selectedTrackedDeviceId == deviceEntry.id) {
                    localAntiTheftPings
                } else {
                    state.selectedDevicePings
                },
                antiTheftStatusMessage = if (silent) {
                    state.antiTheftStatusMessage
                } else {
                    "Position enregistrée (${fix.source}, ±${fix.accuracyMeters.toInt()} m)."
                },
            )
        }

        val repo = cloudRepository
        val uid = currentUserId?.takeIf { it.isNotBlank() }
        if (repo != null && uid != null) {
            launchCloudWrite { r, u -> r.upsertProtectedDevice(u, deviceEntry) }
            if (recordHistoryPing || localAntiTheftPings.size == 1) {
                launchCloudWrite { r, u -> r.recordDevicePing(u, deviceEntry.id, newPing) }
            }
        }
    }

    fun setRemoteLostMode(
        deviceId: String,
        enabled: Boolean,
        customMessage: String? = null,
    ) {
        val cleanMsg = customMessage?.trim()?.take(240)
        if (deviceId == currentAntiTheftConfig.deviceId) {
            currentAntiTheftConfig = currentAntiTheftConfig.copy(
                lostMode = enabled,
                lostMessage = cleanMsg?.ifBlank { null } ?: currentAntiTheftConfig.lostMessage,
            )
            localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
        }
        _uiState.update { state ->
            state.copy(
                isLocalLostModeActive = if (deviceId == currentAntiTheftConfig.deviceId) enabled else state.isLocalLostModeActive,
                currentAntiTheftLostMode = if (deviceId == currentAntiTheftConfig.deviceId) enabled else state.currentAntiTheftLostMode,
                currentAntiTheftLostMessage = if (deviceId == currentAntiTheftConfig.deviceId && !cleanMsg.isNullOrBlank()) {
                    cleanMsg
                } else {
                    state.currentAntiTheftLostMessage
                },
                protectedDevices = state.protectedDevices.map { dev ->
                    if (dev.id == deviceId) {
                        dev.copy(
                            lostMode = enabled,
                            lostMessage = cleanMsg?.ifBlank { null } ?: dev.lostMessage,
                        )
                    } else {
                        dev
                    }
                },
                antiTheftStatusMessage = if (enabled) {
                    "Mode Perdu activé à distance."
                } else {
                    "Mode Perdu désactivé."
                },
            )
        }
        val fields = buildMap<String, Any> {
            put("lostMode", enabled)
            if (!cleanMsg.isNullOrBlank()) put("lostMessage", cleanMsg)
        }
        launchCloudWrite { repo, uid -> repo.updateProtectedDeviceFlags(uid, deviceId, fields) }
    }

    fun setRemoteRingAlarm(deviceId: String, enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isLocalAntiTheftAlarmActive = if (deviceId == currentAntiTheftConfig.deviceId) enabled else state.isLocalAntiTheftAlarmActive,
                protectedDevices = state.protectedDevices.map { dev ->
                    if (dev.id == deviceId) dev.copy(ringAlarm = enabled) else dev
                },
                antiTheftStatusMessage = if (enabled) {
                    "Signal d'alarme envoyé vers l'appareil."
                } else {
                    "Alarme arrêtée."
                },
            )
        }
        launchCloudWrite { repo, uid ->
            repo.updateProtectedDeviceFlags(
                userId = uid,
                deviceId = deviceId,
                fields = mapOf("ringAlarm" to enabled),
            )
        }
    }

    fun stopLocalAntiTheftAlarm() {
        setRemoteRingAlarm(currentAntiTheftConfig.deviceId, enabled = false)
    }

    fun unlockLocalLostMode() {
        val currentId = currentAntiTheftConfig.deviceId
        currentAntiTheftConfig = currentAntiTheftConfig.copy(lostMode = false)
        localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
        _uiState.update { state ->
            state.copy(
                isLocalLostModeActive = false,
                isLocalAntiTheftAlarmActive = false,
                currentAntiTheftLostMode = false,
                protectedDevices = state.protectedDevices.map {
                    if (it.id == currentId) it.copy(lostMode = false, ringAlarm = false) else it
                },
                antiTheftStatusMessage = "Téléphone déverrouillé par le propriétaire.",
            )
        }
        launchCloudWrite { repo, uid ->
            repo.updateProtectedDeviceFlags(
                userId = uid,
                deviceId = currentId,
                fields = mapOf("lostMode" to false, "ringAlarm" to false),
            )
        }
    }

    fun deleteProtectedDevice(deviceId: String) {
        if (deviceId == currentAntiTheftConfig.deviceId) {
            currentAntiTheftConfig = currentAntiTheftConfig.copy(
                protectionEnabled = false,
                lostMode = false,
            )
            localAntiTheftStore?.saveConfig(currentAntiTheftConfig)
        }
        _uiState.update { state ->
            val remaining = state.protectedDevices.filterNot { it.id == deviceId }
            val nextSelected = if (state.selectedTrackedDeviceId == deviceId) {
                remaining.firstOrNull()?.id
            } else {
                state.selectedTrackedDeviceId
            }
            state.copy(
                protectedDevices = remaining,
                selectedTrackedDeviceId = nextSelected,
                selectedDevicePings = if (state.selectedTrackedDeviceId == deviceId) emptyList() else state.selectedDevicePings,
                currentAntiTheftProtectionEnabled = if (deviceId == currentAntiTheftConfig.deviceId) false else state.currentAntiTheftProtectionEnabled,
                antiTheftStatusMessage = "Appareil retiré de la protection.",
            )
        }
        launchCloudWrite { repo, uid -> repo.deleteProtectedDevice(uid, deviceId) }
    }

    fun openTrackedDeviceOnInAppMap(device: com.example.antitheft.ProtectedDevice) {
        val latStr = String.format(Locale.US, "%.6f", device.latitude)
        val lngStr = String.format(Locale.US, "%.6f", device.longitude)
        val url = "https://www.openstreetmap.org/?mlat=$latStr&mlon=$lngStr#map=17/$latStr/$lngStr"
        openWebPortalUrl(url, "Carte GPS • ${device.deviceName}")
    }

    fun openTrackedDeviceInMaps(device: com.example.antitheft.ProtectedDevice) {
        val opened = locationProvider?.openInExternalMaps(device.latitude, device.longitude, device.deviceName) ?: false
        if (!opened) {
            openTrackedDeviceOnInAppMap(device)
        }
    }

    fun shareTrackedDeviceLocation(device: com.example.antitheft.ProtectedDevice) {
        val latStr = String.format(Locale.US, "%.6f", device.latitude)
        val lngStr = String.format(Locale.US, "%.6f", device.longitude)
        val msg = buildString {
            appendLine("OMISSI Anti-Vol — Position de « ${device.deviceName} »")
            appendLine("GPS : $latStr, $lngStr (±${device.accuracyMeters.toInt()} m)")
            appendLine("Batterie : ${device.batteryLevel}% • Réseau : ${device.networkType}")
            appendLine("Dernière position : ${device.lastSeenLabel}")
            append("Carte Google Maps : https://maps.google.com/?q=$latStr,$lngStr")
        }
        locationProvider?.shareLocationText(msg)
    }

    fun dialEmergencyContact(phone: String) {
        val ok = locationProvider?.dialEmergencyNumber(phone) ?: false
        if (!ok) {
            _uiState.update { it.copy(antiTheftStatusMessage = "Numéro d'urgence vide ou invalide.") }
        }
    }
}
