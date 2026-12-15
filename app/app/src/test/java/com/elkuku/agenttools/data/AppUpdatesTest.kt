package com.elkuku.agenttools.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AppUpdatesTest {
    private class MemoryStore : SettingsStore {
        val values = mutableMapOf<String, String>()

        override fun get(key: String): String? = values[key]

        override fun put(key: String, value: String?) {
            if (value == null) values.remove(key) else values[key] = value
        }
    }

    private val store = MemoryStore()

    private var time = 1_000_000_000_000L

    private var requests = 0

    private fun release(tag: String) = MockEngine { req ->
        requests++
        assertEquals(LATEST_RELEASE_API, req.url.toString())
        respond(
            """{"tag_name": "$tag", "html_url": "https://github.com/elkuku/AgentTools/releases/tag/$tag", "draft": false}""",
            HttpStatusCode.OK,
            headersOf(HttpHeaders.ContentType, "application/json"),
        )
    }

    private fun checker(installed: String, engine: MockEngine) = AppUpdateChecker(installed, store, { time }, engine)

    @Test
    fun versionsCompareNumberByNumber() {
        assertTrue(isNewerVersion("v0.8.0", "0.7.0"))
        assertTrue(isNewerVersion("0.10.0", "0.9.1"))
        assertTrue(isNewerVersion("1.0", "0.9.9"))
        assertTrue(isNewerVersion("0.7.1", "0.7.0-dev+12.abc"))
        assertFalse(isNewerVersion("0.7.0", "0.7.0"))
        assertFalse(isNewerVersion("0.7.0", "0.7"))
        assertFalse(isNewerVersion("0.6.9", "0.7.0"))
        assertFalse(isNewerVersion("nightly", "0.7.0"))
    }

    @Test
    fun aNewerReleaseIsAnUpdate() = runTest {
        assertEquals(
            AppUpdate("0.8.0", "https://github.com/elkuku/AgentTools/releases/tag/v0.8.0"),
            checker("0.7.0", release("v0.8.0")).check(),
        )
    }

    @Test
    fun theInstalledReleaseIsNone() = runTest {
        assertNull(checker("0.7.0", release("v0.7.0")).check())
    }

    @Test
    fun checksOnceADay() = runTest {
        val checker = checker("0.7.0", release("v0.8.0"))

        checker.check()
        time += AppUpdateChecker.CHECK_INTERVAL - 1
        assertEquals("0.8.0", checker.check()?.version)
        assertEquals(1, requests)

        time += 1
        checker.check()
        assertEquals(2, requests)
    }

    @Test
    fun offlineTheLastReleaseFoundIsShown() = runTest {
        checker("0.7.0", release("v0.8.0")).check()
        time += AppUpdateChecker.CHECK_INTERVAL

        val offline = MockEngine { throw IOException("offline") }

        assertEquals("0.8.0", checker("0.7.0", offline).check()?.version)
    }

    @Test
    fun aFailedCheckIsNoUpdate() = runTest {
        assertNull(checker("0.7.0", MockEngine { respondError(HttpStatusCode.Forbidden) }).check())
        assertNull(checker("0.7.0", MockEngine { respond("<html>", HttpStatusCode.OK) }).check())
    }

    @Test
    fun aDismissedReleaseIsNotShownAgainButANewerOneIs() = runTest {
        val checker = checker("0.7.0", release("v0.8.0"))
        checker.dismiss(checker.check()!!)

        assertNull(checker.check())

        time += AppUpdateChecker.CHECK_INTERVAL
        assertEquals("0.9.0", checker("0.7.0", release("v0.9.0")).check()?.version)
    }

    @Test
    fun afterUpdatingTheReleaseIsNoLongerShown() = runTest {
        checker("0.7.0", release("v0.8.0")).check()

        assertNull(checker("0.8.0", release("v0.8.0")).check())
    }
}
