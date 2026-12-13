package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigValue

/** What every config row shows besides its editor. */
internal data class ConfigRowModel(
    /** The setting's name. */
    val label: String,
    /** The setting's value. */
    val value: ConfigValue,
    /** The server's help text, when it has one. */
    val description: String? = null,
    /** The option names a choice row offers. */
    val options: List<String> = emptyList(),
    /** Whether the value can be edited now. */
    val isEnabled: Boolean = true,
    /** Whether the row is marked as changed. */
    val isChanged: Boolean = false,
)
