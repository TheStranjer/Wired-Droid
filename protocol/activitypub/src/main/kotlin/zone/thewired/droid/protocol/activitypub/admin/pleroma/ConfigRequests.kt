package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue

/**
 * The `POST /config` body storing [values]; fields of the same group and key go in one entry.
 *
 * The server deep-merges what it is sent, so removing an entry from a map value does not remove it on the server;
 * the reset button is the way back to the default (the same limit PleromaFE has).
 */
internal fun saveRequest(
    values: Map<ConfigField, ConfigValue>,
    fields: Map<ConfigField, WireField>,
    codec: ConfigCodec,
): JsonObject {
    val grouped =
        values.entries
            .asSequence()
            .mapNotNull { (field, value) -> fields[field]?.let { it to it.written(field.kind, value) } }
            .groupBy(
                keySelector = { (wire, _) -> wire.group to wire.key },
                valueTransform = { (_, value) -> value },
            )
    return body(
        grouped.map { (place, parts) ->
            val merged = parts.reduce { all, next -> all.mergedWith(next) }
            entry(place = place, rest = mapOf("value" to codec.encode(merged)))
        },
    )
}

/**
 * The `POST /config` body dropping the stored values of [reset]: one entry per group and key, `subkeys` naming
 * the first path element of each field (`":name"`), and no `subkeys` when a field is the key's whole value.
 */
internal fun resetRequest(
    reset: Set<ConfigField>,
    fields: Map<ConfigField, WireField>,
): JsonObject =
    body(
        reset
            .asSequence()
            .mapNotNull { fields[it] }
            .groupBy { it.group to it.key }
            .map { (place, wires) -> entry(place = place, rest = deletion(wires)) },
    )

/** This value wrapped in named settings so that it sits at [path]. */
internal fun ConfigValue.nestedAt(path: List<String>): ConfigValue =
    path.foldRight(this) { name, inner -> ConfigValue.Keyword(mapOf(name to inner)) }

/** This value and [other] together: named settings merge name by name; anything else gives way to [other]. */
internal fun ConfigValue.mergedWith(other: ConfigValue): ConfigValue {
    if (this !is ConfigValue.Keyword || other !is ConfigValue.Keyword) return other
    val merged = entries.toMutableMap()
    other.entries.forEach { (name, value) -> merged[name] = merged[name]?.mergedWith(value) ?: value }
    return ConfigValue.Keyword(merged)
}

/** The [value] of a field of [kind] as its key stores it: option names become wire values, nested along the path. */
private fun WireField.written(
    kind: ConfigKind,
    value: ConfigValue,
): ConfigValue =
    when {
        kind == ConfigKind.Choice -> {
            optionValue(value)
        }

        kind == ConfigKind.Choices && value is ConfigValue.Items -> {
            ConfigValue.Items(value.items.map { optionValue(it) })
        }

        else -> {
            value
        }
    }.nestedAt(path)

/** The wire value of the option [name]; an unknown name is sent as it is. */
private fun WireField.optionValue(name: ConfigValue): ConfigValue =
    (name as? ConfigValue.Text)?.let { options[it.text] } ?: name

/** What an entry says to drop the stored values of [wires], which share a group and key. */
private fun deletion(wires: List<WireField>): Map<String, JsonElement> {
    val delete: Map<String, JsonElement> = mapOf("delete" to JsonPrimitive(true))
    if (wires.any { it.path.isEmpty() }) return delete
    val subkeys =
        wires
            .asSequence()
            .map { it.path.first() }
            .distinct()
            .map { JsonPrimitive(":$it") }
            .toList()
    return delete + ("subkeys" to JsonArray(subkeys))
}

/** The entry for the group and key of [place], saying [rest]. */
private fun entry(
    place: Pair<String, String>,
    rest: Map<String, JsonElement>,
): JsonObject {
    val (group, key) = place
    return JsonObject(mapOf("group" to JsonPrimitive(group), "key" to JsonPrimitive(key)) + rest)
}

/** The body holding [entries]. */
private fun body(entries: List<JsonObject>): JsonObject = JsonObject(mapOf("configs" to JsonArray(entries)))
