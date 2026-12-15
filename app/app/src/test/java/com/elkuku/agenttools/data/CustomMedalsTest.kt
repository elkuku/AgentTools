package com.elkuku.agenttools.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomMedalsTest {
    private val orion = customMedal("anomaly", "orion")!!

    private val echo = customMedal("anomaly", "echo")!!

    private val voyager = customMedal("annual", "voyager")!!

    @Test
    fun imageNamesFollowMedalChecker() {
        assertEquals("anomaly_orion_platinum", orion.imageName("platinum"))
        assertEquals("anomaly_echo", echo.imageName(""))
        assertEquals("event_badge_spider_web_2025", customMedal("event", "spider_web_2025")!!.imageName(""))
        assertEquals("badge_voyager_black", voyager.imageName("black"))
    }

    @Test
    fun everyTierHasAnImage() = CUSTOM_MEDALS.forEach { medal ->
        medal.tierOrNone.forEach { tier ->
            val name = medal.imageName(tier)
            assertTrue(name, java.io.File("src/main/assets/custom_medals/$name.webp").isFile)
        }
    }

    @Test
    fun labelsNameTheTier() {
        assertEquals("Orion (Platinum)", CustomMedalTier(orion, "platinum").label)
        assertEquals("Voyager (Onyx)", CustomMedalTier(voyager, "black").label)
        assertEquals("Echo", CustomMedalTier(echo, "").label)
    }

    @Test
    fun jsonRoundTripAs4eStoresThem() {
        val medals = listOf(CustomMedalTier(orion, "platinum"), CustomMedalTier(echo, ""), CustomMedalTier(voyager, "gold"))

        val json = customMedalsToJson(medals)

        // Annual medals as their level, 1 (bronze) to 5 (onyx)
        assertEquals(
            """{"anomaly":{"orion":"platinum","echo":""},"annual":{"voyager":3},"event":{}}""",
            json.toString(),
        )
        assertEquals(medals, customMedalsFromJson(json))
    }

    @Test
    fun unknownMedalsTiersAndKeysAreSkipped() {
        val json = Json.parseToJsonElement(
            """{"@id": "/api/me/custom-medals", "anomaly": {"orion": "onyx", "echo": "", "gone": ""},
                "annual": {"voyager": 6, "sage": "black"}, "event": []}""",
        ).jsonObject

        assertEquals(listOf(CustomMedalTier(echo, "")), customMedalsFromJson(json))
    }

    @Test
    fun unknownMedalsAreTheEntriesTheListSkips() {
        val json = Json.parseToJsonElement(
            """{"@id": "/api/me/custom-medals", "anomaly": {"orion": "onyx", "echo": "", "gone": ""},
                "annual": {"voyager": 2}, "event": {"new_op": "gold"}}""",
        ).jsonObject

        assertEquals(
            Json.parseToJsonElement("""{"anomaly": {"orion": "onyx", "gone": ""}, "event": {"new_op": "gold"}}"""),
            unknownCustomMedals(json),
        )
    }

    @Test
    fun theUnknownMedalsAreSentBackAndAKnownTierWins() {
        val keep = Json.parseToJsonElement("""{"anomaly": {"orion": "onyx", "gone": ""}, "event": {"new_op": "gold"}}""").jsonObject

        assertEquals(
            Json.parseToJsonElement("""{"anomaly": {"orion": "gold", "gone": ""}, "annual": {}, "event": {"new_op": "gold"}}"""),
            customMedalsToJson(listOf(CustomMedalTier(orion, "gold")), keep),
        )
    }

    @Test
    fun mergeTakesTheNewTierInMedalOrder() {
        val saved = listOf(CustomMedalTier(echo, ""), CustomMedalTier(orion, "bronze"))

        val merged = mergeCustomMedals(saved, listOf(CustomMedalTier(orion, "gold"), CustomMedalTier(voyager, "black")))

        assertEquals(
            listOf(CustomMedalTier(orion, "gold"), CustomMedalTier(echo, ""), CustomMedalTier(voyager, "black")),
            merged,
        )
    }

    @Test
    fun theAnomalySeasonsAreShownApartButStoredUnderAnomaly() {
        assertEquals("season", orion.section)
        assertEquals("anomaly", echo.section)
        assertEquals("anomaly", customMedal("anomaly", "orion_onsite")!!.section)
        assertEquals("event", customMedal("event", "orion")!!.section)
        // Only anomaly medals are seasons
        assertEquals(setOf("anomaly"), CUSTOM_MEDALS.filter { it.season }.map { it.group }.toSet())
        // Still stored under anomaly
        assertEquals("gold", customMedalsToJson(listOf(CustomMedalTier(orion, "gold")))["anomaly"]!!.jsonObject["orion"].toString().trim('"'))
    }

    @Test
    fun theBundledListIsTheFileWebReads() {
        assertEquals(BUNDLED_CUSTOM_MEDALS.size, BUNDLED_CUSTOM_MEDALS.map { it.group to it.key }.toSet().size)
        assertEquals(CustomMedal("anomaly", "cygnus", "Cygnus", listOf("bronze", "silver", "gold"), "2026-12-31", season = true), BUNDLED_CUSTOM_MEDALS.first())
    }

    @Test
    fun theCatalogUsesTheServersListAndKeepsTheBundledMedalsItLacks() {
        val newMedal = CustomMedal("event", "new_op", "New Op", listOf("bronze", "silver"), "2027-01-31")
        val server = listOf(newMedal) + BUNDLED_CUSTOM_MEDALS.drop(1)
        try {
            CustomMedalCatalog.use(server)

            assertEquals(newMedal, customMedal("event", "new_op"))
            assertEquals(server + BUNDLED_CUSTOM_MEDALS.first(), CUSTOM_MEDALS)
            assertEquals(listOf(CustomMedalTier(newMedal, "silver")), customMedalsFromJson(customMedalsToJson(listOf(CustomMedalTier(newMedal, "silver")))))
        } finally {
            CustomMedalCatalog.reset()
        }
        assertEquals(BUNDLED_CUSTOM_MEDALS, CUSTOM_MEDALS)
        assertEquals(null, customMedal("event", "new_op"))
    }

    @Test
    fun theServersListIsRead() {
        val list = parseCustomMedalList(
            """{"@context": "/api/contexts/CustomMedalList", "version": "abc", "medals": [
                {"@type": "CustomMedalListEntry", "group": "event", "key": "new_op", "title": "New Op", "tiers": [], "endDate": null,
                 "season": false, "images": {"": "/assets/custom_medals/event_badge_new_op-x1.webp"}}]}""",
        )

        assertEquals("abc", list.version)
        assertEquals(CustomMedal("event", "new_op", "New Op"), list.medals.single().medal)
        assertEquals(mapOf("" to "/assets/custom_medals/event_badge_new_op-x1.webp"), list.medals.single().images)
    }

    @Test
    fun theMedalsOfEachGroupAreNewestFirst() {
        CUSTOM_MEDALS.groupBy { it.group }.forEach { (group, medals) ->
            // An On-site medal stays beside the medal of its season, which ends later
            val days = medals.filterNot { it.key.endsWith("_onsite") }.mapNotNull { it.endDate }
            assertEquals(group, days.sortedDescending(), days)
        }
    }
}
