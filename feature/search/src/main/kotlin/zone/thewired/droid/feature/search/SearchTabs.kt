package zone.thewired.droid.feature.search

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

/** The space beside the row of tabs. */
private val TABS_PADDING = 12.dp

/** The space between two tabs. */
private val TABS_SPACING = 12.dp

/** Each tab with the string that labels it, in the order shown. */
private val TAB_LABELS =
    listOf(
        SearchTab.All to R.string.search_tab_all,
        SearchTab.Accounts to R.string.search_accounts,
        SearchTab.Hashtags to R.string.search_hashtags,
        SearchTab.Posts to R.string.search_posts,
    )

/** The buttons that pick which kind of result shows, with [selected] highlighted; [onSelect] gets the picked one. */
@Composable
internal fun SearchTabs(
    selected: SearchTab,
    onSelect: (SearchTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = TABS_PADDING),
        horizontalArrangement = Arrangement.spacedBy(TABS_SPACING),
    ) {
        TAB_LABELS.forEach { (tab, label) ->
            BracketButton(label = stringResource(label), onClick = { onSelect(tab) }, isActive = tab == selected)
        }
    }
}
