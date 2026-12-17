package com.example.cloud

import androidx.annotation.Keep
import com.example.ui.phone.FileEntry
import com.example.ui.phone.NoteItem
import com.example.ui.phone.TodoTask
import com.example.ui.phone.VaultSecret
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.flow.Flow

@Keep
@IgnoreExtraProperties
data class OmissiProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val vaultPin: String = "",
    val pinConfigured: Boolean? = null,
    val activeSpace: String = "PERSONAL",
    val workProfilePaused: Boolean = false,
    val darkTheme: Boolean = true,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val brightness: Double = 0.88,
    val ramUsedMb: Long = 3840L,
    val storageCacheMb: Long = 2640L,
    val storageDocsGb: Double = 7.0,
    val lastCleanupLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiNoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val updatedLabel: String = "",
    val tagColorArgb: Long = 0xFFF59E0BL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dueLabel: String = "",
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiSecretDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val secretValue: String = "",
    val updatedLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiFileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val sizeLabel: String = "",
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiCloudProviderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerId: String = "",
    val enabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiSharedDropDoc(
    val shareCode: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val category: String = "",
    val sizeBytes: Long = 0L,
    val payloadBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiPersonalCloudFileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mimeType: String = "",
    val category: String = "",
    val sizeBytes: Long = 0L,
    val sizeLabel: String = "",
    val chunkCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiCloudChunkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chunkIndex: Int = 0,
    val data: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiShopProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val distributorName: String = "",
    val distributorId: String = "",
    val whatsappPhone: String = "",
    val currency: String = "FCFA",
    val shopTagline: String = "",
    val officialPortalUrl: String = "https://shopneolife.com",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiShopProductDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Énergie",
    val description: String = "",
    val priceAmount: Long = 0L,
    val unitLabel: String = "",
    val stockCount: Int = 0,
    val inStock: Boolean = true,
    val accentArgb: Long = 0xFF059669L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiShopOrderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val totalAmount: Long = 0L,
    val currency: String = "FCFA",
    val status: String = "PENDING",
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiSiteProjectDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val siteName: String = "",
    val templateType: String = "NEOLIFE_SHOP",
    val headline: String = "",
    val subheadline: String = "",
    val aboutText: String = "",
    val ctaLabel: String = "Commander sur WhatsApp",
    val whatsappPhone: String = "",
    val contactEmail: String = "",
    val cityCountry: String = "",
    val themePreset: String = "EMERALD",
    val highlightsJson: String = "[]",
    val includeNeoLifeCatalog: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiProtectedDeviceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val modelLabel: String = "",
    val protectionEnabled: Boolean = false,
    val lostMode: Boolean = false,
    val lostMessage: String = "",
    val emergencyPhone: String = "",
    val ringAlarm: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Double = 0.0,
    val batteryLevel: Int = 0,
    val charging: Boolean = false,
    val networkType: String = "",
    val lastSeenLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OmissiDevicePingDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Double = 0.0,
    val batteryLevel: Int = 0,
    val charging: Boolean = false,
    val networkType: String = "",
    val source: String = "GPS",
    val recordedLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

interface OmissiCloudSync {
    fun observeProfile(userId: String): Flow<OmissiProfileDoc?>
    fun observeNotes(userId: String): Flow<List<OmissiNoteDoc>>
    fun observeTasks(userId: String): Flow<List<OmissiTaskDoc>>
    fun observeSecrets(userId: String): Flow<List<OmissiSecretDoc>>
    fun observeFiles(userId: String): Flow<List<OmissiFileDoc>>
    fun observeCloudProviders(userId: String): Flow<List<OmissiCloudProviderDoc>>
    fun observePersonalCloudFiles(userId: String): Flow<List<OmissiPersonalCloudFileDoc>>
    fun observeShopProfile(userId: String): Flow<OmissiShopProfileDoc?>
    fun observeShopProducts(userId: String): Flow<List<OmissiShopProductDoc>>
    fun observeShopOrders(userId: String): Flow<List<OmissiShopOrderDoc>>
    fun observeSiteProject(userId: String): Flow<OmissiSiteProjectDoc?>
    fun observeProtectedDevices(userId: String): Flow<List<OmissiProtectedDeviceDoc>>
    fun observeDevicePings(userId: String, deviceId: String): Flow<List<OmissiDevicePingDoc>>

    suspend fun ensureInitialWorkspace(
        userId: String,
        displayName: String?,
        initialNotes: List<NoteItem>,
        initialTasks: List<TodoTask>,
        initialSecrets: List<VaultSecret>,
        initialFiles: List<FileEntry>,
    ): Result<Unit>

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit>
    suspend fun addNote(userId: String, note: NoteItem): Result<Unit>
    suspend fun deleteNote(userId: String, noteId: String): Result<Unit>
    suspend fun addTask(userId: String, task: TodoTask): Result<Unit>
    suspend fun toggleTask(userId: String, taskId: String, done: Boolean): Result<Unit>
    suspend fun deleteTask(userId: String, taskId: String): Result<Unit>
    suspend fun addSecret(userId: String, secret: VaultSecret): Result<Unit>
    suspend fun addFile(userId: String, file: FileEntry): Result<Unit>
    suspend fun deleteFile(userId: String, fileId: String): Result<Unit>
    suspend fun setCloudProviderEnabled(userId: String, providerId: String, enabled: Boolean): Result<Unit>

    suspend fun uploadPersonalCloudFile(
        userId: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<OmissiPersonalCloudFileDoc>

    suspend fun downloadPersonalCloudFile(
        userId: String,
        cloudFileId: String,
    ): Result<ByteArray>

    suspend fun deletePersonalCloudFile(
        userId: String,
        cloudFileId: String,
    ): Result<Unit>

    suspend fun publishSharedDrop(
        userId: String,
        senderName: String,
        fileName: String,
        mimeType: String,
        category: String,
        sizeBytes: Long,
        payloadBase64: String,
    ): Result<String>

    suspend fun fetchSharedDrop(shareCode: String): Result<OmissiSharedDropDoc>

    suspend fun ensureInitialShopCatalog(
        userId: String,
        defaultProfile: com.example.ui.phone.DistributorProfile,
        defaultProducts: List<com.example.ui.phone.ShopSupplement>,
    ): Result<Unit>

    suspend fun upsertShopProfile(
        userId: String,
        profile: com.example.ui.phone.DistributorProfile,
    ): Result<Unit>

    suspend fun saveShopProduct(
        userId: String,
        product: com.example.ui.phone.ShopSupplement,
    ): Result<Unit>

    suspend fun deleteShopProduct(userId: String, productId: String): Result<Unit>

    suspend fun createShopOrder(
        userId: String,
        order: com.example.ui.phone.ShopOrder,
    ): Result<Unit>

    suspend fun updateShopOrderStatus(
        userId: String,
        orderId: String,
        status: String,
    ): Result<Unit>

    suspend fun deleteShopOrder(userId: String, orderId: String): Result<Unit>

    suspend fun upsertSiteProject(
        userId: String,
        project: com.example.ui.phone.WebsiteProject,
        highlightsJson: String,
    ): Result<Unit>

    suspend fun upsertProtectedDevice(
        userId: String,
        device: com.example.antitheft.ProtectedDevice,
    ): Result<Unit>

    suspend fun updateProtectedDeviceFlags(
        userId: String,
        deviceId: String,
        fields: Map<String, Any>,
    ): Result<Unit>

    suspend fun recordDevicePing(
        userId: String,
        deviceId: String,
        ping: com.example.antitheft.DeviceLocationPing,
    ): Result<Unit>

    suspend fun deleteProtectedDevice(
        userId: String,
        deviceId: String,
    ): Result<Unit>
}
