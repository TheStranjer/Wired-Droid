package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigValue

/** The dialect's main config group. */
internal const val DIALECT_GROUP: String = ":pleroma"

/** A field under [key] of the dialect's main group, at [path], offering [options] when it is a choice. */
internal fun dialect(
    key: String,
    path: List<String>,
    options: Map<String, ConfigValue> = emptyMap(),
): WireField = WireField(group = DIALECT_GROUP, key = key, path = path, options = options)

/** A string, or an atom the dialect spells as text, named [name] on the wire. */
internal fun atom(name: String): ConfigValue = ConfigValue.Text(text = name)

/** The options of a yes / no / only-when-private switch. */
internal val PRIVATE_SWITCH_OPTIONS: Map<String, ConfigValue> =
    mapOf(
        "yes" to ConfigValue.Flag(isOn = true),
        "no" to ConfigValue.Flag(isOn = false),
        "if_private" to atom(name = ":if_instance_is_private"),
    )
