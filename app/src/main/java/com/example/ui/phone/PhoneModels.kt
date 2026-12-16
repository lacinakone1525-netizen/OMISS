package com.example.ui.phone

import androidx.compose.ui.graphics.Color
import com.example.R

enum class PhoneAppId(
    val title: String,
    val isDockApp: Boolean = false,
) {
    PHONE("Téléphone", isDockApp = true),
    MESSAGES("Messages", isDockApp = true),
    GALLERY("Galerie", isDockApp = true),
    VAULT("Coffre-fort", isDockApp = true),
    CAMERA("Caméra"),
    RECORDER("Studio Vocal"),
    MUSIC("Musique"),
    WEATHER("Météo"),
    NOTES("Notes"),
    CLOCK("Horloge"),
    CALCULATOR("Calculatrice"),
    FILES("Fichiers"),
    CONTACTS("Contacts"),
    CALENDAR("Calendrier"),
    TASKS("Tâches"),
    SETTINGS("Paramètres"),
    MEMORY("Mémoire"),
    CLOUD("Mon Cloud"),
    HARDWARE("Matériel & OS"),
    STORE("Play Store"),
    SHOP("Boutique"),
    WEB_APP("OMISSI Web"),
}

enum class PhoneSpace(
    val label: String,
    val badge: String,
    val subtitle: String,
    val accentColor: Color,
) {
    PERSONAL(
        label = "Personnel",
        badge = "Principal",
        subtitle = "Toutes vos applications quotidiennes",
        accentColor = Color(0xFFF59E0B),
    ),
    WORK(
        label = "Travail",
        badge = "Pro",
        subtitle = "Profil professionnel isolé",
        accentColor = Color(0xFF38BDF8),
    ),
    PRIVATE(
        label = "Privé",
        badge = "Chiffré",
        subtitle = "Espace privé protégé par PIN",
        accentColor = Color(0xFF10B981),
    ),
}

enum class GalaxyMode(
    val label: String,
    val subtitle: String,
    val accentColor: Color,
) {
    NORMAL("Normal", "Standard Galaxy", Color(0xFF0381FE)),
    WORK("Travail", "Concentration & Pro", Color(0xFF38BDF8)),
    SLEEP("Sommeil", "Repos • NPD & Sombre", Color(0xFF818CF8)),
    CINEMA("Cinéma", "Silence • Immersion", Color(0xFFF59E0B)),
    POWER_SAVE("Éco. batterie", "Autonomie max", Color(0xFF10B981)),
}

data class VirtualAttachment(
    val fileId: String,
    val name: String,
    val category: String,
    val sizeLabel: String,
    val mimeType: String? = null,
    val localPath: String? = null,
)

data class ChatMessage(
    val id: String,
    val text: String,
    val time: String,
    val isFromMe: Boolean,
    val attachment: VirtualAttachment? = null,
)

data class MessageThread(
    val id: String,
    val contactName: String,
    val avatarInitials: String,
    val avatarColor: Color,
    val lastTime: String,
    val unreadCount: Int,
    val messages: List<ChatMessage>,
    val phoneNumber: String? = null,
)

data class GalleryPhoto(
    val id: String,
    val title: String,
    val location: String,
    val dateLabel: String,
    val resolution: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accentColor: Color,
    val drawableRes: Int? = null,
    val localPath: String? = null,
)

data class CallLogEntry(
    val id: String,
    val name: String,
    val number: String,
    val timeLabel: String,
    val type: CallType,
)

enum class CallType { INCOMING, OUTGOING, MISSED }

data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: String,
    val tagColor: Color,
)

data class AlarmItem(
    val id: String,
    val time: String,
    val label: String,
    val days: String,
    val enabled: Boolean,
)

data class VaultSecret(
    val id: String,
    val title: String,
    val category: String,
    val secretValue: String,
    val updatedAt: String,
)

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val accentColor: Color,
)

data class ContactPerson(
    val id: String,
    val name: String,
    val role: String,
    val phone: String,
    val initials: String,
    val color: Color,
)

data class FileEntry(
    val id: String,
    val name: String,
    val category: String,
    val sizeLabel: String,
    val dateLabel: String,
    val localPath: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val isVirtualDeviceFile: Boolean = false,
)

data class PersonalCloudFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val category: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val dateLabel: String,
    val chunkCount: Int,
)

data class VoiceNote(
    val id: String,
    val title: String,
    val durationSec: Int,
    val sizeLabel: String,
    val dateLabel: String,
    val localPath: String,
)

data class TodoTask(
    val id: String,
    val title: String,
    val dueLabel: String,
    val done: Boolean,
)

data class MemoryProcess(
    val id: String,
    val name: String,
    val ramMb: Int,
    val isSystem: Boolean = false,
)

enum class CloudStorageCategory(val label: String) {
    ALL("Tous"),
    ENCRYPTED("Chiffrés E2E"),
    HIGH_CAPACITY("15–20 Go"),
    PRO_API("API / Pro"),
}

data class CloudStorageProvider(
    val id: String,
    val name: String,
    val freeGb: Int,
    val url: String,
    val badge: String,
    val description: String,
    val accentColor: Color,
    val categories: Set<CloudStorageCategory>,
)

data class VirtualInstalledApp(
    val id: String,
    val name: String,
    val url: String,
    val category: String,
    val accentColorArgb: Long,
    val iconLetter: String,
)

data class StoreCatalogApp(
    val id: String,
    val name: String,
    val url: String,
    val category: String,
    val description: String,
    val accentColorArgb: Long,
    val iconLetter: String,
)

enum class ShopCategory(val label: String) {
    ALL("Tous"),
    ENERGY("Énergie"),
    IMMUNITY("Immunité"),
    HEART("Cœur & Oméga"),
    BONES("Os & Articulations"),
    DIGESTION("Digestion"),
}

enum class ShopCurrency(val code: String) {
    FCFA("FCFA"),
    EUR("EUR"),
    USD("USD"),
}

enum class ShopOrderStatus(val code: String, val label: String) {
    PENDING("PENDING", "En attente"),
    CONFIRMED("CONFIRMED", "Confirmée"),
    DELIVERED("DELIVERED", "Livrée"),
}

data class DistributorProfile(
    val distributorName: String = "KONE LACINA",
    val distributorId: String = "",
    val whatsappPhone: String = "",
    val currency: String = "FCFA",
    val shopTagline: String = "Bien-être cellulaire & nutrition complète • Distributeur Indépendant NeoLife International",
    val officialPortalUrl: String = "https://shopneolife.com",
)

data class ShopSupplement(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val priceAmount: Long,
    val unitLabel: String,
    val stockCount: Int,
    val inStock: Boolean,
    val accentArgb: Long = 0xFF059669L,
)

data class ShopOrder(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val itemsSummary: String,
    val totalAmount: Long,
    val currency: String,
    val status: String = "PENDING",
    val dateLabel: String = "Aujourd'hui",
)

fun formatShopPrice(amount: Long, currency: String): String {
    val clean = amount.coerceAtLeast(0L).toString()
    val grouped = clean.reversed().chunked(3).joinToString(" ").reversed()
    return when (currency) {
        "EUR" -> "$grouped €"
        "USD" -> "$$grouped"
        else -> "$grouped FCFA"
    }
}

object SampleNeoLifeData {
    val defaultProfile = DistributorProfile()

    val defaultProducts = listOf(
        ShopSupplement(
            id = "nl_pro_vitality",
            name = "Pro Vitality+",
            category = "Énergie",
            description = "Complexe quotidien complet combinant Tre-en-en, Carotenoid Complex, Salmon Oil Plus et vitamines/minéraux essentiels.",
            priceAmount = 34000L,
            unitLabel = "30 sachets",
            stockCount = 15,
            inStock = true,
            accentArgb = 0xFF059669L,
        ),
        ShopSupplement(
            id = "nl_tre_en_en",
            name = "Tre-en-en Grain Concentrates",
            category = "Énergie",
            description = "Lipides et stérols de céréales complètes pour soutenir la nutrition et l'énergie cellulaire au quotidien.",
            priceAmount = 26500L,
            unitLabel = "120 gélules",
            stockCount = 18,
            inStock = true,
            accentArgb = 0xFFD97706L,
        ),
        ShopSupplement(
            id = "nl_formula_iv_plus",
            name = "Formula IV Plus",
            category = "Énergie",
            description = "Formule multi-vitamines et minéraux sans fer enrichie en lipides et stérols Tre-en-en.",
            priceAmount = 29000L,
            unitLabel = "60 sachets",
            stockCount = 12,
            inStock = true,
            accentArgb = 0xFF0D9488L,
        ),
        ShopSupplement(
            id = "nl_carotenoid",
            name = "Carotenoid Complex",
            category = "Immunité",
            description = "Caroténoïdes issus de fruits et légumes entiers pour soutenir les défenses antioxydantes naturelles.",
            priceAmount = 33000L,
            unitLabel = "90 gélules",
            stockCount = 10,
            inStock = true,
            accentArgb = 0xFFEA580CL,
        ),
        ShopSupplement(
            id = "nl_vit_c",
            name = "Vitamin C (Sustained Release)",
            category = "Immunité",
            description = "Vitamine C à libération prolongée sur 6 heures avec complexe de bioflavonoïdes d'agrumes.",
            priceAmount = 16500L,
            unitLabel = "100 comprimés",
            stockCount = 22,
            inStock = true,
            accentArgb = 0xFFF59E0BL,
        ),
        ShopSupplement(
            id = "nl_chelated_zinc",
            name = "Chelated Zinc",
            category = "Immunité",
            description = "Zinc chélaté haute biodisponibilité contribuant au fonctionnement normal du système immunitaire.",
            priceAmount = 14000L,
            unitLabel = "100 comprimés",
            stockCount = 20,
            inStock = true,
            accentArgb = 0xFF2563EBL,
        ),
        ShopSupplement(
            id = "nl_salmon_oil_plus",
            name = "Omega-3 Salmon Oil Plus",
            category = "Cœur & Oméga",
            description = "Huile de saumon pure apportant les 8 oméga-3 naturels (EPA, DHA, DPA...) pour cœur, cerveau et articulations.",
            priceAmount = 27500L,
            unitLabel = "90 gélules",
            stockCount = 16,
            inStock = true,
            accentArgb = 0xFF0284C7L,
        ),
        ShopSupplement(
            id = "nl_cal_mag",
            name = "Chelated Cal-Mag + Vitamine D3",
            category = "Os & Articulations",
            description = "Calcium, magnésium et vitamine D3 (1 000 UI) pour le maintien d'une ossature et d'une fonction musculaire normales.",
            priceAmount = 17500L,
            unitLabel = "90 comprimés",
            stockCount = 14,
            inStock = true,
            accentArgb = 0xFF4F46E5L,
        ),
        ShopSupplement(
            id = "nl_full_motion",
            name = "Full Motion",
            category = "Os & Articulations",
            description = "Glucosamine pure associée à des plantes et minéraux régénérants pour le confort articulaire.",
            priceAmount = 24000L,
            unitLabel = "90 comprimés",
            stockCount = 9,
            inStock = true,
            accentArgb = 0xFF7C3AEDL,
        ),
        ShopSupplement(
            id = "nl_aloe_vera_plus",
            name = "Aloe Vera Plus",
            category = "Digestion",
            description = "Boisson rafraîchissante au gel pur d'Aloe Vera, camomille et ginseng pour le bien-être digestif.",
            priceAmount = 18500L,
            unitLabel = "1 Litre",
            stockCount = 11,
            inStock = true,
            accentArgb = 0xFF16A34AL,
        ),
    )
}

data class PhoneUiState(
    val activeApp: PhoneAppId? = null,
    val activeSpace: PhoneSpace = PhoneSpace.PERSONAL,
    val isWorkProfilePaused: Boolean = false,
    val isPrivateSpaceUnlocked: Boolean = false,
    val privateSpaceEnteredPin: String = "",
    val privateSpaceError: String? = null,
    val privateSpaceShakeTick: Int = 0,
    val recentApps: List<PhoneAppId> = emptyList(),
    val showRecents: Boolean = false,
    val isQuickSettingsOpen: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    val isScreenLocked: Boolean = false,
    val searchQuery: String = "",
    val currentTimeText: String = "09:41",
    val currentSecondsText: String = "00",
    val currentDateText: String = "Dimanche 13 Déc.",
    val batteryLevel: Int = 87,
    val isCharging: Boolean = false,
    val isWifiEnabled: Boolean = true,
    val isMobileDataEnabled: Boolean = true,
    val isBluetoothEnabled: Boolean = true,
    val isFlashlightOn: Boolean = false,
    val isDoNotDisturb: Boolean = false,
    val isDarkTheme: Boolean = true,
    val brightness: Float = 0.88f,
    val signalBars: Int = 4,
    val activeGalaxyMode: GalaxyMode = GalaxyMode.NORMAL,
    val isAutoRotate: Boolean = true,
    val isPowerSaving: Boolean = false,
    val isAodEnabled: Boolean = true,
    val splitScreenSecondaryApp: PhoneAppId? = null,
    // Messages
    val messageThreads: List<MessageThread> = SamplePhoneData.threads,
    val activeThreadId: String? = null,
    // Gallery
    val galleryPhotos: List<GalleryPhoto> = SamplePhoneData.photos,
    val selectedPhotoId: String? = null,
    // Phone
    val dialerInput: String = "",
    val activeCallNumber: String? = null,
    val callLogs: List<CallLogEntry> = SamplePhoneData.callLogs,
    // Notes
    val notes: List<NoteItem> = SamplePhoneData.notes,
    // Clock
    val alarms: List<AlarmItem> = SamplePhoneData.alarms,
    val stopwatchMillis: Long = 0L,
    val isStopwatchRunning: Boolean = false,
    // Calculator
    val calcExpression: String = "",
    val calcResult: String = "0",
    // Vault (Coffre-fort)
    val vaultPin: String = "",
    val isPinConfigured: Boolean = false,
    val setupPinDraft: String = "",
    val setupPinConfirming: Boolean = false,
    val enteredPin: String = "",
    val isVaultUnlocked: Boolean = false,
    val vaultError: String? = null,
    val vaultShakeTick: Int = 0,
    val vaultSecrets: List<VaultSecret> = SamplePhoneData.vaultSecrets,
    // Music
    val tracks: List<MusicTrack> = SamplePhoneData.tracks,
    val currentTrackIndex: Int = 0,
    val isMusicPlaying: Boolean = false,
    val musicProgressSec: Int = 48,
    // Contacts
    val contacts: List<ContactPerson> = SamplePhoneData.contacts,
    // Files & Voice Studio
    val files: List<FileEntry> = SamplePhoneData.files,
    val voiceNotes: List<VoiceNote> = emptyList(),
    // Tasks
    val tasks: List<TodoTask> = SamplePhoneData.tasks,
    // Memory & Storage (Mémoire) + Real Hardware & Virtual Storage
    val physicalTelemetry: com.example.device.PhysicalDeviceTelemetry = com.example.device.PhysicalDeviceTelemetry(),
    val virtualStorageStats: com.example.device.VirtualStorageStats = com.example.device.VirtualStorageStats(),
    val virtualStatusMessage: String? = null,
    val ramTotalGb: Float = 8.0f,
    val ramUsedMb: Int = 3840,
    val storageTotalGb: Float = 128.0f,
    val storageSystemGb: Float = 18.4f,
    val storageAppsGb: Float = 24.2f,
    val storageMediaGb: Float = 15.8f,
    val storageDocsGb: Float = 7.0f,
    val storageCacheMb: Int = 2640,
    val isOptimizingMemory: Boolean = false,
    val lastMemoryCleanupLabel: String? = null,
    val memoryProcesses: List<MemoryProcess> = SamplePhoneData.memoryProcesses,
    // Cloud Sync (Firebase Firestore)
    val cloudAccountEmail: String? = null,
    val cloudSyncActive: Boolean = false,
    val cloudSyncError: String? = null,
    val activeCloudProviderIds: Set<String> = emptySet(),
    val personalCloudFiles: List<PersonalCloudFile> = emptyList(),
    val isPersonalCloudBusy: Boolean = false,
    val personalCloudQuotaBytes: Long = 1000L * 1024L * 1024L * 1024L,
    val personalCloudServerSparkLimitBytes: Long = 1024L * 1024L * 1024L,
    val customServerEnabled: Boolean = false,
    val customServerUrl: String = "",
    val customServerHasToken: Boolean = false,
    val customServerConnected: Boolean = false,
    val customServerName: String? = null,
    val customServerUsedBytes: Long? = null,
    val customServerTotalBytes: Long? = null,
    // Built-in Web / Cloud Portal & Store Apps
    val webLaunchUrl: String = "https://funny-basbousa-07e6fd.netlify.app/",
    val webLaunchTitle: String = "OMISSI Web",
    val webPortalMode: Boolean = false,
    val installedVirtualApps: List<VirtualInstalledApp> = emptyList(),
    val activeVirtualApp: VirtualInstalledApp? = null,
    // Virtual File Sharing
    val lastCreatedShareCode: String? = null,
    val isSharingBusy: Boolean = false,
    // In-App Update Status
    val appVersionLabel: String = "v1.0 (build 1)",
    val appUpdateStatus: com.example.update.AppUpdateStatus = com.example.update.AppUpdateStatus.Idle,
    val updateBannerDismissed: Boolean = false,
    // Boutique Distributeur Indépendant NeoLife
    val shopProfile: DistributorProfile = SampleNeoLifeData.defaultProfile,
    val shopProducts: List<ShopSupplement> = SampleNeoLifeData.defaultProducts,
    val shopCartQuantities: Map<String, Int> = emptyMap(),
    val shopOrders: List<ShopOrder> = emptyList(),
    val shopStatusMessage: String? = null,
)

object SamplePhoneData {
    val threads = listOf(
        MessageThread(
            id = "t1",
            contactName = "Amadou Diallo",
            avatarInitials = "AD",
            avatarColor = Color(0xFF2563EB),
            lastTime = "09:32",
            unreadCount = 2,
            phoneNumber = "+225 07 48 12 90 11",
            messages = listOf(
                ChatMessage("m1", "Salut Lacina ! Tu as avancé sur OMISSI ?", "09:20", false),
                ChatMessage("m2", "Oui, les animations d'ouverture et le coffre-fort sont prêts.", "09:26", true),
                ChatMessage("m3", "Incroyable ! Hâte de voir le résultat final.", "09:32", false),
            ),
        ),
        MessageThread(
            id = "t2",
            contactName = "Fatou Koné",
            avatarInitials = "FK",
            avatarColor = Color(0xFFDB2777),
            lastTime = "Hier",
            unreadCount = 0,
            phoneNumber = "+225 05 22 94 10 34",
            messages = listOf(
                ChatMessage("m4", "N'oublie pas la réunion de design à 14h.", "16:15", false),
                ChatMessage("m5", "Bien reçu, j'y serai avec la démo.", "16:18", true),
            ),
        ),
        MessageThread(
            id = "t3",
            contactName = "Équipe Dev Mobile",
            avatarInitials = "DM",
            avatarColor = Color(0xFF059669),
            lastTime = "Lun.",
            unreadCount = 1,
            phoneNumber = "+225 01 40 77 88 12",
            messages = listOf(
                ChatMessage("m6", "Déploiement Netlify validé à 100%.", "11:05", false),
                ChatMessage("m7", "Parfait, on synchronise avec l'app Android.", "11:12", true),
                ChatMessage("m8", "Tests unitaires tous au vert !", "11:40", false),
            ),
        ),
        MessageThread(
            id = "t4",
            contactName = "Maman",
            avatarInitials = "MA",
            avatarColor = Color(0xFFD97706),
            lastTime = "Dim.",
            unreadCount = 0,
            phoneNumber = "+225 07 08 55 31 09",
            messages = listOf(
                ChatMessage("m9", "Passe une excellente journée mon fils.", "08:02", false),
                ChatMessage("m10", "Merci Maman, je t'appelle ce soir !", "08:15", true),
            ),
        ),
    )

    val photos = listOf(
        GalleryPhoto(
            id = "p1",
            title = "Fond d'écran OMISSI",
            location = "Studio OMISSI",
            dateLabel = "Aujourd'hui • 09:30",
            resolution = "1440 × 2560 • 3,4 Mo",
            gradientStart = Color(0xFF1E1B4B),
            gradientEnd = Color(0xFFF59E0B),
            accentColor = Color(0xFFFDE68A),
            drawableRes = R.drawable.img_phone_wallpaper_1796910324951,
        ),
        GalleryPhoto(
            id = "p2",
            title = "Emblème OMISSI",
            location = "Design Lab",
            dateLabel = "Hier • 15:40",
            resolution = "2048 × 2048 • 2,8 Mo",
            gradientStart = Color(0xFF0F172A),
            gradientEnd = Color(0xFF2563EB),
            accentColor = Color(0xFFF59E0B),
            drawableRes = R.drawable.img_brand_emblem_1796906338216,
        ),
        GalleryPhoto(
            id = "p3",
            title = "Coucher de soleil Plateau",
            location = "Abidjan, Côte d'Ivoire",
            dateLabel = "08 Déc. • 18:14",
            resolution = "4032 × 3024 • 4,2 Mo",
            gradientStart = Color(0xFF1E1B4B),
            gradientEnd = Color(0xFFF59E0B),
            accentColor = Color(0xFFFDE68A),
        ),
        GalleryPhoto(
            id = "p4",
            title = "Lagune Ébrié",
            location = "Cocody, Abidjan",
            dateLabel = "06 Déc. • 07:55",
            resolution = "4032 × 3024 • 5,1 Mo",
            gradientStart = Color(0xFF064E3B),
            gradientEnd = Color(0xFF10B981),
            accentColor = Color(0xFFA7F3D0),
        ),
        GalleryPhoto(
            id = "p5",
            title = "Nuit étoilée",
            location = "Grand-Bassam",
            dateLabel = "05 Déc. • 22:10",
            resolution = "3840 × 2160 • 3,6 Mo",
            gradientStart = Color(0xFF311042),
            gradientEnd = Color(0xFF7C3AED),
            accentColor = Color(0xFFE9D5FF),
        ),
        GalleryPhoto(
            id = "p6",
            title = "Océan Atlantique",
            location = "Assinie",
            dateLabel = "28 Nov. • 16:45",
            resolution = "4032 × 3024 • 4,7 Mo",
            gradientStart = Color(0xFF0C4A6E),
            gradientEnd = Color(0xFF06B6D4),
            accentColor = Color(0xFFCFFAFE),
        ),
    )

    val callLogs = listOf(
        CallLogEntry("c1", "Amadou Diallo", "+225 07 48 12 90 11", "Il y a 18 min", CallType.INCOMING),
        CallLogEntry("c2", "Fatou Koné", "+225 05 22 94 10 34", "Hier • 19:04", CallType.OUTGOING),
        CallLogEntry("c3", "Client Studio", "+225 01 40 77 88 12", "Hier • 14:22", CallType.MISSED),
        CallLogEntry("c4", "Maman", "+225 07 08 55 31 09", "08 Déc. • 20:15", CallType.OUTGOING),
    )

    val notes = listOf(
        NoteItem(
            id = "n1",
            title = "Feuille de route OMISSI",
            content = "• Finaliser les icônes haute précision\n• Polir les transitions d'ouverture plein écran\n• Vérifier le clavier PIN du coffre-fort",
            updatedAt = "Aujourd'hui, 09:15",
            tagColor = Color(0xFFF59E0B),
        ),
        NoteItem(
            id = "n2",
            title = "Idées UI Android",
            content = "Ajouter un panneau de réglages rapides, un lecteur musique et la caméra connectée à la galerie.",
            updatedAt = "Hier, 21:40",
            tagColor = Color(0xFF3B82F6),
        ),
        NoteItem(
            id = "n3",
            title = "Courses de la semaine",
            content = "Café en grains, dattes, miel de fleurs d'oranger, amandes effilées.",
            updatedAt = "07 Déc.",
            tagColor = Color(0xFF10B981),
        ),
    )

    val alarms = listOf(
        AlarmItem("a1", "06:30", "Réveil matin", "Lun - Ven", true),
        AlarmItem("a2", "08:00", "Stand-up OMISSI", "Mar, Jeu", true),
        AlarmItem("a3", "18:30", "Séance de sport", "Lun, Mer, Ven", false),
        AlarmItem("a4", "22:00", "Mode repos", "Tous les jours", false),
    )

    val vaultSecrets = listOf(
        VaultSecret(
            id = "v1",
            title = "Compte Développeur Netlify",
            category = "Identifiant",
            secretValue = "kone.lacina@studio.dev • Clé #NTL-8842",
            updatedAt = "Modifié aujourd'hui",
        ),
        VaultSecret(
            id = "v2",
            title = "Carte Virtuelle Studio",
            category = "Finance",
            secretValue = "4532 •••• •••• 9014 (CVV 482)",
            updatedAt = "Vérifié",
        ),
        VaultSecret(
            id = "v3",
            title = "Note confidentielle — Architecture",
            category = "Note privée",
            secretValue = "Signature officielle : Conçu par KONE LACINA — OMISSI OS.",
            updatedAt = "09 Déc.",
        ),
        VaultSecret(
            id = "v4",
            title = "Clé de sauvegarde Cloud",
            category = "Récupération",
            secretValue = "K9X4-M2PL-77QT-B8VN",
            updatedAt = "Chiffré AES-256",
        ),
    )

    val tracks = listOf(
        MusicTrack("tr1", "Abidjan Midnight", "Studio K. Lacina", "OMISSI Waves", 214, Color(0xFFEC4899)),
        MusicTrack("tr2", "Horizon Lagune", "Néo Afrobeat", "Ébrié Sessions", 192, Color(0xFF8B5CF6)),
        MusicTrack("tr3", "Golden Code", "Synth Collective", "Focus Flow", 245, Color(0xFFF59E0B)),
    )

    val contacts = listOf(
        ContactPerson("ct1", "Amadou Diallo", "Architecte Cloud", "+225 07 48 12 90 11", "AD", Color(0xFF2563EB)),
        ContactPerson("ct2", "Fatou Koné", "Designer UI/UX", "+225 05 22 94 10 34", "FK", Color(0xFFDB2777)),
        ContactPerson("ct3", "KONE LACINA", "Créateur OMISSI", "+225 07 00 00 00 01", "KL", Color(0xFFF59E0B)),
        ContactPerson("ct4", "Maman", "Famille", "+225 07 08 55 31 09", "MA", Color(0xFFD97706)),
        ContactPerson("ct5", "Équipe Dev Mobile", "Support Technique", "+225 01 40 77 88 12", "DM", Color(0xFF059669)),
    )

    val files = listOf(
        FileEntry("f1", "omissi-release-v2.apk", "Installations", "14,8 Mo", "Aujourd'hui"),
        FileEntry("f2", "manifest-pwa.json", "Documents", "1,2 Ko", "Aujourd'hui"),
        FileEntry("f3", "maquette-ecran-accueil.png", "Images", "3,4 Mo", "Hier"),
        FileEntry("f4", "abidjan-midnight.mp3", "Audio", "6,2 Mo", "10 Déc."),
        FileEntry("f5", "cahier-des-charges.pdf", "Documents", "2,1 Mo", "08 Déc."),
    )

    val tasks = listOf(
        TodoTask("tk1", "Tester le code PIN du coffre-fort", "Aujourd'hui", true),
        TodoTask("tk2", "Publier la PWA OMISSI sur Netlify", "Aujourd'hui", false),
        TodoTask("tk3", "Partager l'APK avec l'équipe", "Demain • 10:00", false),
    )

    val memoryProcesses = listOf(
        MemoryProcess("mp1", "Système Android OMISSI", 1620, isSystem = true),
        MemoryProcess("mp2", "OMISSI Web Engine", 640, isSystem = false),
        MemoryProcess("mp3", "Galerie & Aperçu HDR", 410, isSystem = false),
        MemoryProcess("mp4", "Messages RCS", 280, isSystem = false),
        MemoryProcess("mp5", "Musique OMISSI Audio", 230, isSystem = false),
        MemoryProcess("mp6", "Indexation Fichiers", 180, isSystem = false),
    )

    val reliableCloudProviders = listOf(
        CloudStorageProvider(
            id = "mega",
            name = "MEGA",
            freeGb = 20,
            url = "https://mega.nz",
            badge = "Chiffré E2E",
            description = "20 Go gratuits • Chiffrement Zero-Knowledge de bout en bout.",
            accentColor = Color(0xFFEF4444),
            categories = setOf(CloudStorageCategory.ENCRYPTED, CloudStorageCategory.HIGH_CAPACITY),
        ),
        CloudStorageProvider(
            id = "google_drive",
            name = "Google Drive",
            freeGb = 15,
            url = "https://drive.google.com",
            badge = "Écosystème Google",
            description = "15 Go gratuits • Rapide, fiable et synchronisé avec votre compte Google.",
            accentColor = Color(0xFF3B82F6),
            categories = setOf(CloudStorageCategory.HIGH_CAPACITY),
        ),
        CloudStorageProvider(
            id = "kdrive",
            name = "Infomaniak kDrive",
            freeGb = 15,
            url = "https://www.infomaniak.com/fr/kdrive",
            badge = "Suisse • RGPD",
            description = "15 Go gratuits • Hébergement suisse souverain sans publicité.",
            accentColor = Color(0xFF06B6D4),
            categories = setOf(CloudStorageCategory.HIGH_CAPACITY, CloudStorageCategory.PRO_API),
        ),
        CloudStorageProvider(
            id = "pcloud",
            name = "pCloud",
            freeGb = 10,
            url = "https://my.pcloud.com",
            badge = "Suisse • Médias",
            description = "10 Go gratuits • Idéal pour photos, musique et sauvegardes.",
            accentColor = Color(0xFF14B8A6),
            categories = setOf(CloudStorageCategory.PRO_API),
        ),
        CloudStorageProvider(
            id = "filen",
            name = "Filen",
            freeGb = 10,
            url = "https://app.filen.io",
            badge = "Chiffré E2E",
            description = "10 Go gratuits • Chiffrement client open-source basé en Allemagne.",
            accentColor = Color(0xFF10B981),
            categories = setOf(CloudStorageCategory.ENCRYPTED),
        ),
        CloudStorageProvider(
            id = "icedrive",
            name = "Icedrive",
            freeGb = 10,
            url = "https://icedrive.net",
            badge = "Rapide & Sécurisé",
            description = "10 Go gratuits • Interface fluide et coffre chiffré Twofish.",
            accentColor = Color(0xFF38BDF8),
            categories = setOf(CloudStorageCategory.ENCRYPTED),
        ),
        CloudStorageProvider(
            id = "box",
            name = "Box",
            freeGb = 10,
            url = "https://app.box.com",
            badge = "Documents Pro",
            description = "10 Go gratuits • Fiable pour vos documents, PDF et archives.",
            accentColor = Color(0xFF2563EB),
            categories = setOf(CloudStorageCategory.PRO_API),
        ),
        CloudStorageProvider(
            id = "backblaze_b2",
            name = "Backblaze B2",
            freeGb = 10,
            url = "https://secure.backblaze.com/b2_buckets.htm",
            badge = "Sans carte • API S3",
            description = "10 Go gratuits • Stockage objet S3 fiable sans carte bancaire.",
            accentColor = Color(0xFFF97316),
            categories = setOf(CloudStorageCategory.PRO_API),
        ),
        CloudStorageProvider(
            id = "proton_drive",
            name = "Proton Drive",
            freeGb = 5,
            url = "https://drive.proton.me",
            badge = "Confidentialité E2E",
            description = "5 Go gratuits • Protection suisse chiffrée de bout en bout.",
            accentColor = Color(0xFF8B5CF6),
            categories = setOf(CloudStorageCategory.ENCRYPTED),
        ),
        CloudStorageProvider(
            id = "onedrive",
            name = "OneDrive",
            freeGb = 5,
            url = "https://onedrive.live.com",
            badge = "Microsoft Cloud",
            description = "5 Go gratuits • Coffre personnel Microsoft intégré.",
            accentColor = Color(0xFF0EA5E9),
            categories = setOf(CloudStorageCategory.PRO_API),
        ),
        CloudStorageProvider(
            id = "dropbox",
            name = "Dropbox",
            freeGb = 2,
            url = "https://www.dropbox.com/home",
            badge = "Synchronisation",
            description = "2 Go gratuits • Référence historique de synchronisation cloud.",
            accentColor = Color(0xFF6366F1),
            categories = setOf(CloudStorageCategory.PRO_API),
        ),
    )

    val storeCatalog = listOf(
        StoreCatalogApp("wa_web", "WhatsApp Web", "https://web.whatsapp.com", "Social", "Messagerie web indépendante dans OMISSI", 0xFF16A34A, "W"),
        StoreCatalogApp("youtube", "YouTube", "https://m.youtube.com", "Médias", "Vidéos, musiques et chaînes en streaming", 0xFFEF4444, "Y"),
        StoreCatalogApp("gmail", "Gmail", "https://mail.google.com", "Productivité", "Courriels et pièces jointes dans OMISSI", 0xFFEA4335, "G"),
        StoreCatalogApp("gdrive", "Google Drive", "https://drive.google.com", "Productivité", "Documents et fichiers cloud Google", 0xFF2563EB, "D"),
        StoreCatalogApp("telegram", "Telegram Web", "https://web.telegram.org", "Social", "Canaux et chats cloud rapides", 0xFF0EA5E9, "T"),
        StoreCatalogApp("chatgpt", "ChatGPT", "https://chatgpt.com", "IA & Dev", "Assistant IA web conversationnel", 0xFF10B981, "C"),
        StoreCatalogApp("tiktok", "TikTok", "https://www.tiktok.com", "Médias", "Vidéos courtes et créateurs", 0xFF111827, "♪"),
        StoreCatalogApp("instagram", "Instagram", "https://www.instagram.com", "Social", "Photos, Reels et messages directs", 0xFFE11D48, "I"),
        StoreCatalogApp("facebook", "Facebook", "https://m.facebook.com", "Social", "Réseau social et groupes communautaires", 0xFF1D4ED8, "f"),
        StoreCatalogApp("x_social", "X (Twitter)", "https://x.com", "Social", "Actualités en temps réel", 0xFF0F172A, "X"),
        StoreCatalogApp("spotify", "Spotify Web", "https://open.spotify.com", "Médias", "Musique et podcasts en streaming", 0xFF22C55E, "S"),
        StoreCatalogApp("canva", "Canva", "https://www.canva.com", "Productivité", "Design graphique, affiches et présentations", 0xFF06B6D4, "Cv"),
        StoreCatalogApp("maps", "Google Maps", "https://maps.google.com", "Productivité", "Cartes, itinéraires et lieux à proximité", 0xFF34A853, "M"),
        StoreCatalogApp("wikipedia", "Wikipédia", "https://fr.m.wikipedia.org", "Productivité", "Encyclopédie libre multilingue", 0xFF64748B, "W"),
        StoreCatalogApp("netflix", "Netflix", "https://www.netflix.com", "Médias", "Films, séries et documentaires", 0xFFB91C1C, "N"),
        StoreCatalogApp("notion", "Notion", "https://www.notion.so", "Productivité", "Espace de notes et bases de connaissances", 0xFF334155, "No"),
        StoreCatalogApp("github", "GitHub", "https://github.com", "IA & Dev", "Dépôts de code, Actions et projets", 0xFF1F2937, "Gh"),
        StoreCatalogApp("linkedin", "LinkedIn", "https://www.linkedin.com", "Social", "Réseau professionnel et opportunités", 0xFF0284C7, "in"),
    )
}
