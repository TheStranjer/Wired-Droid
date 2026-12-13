package zone.thewired.droid.core.protocol.admin

/** The config of a server, as far as the app knows its fields. */
public data class AdminConfigSnapshot(
    /** Every known field the server answered, by field; a field the server lacks is missing. */
    val settings: Map<ConfigField, ConfigSetting>,
    /** Whether a change waits for a server restart. */
    val isRebootNeeded: Boolean,
)
