package com.elkuku.agenttools.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Custom medals as 4e-website stores them (and web's `/api/me/custom-medals`):
 * `{"anomaly": {"orion": "platinum", "echo": ""}, "annual": {"voyager": 5}, "event": {…}}`.
 * Anomaly and event medals have their tier ("" for none), annual medals the level 1 (bronze) to 5 (onyx).
 * [keep] are stored entries the app does not know ([unknownCustomMedals]): the server replaces each
 * group sent, so they are sent back unchanged instead of being deleted.
 */
fun customMedalsToJson(medals: List<CustomMedalTier>, keep: JsonObject = NO_MEDALS): JsonObject = buildJsonObject {
    CUSTOM_MEDAL_GROUPS.forEach { group ->
        put(group, buildJsonObject {
            // A medal of [keep] that is in [medals] too gets the tier of [medals]
            (keep[group] as? JsonObject).orEmpty().forEach { (key, value) -> put(key, value) }
            medals.filter { it.medal.group == group }.forEach {
                put(it.medal.key, if (group == "annual") JsonPrimitive(it.medal.tiers.indexOf(it.tier) + 1) else JsonPrimitive(it.tier))
            }
        })
    }
}

/** Unknown medals and tiers (from a newer or older medal list) and other keys are skipped. In 4e's order. */
fun customMedalsFromJson(json: JsonObject): List<CustomMedalTier> = json.flatMap { (group, medals) ->
    (medals as? JsonObject).orEmpty().mapNotNull { (key, value) ->
        val medal = customMedal(group, key) ?: return@mapNotNull null
        val primitive = value as? JsonPrimitive ?: return@mapNotNull null
        val tier = if (group == "annual") {
            primitive.intOrNull?.let { medal.tiers.getOrNull(it - 1) }
        } else {
            primitive.contentOrNull?.takeIf { it in medal.tierOrNone }
        }
        tier?.let { CustomMedalTier(medal, it) }
    }
}.sortedBy { CUSTOM_MEDALS.indexOf(it.medal) }

/** [medals] with [update]: a medal in both gets the tier from [update]. In 4e's order. */
fun mergeCustomMedals(medals: List<CustomMedalTier>, update: List<CustomMedalTier>): List<CustomMedalTier> {
    val updated = update.map { it.medal }.toSet()
    return (medals.filterNot { it.medal in updated } + update).sortedBy { CUSTOM_MEDALS.indexOf(it.medal) }
}

/** No custom medals: the default of the entries to keep. */
val NO_MEDALS = JsonObject(emptyMap())

/**
 * The stored entries [customMedalsFromJson] skips: medals or tiers of a newer medal list, e.g. one
 * saved on the website before this app knew it. Only the groups of [CUSTOM_MEDAL_GROUPS].
 */
fun unknownCustomMedals(json: JsonObject): JsonObject {
    val known = customMedalsFromJson(json).map { it.medal.group to it.medal.key }.toSet()
    val groups = CUSTOM_MEDAL_GROUPS.associateWith { group ->
        (json[group] as? JsonObject).orEmpty().filterKeys { (group to it) !in known }
    }.filterValues { it.isNotEmpty() }

    return JsonObject(groups.mapValues { (_, medals) -> JsonObject(medals) as JsonElement })
}
