package com.example.cloud

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

interface LocalEmbeddedServerController {
    val isRunning: Boolean
    val boundPort: Int
    fun ensureRunningForUrl(serverUrl: String, authToken: String): Boolean
    fun publishStaticWebsite(html: String): Boolean = false
    fun stop()
}

/**
 * Serveur HTTP/1.1 léger intégré à OMISSI sur loopback (127.0.0.1).
 * Permet au téléphone d'exposer immédiatement l'API REST 5 routes sur http://127.0.0.1:8787
 * sans dépendre d'un outil externe si aucun serveur Node.js/Termux ne tourne déjà sur ce port.
 */
class EmbeddedOmissiHttpServer(
    private val rootDir: File,
    private val totalCapacityProvider: () -> Long = {
        rootDir.totalSpace.takeIf { it > 0L } ?: (64L * 1024L * 1024L * 1024L)
    },
    private val serverLabel: String = "Serveur Local OMISSI (Téléphone)",
) : LocalEmbeddedServerController {

    private val lock = Any()
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var workerPool: ExecutorService? = null

    @Volatile
    private var activeToken: String = ""

    @Volatile
    override var boundPort: Int = -1
        private set

    override val isRunning: Boolean
        get() = running.get() && serverSocket?.isClosed == false

    private val indexFile: File
        get() = File(rootDir, "index.json")

    private val siteIndexFile: File
        get() = File(rootDir, "site/index.html")

    override fun publishStaticWebsite(html: String): Boolean {
        return runCatching {
            synchronized(lock) {
                val target = siteIndexFile
                target.parentFile?.mkdirs()
                target.writeText(html, Charsets.UTF_8)
            }
            true
        }.getOrDefault(false)
    }

    override fun ensureRunningForUrl(serverUrl: String, authToken: String): Boolean {
        val parsed = runCatching { URI(serverUrl) }.getOrNull() ?: return false
        val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
        if (host != "127.0.0.1" && host != "localhost") return false
        val targetPort = if (parsed.port > 0) parsed.port else 8787

        synchronized(lock) {
            activeToken = authToken
            if (isRunning && boundPort == targetPort) {
                return true
            }
            if (isRunning) {
                stopLocked()
            }
            if (isPortAlreadyServedExternally(targetPort)) {
                return false
            }
            return runCatching {
                rootDir.mkdirs()
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), targetPort), 32)
                val actualPort = ss.localPort
                val pool = Executors.newCachedThreadPool()
                serverSocket = ss
                workerPool = pool
                boundPort = actualPort
                running.set(true)
                val thread = Thread {
                    while (running.get() && !ss.isClosed) {
                        val client = runCatching { ss.accept() }.getOrNull() ?: break
                        pool.execute { handleClient(client) }
                    }
                }.apply {
                    name = "OmissiEmbeddedHttp-$actualPort"
                    isDaemon = true
                    start()
                }
                acceptThread = thread
                true
            }.getOrElse {
                stopLocked()
                false
            }
        }
    }

    override fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    private fun stopLocked() {
        running.set(false)
        boundPort = -1
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
        runCatching { workerPool?.shutdownNow() }
        workerPool = null
    }

    private fun isPortAlreadyServedExternally(port: Int): Boolean {
        if (port <= 0) return false
        return runCatching {
            Socket().use { probe ->
                probe.connect(InetSocketAddress("127.0.0.1", port), 150)
            }
            true
        }.getOrDefault(false)
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 15_000
                val input = BufferedInputStream(s.getInputStream())
                val output = s.getOutputStream()

                val headerBlock = readHeadersBlock(input) ?: return
                val lines = headerBlock.split("\r\n")
                val requestLine = lines.firstOrNull()?.trim().orEmpty()
                val parts = requestLine.split(' ')
                if (parts.size < 2) {
                    writeJson(output, 400, JSONObject().put("error", "Requête invalide"))
                    return
                }
                val method = parts[0].uppercase(Locale.ROOT)
                val rawTarget = parts[1].substringBefore('?')

                val headers = LinkedHashMap<String, String>()
                for (i in 1 until lines.size) {
                    val line = lines[i]
                    val sep = line.indexOf(':')
                    if (sep > 0) {
                        val k = line.substring(0, sep).trim().lowercase(Locale.ROOT)
                        val v = line.substring(sep + 1).trim()
                        headers[k] = v
                    }
                }

                if (method == "OPTIONS") {
                    writeResponse(output, 204, "text/plain", ByteArray(0))
                    return
                }

                if (method == "GET" && (rawTarget == "/site" || rawTarget == "/site/" || rawTarget == "/site/index.html")) {
                    val htmlBytes = synchronized(lock) {
                        val file = siteIndexFile
                        if (file.exists() && file.isFile) {
                            file.readBytes()
                        } else {
                            """
                                <!doctype html>
                                <html lang="fr"><meta charset="utf-8">
                                <meta name="viewport" content="width=device-width,initial-scale=1">
                                <title>OMISSI Web Studio</title>
                                <body style="font-family:sans-serif;padding:24px;">
                                <h1>Site en attente de publication</h1>
                                <p>Publiez votre site depuis l'application <strong>Créateur Web</strong> d'OMISSI.</p>
                                </body></html>
                            """.trimIndent().toByteArray(Charsets.UTF_8)
                        }
                    }
                    writeResponse(output, 200, "text/html; charset=utf-8", htmlBytes)
                    return
                }

                if (method == "GET" && rawTarget == "/") {
                    val filesCount = synchronized(lock) { loadIndexLocked().size }
                    val html = """
                        <!doctype html>
                        <html lang="fr"><meta charset="utf-8">
                        <title>$serverLabel</title>
                        <body>
                        <h1>$serverLabel actif</h1>
                        <p>$filesCount fichier(s) stocké(s) — Conçu par KONE LACINA</p>
                        </body></html>
                    """.trimIndent().toByteArray(Charsets.UTF_8)
                    writeResponse(output, 200, "text/html; charset=utf-8", html)
                    return
                }

                val expectedToken = activeToken
                if (expectedToken.isNotBlank()) {
                    val providedAuth = headers["authorization"].orEmpty()
                    if (providedAuth != "Bearer $expectedToken") {
                        writeJson(output, 401, JSONObject().put("error", "Jeton Bearer invalide"))
                        return
                    }
                }

                val contentLength = headers["content-length"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (contentLength > 60 * 1024 * 1024) {
                    drainExact(input, contentLength)
                    writeJson(output, 413, JSONObject().put("error", "Fichier trop volumineux (max 60 Mo)"))
                    return
                }

                when {
                    method == "GET" && rawTarget == "/health" -> {
                        val usedBytes = synchronized(lock) {
                            loadIndexLocked().sumOf { it.sizeBytes }
                        }
                        val totalBytes = totalCapacityProvider().coerceAtLeast(usedBytes.coerceAtLeast(1L))
                        writeJson(
                            output,
                            200,
                            JSONObject()
                                .put("serverName", serverLabel)
                                .put("usedBytes", usedBytes)
                                .put("totalBytes", totalBytes),
                        )
                    }

                    method == "GET" && rawTarget == "/files" -> {
                        val arr = JSONArray()
                        synchronized(lock) {
                            loadIndexLocked().forEach { item ->
                                arr.put(item.toJson())
                            }
                        }
                        writeJson(output, 200, JSONObject().put("files", arr))
                    }

                    method == "POST" && rawTarget == "/files" -> {
                        val payload = readExactBytes(input, contentLength)
                        val id = UUID.randomUUID().toString()
                        val rawName = headers["x-file-name"].orEmpty()
                        val decodedName = runCatching {
                            URLDecoder.decode(rawName, "UTF-8")
                        }.getOrDefault(rawName).ifBlank { "fichier_$id" }
                        val rawCat = headers["x-file-category"].orEmpty()
                        val decodedCat = runCatching {
                            URLDecoder.decode(rawCat, "UTF-8")
                        }.getOrDefault(rawCat).ifBlank { "Documents" }
                        val mimeType = headers["content-type"].orEmpty().ifBlank { "application/octet-stream" }
                        val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date())

                        val entry = SelfHostedCloudFile(
                            id = id,
                            name = decodedName,
                            mimeType = mimeType,
                            category = decodedCat,
                            sizeBytes = payload.size.toLong(),
                            dateLabel = dateLabel,
                        )
                        synchronized(lock) {
                            rootDir.mkdirs()
                            File(rootDir, id).writeBytes(payload)
                            val updated = listOf(entry) + loadIndexLocked()
                            saveIndexLocked(updated)
                        }
                        writeJson(output, 201, entry.toJson())
                    }

                    rawTarget.startsWith("/files/") -> {
                        val rawId = rawTarget.removePrefix("/files/")
                        val decodedId = runCatching {
                            URLDecoder.decode(rawId, "UTF-8")
                        }.getOrDefault(rawId)
                        val safeId = File(decodedId).name
                        if (safeId.isBlank() || safeId == "." || safeId == "..") {
                            writeJson(output, 400, JSONObject().put("error", "Identifiant invalide"))
                            return
                        }
                        if (method == "GET") {
                            val file = File(rootDir, safeId)
                            if (!file.exists() || !file.isFile) {
                                writeJson(output, 404, JSONObject().put("error", "Fichier introuvable"))
                                return
                            }
                            val bytes = file.readBytes()
                            val mime = synchronized(lock) {
                                loadIndexLocked().firstOrNull { it.id == safeId }?.mimeType
                            } ?: "application/octet-stream"
                            writeResponse(output, 200, mime, bytes)
                        } else if (method == "DELETE") {
                            synchronized(lock) {
                                val file = File(rootDir, safeId)
                                if (file.exists()) file.delete()
                                val remaining = loadIndexLocked().filterNot { it.id == safeId }
                                saveIndexLocked(remaining)
                            }
                            writeJson(output, 200, JSONObject().put("ok", true))
                        } else {
                            writeJson(output, 405, JSONObject().put("error", "Méthode non supportée"))
                        }
                    }

                    else -> {
                        writeJson(output, 404, JSONObject().put("error", "Route inconnue"))
                    }
                }
            }
        }
    }

    private fun readHeadersBlock(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream(512)
        var state = 0
        while (baos.size() < 32 * 1024) {
            val b = input.read()
            if (b == -1) return null
            baos.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return baos.toString(Charsets.UTF_8.name()).trimEnd()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return null
    }

    private fun readExactBytes(input: BufferedInputStream, total: Int): ByteArray {
        if (total <= 0) return ByteArray(0)
        val out = ByteArray(total)
        var offset = 0
        while (offset < total) {
            val read = input.read(out, offset, total - offset)
            if (read < 0) throw IOException("Flux HTTP interrompu ($offset/$total)")
            offset += read
        }
        return out
    }

    private fun drainExact(input: BufferedInputStream, total: Int) {
        var remaining = total
        val buf = ByteArray(4096)
        while (remaining > 0) {
            val r = input.read(buf, 0, minOf(buf.size, remaining))
            if (r <= 0) break
            remaining -= r
        }
    }

    private fun writeJson(output: OutputStream, status: Int, json: JSONObject) {
        writeResponse(output, status, "application/json; charset=utf-8", json.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeResponse(output: OutputStream, status: Int, contentType: String, body: ByteArray) {
        val reason = when (status) {
            200 -> "OK"
            201 -> "Created"
            204 -> "No Content"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            413 -> "Payload Too Large"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization, X-File-Name, X-File-Category\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        output.write(header)
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }

    private fun loadIndexLocked(): List<SelfHostedCloudFile> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        SelfHostedCloudFile(
                            id = obj.optString("id"),
                            name = obj.optString("name", "fichier"),
                            mimeType = obj.optString("mimeType", "application/octet-stream"),
                            category = obj.optString("category", "Documents"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            dateLabel = obj.optString("dateLabel", ""),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveIndexLocked(files: List<SelfHostedCloudFile>) {
        rootDir.mkdirs()
        val arr = JSONArray()
        files.forEach { arr.put(it.toJson()) }
        indexFile.writeText(arr.toString(2), Charsets.UTF_8)
    }

    private fun SelfHostedCloudFile.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("mimeType", mimeType)
        .put("category", category)
        .put("sizeBytes", sizeBytes)
        .put("dateLabel", dateLabel)
}
