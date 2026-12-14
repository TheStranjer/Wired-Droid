package zone.thewired.droid.feature.admin.config

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.has

/**
 * One setting on a config tab: [field], named by [label]; disabled unless [parent] is on (off when inverted), or, for
 * a parent that is a choice, unless it holds [parentChoice].
 */
internal data class ConfigRow(
    /** The setting the row edits. */
    val field: ConfigField,
    /** The setting's name. */
    @param:StringRes val label: Int,
    /** The switch or choice this setting depends on, if any. */
    val parent: ConfigField? = null,
    /** Whether the row needs [parent] off instead of on. */
    val isParentInverted: Boolean = false,
    /** The option [parent] must hold for the row to be editable, for a parent that is a choice; null for a switch. */
    val parentChoice: String? = null,
    /** What the halves of a pair are called, for a field that holds pairs. */
    val labels: PairLabels = PairLabels.NameValue,
)

/** One tab of the config screen; shown only with [capability], when it has one. */
internal data class ConfigTab(
    /** The tab's name. */
    @param:StringRes val title: Int,
    /** The settings on the tab, top to bottom. */
    val rows: List<ConfigRow>,
    /** What the account must have for the tab to show, or null when any account that sees the config may. */
    val capability: Capability? = null,
)

/** The tabs that have something to show: rows the server answered, on tabs the account may see. */
internal fun List<ConfigTab>.visibleFor(
    snapshot: AdminConfigSnapshot,
    capabilities: Capabilities,
): List<ConfigTab> =
    asSequence()
        .filter { tab -> tab.capability?.let(capabilities::has) != false }
        .map { tab -> tab.copy(rows = tab.rows.filter { it.field in snapshot.settings }) }
        .filter { it.rows.isNotEmpty() }
        .toList()

/**
 * Whether [row] can be edited: its parent, when present and answered, is on, or holds the row's choice (the opposite,
 * when inverted).
 */
internal fun ConfigUiState.isEnabled(row: ConfigRow): Boolean {
    val parent = row.parent ?: return !isBusy
    val value = valueOf(parent) ?: return !isBusy
    val isParentOn = row.parentChoice?.let { value == ConfigValue.Text(it) } ?: value.flagOrNull() ?: return !isBusy
    return !isBusy && isParentOn != row.isParentInverted
}
