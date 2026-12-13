package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** What the config screen can ask for. */
internal data class ConfigActions(
    /** Leaves the screen. */
    val onBack: () -> Unit = {},
    /** Drafts a new value for a field. */
    val onEdit: (ConfigField, ConfigValue) -> Unit = { _, _ -> },
    /** Puts a field back to the server's default. */
    val onReset: (ConfigField) -> Unit = {},
    /** Stores the drafts. */
    val onApply: () -> Unit = {},
    /** Forgets the drafts. */
    val onDiscard: () -> Unit = {},
    /** Restarts the server. */
    val onRestart: () -> Unit = {},
    /** Loads the config again. */
    val onRetry: () -> Unit = {},
    /** Forgets the last error. */
    val onDismissError: () -> Unit = {},
)
