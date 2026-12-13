package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.protocol.session.TimelineKind

/** The space beside the header's content. */
internal val HEADER_PADDING = 12.dp

/**
 * The top of the list: buttons to switch between home, local, federated and the reader's lists with the
 * shown one highlighted and, under them, the shown timeline's path (`> home/local`), the buttons in a row
 * that scrolls sideways when it is too wide, or, for a hashtag or the bookmarks, the tag or "bookmarks" as
 * a heading alone, since those timelines cannot be switched. [lists] are the reader's lists, offered after
 * the timelines. [onOpenLists], when not null, adds a button that opens the lists' management. [discovery],
 * the discovery timeline the server offers, comes right after home.
 */
@Composable
internal fun TimelineHeader(
    kind: TimelineKind,
    onSelectKind: (TimelineKind) -> Unit,
    lists: SwitcherLists,
    onOpenLists: (() -> Unit)?,
    modifier: Modifier = Modifier,
    discovery: TimelineKind? = null,
) {
    when (kind) {
        is TimelineKind.Hashtag -> {
            PromptHeader(title = kind.headerTitle(), modifier = modifier.padding(horizontal = HEADER_PADDING))
        }

        TimelineKind.Bookmarks -> {
            PromptHeader(title = kind.headerTitle(), modifier = modifier.padding(horizontal = HEADER_PADDING))
        }

        // Named one by one: detekt rejects `else` over a sealed type.
        TimelineKind.Home, TimelineKind.Local, TimelineKind.Federated, TimelineKind.Connected,
        TimelineKind.Trending, is TimelineKind.List,
        -> {
            Column(modifier = modifier) {
                SwitcherRow(
                    kind = kind,
                    onSelectKind = onSelectKind,
                    lists = lists,
                    onOpenLists = onOpenLists,
                    discovery = discovery,
                )
                PromptHeader(title = kind.headerTitle(), modifier = Modifier.padding(horizontal = HEADER_PADDING))
            }
        }
    }
}
