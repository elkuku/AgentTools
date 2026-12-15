package com.elkuku.agenttools.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A custom medal: one an agent can't take from the stats, as in 4e-website's MedalChecker::$customMedals.
 *
 * @property group anomaly, annual or event
 * @property tiers the tiers in 4e's order, empty for a medal without tiers
 */
data class CustomMedal(
    val group: String,
    val key: String,
    val title: String,
    val tiers: List<String> = emptyList(),
    /** An event's last day (yyyy-MM-dd), as docs/events/; null without a known one. */
    val endDate: String? = null,
    /**
     * An anomaly medal of an anomaly season ("Anomaly Season" in its description), shown apart
     * from the XM anomalies as in the Ingress profile (and 4e-website, web); stored under anomaly.
     */
    val season: Boolean = false,
) {
    /** The image name for [tier] ("" for none), as MedalChecker::getBadgeName. */
    fun imageName(tier: String): String {
        val suffix = if (tier.isEmpty()) "" else "_$tier"
        return when (group) {
            "anomaly" -> "anomaly_$key$suffix"
            "event" -> "event_badge_$key$suffix"
            else -> "badge_$key$suffix"
        }
    }

    /** "" for a medal without tiers. */
    val tierOrNone: List<String> get() = tiers.ifEmpty { listOf("") }

    /** Where it is shown: "season" for an anomaly season ([season]), else its group. */
    val section: String get() = if (season) "season" else group
}

/** An agent's custom medal at one tier ("" for a medal without tiers). */
data class CustomMedalTier(val medal: CustomMedal, val tier: String) {
    val imageName: String get() = medal.imageName(tier)

    val label: String get() = if (tier.isEmpty()) medal.title else "${medal.title} (${tierLabel(tier)})"
}

/** "black" is onyx, as everywhere else in the app. */
fun tierLabel(tier: String): String = if (tier == "black") "Onyx" else tier.replaceFirstChar(Char::uppercase)

/** The custom medal groups in 4e's order. */
val CUSTOM_MEDAL_GROUPS = listOf("anomaly", "annual", "event")

/** How the custom medals are shown: the anomaly seasons first ([CustomMedal.section]). */
val CUSTOM_MEDAL_SECTIONS = listOf("season", "anomaly", "annual", "event")

/** The custom medal list's file in the app's Java resources; web reads it too (MedalChecker). */
const val CUSTOM_MEDALS_RESOURCE = "/custom-medals.json"

/**
 * A medal of the custom medal list: the bundled file ([CUSTOM_MEDALS_RESOURCE]) or
 * `GET /api/custom-medals`, which adds [images], the path of each tier's image on the server
 * ("" for a medal without tiers).
 */
@Serializable
data class CustomMedalEntry(
    val group: String,
    val key: String,
    val title: String,
    val tiers: List<String> = emptyList(),
    val endDate: String? = null,
    val season: Boolean = false,
    val images: Map<String, String> = emptyMap(),
) {
    val medal: CustomMedal get() = CustomMedal(group, key, title, tiers, endDate, season)
}

/** The custom medal list; [version] (the server's) changes with the list. */
@Serializable
data class CustomMedalList(val medals: List<CustomMedalEntry>, val version: String? = null)

private val listJson = Json { ignoreUnknownKeys = true }

/** Reads a custom medal list ([CUSTOM_MEDALS_RESOURCE] or `GET /api/custom-medals`). */
fun parseCustomMedalList(text: String): CustomMedalList = listJson.decodeFromString(text)

/**
 * 4e-website's custom medals in its order, with the titles from its badgeinfos.json, as the app
 * was built with them. Their images (from 4e's assets/images/badges) are in assets/custom_medals.
 */
val BUNDLED_CUSTOM_MEDALS: List<CustomMedal> by lazy {
    val text = checkNotNull(CustomMedal::class.java.getResourceAsStream(CUSTOM_MEDALS_RESOURCE)) { CUSTOM_MEDALS_RESOURCE }
        .bufferedReader().use { it.readText() }
    parseCustomMedalList(text).medals.map { it.medal }
}

/**
 * The custom medals the app knows: the bundled ones, or the server's newer list once
 * [CustomMedalSync] has its images. [revision] counts the changes.
 */
object CustomMedalCatalog {
    @Volatile
    var medals: List<CustomMedal> = BUNDLED_CUSTOM_MEDALS
        private set

    @Volatile
    internal var byId: Map<Pair<String, String>, CustomMedal> = medals.associateBy { it.group to it.key }
        private set

    private val _revision = MutableStateFlow(0)

    val revision: StateFlow<Int> = _revision

    /** Uses [list], in its order; a bundled medal it lacks (an older server) is kept at the end. */
    fun use(list: List<CustomMedal>) {
        val keys = list.map { it.group to it.key }.toSet()
        val merged = list + BUNDLED_CUSTOM_MEDALS.filterNot { (it.group to it.key) in keys }
        if (merged == medals) return
        medals = merged
        byId = merged.associateBy { it.group to it.key }
        _revision.value++
    }

    /** Back to the bundled list, e.g. for another server. */
    fun reset() = use(BUNDLED_CUSTOM_MEDALS)
}

/** The custom medals the app knows, in 4e's order ([CustomMedalCatalog]). */
val CUSTOM_MEDALS: List<CustomMedal> get() = CustomMedalCatalog.medals

fun customMedal(group: String, key: String): CustomMedal? = CustomMedalCatalog.byId[group to key]
