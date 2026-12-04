package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The space beside the header's content. */
private val HEADER_PADDING = 12.dp

/** The timelines every reader can switch between, each with the string that names it on its button. */
private val SWITCHABLE =
    listOf(
        TimelineKind.Home to R.string.timeline_home,
        TimelineKind.Local to R.string.timeline_local,
        TimelineKind.Federated to R.string.timeline_federated,
    )

/**
 * The top of the list: buttons to switch between home, local, federated and the reader's lists with the
 * shown one highlighted, in a row that scrolls sideways when it is too wide, or, for a hashtag or the
 * bookmarks, the tag or "bookmarks" as a heading, since those timelines cannot be switched. [lists] are
 * the reader's lists, offered after the three timelines.
 */
@Composable
internal fun TimelineHeader(
    kind: TimelineKind,
    onSelectKind: (TimelineKind) -> Unit,
    lists: SwitcherLists,
    modifier: Modifier = Modifier,
) {
    when (kind) {
        is TimelineKind.Hashtag -> {
            PromptHeader(title = "#${kind.name}", modifier = modifier.padding(horizontal = HEADER_PADDING))
        }

        TimelineKind.Bookmarks -> {
            PromptHeader(
                title = stringResource(R.string.timeline_bookmarks),
                modifier = modifier.padding(horizontal = HEADER_PADDING),
            )
        }

        // Named one by one: detekt rejects `else` over a sealed type.
        TimelineKind.Home, TimelineKind.Local, TimelineKind.Federated, is TimelineKind.List -> {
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
            }
        }
    }
}
