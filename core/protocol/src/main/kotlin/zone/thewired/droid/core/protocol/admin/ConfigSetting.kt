package zone.thewired.droid.core.protocol.admin

/** What the server holds for one [field]. */
public data class ConfigSetting(
    /** The field. */
    val field: ConfigField,
    /** Its effective value: the stored one, or the server's default. */
    val value: ConfigValue,
    /** For a [ConfigKind.Choice] or [ConfigKind.Choices] field, the option names to offer; empty otherwise. */
    val options: List<String> = emptyList(),
    /** Whether the value is stored by an admin (so it can be reset to the default), not the server's default. */
    val isStored: Boolean = false,
)
