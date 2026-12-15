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
        // Every season is a custom anomaly medal
        ANOMALY_SEASONS.forEach { assertTrue(it, customMedal("anomaly", it) != null) }
        // Still stored under anomaly
        assertEquals("gold", customMedalsToJson(listOf(CustomMedalTier(orion, "gold")))["anomaly"]!!.jsonObject["orion"].toString().trim('"'))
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
