package com.example

import com.example.cloud.EmbeddedOmissiHttpServer
import com.example.cloud.HttpSelfHostedCloudClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmbeddedOmissiHttpServerTest {

    @Test
    fun `embedded http server handles health, upload, list, download, and delete over real localhost tcp`() = runBlocking {
        val tempDir = kotlin.io.path.createTempDirectory("omissi_embedded_test").toFile()
        val totalCap = 256L * 1024L * 1024L * 1024L
        val server = EmbeddedOmissiHttpServer(
            rootDir = tempDir,
            totalCapacityProvider = { totalCap },
        )
        val client = HttpSelfHostedCloudClient()
        val port = ServerSocket(0).use { it.localPort }
        val baseUrl = "http://127.0.0.1:$port"
        val token = "omissi_token_2026"

        try {
            val started = server.ensureRunningForUrl(baseUrl, token)
            assertTrue(started)
            assertTrue(server.isRunning)

            // Rejects bad token
            val unauth = client.testHealth(baseUrl, "wrong_token")
            assertTrue(unauth.isFailure)

            // Health returns real capacity & name
            val health = client.testHealth(baseUrl, token).getOrThrow()
            assertEquals("Serveur Local OMISSI (Téléphone)", health.serverName)
            assertEquals(totalCap, health.totalBytes)
            assertEquals(0L, health.usedBytes)

            // Upload real file
            val payload = "Données souveraines OMISSI 100% locales".toByteArray(Charsets.UTF_8)
            val created = client.uploadFile(
                serverUrl = baseUrl,
                authToken = token,
                fileName = "rapport.txt",
                mimeType = "text/plain",
                category = "Documents",
                bytes = payload,
            ).getOrThrow()
            assertEquals("rapport.txt", created.name)
            assertEquals(payload.size.toLong(), created.sizeBytes)

            // List files
            val listed = client.listFiles(baseUrl, token).getOrThrow()
            assertEquals(1, listed.size)
            assertEquals(created.id, listed.first().id)

            // Download exact bytes
            val downloaded = client.downloadFile(baseUrl, token, created.id).getOrThrow()
            assertArrayEquals(payload, downloaded)

            // Health usedBytes updated
            val healthAfterUpload = client.testHealth(baseUrl, token).getOrThrow()
            assertEquals(payload.size.toLong(), healthAfterUpload.usedBytes)

            // Delete file
            client.deleteFile(baseUrl, token, created.id).getOrThrow()
            val afterDelete = client.listFiles(baseUrl, token).getOrThrow()
            assertTrue(afterDelete.isEmpty())
        } finally {
            server.stop()
            tempDir.deleteRecursively()
        }
    }
}
