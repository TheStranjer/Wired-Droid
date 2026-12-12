package zone.thewired.droid.feature.timeline

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * The heading of this timeline, as a path under home for the timelines the switcher offers (`home`,
 * `home/local`, `home/fediverse`, `home/<list title>`, `home/connected`, `home/trending`), the tag for a
 * hashtag and `bookmarks` for the bookmarks. `PromptHeader` draws it after its `> `.
 */
@Composable
@ReadOnlyComposable
internal fun TimelineKind.headerTitle(): String = headerTitleIn(LocalResources.current)

/**
 * The heading of this timeline, read from [resources]. Not composable, because Compose gives a composing
 * `when` an unreachable line no test can run.
 */
private fun TimelineKind.headerTitleIn(resources: Resources): String =
    when (this) {
        TimelineKind.Home -> resources.getString(R.string.timeline_home)
        TimelineKind.Local -> resources.getString(R.string.timeline_header_local)
        TimelineKind.Federated -> resources.getString(R.string.timeline_header_fediverse)
        is TimelineKind.List -> resources.getString(R.string.timeline_header_list, title)
        is TimelineKind.Hashtag -> "#$name"
        TimelineKind.Bookmarks -> resources.getString(R.string.timeline_bookmarks)
        TimelineKind.Connected -> resources.getString(R.string.timeline_header_connected)
        TimelineKind.Trending -> resources.getString(R.string.timeline_header_trending)
    }
