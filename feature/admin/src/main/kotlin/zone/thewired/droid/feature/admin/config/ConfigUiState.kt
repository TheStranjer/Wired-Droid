package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.SessionError

/** What the config screen shows. */
public data class ConfigUiState(
    /** The server's config, once loaded. */
    val snapshot: AdminConfigSnapshot? = null,
    /** The server's help text per field; empty until (and unless) it arrives. */
    val descriptions: Map<ConfigField, String> = emptyMap(),
    /** The admin's edits not yet applied, by field. */
    val drafts: Map<ConfigField, ConfigValue> = emptyMap(),
    /** Whether the config is being loaded. */
    val isLoading: Boolean = true,
    /** Whether a change or a restart is on its way; the screen disables its inputs and buttons meanwhile. */
    val isBusy: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)

/** The value [field] shows: the draft if there is one, else the server's; null when the server lacks the field. */
public fun ConfigUiState.valueOf(field: ConfigField): ConfigValue? =
    drafts[field] ?: snapshot?.settings?.get(field)?.value

/** Whether [field] has an unapplied edit. */
public fun ConfigUiState.isChanged(field: ConfigField): Boolean = field in drafts
