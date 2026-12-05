package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The timelines every reader can switch between, each with the string that names it on its button. */
private val SWITCHABLE =
    listOf(
        TimelineKind.Home to R.string.timeline_home,
        TimelineKind.Local to R.string.timeline_local,
        TimelineKind.Federated to R.string.timeline_federated,
    )

/**
 * The switcher's row of buttons, which scrolls sideways: the three timelines, the reader's [lists] and, when
 * [onOpenLists] is not null, the lists' management. The one that shows [kind] is highlighted.
 */
@Composable
internal fun SwitcherRow(
    kind: TimelineKind,
    onSelectKind: (TimelineKind) -> Unit,
    lists: SwitcherLists,
    onOpenLists: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = HEADER_PADDING),
        horizontalArrangement = Arrangement.spacedBy(HEADER_PADDING),
    ) {
        SWITCHABLE.forEach { (option, label) ->
            BracketButton(
                label = stringResource(label),
                onClick = { onSelectKind(option) },
                isActive = option == kind,
            )
        }
        lists.items.forEach { list ->
            BracketButton(
                label = list.title,
                onClick = { onSelectKind(TimelineKind.List(id = list.id, title = list.title)) },
                isActive = (kind as? TimelineKind.List)?.id == list.id,
            )
        }
        onOpenLists?.let { BracketButton(label = stringResource(R.string.timeline_edit_lists), onClick = it) }
    }
}
