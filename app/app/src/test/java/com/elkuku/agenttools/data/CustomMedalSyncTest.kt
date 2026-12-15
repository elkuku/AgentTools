package com.elkuku.agenttools.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class CustomMedalSyncTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val directory get() = folder.root.resolve("custom_medals")

    private val bundled = BUNDLED_CUSTOM_MEDALS.flatMap { medal -> medal.tierOrNone.map { medal.imageName(it) } }.toSet()

    private val requests = mutableListOf<String>()

    private var server = "http://server"

    /** The server's list: the bundled medals and a new one with two tiers. */
    private val list = """{"version": "v2", "medals": [
        {"group": "event", "key": "new_op", "title": "New Op", "tiers": ["bronze", "silver"], "endDate": "2027-01-31",
         "images": {"bronze": "/assets/custom_medals/event_badge_new_op_bronze-a.webp", "silver": "/assets/custom_medals/event_badge_new_op_silver-b.webp"}},
        {"group": "anomaly", "key": "cygnus", "title": "Cygnus", "tiers": ["bronze", "silver", "gold"], "endDate": "2026-12-31", "season": true,
         "images": {"bronze": "/assets/custom_medals/anomaly_cygnus_bronze-c.webp", "silver": "/assets/custom_medals/anomaly_cygnus_silver-d.webp", "gold": "/assets/custom_medals/anomaly_cygnus_gold-e.webp"}}
    ]}"""

    private val newOp = CustomMedal("event", "new_op", "New Op", listOf("bronze", "silver"), "2027-01-31")

    private fun engine(failImages: Boolean = false, offline: Boolean = false) = MockEngine { req -> answer(req, failImages, offline) }

    private fun MockRequestHandleScope.answer(req: HttpRequestData, failImages: Boolean, offline: Boolean): HttpResponseData {
        if (offline) throw IOException("offline")
        val url = req.url.toString()
        requests += url
        return when {
            url == "$server/api/custom-medals" -> respond(list, HttpStatusCode.OK)
            failImages -> respondError(HttpStatusCode.InternalServerError)
            url.startsWith("$server/assets/custom_medals/") -> respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK)
            else -> respondError(HttpStatusCode.NotFound)
        }
    }

    private fun sync(engine: MockEngine) = CustomMedalSync({ server }, directory, bundled::contains, engine)

    @After
    fun resetCatalog() = CustomMedalCatalog.reset()

    @Test
    fun aNewMedalIsUsedOnceItsImagesAreDownloaded() = runTest {
        assertTrue(sync(engine()).sync())

        assertEquals(newOp, customMedal("event", "new_op"))
        // The server's order, then the bundled medals it lacks
        assertEquals(listOf(newOp) + BUNDLED_CUSTOM_MEDALS, CUSTOM_MEDALS)
        assertTrue(directory.resolve("event_badge_new_op_bronze.webp").isFile)
        assertTrue(directory.resolve("event_badge_new_op_silver.webp").isFile)
        // Bundled images are not downloaded
        assertEquals(
            listOf("$server/api/custom-medals", "$server/assets/custom_medals/event_badge_new_op_bronze-a.webp", "$server/assets/custom_medals/event_badge_new_op_silver-b.webp"),
            requests,
        )
    }

    @Test
    fun aMedalWithoutAllItsImagesIsLeftOutAndTriedAgain() = runTest {
        assertFalse(sync(engine(failImages = true)).sync())
        assertNull(customMedal("event", "new_op"))
        assertFalse(directory.resolve("event_badge_new_op_bronze.webp.part").exists())

        assertTrue(sync(engine()).sync())
        assertEquals(newOp, customMedal("event", "new_op"))
    }

    @Test
    fun theLastListIsUsedOfflineAndAfterARestart() = runTest {
        sync(engine()).sync()
        CustomMedalCatalog.reset()

        sync(engine(offline = true)).loadCached()

        assertEquals(newOp, customMedal("event", "new_op"))
        assertFalse(sync(engine(offline = true)).sync())
        assertEquals(newOp, customMedal("event", "new_op"))
    }

    @Test
    fun anotherServersListIsNotUsed() = runTest {
        sync(engine()).sync()
        CustomMedalCatalog.reset()

        server = "http://other"
        sync(engine(offline = true)).loadCached()

        assertNull(customMedal("event", "new_op"))
    }

    @Test
    fun anUnchangedListChangesNothing() = runTest {
        assertTrue(sync(engine()).sync())
        requests.clear()

        assertFalse(sync(engine()).sync())
        assertEquals(listOf("$server/api/custom-medals"), requests)
    }
}
