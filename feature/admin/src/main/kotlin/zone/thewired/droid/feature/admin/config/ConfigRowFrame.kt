package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The space at either side of a row. */
private val ROW_HORIZONTAL_PADDING = 16.dp

/** The space above and below a row. */
private val ROW_VERTICAL_PADDING = 8.dp

/** The space between the label and the changed mark. */
private val MARK_SPACING = 8.dp

/**
 * The frame of one config setting: its [label] (accent and marked `[changed]` when [isChanged]), the server's
 * [description] under it, the editor [content], and a `use default` button when [onReset] is given.
 */
@Composable
internal fun ConfigRowFrame(
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isChanged: Boolean = false,
    onReset: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = ROW_HORIZONTAL_PADDING, vertical = ROW_VERTICAL_PADDING),
    ) {
        ConfigRowTitle(label = label, isChanged = isChanged)
        if (!description.isNullOrBlank()) {
            Text(text = description, color = WiredTheme.colors.dim, style = MaterialTheme.typography.bodySmall)
        }
        content()
        onReset?.let { BracketButton(label = stringResource(R.string.admin_config_reset), onClick = it) }
    }
}

/**
 * The [ConfigRowFrame] of [model] around the [content] that edits what was read from its value, [shown]; when nothing
 * could be read, the frame says the value cannot be edited instead.
 */
@Composable
internal fun <T : Any> ConfigEditorFrame(
    model: ConfigRowModel,
    shown: T?,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    ConfigRowFrame(
        label = model.label,
        modifier = modifier,
        description = model.description,
        isChanged = model.isChanged,
        onReset = onReset,
    ) {
        if (shown == null) {
            ConfigUnreadableNote()
        } else {
            content(shown)
        }
    }
}

/**
 * Gives an empty text field its setting's [name] for screen readers. A filled one is left alone: a description
 * would be read in place of its [text].
 */
internal fun Modifier.namedWhenEmpty(
    name: String,
    text: String,
): Modifier = if (text.isEmpty()) semantics { contentDescription = name } else this

/** The label of a row, marked when [isChanged]. */
@Composable
private fun ConfigRowTitle(
    label: String,
    isChanged: Boolean,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(MARK_SPACING)) {
        Text(
            text = label,
            modifier = Modifier.weight(weight = 1f, fill = false),
            color = if (isChanged) WiredTheme.colors.accent else WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
        if (isChanged) {
            Text(
                text = stringResource(R.string.admin_config_changed),
                color = WiredTheme.colors.warn,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
