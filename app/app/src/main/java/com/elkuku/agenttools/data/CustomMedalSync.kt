package com.elkuku.agenttools.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Keeps the custom medal list up to date with the server's (`GET /api/custom-medals`), so a new
 * medal needs no new release. The list and the images the app does not bundle are kept in
 * [directory]; [CustomMedalCatalog] only gets the medals whose images are all there, so the
 * screens and the screenshot scanner never miss one.
 *
 * @param bundledImage whether the app bundles the image of that name (assets/custom_medals)
 */
class CustomMedalSync(
    private val baseUrl: () -> String,
    private val directory: File,
    private val bundledImage: (String) -> Boolean,
    engine: HttpClientEngine = OkHttp.create(),
) {
    private val client = HttpClient(engine) { expectSuccess = false }

    private val listFile get() = File(directory, LIST_FILE)

    /** Uses the list of the last [sync] for [baseUrl]'s server, if there is one. */
    fun loadCached() {
        val cached = cachedList() ?: return
        CustomMedalCatalog.use(usable(cached))
    }

    /**
     * Loads the server's list, downloads the images the app lacks and uses it. A failure (e.g.
     * offline) keeps the list in use. Returns whether the medals changed.
     */
    suspend fun sync(): Boolean {
        val revision = CustomMedalCatalog.revision.value
        val list = serverList() ?: return false

        // Only the missing ones: also those a sync before failed to download
        list.medals.forEach { entry -> downloadImages(entry) }
        if (list != cachedList()) {
            directory.mkdirs()
            listFile.writeText(LIST_FORMAT.encodeToString(CustomMedalCacheFile.serializer(), CustomMedalCacheFile(baseUrl(), list)))
        }
        CustomMedalCatalog.use(usable(list))

        return CustomMedalCatalog.revision.value != revision
    }

    /** The cached list, if it is the current server's. */
    private fun cachedList(): CustomMedalList? = try {
        LIST_FORMAT.decodeFromString(CustomMedalCacheFile.serializer(), listFile.readText())
            .takeIf { it.server == baseUrl() }?.list
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun usable(list: CustomMedalList): List<CustomMedal> = list.medals.map { it.medal }
        .filter { medal -> medal.tierOrNone.all { tier -> hasImage(medal.imageName(tier)) } }

    private fun hasImage(name: String) = bundledImage(name) || imageFile(directory, name).isFile

    private suspend fun serverList(): CustomMedalList? = try {
        val response = client.get("${baseUrl().trimEnd('/')}/api/custom-medals")
        if (response.status == HttpStatusCode.OK) parseCustomMedalList(response.bodyAsText()) else null
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** The images of [entry] the app lacks; one that fails stays missing until the next sync. */
    private suspend fun downloadImages(entry: CustomMedalEntry) {
        val medal = entry.medal
        medal.tierOrNone.forEach { tier ->
            val name = medal.imageName(tier)
            val path = entry.images[tier] ?: return@forEach
            if (hasImage(name) || !path.startsWith("/")) return@forEach
            try {
                val response = client.get("${baseUrl().trimEnd('/')}$path")
                if (response.status != HttpStatusCode.OK) return@forEach
                val bytes = response.bodyAsBytes()
                directory.mkdirs()
                // Written whole, then renamed: a broken download never counts as an image
                val part = File(directory, "$name.webp.part")
                part.writeBytes(bytes)
                part.renameTo(imageFile(directory, name))
            } catch (_: IOException) {
                // Tried again on the next sync
            }
        }
    }

    companion object {
        private const val LIST_FILE = "custom-medals.json"

        private val LIST_FORMAT = Json { ignoreUnknownKeys = true }

        /** Where a downloaded image of that name is. */
        fun imageFile(directory: File, name: String) = File(directory, "$name.webp")
    }
}

/** The cached list with the server it came from. */
@Serializable
private data class CustomMedalCacheFile(val server: String, val list: CustomMedalList)
