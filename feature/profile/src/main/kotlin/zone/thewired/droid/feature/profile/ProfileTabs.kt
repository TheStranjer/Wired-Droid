package zone.thewired.droid.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.protocol.session.AccountPostsFilter

/** The space beside the row of tabs and between two of them. */
private val TAB_SPACING = 12.dp

/** One tab of the profile: the filter it picks, the string that names it and the glyph that draws it. */
private data class TabSpec(
    /** The filter the tab picks. */
    val filter: AccountPostsFilter,
    /** The string that names the tab for screen readers. */
    @StringRes val label: Int,
    /** The glyph that draws the tab. */
    val glyph: Glyph,
)

/** Every tab, in the order they show. */
private val TAB_LABELS: List<TabSpec> =
    listOf(
        TabSpec(filter = AccountPostsFilter.Posts, label = R.string.profile_tab_posts, glyph = Glyph.Posts),
        TabSpec(filter = AccountPostsFilter.WithReplies, label = R.string.profile_tab_replies, glyph = Glyph.Reply),
        TabSpec(filter = AccountPostsFilter.Media, label = R.string.profile_tab_media, glyph = Glyph.Media),
        TabSpec(filter = AccountPostsFilter.Pinned, label = R.string.profile_tab_pinned, glyph = Glyph.Pin),
    )

/** The glyphs that pick which of the account's posts show, with [selected] marked; [onSelect] gets the picked one. */
@Composable
internal fun ProfileTabs(
    selected: AccountPostsFilter,
    onSelect: (AccountPostsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = TAB_SPACING),
        horizontalArrangement = Arrangement.spacedBy(TAB_SPACING),
    ) {
        TAB_LABELS.forEach { tab ->
            GlyphButton(
                glyph = tab.glyph,
                label = stringResource(tab.label),
                onClick = { onSelect(tab.filter) },
                isActive = tab.filter == selected,
            )
        }
    }
}
