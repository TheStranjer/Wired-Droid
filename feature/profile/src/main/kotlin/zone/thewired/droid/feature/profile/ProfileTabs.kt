package zone.thewired.droid.feature.profile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.session.AccountPostsFilter

/** The space beside the row of tabs and between two of them. */
private val TAB_SPACING = 12.dp

/** Every filter with the string that names its tab, in the order the tabs show. */
private val TAB_LABELS: List<Pair<AccountPostsFilter, Int>> =
    listOf(
        AccountPostsFilter.Posts to R.string.profile_tab_posts,
        AccountPostsFilter.WithReplies to R.string.profile_tab_replies,
        AccountPostsFilter.Media to R.string.profile_tab_media,
        AccountPostsFilter.Pinned to R.string.profile_tab_pinned,
    )

/** The buttons that pick which of the account's posts show, with [selected] marked; [onSelect] gets the picked one. */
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
        TAB_LABELS.forEach { (tab, label) ->
            val isOn = tab == selected
            BracketButton(
                label = stringResource(label),
                onClick = { onSelect(tab) },
                // `this.selected` is the semantics property; a bare `selected` is the parameter.
                modifier = Modifier.semantics { this.selected = isOn },
                isActive = isOn,
            )
        }
    }
}
