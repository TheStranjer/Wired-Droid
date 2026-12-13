package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** The key that marks an object as a tuple. */
private const val TUPLE = "tuple"

/** The dialect's config codec; [isTupleWrapped] says whether a tuple is `{"tuple":[...]}` (else a plain array). */
internal class DialectConfigCodec(
    private val isTupleWrapped: Boolean,
) : ConfigCodec {
    /** Reads either spelling of a tuple; a list made of keyword entries only is a keyword list. */
    override fun decode(json: JsonElement): ConfigValue =
        when (json) {
            JsonNull -> ConfigValue.Empty
            is JsonPrimitive -> decodePrimitive(json)
            is JsonObject -> decodeObject(json)
            is JsonArray -> decodeArray(json)
        }

    /** Writes [value] in this dialect's spelling; keyword entries are wrapped tuples in every spelling. */
    override fun encode(value: ConfigValue): JsonElement =
        when (value) {
            ConfigValue.Empty -> JsonNull
            is ConfigValue.Text -> JsonPrimitive(value.text)
            is ConfigValue.Whole -> JsonPrimitive(value.number)
            is ConfigValue.Decimal -> JsonPrimitive(value.number)
            is ConfigValue.Flag -> JsonPrimitive(value.isOn)
            is ConfigValue.Items -> JsonArray(value.items.map(::encode))
            is ConfigValue.Tuple -> encodeTuple(value.items)
            is ConfigValue.Keyword -> encodeKeyword(value.entries)
            is ConfigValue.Dictionary -> JsonObject(value.entries.mapValues { encode(it.value) })
        }

    /** A string stays text, whatever it looks like; other scalars are read by their JSON type. */
    private fun decodePrimitive(json: JsonPrimitive): ConfigValue {
        if (json.isString) return ConfigValue.Text(json.content)
        return json.booleanOrNull?.let { ConfigValue.Flag(it) }
            ?: json.longOrNull?.let { ConfigValue.Whole(it) }
            ?: json.doubleOrNull?.let { ConfigValue.Decimal(it) }
            ?: ConfigValue.Text(json.content)
    }

    /** A wrapped tuple, or else a map. */
    private fun decodeObject(json: JsonObject): ConfigValue {
        val members = json[TUPLE] as? JsonArray
        return if (members != null) {
            ConfigValue.Tuple(members.map(::decode))
        } else {
            ConfigValue.Dictionary(json.mapValues { decode(it.value) })
        }
    }

    /** A keyword list when there are entries and all of them are keyword entries, else a plain list. */
    private fun decodeArray(json: JsonArray): ConfigValue {
        val entries = json.mapNotNull(::keywordEntry)
        return if (json.isNotEmpty() && entries.size == json.size) {
            ConfigValue.Keyword(entries.toMap().mapValues { decode(it.value) })
        } else {
            ConfigValue.Items(json.map(::decode))
        }
    }

    /** The bare name and value of [json] when it is a tuple of an atom and a value, else null. */
    private fun keywordEntry(json: JsonElement): Pair<String, JsonElement>? {
        val members = (json as? JsonObject)?.get(TUPLE) as? JsonArray ?: return null
        if (members.size != 2) return null
        val name = (members.first() as? JsonPrimitive)?.takeIf { it.isString }?.content
        return name?.takeIf { it.startsWith(":") }?.let { it.removePrefix(":") to members.last() }
    }

    /** A tuple of [items] as this dialect spells it. */
    private fun encodeTuple(items: List<ConfigValue>): JsonElement {
        val members = items.map(::encode)
        return if (isTupleWrapped) tuple(members) else JsonArray(members)
    }

    /** The keyword list of [entries], each name an atom again. */
    private fun encodeKeyword(entries: Map<String, ConfigValue>): JsonArray =
        JsonArray(entries.map { (name, value) -> tuple(listOf(JsonPrimitive(":$name"), encode(value))) })

    /** The wrapped tuple of [items]. */
    private fun tuple(items: List<JsonElement>): JsonObject = JsonObject(mapOf(TUPLE to JsonArray(items)))

    /** The codecs of the dialect's families. */
    companion object {
        /** The codec of Pleroma and Akkoma. */
        val PLEROMA: DialectConfigCodec = DialectConfigCodec(isTupleWrapped = true)
    }
}
