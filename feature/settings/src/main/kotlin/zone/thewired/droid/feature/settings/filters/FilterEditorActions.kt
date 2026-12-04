package zone.thewired.droid.feature.settings.filters

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext

/** What the filter editor reports back. */
public data class FilterEditorActions(
    /** Leaves the editor without saving. */
    val onCancel: () -> Unit,
    /** Adds an empty keyword row. */
    val onAddKeyword: () -> Unit,
    /** Removes the keyword row at this index. */
    val onRemoveKeyword: (Int) -> Unit,
    /** Makes the keyword at this index match whole words only, or not. */
    val onSetWholeWord: (Int, Boolean) -> Unit,
    /** Turns the filter on or off in a place. */
    val onSetContext: (FilterContext, Boolean) -> Unit,
    /** Sets what the filter does to a matching post. */
    val onSetAction: (FilterAction) -> Unit,
    /** Sets how long the filter applies once saved. */
    val onSetExpiry: (FilterExpiry) -> Unit,
    /** Saves the filter. */
    val onSave: () -> Unit,
)
