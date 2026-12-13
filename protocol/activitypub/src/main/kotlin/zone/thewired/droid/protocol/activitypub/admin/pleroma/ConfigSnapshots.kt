package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** The snapshot of the [fields] this answer holds, decoded with [codec]. */
internal fun ConfigBody.toSnapshot(
    fields: Map<ConfigField, WireField>,
    codec: ConfigCodec,
    isPathRequired: Boolean,
): AdminConfigSnapshot {
    val settings =
        fields.entries.mapNotNull { (field, wire) ->
            settingOf(field = field, wire = wire, codec = codec, isPathRequired = isPathRequired)
        }
    return AdminConfigSnapshot(settings = settings.associateBy { it.field }, isRebootNeeded = isRebootNeeded)
}

/** This name without the leading colon of an atom, so both spellings compare equal. */
internal fun String.bare(): String = removePrefix(":")

/** The value found by following [path] through named settings or maps, or null when it leads nowhere. */
internal fun ConfigValue.valueAt(path: List<String>): ConfigValue? =
    path.fold<String, ConfigValue?>(this) { value, name ->
        val entries = (value as? ConfigValue.Keyword)?.entries ?: (value as? ConfigValue.Dictionary)?.entries
        entries?.get(name)
    }

/** What this answer holds for [field] at [wire], or null when the server does not have it. */
private fun ConfigBody.settingOf(
    field: ConfigField,
    wire: WireField,
    codec: ConfigCodec,
    isPathRequired: Boolean,
): ConfigSetting? {
    val entry =
        configs.firstOrNull { it.group.bare() == wire.group.bare() && it.key.bare() == wire.key.bare() }
            ?: return null
    val found = codec.decode(entry.value).valueAt(wire.path)
    if (found == null && isPathRequired) return null
    val value = wire.read(kind = field.kind, value = found ?: ConfigValue.Empty, codec = codec)
    return ConfigSetting(
        field = field,
        value = value,
        options = wire.offered(kind = field.kind, value = value),
        isStored = entry.isStored(wire.path),
    )
}

/** The wire [value] of a field of [kind] as the app reads it: choices become option names. */
private fun WireField.read(
    kind: ConfigKind,
    value: ConfigValue,
    codec: ConfigCodec,
): ConfigValue =
    when {
        kind == ConfigKind.Choice -> {
            nameOf(value, codec)
        }

        kind == ConfigKind.Choices && value is ConfigValue.Items -> {
            ConfigValue.Items(value.items.map { nameOf(it, codec) })
        }

        else -> {
            value
        }
    }

/** The option name of the wire [value]; an unknown value is kept as its own text. */
private fun WireField.nameOf(
    value: ConfigValue,
    codec: ConfigCodec,
): ConfigValue {
    if (value == ConfigValue.Empty) return value
    val name =
        options.entries.firstOrNull { it.value == value }?.key
            ?: (value as? ConfigValue.Text)?.text
            ?: codec.encode(value).toString()
    return ConfigValue.Text(name)
}

/** The option names to offer for a field of [kind] holding [value], unknown ones last. */
private fun WireField.offered(
    kind: ConfigKind,
    value: ConfigValue,
): List<String> {
    if (kind != ConfigKind.Choice && kind != ConfigKind.Choices) return emptyList()
    val chosen = (value as? ConfigValue.Items)?.items ?: listOf(value)
    return (options.keys + chosen.filterIsInstance<ConfigValue.Text>().map { it.text }).toList()
}

/** Whether an admin stored the value at [path], going by the entry's first-level subkeys. */
private fun ConfigEntryEntity.isStored(path: List<String>): Boolean {
    val first = path.firstOrNull() ?: return db.isNotEmpty()
    return db.any { it.bare() == first }
}
