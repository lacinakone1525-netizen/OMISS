package com.example.cloud

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import com.example.R
import com.example.device.OmissiBase64
import com.example.device.formatBytesFr
import com.example.ui.phone.FileEntry
import com.example.ui.phone.NoteItem
import com.example.ui.phone.TodoTask
import com.example.ui.phone.VaultSecret
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale

class OmissiCloudSyncException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class OmissiCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : OmissiCloudSync {

    private val workspaceMutex = Mutex()
    private val seededUsers = mutableSetOf<String>()

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Utilisateur non connecté avec Google.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Session modifiée : écriture refusée pour un autre compte." }
        }
        return uid
    }

    private fun isValidDocId(id: String): Boolean =
        id.length in 1..128 && DOC_ID_REGEX.matches(id)

    private fun contextualError(e: Exception, op: OperationType, path: String): Exception {
        handleFirestoreError(e, op, path)
        val root = generateSequence<Throwable>(e) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() ?: e
        val detail = root.localizedMessage ?: root.message ?: root.toString()
        return OmissiCloudSyncException("[${op.value} $path] $detail", e)
    }

    override fun observeProfile(userId: String): Flow<OmissiProfileDoc?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            OmissiProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw OmissiCloudSyncException(
                        "[${OperationType.GET.value} $path] ${(firestoreError ?: error).localizedMessage ?: "Lecture profil impossible"}",
                        error,
                    )
                },
        )
    }

    override fun observeNotes(userId: String): Flow<List<OmissiNoteDoc>> =
        observeSubcollection(userId, "notes", OmissiNoteDoc::class.java)

    override fun observeTasks(userId: String): Flow<List<OmissiTaskDoc>> =
        observeSubcollection(userId, "tasks", OmissiTaskDoc::class.java)

    override fun observeSecrets(userId: String): Flow<List<OmissiSecretDoc>> =
        observeSubcollection(userId, "secrets", OmissiSecretDoc::class.java)

    override fun observeFiles(userId: String): Flow<List<OmissiFileDoc>> =
        observeSubcollection(userId, "files", OmissiFileDoc::class.java)

    override fun observeCloudProviders(userId: String): Flow<List<OmissiCloudProviderDoc>> =
        observeSubcollection(userId, "cloudProviders", OmissiCloudProviderDoc::class.java)

    override fun observePersonalCloudFiles(userId: String): Flow<List<OmissiPersonalCloudFileDoc>> =
        observeSubcollection(userId, "personalCloud", OmissiPersonalCloudFileDoc::class.java)

    override fun observeShopProfile(userId: String): Flow<OmissiShopProfileDoc?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/shopSettings/$SHOP_PROFILE_DOC_ID"
        emitAll(
            db.collection("users").document(uid)
                .collection("shopSettings").document(SHOP_PROFILE_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            OmissiShopProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw OmissiCloudSyncException(
                        "[${OperationType.GET.value} $path] ${(firestoreError ?: error).localizedMessage ?: "Lecture profil boutique impossible"}",
                        error,
                    )
                },
        )
    }

    override fun observeShopProducts(userId: String): Flow<List<OmissiShopProductDoc>> =
        observeSubcollection(userId, "shopProducts", OmissiShopProductDoc::class.java)

    override fun observeShopOrders(userId: String): Flow<List<OmissiShopOrderDoc>> =
        observeSubcollection(userId, "shopOrders", OmissiShopOrderDoc::class.java)

    override fun observeSiteProject(userId: String): Flow<OmissiSiteProjectDoc?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/siteProjects/$SITE_PROJECT_DOC_ID"
        emitAll(
            db.collection("users").document(uid)
                .collection("siteProjects").document(SITE_PROJECT_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            OmissiSiteProjectDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw OmissiCloudSyncException(
                        "[${OperationType.GET.value} $path] ${(firestoreError ?: error).localizedMessage ?: "Lecture site web impossible"}",
                        error,
                    )
                },
        )
    }

    override fun observeProtectedDevices(userId: String): Flow<List<OmissiProtectedDeviceDoc>> =
        observeSubcollection(userId, "protectedDevices", OmissiProtectedDeviceDoc::class.java)

    override fun observeDevicePings(
        userId: String,
        deviceId: String,
    ): Flow<List<OmissiDevicePingDoc>> = flow {
        val uid = requireUserId(userId)
        if (!isValidDocId(deviceId)) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/protectedDevices/$deviceId/pings"
        emitAll(
            db.collection("users").document(uid)
                .collection("protectedDevices").document(deviceId)
                .collection("pings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OmissiDevicePingDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw OmissiCloudSyncException(
                        "[${OperationType.LIST.value} $path] ${(firestoreError ?: error).localizedMessage ?: "Lecture positions GPS impossible"}",
                        error,
                    )
                },
        )
    }

    private fun <T : Any> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$subcollection"
        emitAll(
            db.collection("users").document(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw OmissiCloudSyncException(
                        "[${OperationType.LIST.value} $path] ${(firestoreError ?: error).localizedMessage ?: "Lecture impossible"}",
                        error,
                    )
                },
        )
    }

    override suspend fun ensureInitialWorkspace(
        userId: String,
        displayName: String?,
        initialNotes: List<NoteItem>,
        initialTasks: List<TodoTask>,
        initialSecrets: List<VaultSecret>,
        initialFiles: List<FileEntry>,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            workspaceMutex.withLock {
                val userDoc = db.collection("users").document(uid)
                val snapshot = userDoc.get().await()
                if (snapshot.exists()) {
                    seededUsers.add(uid)
                    return@withLock
                }

                val batch = db.batch()
                batch.set(userDoc, defaultProfilePayload(uid, displayName))

                initialNotes.forEach { note ->
                    if (isValidDocId(note.id)) {
                        batch.set(
                            userDoc.collection("notes").document(note.id),
                            noteCreatePayload(uid, note),
                        )
                    }
                }

                initialTasks.forEach { task ->
                    if (isValidDocId(task.id)) {
                        batch.set(
                            userDoc.collection("tasks").document(task.id),
                            taskCreatePayload(uid, task),
                        )
                    }
                }

                initialSecrets.forEach { secret ->
                    if (isValidDocId(secret.id)) {
                        batch.set(
                            userDoc.collection("secrets").document(secret.id),
                            secretCreatePayload(uid, secret),
                        )
                    }
                }

                initialFiles.forEach { file ->
                    if (isValidDocId(file.id)) {
                        batch.set(
                            userDoc.collection("files").document(file.id),
                            fileCreatePayload(uid, file),
                        )
                    }
                }

                batch.commit().await()
                seededUsers.add(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.WRITE, path))
        }
    }

    override suspend fun updateProfileFields(
        userId: String,
        fields: Map<String, Any>,
    ): Result<Unit> {
        val path = "users/$userId"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            if (fields.isEmpty()) return Result.success(Unit)
            val userDoc = db.collection("users").document(uid)

            val createdDocNow = workspaceMutex.withLock {
                if (uid !in seededUsers) {
                    val snapshot = userDoc.get().await()
                    if (!snapshot.exists()) {
                        op = OperationType.CREATE
                        val createPayload = defaultProfilePayload(uid, auth.currentUser?.displayName).toMutableMap().apply {
                            putAll(fields)
                            put("createdAt", FieldValue.serverTimestamp())
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                        userDoc.set(createPayload).await()
                        seededUsers.add(uid)
                        true
                    } else {
                        seededUsers.add(uid)
                        false
                    }
                } else {
                    false
                }
            }

            if (!createdDocNow) {
                val payload = fields.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userDoc.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    private fun defaultProfilePayload(uid: String, displayName: String?): Map<String, Any> = buildMap {
        put("userId", uid)
        val cleanDisplayName = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
        if (cleanDisplayName != null) put("displayName", cleanDisplayName)
        put("vaultPin", "0000")
        put("pinConfigured", false)
        put("activeSpace", "PERSONAL")
        put("workProfilePaused", false)
        put("darkTheme", true)
        put("wifiEnabled", true)
        put("bluetoothEnabled", true)
        put("brightness", 0.88)
        put("ramUsedMb", 3840L)
        put("storageCacheMb", 2640L)
        put("storageDocsGb", 7.0)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    override suspend fun addNote(userId: String, note: NoteItem): Result<Unit> {
        val path = "users/$userId/notes/${note.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(note.id)) { "Identifiant de note invalide" }
            db.collection("users").document(uid)
                .collection("notes").document(note.id)
                .set(noteCreatePayload(uid, note))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(noteId)) { "Identifiant de note invalide" }
            db.collection("users").document(uid)
                .collection("notes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    override suspend fun addTask(userId: String, task: TodoTask): Result<Unit> {
        val path = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(task.id)) { "Identifiant de tâche invalide" }
            db.collection("users").document(uid)
                .collection("tasks").document(task.id)
                .set(taskCreatePayload(uid, task))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun toggleTask(userId: String, taskId: String, done: Boolean): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(taskId)) { "Identifiant de tâche invalide" }
            db.collection("users").document(uid)
                .collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "done" to done,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.UPDATE, path))
        }
    }

    override suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(taskId)) { "Identifiant de tâche invalide" }
            db.collection("users").document(uid)
                .collection("tasks").document(taskId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    override suspend fun addSecret(userId: String, secret: VaultSecret): Result<Unit> {
        val path = "users/$userId/secrets/${secret.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(secret.id)) { "Identifiant de secret invalide" }
            db.collection("users").document(uid)
                .collection("secrets").document(secret.id)
                .set(secretCreatePayload(uid, secret))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun addFile(userId: String, file: FileEntry): Result<Unit> {
        val path = "users/$userId/files/${file.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(file.id)) { "Identifiant de fichier invalide" }
            db.collection("users").document(uid)
                .collection("files").document(file.id)
                .set(fileCreatePayload(uid, file))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun deleteFile(userId: String, fileId: String): Result<Unit> {
        val path = "users/$userId/files/$fileId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(fileId)) { "Identifiant de fichier invalide" }
            db.collection("users").document(uid)
                .collection("files").document(fileId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    override suspend fun setCloudProviderEnabled(
        userId: String,
        providerId: String,
        enabled: Boolean,
    ): Result<Unit> {
        val path = "users/$userId/cloudProviders/$providerId"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(providerId)) { "Identifiant de service cloud invalide" }
            val docRef = db.collection("users").document(uid)
                .collection("cloudProviders").document(providerId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                op = OperationType.CREATE
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "providerId" to providerId,
                        "enabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    private fun noteCreatePayload(uid: String, note: NoteItem): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to note.title.trim().ifBlank { "Nouvelle note" }.take(120),
        "content" to note.content.take(4000),
        "updatedLabel" to note.updatedAt.trim().ifBlank { "Aujourd'hui" }.take(60),
        "tagColorArgb" to note.tagColor.toArgb().toLong(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun taskCreatePayload(uid: String, task: TodoTask): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to task.title.trim().ifBlank { "Nouvelle tâche" }.take(200),
        "dueLabel" to task.dueLabel.trim().ifBlank { "Aujourd'hui" }.take(60),
        "done" to task.done,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun secretCreatePayload(uid: String, secret: VaultSecret): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to secret.title.trim().ifBlank { "Secret" }.take(120),
        "category" to secret.category.trim().ifBlank { "Personnel" }.take(60),
        "secretValue" to secret.secretValue.trim().ifBlank { "-" }.take(500),
        "updatedLabel" to secret.updatedAt.trim().ifBlank { "Aujourd'hui" }.take(60),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun fileCreatePayload(uid: String, file: FileEntry): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to file.name.trim().ifBlank { "fichier.txt" }.take(120),
        "category" to file.category.trim().ifBlank { "Documents" }.take(60),
        "sizeLabel" to file.sizeLabel.trim().ifBlank { "1,0 Mo" }.take(40),
        "dateLabel" to file.dateLabel.trim().ifBlank { "Aujourd'hui" }.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    override suspend fun publishSharedDrop(
        userId: String,
        senderName: String,
        fileName: String,
        mimeType: String,
        category: String,
        sizeBytes: Long,
        payloadBase64: String,
    ): Result<String> {
        val code = generateDropCode()
        val path = "sharedDrops/$code"
        return try {
            val uid = requireUserId(userId)
            val safeCategory = if (category in ALLOWED_DROP_CATEGORIES) category else "Documents"
            val payload = mapOf(
                "shareCode" to code,
                "senderUid" to uid,
                "senderName" to senderName.trim().ifBlank { "Utilisateur OMISSI" }.take(100),
                "fileName" to fileName.trim().ifBlank { "fichier_omissi" }.take(120),
                "mimeType" to mimeType.trim().ifBlank { "application/octet-stream" }.take(100),
                "category" to safeCategory,
                "sizeBytes" to sizeBytes.coerceIn(1L, 560_000L),
                "payloadBase64" to payloadBase64.take(760_000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("sharedDrops").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun fetchSharedDrop(shareCode: String): Result<OmissiSharedDropDoc> {
        val normalized = shareCode.trim().uppercase(Locale.US)
        val path = "sharedDrops/$normalized"
        return try {
            requireUserId()
            require(DROP_CODE_REGEX.matches(normalized)) {
                "Code OMISSI invalide (6 à 16 lettres/chiffres requis)."
            }
            val snapshot = db.collection("sharedDrops").document(normalized).get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("Aucun fichier trouvé pour le code $normalized."))
            }
            val doc = snapshot.toObject(
                OmissiSharedDropDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalStateException("Fichier partagé illisible."))
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.GET, path))
        }
    }

    override suspend fun uploadPersonalCloudFile(
        userId: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<OmissiPersonalCloudFileDoc> {
        val cleanName = fileName.trim().ifBlank { "fichier_omissi" }.take(120)
        val cloudFileId = "pc_${System.currentTimeMillis()}_${kotlin.math.abs(cleanName.hashCode())}"
        val path = "users/$userId/personalCloud/$cloudFileId"
        return try {
            val uid = requireUserId(userId)
            require(bytes.isNotEmpty()) { "Le fichier est vide." }
            require(bytes.size <= MAX_PERSONAL_CLOUD_BYTES) {
                "Taille maximale dépassée (5 Mo par fichier pour Mon Cloud Personnel)."
            }
            require(isValidDocId(cloudFileId)) { "Identifiant de fichier Cloud invalide" }

            val safeCategory = if (category in ALLOWED_DROP_CATEGORIES) category else "Documents"
            val safeMime = mimeType.trim().ifBlank { "application/octet-stream" }.take(100)
            val sizeLabel = formatBytesFr(bytes.size.toLong()).take(40)

            val rawChunks = mutableListOf<String>()
            var offset = 0
            while (offset < bytes.size) {
                val end = kotlin.math.min(offset + PERSONAL_CLOUD_CHUNK_BYTES, bytes.size)
                val slice = bytes.copyOfRange(offset, end)
                rawChunks += OmissiBase64.encode(slice)
                offset = end
            }
            val chunkCount = rawChunks.size
            require(chunkCount in 1..MAX_PERSONAL_CLOUD_CHUNKS) {
                "Nombre de fragments invalide ($chunkCount)."
            }

            val fileDocRef = db.collection("users").document(uid)
                .collection("personalCloud").document(cloudFileId)

            // 1. Write parent metadata first so Firestore chunk Parent Gate check passes
            val metaPayload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "mimeType" to safeMime,
                "category" to safeCategory,
                "sizeBytes" to bytes.size.toLong(),
                "sizeLabel" to sizeLabel,
                "chunkCount" to chunkCount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            fileDocRef.set(metaPayload).await()

            // 2. Write ordered Base64 slices in small batches (<= 4 docs per batch)
            try {
                rawChunks.withIndex().chunked(4).forEach { group ->
                    val batch = db.batch()
                    group.forEach { (idx, encodedChunk) ->
                        val chunkRef = fileDocRef.collection("chunks").document("chunk_$idx")
                        batch.set(
                            chunkRef,
                            mapOf(
                                "userId" to uid,
                                "chunkIndex" to idx,
                                "data" to encodedChunk,
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    batch.commit().await()
                }
            } catch (chunkErr: Exception) {
                // Best-effort cleanup of orphaned chunks + parent metadata if upload fails partway
                runCatching {
                    val writtenChunks = fileDocRef.collection("chunks").get().await()
                    if (!writtenChunks.isEmpty) {
                        val cleanupBatch = db.batch()
                        writtenChunks.documents.forEach { cleanupBatch.delete(it.reference) }
                        cleanupBatch.commit().await()
                    }
                    fileDocRef.delete().await()
                }
                throw chunkErr
            }

            Result.success(
                OmissiPersonalCloudFileDoc(
                    id = cloudFileId,
                    userId = uid,
                    name = cleanName,
                    mimeType = safeMime,
                    category = safeCategory,
                    sizeBytes = bytes.size.toLong(),
                    sizeLabel = sizeLabel,
                    chunkCount = chunkCount,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun downloadPersonalCloudFile(
        userId: String,
        cloudFileId: String,
    ): Result<ByteArray> {
        val path = "users/$userId/personalCloud/$cloudFileId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(cloudFileId)) { "Identifiant de fichier Cloud invalide" }
            val fileDocRef = db.collection("users").document(uid)
                .collection("personalCloud").document(cloudFileId)
            val metaSnap = fileDocRef.get().await()
            if (!metaSnap.exists()) {
                return Result.failure(IllegalArgumentException("Fichier introuvable sur votre Cloud personnel."))
            }
            val meta = metaSnap.toObject(
                OmissiPersonalCloudFileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalStateException("Métadonnées du fichier illisibles."))

            val chunkSnap = fileDocRef.collection("chunks").get().await()
            val chunks = chunkSnap.toObjects(
                OmissiCloudChunkDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).sortedBy { it.chunkIndex }

            require(chunks.isNotEmpty() && chunks.size >= meta.chunkCount) {
                "Fragments incomplets sur le Cloud (${chunks.size}/${meta.chunkCount})."
            }

            val out = java.io.ByteArrayOutputStream(meta.sizeBytes.toInt().coerceAtLeast(1024))
            chunks.forEach { chunk ->
                out.write(OmissiBase64.decode(chunk.data))
            }
            Result.success(out.toByteArray())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.GET, path))
        }
    }

    override suspend fun deletePersonalCloudFile(
        userId: String,
        cloudFileId: String,
    ): Result<Unit> {
        val path = "users/$userId/personalCloud/$cloudFileId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(cloudFileId)) { "Identifiant de fichier Cloud invalide" }
            val fileDocRef = db.collection("users").document(uid)
                .collection("personalCloud").document(cloudFileId)

            val chunksSnap = fileDocRef.collection("chunks").get().await()
            chunksSnap.documents.chunked(400).forEach { group ->
                val batch = db.batch()
                group.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            fileDocRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    override suspend fun ensureInitialShopCatalog(
        userId: String,
        defaultProfile: com.example.ui.phone.DistributorProfile,
        defaultProducts: List<com.example.ui.phone.ShopSupplement>,
    ): Result<Unit> {
        val path = "users/$userId/shopSettings/$SHOP_PROFILE_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val profileRef = userDoc.collection("shopSettings").document(SHOP_PROFILE_DOC_ID)
            val existingProfile = profileRef.get().await()
            val existingProducts = userDoc.collection("shopProducts").limit(1).get().await()
            if (existingProfile.exists() && !existingProducts.isEmpty) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            if (!existingProfile.exists()) {
                batch.set(profileRef, shopProfileCreatePayload(uid, defaultProfile))
            }
            if (existingProducts.isEmpty) {
                defaultProducts.forEach { product ->
                    if (isValidDocId(product.id)) {
                        batch.set(
                            userDoc.collection("shopProducts").document(product.id),
                            shopProductCreatePayload(uid, product),
                        )
                    }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.WRITE, path))
        }
    }

    override suspend fun upsertShopProfile(
        userId: String,
        profile: com.example.ui.phone.DistributorProfile,
    ): Result<Unit> {
        val path = "users/$userId/shopSettings/$SHOP_PROFILE_DOC_ID"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("shopSettings").document(SHOP_PROFILE_DOC_ID)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                op = OperationType.CREATE
                docRef.set(shopProfileCreatePayload(uid, profile)).await()
            } else {
                docRef.update(shopProfileUpdatePayload(profile)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    override suspend fun saveShopProduct(
        userId: String,
        product: com.example.ui.phone.ShopSupplement,
    ): Result<Unit> {
        val path = "users/$userId/shopProducts/${product.id}"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(product.id)) { "Identifiant de produit invalide" }
            val docRef = db.collection("users").document(uid)
                .collection("shopProducts").document(product.id)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                op = OperationType.CREATE
                docRef.set(shopProductCreatePayload(uid, product)).await()
            } else {
                docRef.update(shopProductUpdatePayload(product)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    override suspend fun deleteShopProduct(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/shopProducts/$productId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(productId)) { "Identifiant de produit invalide" }
            db.collection("users").document(uid)
                .collection("shopProducts").document(productId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    override suspend fun createShopOrder(
        userId: String,
        order: com.example.ui.phone.ShopOrder,
    ): Result<Unit> {
        val path = "users/$userId/shopOrders/${order.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(order.id)) { "Identifiant de commande invalide" }
            val safeCurrency = if (order.currency in ALLOWED_SHOP_CURRENCIES) order.currency else "FCFA"
            val safeStatus = if (order.status in ALLOWED_ORDER_STATUSES) order.status else "PENDING"
            db.collection("users").document(uid)
                .collection("shopOrders").document(order.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "customerName" to order.customerName.trim().ifBlank { "Client" }.take(100),
                        "customerPhone" to order.customerPhone.trim().ifBlank { "-" }.take(40),
                        "deliveryAddress" to order.deliveryAddress.trim().take(240),
                        "itemsSummary" to order.itemsSummary.trim().ifBlank { "Commande NeoLife" }.take(1000),
                        "totalAmount" to order.totalAmount.coerceIn(0L, 500_000_000L),
                        "currency" to safeCurrency,
                        "status" to safeStatus,
                        "dateLabel" to order.dateLabel.trim().ifBlank { "Aujourd'hui" }.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun updateShopOrderStatus(
        userId: String,
        orderId: String,
        status: String,
    ): Result<Unit> {
        val path = "users/$userId/shopOrders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(orderId)) { "Identifiant de commande invalide" }
            val safeStatus = if (status in ALLOWED_ORDER_STATUSES) status else "PENDING"
            db.collection("users").document(uid)
                .collection("shopOrders").document(orderId)
                .update(
                    mapOf(
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.UPDATE, path))
        }
    }

    override suspend fun deleteShopOrder(userId: String, orderId: String): Result<Unit> {
        val path = "users/$userId/shopOrders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(orderId)) { "Identifiant de commande invalide" }
            db.collection("users").document(uid)
                .collection("shopOrders").document(orderId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    private fun shopProfileCreatePayload(
        uid: String,
        profile: com.example.ui.phone.DistributorProfile,
    ): Map<String, Any> = shopProfileUpdatePayload(profile) + mapOf(
        "userId" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
    )

    private fun shopProfileUpdatePayload(
        profile: com.example.ui.phone.DistributorProfile,
    ): Map<String, Any> {
        val safeCurrency = if (profile.currency in ALLOWED_SHOP_CURRENCIES) profile.currency else "FCFA"
        return mapOf(
            "distributorName" to profile.distributorName.trim().ifBlank { "Distributeur Indépendant" }.take(100),
            "distributorId" to profile.distributorId.trim().take(40),
            "whatsappPhone" to profile.whatsappPhone.trim().take(32),
            "currency" to safeCurrency,
            "shopTagline" to profile.shopTagline.trim().take(180),
            "officialPortalUrl" to profile.officialPortalUrl.trim().take(260),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    private fun shopProductCreatePayload(
        uid: String,
        product: com.example.ui.phone.ShopSupplement,
    ): Map<String, Any> = shopProductUpdatePayload(product) + mapOf(
        "userId" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
    )

    private fun shopProductUpdatePayload(
        product: com.example.ui.phone.ShopSupplement,
    ): Map<String, Any> {
        val safeCategory = if (product.category in ALLOWED_SHOP_CATEGORIES) product.category else "Énergie"
        val cleanStock = product.stockCount.coerceIn(0, 99_999)
        return mapOf(
            "name" to product.name.trim().ifBlank { "Complément NeoLife" }.take(120),
            "category" to safeCategory,
            "description" to product.description.trim().take(500),
            "priceAmount" to product.priceAmount.coerceIn(0L, 50_000_000L),
            "unitLabel" to product.unitLabel.trim().ifBlank { "1 flacon" }.take(60),
            "stockCount" to cleanStock,
            "inStock" to (product.inStock && cleanStock > 0),
            "accentArgb" to product.accentArgb,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    override suspend fun upsertSiteProject(
        userId: String,
        project: com.example.ui.phone.WebsiteProject,
        highlightsJson: String,
    ): Result<Unit> {
        val path = "users/$userId/siteProjects/$SITE_PROJECT_DOC_ID"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("siteProjects").document(SITE_PROJECT_DOC_ID)
            val snap = docRef.get().await()
            val updateFields = mapOf(
                "siteName" to project.siteName.trim().ifBlank { "Mon Site Web" }.take(100),
                "templateType" to project.templateType.code,
                "headline" to project.headline.trim().ifBlank { "Bienvenue sur mon site" }.take(140),
                "subheadline" to project.subheadline.trim().take(400),
                "aboutText" to project.aboutText.trim().take(1200),
                "ctaLabel" to project.ctaLabel.trim().ifBlank { "Me contacter" }.take(60),
                "whatsappPhone" to project.whatsappPhone.trim().take(32),
                "contactEmail" to project.contactEmail.trim().take(100),
                "cityCountry" to project.cityCountry.trim().take(80),
                "themePreset" to project.themePreset.code,
                "highlightsJson" to highlightsJson.take(4000),
                "includeNeoLifeCatalog" to project.includeNeoLifeCatalog,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!snap.exists()) {
                op = OperationType.CREATE
                docRef.set(
                    updateFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(updateFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    override suspend fun upsertProtectedDevice(
        userId: String,
        device: com.example.antitheft.ProtectedDevice,
    ): Result<Unit> {
        val path = "users/$userId/protectedDevices/${device.id}"
        var op = OperationType.UPDATE
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(device.id)) { "Identifiant appareil invalide" }
            val docRef = db.collection("users").document(uid)
                .collection("protectedDevices").document(device.id)
            val snap = docRef.get().await()
            val updateFields = mapOf(
                "deviceName" to device.deviceName.trim().ifBlank { "Téléphone OMISSI" }.take(80),
                "modelLabel" to device.modelLabel.trim().take(80),
                "protectionEnabled" to device.protectionEnabled,
                "lostMode" to device.lostMode,
                "lostMessage" to device.lostMessage.trim().take(240),
                "emergencyPhone" to device.emergencyPhone.trim().take(32),
                "ringAlarm" to device.ringAlarm,
                "latitude" to device.latitude.coerceIn(-90.0, 90.0),
                "longitude" to device.longitude.coerceIn(-180.0, 180.0),
                "accuracyMeters" to device.accuracyMeters.toDouble().coerceIn(0.0, 100000.0),
                "batteryLevel" to device.batteryLevel.coerceIn(0, 100),
                "charging" to device.charging,
                "networkType" to device.networkType.trim().take(40),
                "lastSeenLabel" to device.lastSeenLabel.trim().take(64),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!snap.exists()) {
                op = OperationType.CREATE
                docRef.set(
                    updateFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(updateFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, op, path))
        }
    }

    override suspend fun updateProtectedDeviceFlags(
        userId: String,
        deviceId: String,
        fields: Map<String, Any>,
    ): Result<Unit> {
        val path = "users/$userId/protectedDevices/$deviceId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(deviceId)) { "Identifiant appareil invalide" }
            val allowed = fields.filterKeys {
                it in setOf(
                    "deviceName",
                    "protectionEnabled",
                    "lostMode",
                    "lostMessage",
                    "emergencyPhone",
                    "ringAlarm",
                    "latitude",
                    "longitude",
                    "accuracyMeters",
                    "batteryLevel",
                    "charging",
                    "networkType",
                    "lastSeenLabel",
                )
            }
            if (allowed.isEmpty()) return Result.success(Unit)
            db.collection("users").document(uid)
                .collection("protectedDevices").document(deviceId)
                .update(allowed + ("updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.UPDATE, path))
        }
    }

    override suspend fun recordDevicePing(
        userId: String,
        deviceId: String,
        ping: com.example.antitheft.DeviceLocationPing,
    ): Result<Unit> {
        val path = "users/$userId/protectedDevices/$deviceId/pings/${ping.id}"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(deviceId) && isValidDocId(ping.id)) { "Identifiant GPS invalide" }
            db.collection("users").document(uid)
                .collection("protectedDevices").document(deviceId)
                .collection("pings").document(ping.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "latitude" to ping.latitude.coerceIn(-90.0, 90.0),
                        "longitude" to ping.longitude.coerceIn(-180.0, 180.0),
                        "accuracyMeters" to ping.accuracyMeters.toDouble().coerceIn(0.0, 100000.0),
                        "batteryLevel" to ping.batteryLevel.coerceIn(0, 100),
                        "charging" to ping.charging,
                        "networkType" to ping.networkType.trim().take(40),
                        "source" to ping.source.trim().take(40),
                        "recordedLabel" to ping.recordedLabel.trim().take(64),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.CREATE, path))
        }
    }

    override suspend fun deleteProtectedDevice(
        userId: String,
        deviceId: String,
    ): Result<Unit> {
        val path = "users/$userId/protectedDevices/$deviceId"
        return try {
            val uid = requireUserId(userId)
            require(isValidDocId(deviceId)) { "Identifiant appareil invalide" }
            val deviceRef = db.collection("users").document(uid)
                .collection("protectedDevices").document(deviceId)
            val pingsSnap = deviceRef.collection("pings").get().await()
            pingsSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            deviceRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(contextualError(e, OperationType.DELETE, path))
        }
    }

    private fun generateDropCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            append("OM")
            repeat(4) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    private companion object {
        val DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
        val DROP_CODE_REGEX = Regex("^[A-Z0-9]{6,16}$")
        val ALLOWED_DROP_CATEGORIES = setOf("Images", "Audio", "Documents", "Installations")
        val ALLOWED_SHOP_CATEGORIES = setOf("Énergie", "Immunité", "Cœur & Oméga", "Os & Articulations", "Digestion")
        val ALLOWED_SHOP_CURRENCIES = setOf("FCFA", "EUR", "USD")
        val ALLOWED_ORDER_STATUSES = setOf("PENDING", "CONFIRMED", "DELIVERED")
        const val SHOP_PROFILE_DOC_ID = "profile"
        const val SITE_PROJECT_DOC_ID = "main_site"
        const val PERSONAL_CLOUD_CHUNK_BYTES = 400_000
        const val MAX_PERSONAL_CLOUD_BYTES = 5_242_880
        const val MAX_PERSONAL_CLOUD_CHUNKS = 16
    }
}
