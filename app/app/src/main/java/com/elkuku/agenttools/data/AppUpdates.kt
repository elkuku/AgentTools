package com.elkuku.agenttools.data

import io.ktor.client.HttpClient
import io.ktor.client.statement.bodyAsText
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/** The latest release on GitHub: where the release app is downloaded (docs/downloads.md). */
const val LATEST_RELEASE_API = "https://api.github.com/repos/elkuku/AgentTools/releases/latest"

/** A release newer than the installed app: its [version] (without "v") and its release page. */
data class AppUpdate(val version: String, val url: String)

/**
 * Whether [candidate] is a newer version than [installed], comparing the numbers one by one
 * ("0.10.0" is newer than "0.9.1"). A leading "v" and a suffix such as "-dev+12.abc" are ignored;
 * a version that is not numbers is never newer.
 */
fun isNewerVersion(candidate: String, installed: String): Boolean {
    val new = versionNumbers(candidate) ?: return false
    val old = versionNumbers(installed) ?: return true
    for (i in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(i) { 0 } - old.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

private fun versionNumbers(version: String): List<Int>? =
    version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
        .split('.').map { it.toIntOrNull() ?: return null }

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
)

/**
 * Looks for a newer release of the app on GitHub, at most once a [CHECK_INTERVAL]: the app is
 * installed from the APK of a release, so nothing else tells the user about an update. The last
 * release found is kept in [store], so a failed check (e.g. offline) still knows it. A release the
 * user [dismiss]ed is not shown again; a newer one is.
 */
class AppUpdateChecker(
    private val installedVersion: String,
    private val store: SettingsStore,
    private val now: () -> Long = System::currentTimeMillis,
    engine: HttpClientEngine = OkHttp.create(),
) {
    private val client = HttpClient(engine) { expectSuccess = false }

    private val json = Json { ignoreUnknownKeys = true }

    /** The newer release to tell the user about, or null. */
    suspend fun check(): AppUpdate? {
        val checkedAt = store.get(CHECKED_AT)?.toLongOrNull()
        if (checkedAt == null || now() - checkedAt >= CHECK_INTERVAL || now() < checkedAt) {
            latestRelease()?.let { release ->
                store.put(VERSION, release.tagName.removePrefix("v"))
                store.put(URL, release.htmlUrl)
                store.put(CHECKED_AT, now().toString())
            }
        }

        val version = store.get(VERSION) ?: return null
        val url = store.get(URL) ?: return null

        return AppUpdate(version, url).takeIf { isNewerVersion(version, installedVersion) && version != store.get(DISMISSED) }
    }

    /** Not shown again until there is a newer release than [update]. */
    fun dismiss(update: AppUpdate) = store.put(DISMISSED, update.version)

    private suspend fun latestRelease(): GitHubRelease? = try {
        val response = client.get(LATEST_RELEASE_API) {
            accept(ContentType("application", "vnd.github+json"))
            header(HttpHeaders.UserAgent, "AgentTools-Android")
        }
        if (response.status == HttpStatusCode.OK) json.decodeFromString<GitHubRelease>(response.bodyAsText()) else null
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        // Not a release: GitHub changed or a captive portal answered
        null
    }

    companion object {
        /** A day. */
        const val CHECK_INTERVAL = 24 * 60 * 60 * 1000L

        private const val CHECKED_AT = "update.checkedAt"
        private const val VERSION = "update.version"
        private const val URL = "update.url"
        private const val DISMISSED = "update.dismissed"
    }
}
