package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.ConfigValue

/**
 * Where a config field lives on the wire: [group] and [key] as the server spells them (`":pleroma"`, `":instance"`,
 * `"Pleroma.Upload"`), the subkey [path] inside the key's keyword list (bare names; empty when the field is the
 * key's whole value), and for a choice the wire value of each option name.
 */
internal data class WireField(
    /** The config group, as the server spells it. */
    val group: String,
    /** The key inside the group, as the server spells it. */
    val key: String,
    /** The bare subkey names leading to the field; empty when it is the key's whole value. */
    val path: List<String> = emptyList(),
    /** For a choice, the wire value of each option name; empty otherwise. */
    val options: Map<String, ConfigValue> = emptyMap(),
)
