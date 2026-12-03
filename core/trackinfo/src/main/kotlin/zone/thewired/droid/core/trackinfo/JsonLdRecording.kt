package zone.thewired.droid.core.trackinfo

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The `@type` of the objects that describe a recording. */
private const val RECORDING_TYPE = "MusicRecording"

/** A JSON-LD `<script>` block; the group is its JSON. */
private val JSON_LD =
    Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

/** The first named `MusicRecording` in the JSON-LD blocks of [html], or null when there is none. */
internal fun recordingOf(html: String): PageMetadata.Recording? =
    JSON_LD
        .findAll(html)
        .mapNotNull { parseJson(it.groupValues[1]) }
        .flatMap { objectsIn(it) }
        .filter { isRecording(it) }
        .mapNotNull { toRecording(it) }
        .firstOrNull()

/** [text] as JSON, or null when it is not JSON. */
private fun parseJson(text: String): JsonElement? =
    try {
        Json.parseToJsonElement(text)
    } catch (expected: SerializationException) {
        // Pages carry broken blocks; the other blocks still count.
        null
    }

/** The objects of one block that may be a recording: the top-level ones, each followed by those of its `@graph`. */
private fun objectsIn(element: JsonElement): Sequence<JsonObject> {
    val top = (element as? JsonArray)?.asSequence() ?: sequenceOf(element)
    return top.filterIsInstance<JsonObject>().flatMap { node ->
        val graph = (node["@graph"] as? JsonArray).orEmpty()
        sequenceOf(node) + graph.filterIsInstance<JsonObject>()
    }
}

/** Whether the `@type` of [node], one type or a list of them, says it is a recording. */
private fun isRecording(node: JsonObject): Boolean {
    val type = node["@type"]
    val types = type as? JsonArray ?: listOfNotNull(type)
    return types.any { textOf(it) == RECORDING_TYPE }
}

/** The recording [node] describes, or null when it has no name. */
private fun toRecording(node: JsonObject): PageMetadata.Recording? {
    val name = textOf(node["name"]) ?: return null
    return PageMetadata.Recording(
        name = name,
        artist = nameOf(node["byArtist"]),
        album = nameOf(node["inAlbum"]),
        lengthMillis = textOf(node["duration"])?.let { parseIsoDuration(it) },
    )
}

/** The name [element] gives: a plain string, an object's `name`, or that of the first object of an array. */
private fun nameOf(element: JsonElement?): String? {
    val single = if (element is JsonArray) element.filterIsInstance<JsonObject>().firstOrNull() else element
    return if (single is JsonObject) textOf(single["name"]) else textOf(single)
}

/** The text of [element] when it is a JSON string, else null. */
private fun textOf(element: JsonElement?): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
