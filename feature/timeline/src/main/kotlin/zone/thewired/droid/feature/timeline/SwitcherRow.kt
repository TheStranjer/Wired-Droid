package zone.thewired.droid.feature.timeline

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * One timeline a reader can always switch to.
 *
 * @property kind the timeline the button opens.
 * @property label the string resource that names it for screen readers.
 * @property glyph the drawing on its button.
 */
private data class SwitchableTimeline(
    val kind: TimelineKind,
    @StringRes val label: Int,
    val glyph: Glyph,
)

/** The timelines every reader can switch between, each with the string that names it and its glyph. */
private val SWITCHABLE =
    listOf(
        SwitchableTimeline(kind = TimelineKind.Home, label = R.string.timeline_home, glyph = Glyph.Home),
        SwitchableTimeline(kind = TimelineKind.Local, label = R.string.timeline_local, glyph = Glyph.LocalTimeline),
        SwitchableTimeline(kind = TimelineKind.Federated, label = R.string.timeline_federated, glyph = Glyph.Fediverse),
    )

/** The discovery timelines, each with the string that names it and its glyph; a server offers at most one. */
private val DISCOVERY: Map<TimelineKind, SwitchableTimeline> =
    mapOf(
        TimelineKind.Connected to
            SwitchableTimeline(
                kind = TimelineKind.Connected,
                label = R.string.timeline_connected,
                glyph = Glyph.Connected,
            ),
        TimelineKind.Trending to
            SwitchableTimeline(
                kind = TimelineKind.Trending,
                label = R.string.timeline_trending,
                glyph = Glyph.Trending,
            ),
    )

/** The timelines the switcher offers before the lists: home, then [discovery] if there is one, then the rest. */
private fun switchable(discovery: TimelineKind?): List<SwitchableTimeline> =
    SWITCHABLE.take(1) + listOfNotNull(discovery?.let { DISCOVERY[it] }) + SWITCHABLE.drop(1)

/**
 * The switcher's row of glyph buttons, which scrolls sideways: the timelines, the reader's [lists] (each also
 * named in text) and, when [onOpenLists] is not null, the lists' management. [discovery], the discovery timeline
 * the server offers, comes right after home. The one that shows [kind] is bright green; the others rest in the
 * dark green.
 */
@Composable
internal fun SwitcherRow(
    kind: TimelineKind,
    onSelectKind: (TimelineKind) -> Unit,
    lists: SwitcherLists,
    onOpenLists: (() -> Unit)?,
    modifier: Modifier = Modifier,
    discovery: TimelineKind? = null,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = HEADER_PADDING),
        horizontalArrangement = Arrangement.spacedBy(HEADER_PADDING),
    ) {
        switchable(discovery).forEach { option ->
            GlyphButton(
                glyph = option.glyph,
                label = stringResource(option.label),
                onClick = { onSelectKind(option.kind) },
                isActive = option.kind == kind,
            )
        }
        lists.items.forEach { list ->
            GlyphButton(
                glyph = Glyph.List,
                label = list.title,
                text = list.title,
                onClick = { onSelectKind(TimelineKind.List(id = list.id, title = list.title)) },
                isActive = (kind as? TimelineKind.List)?.id == list.id,
            )
        }
        onOpenLists?.let {
            GlyphButton(glyph = Glyph.EditLists, label = stringResource(R.string.timeline_edit_lists), onClick = it)
        }
    }
}
