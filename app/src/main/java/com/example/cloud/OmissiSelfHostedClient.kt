package com.example.cloud

import android.content.Context
import com.example.device.categorizeMimeType
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class CustomServerConfig(
    val enabled: Boolean = false,
    val serverUrl: String = "",
    val authToken: String = "",
)

data class SelfHostedHealth(
    val serverName: String = "Serveur OMISSI",
    val usedBytes: Long? = null,
    val totalBytes: Long? = null,
)

data class SelfHostedCloudFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val category: String,
    val sizeBytes: Long,
    val dateLabel: String,
)

interface CustomServerConfigStore {
    fun loadConfig(): CustomServerConfig
    fun saveConfig(config: CustomServerConfig)
}

class SharedPreferencesCustomServerStore(
    context: Context,
    private val scopeKey: String = "local",
) : CustomServerConfigStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "omissi_custom_server_prefs",
        Context.MODE_PRIVATE,
    )

    override fun loadConfig(): CustomServerConfig {
        val enabled = prefs.getBoolean("${scopeKey}_enabled", false)
        val url = prefs.getString("${scopeKey}_url", "").orEmpty()
        val token = prefs.getString("${scopeKey}_token", "").orEmpty()
        return CustomServerConfig(
            enabled = enabled && url.isNotBlank(),
            serverUrl = url,
            authToken = token,
        )
    }

    override fun saveConfig(config: CustomServerConfig) {
        prefs.edit()
            .putBoolean("${scopeKey}_enabled", config.enabled && config.serverUrl.isNotBlank())
            .putString("${scopeKey}_url", config.serverUrl)
            .putString("${scopeKey}_token", config.authToken)
            .apply()
    }
}

interface SelfHostedCloudClient {
    suspend fun testHealth(serverUrl: String, authToken: String): Result<SelfHostedHealth>
    suspend fun listFiles(serverUrl: String, authToken: String): Result<List<SelfHostedCloudFile>>
    suspend fun uploadFile(
        serverUrl: String,
        authToken: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<SelfHostedCloudFile>

    suspend fun downloadFile(serverUrl: String, authToken: String, fileId: String): Result<ByteArray>
    suspend fun deleteFile(serverUrl: String, authToken: String, fileId: String): Result<Unit>
}

object SelfHostedUrlValidator {
    fun normalizeAndValidate(rawInput: String): Result<String> = runCatching {
        val rawTrimmed = rawInput.trim()
        require(rawTrimmed.isNotEmpty()) { "Entrez l'adresse de votre serveur (ex: https://cloud.mondomaine.com)." }
        require(!rawTrimmed.contains(' ')) { "L'adresse du serveur ne doit pas contenir d'espaces." }

        val lowerRaw = rawTrimmed.lowercase(Locale.ROOT)
        require(
            lowerRaw !in setOf("https://", "http://", "https:/", "http:/", "https:", "http:", "https", "http"),
        ) {
            "Complétez l'adresse après https:// (ex : cloud.mondomaine.com)."
        }

        val trimmed = rawTrimmed.trimEnd('/')
        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            isPrivateOrLocalHostPrefix(trimmed) -> "http://$trimmed"
            else -> "https://$trimmed"
        }

        val uri = URI(candidate)
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "https" || scheme == "http") {
            "Protocole non autorisé. Utilisez https:// pour un serveur distant."
        }
        val host = uri.host?.lowercase(Locale.ROOT)
        require(!host.isNullOrBlank()) { "Nom de domaine ou adresse IP invalide." }

        if (!isPrivateOrLoopbackHost(host)) {
            if (scheme == "http") {
                error("Par sécurité, un serveur distant doit utiliser HTTPS (http:// réservé au réseau local ou localhost).")
            }
            require(host.contains('.') && !host.startsWith('.') && !host.endsWith('.')) {
                "Nom de domaine incomplet (ex : monserveur.com)."
            }
        }

        val cleanPath = uri.rawPath?.trimEnd('/').orEmpty()
        val portPart = if (uri.port != -1) ":${uri.port}" else ""
        "$scheme://$host$portPart$cleanPath"
    }

    private fun isPrivateOrLocalHostPrefix(raw: String): Boolean {
        val lower = raw.lowercase(Locale.ROOT)
        return lower.startsWith("localhost") ||
            lower.startsWith("127.0.0.1") ||
            lower.startsWith("10.") ||
            lower.startsWith("192.168.")
    }

    private fun isPrivateOrLoopbackHost(host: String): Boolean {
        if (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2") return true
        if (host.startsWith("10.") || host.startsWith("192.168.")) return true
        if (host.startsWith("172.")) {
            val second = host.removePrefix("172.").substringBefore('.').toIntOrNull()
            if (second != null && second in 16..31) return true
        }
        return false
    }
}

class HttpSelfHostedCloudClient(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
    private val maxDownloadBytes: Int = 50_000_000,
) : SelfHostedCloudClient {

    override suspend fun testHealth(serverUrl: String, authToken: String): Result<SelfHostedHealth> = runCatching {
        val baseUrl = SelfHostedUrlValidator.normalizeAndValidate(serverUrl).getOrThrow()
        val conn = openConnection("$baseUrl/health", "GET", authToken)
        try {
            val code = conn.responseCode
            val body = readResponseText(conn, code)
            if (code !in 200..299) {
                error(extractHttpError(code, body))
            }
            val json = runCatching { JSONObject(body) }.getOrNull()
            val name = json?.optString("serverName")?.takeIf { it.isNotBlank() }
                ?: json?.optString("name")?.takeIf { it.isNotBlank() }
                ?: "Serveur Indépendant OMISSI"
            val usedBytes = json?.optLongOrNull("usedBytes") ?: json?.optLongOrNull("used_bytes")
            val totalBytes = json?.optLongOrNull("totalBytes") ?: json?.optLongOrNull("total_bytes")
            SelfHostedHealth(
                serverName = name,
                usedBytes = usedBytes?.takeIf { it >= 0L },
                totalBytes = totalBytes?.takeIf { it > 0L },
            )
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun listFiles(serverUrl: String, authToken: String): Result<List<SelfHostedCloudFile>> = runCatching {
        val baseUrl = SelfHostedUrlValidator.normalizeAndValidate(serverUrl).getOrThrow()
        val conn = openConnection("$baseUrl/files", "GET", authToken)
        try {
            val code = conn.responseCode
            val body = readResponseText(conn, code)
            if (code !in 200..299) {
                error(extractHttpError(code, body))
            }
            parseFileListJson(body)
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun uploadFile(
        serverUrl: String,
        authToken: String,
        fileName: String,
        mimeType: String,
        category: String,
        bytes: ByteArray,
    ): Result<SelfHostedCloudFile> = runCatching {
        require(bytes.isNotEmpty()) { "Impossible d'envoyer un fichier vide." }
        val baseUrl = SelfHostedUrlValidator.normalizeAndValidate(serverUrl).getOrThrow()
        val conn = openConnection("$baseUrl/files", "POST", authToken)
        try {
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.setRequestProperty("Content-Type", mimeType.ifBlank { "application/octet-stream" })
            conn.setRequestProperty("X-File-Name", URLEncoder.encode(fileName, "UTF-8"))
            conn.setRequestProperty("X-File-Category", URLEncoder.encode(category, "UTF-8"))
            conn.outputStream.use { out ->
                out.write(bytes)
                out.flush()
            }
            val code = conn.responseCode
            val body = readResponseText(conn, code)
            if (code !in 200..299) {
                error(extractHttpError(code, body))
            }
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (json != null && (json.has("id") || json.has("file"))) {
                val targetObj = json.optJSONObject("file") ?: json
                parseFileObject(
                    obj = targetObj,
                    fallbackName = fileName,
                    fallbackMime = mimeType,
                    fallbackCategory = category,
                    fallbackSize = bytes.size.toLong(),
                )
            } else {
                SelfHostedCloudFile(
                    id = "sh_${System.currentTimeMillis()}",
                    name = fileName,
                    mimeType = mimeType,
                    category = category,
                    sizeBytes = bytes.size.toLong(),
                    dateLabel = "À l'instant",
                )
            }
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun downloadFile(serverUrl: String, authToken: String, fileId: String): Result<ByteArray> = runCatching {
        val baseUrl = SelfHostedUrlValidator.normalizeAndValidate(serverUrl).getOrThrow()
        val encodedId = URLEncoder.encode(fileId, "UTF-8")
        val conn = openConnection("$baseUrl/files/$encodedId", "GET", authToken)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readStreamText(conn.errorStream)
                error(extractHttpError(code, errBody))
            }
            val stream = conn.inputStream ?: error("Réponse vide du serveur")
            readBoundedBytes(stream, maxDownloadBytes)
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun deleteFile(serverUrl: String, authToken: String, fileId: String): Result<Unit> = runCatching {
        val baseUrl = SelfHostedUrlValidator.normalizeAndValidate(serverUrl).getOrThrow()
        val encodedId = URLEncoder.encode(fileId, "UTF-8")
        val conn = openConnection("$baseUrl/files/$encodedId", "DELETE", authToken)
        try {
            val code = conn.responseCode
            val body = readResponseText(conn, code)
            if (code !in 200..299) {
                error(extractHttpError(code, body))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnection(urlString: String, method: String, authToken: String): HttpURLConnection {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json, */*")
            if (authToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${authToken.trim()}")
            }
        }
        return conn
    }

    private fun parseFileListJson(rawBody: String): List<SelfHostedCloudFile> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("files") ?: root.optJSONArray("items") ?: JSONArray()
        }
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(parseFileObject(obj))
            }
        }
    }

    private fun parseFileObject(
        obj: JSONObject,
        fallbackName: String = "fichier",
        fallbackMime: String = "application/octet-stream",
        fallbackCategory: String = "Documents",
        fallbackSize: Long = 0L,
    ): SelfHostedCloudFile {
        val rawName = obj.optString("name").ifBlank { fallbackName }
        val decodedName = runCatching { URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
        val mime = obj.optString("mimeType").ifBlank {
            obj.optString("mime_type").ifBlank { fallbackMime }
        }
        val rawCat = obj.optString("category").ifBlank { categorizeMimeType(mime, decodedName) }
        val size = obj.optLongOrNull("sizeBytes")
            ?: obj.optLongOrNull("size_bytes")
            ?: obj.optLongOrNull("size")
            ?: fallbackSize
        val id = obj.optString("id").ifBlank { decodedName }
        val dateLabel = obj.optString("dateLabel")
            .ifBlank { obj.optString("createdAt") }
            .ifBlank { "Serveur perso" }
            .take(28)
        return SelfHostedCloudFile(
            id = id,
            name = decodedName,
            mimeType = mime,
            category = rawCat.ifBlank { fallbackCategory },
            sizeBytes = size.coerceAtLeast(0L),
            dateLabel = dateLabel,
        )
    }

    private fun readResponseText(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return readStreamText(stream)
    }

    private fun readStreamText(stream: InputStream?): String {
        if (stream == null) return ""
        return stream.bufferedReader(Charsets.UTF_8).use { reader ->
            val buf = CharArray(4096)
            val sb = StringBuilder()
            var total = 0
            while (total < 1_000_000) {
                val n = reader.read(buf)
                if (n <= 0) break
                sb.append(buf, 0, n)
                total += n
            }
            sb.toString()
        }
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        stream.use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                require(total <= maxBytes) {
                    "Fichier trop volumineux (> ${maxBytes / (1024 * 1024)} Mo) pour le téléchargement direct."
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    private fun extractHttpError(code: Int, body: String): String {
        val jsonMsg = runCatching { JSONObject(body).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: runCatching { JSONObject(body).optString("message") }.getOrNull()?.takeIf { it.isNotBlank() }
        return when (code) {
            401, 403 -> "Accès refusé par votre serveur ($code). Vérifiez votre jeton Bearer."
            404 -> "Route introuvable sur votre serveur ($code). Vérifiez l'URL et les 5 routes API."
            413 -> "Fichier trop grand pour votre serveur ($code)."
            else -> jsonMsg ?: "Erreur HTTP $code de votre serveur."
        }
    }

    private fun JSONObject.optLongOrNull(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getLong(key) }.getOrNull()
    }
}
