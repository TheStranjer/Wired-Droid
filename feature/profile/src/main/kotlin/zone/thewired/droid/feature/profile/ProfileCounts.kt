package zone.thewired.droid.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Profile

/** The gap between a count and the separator beside it. */
private val COUNT_GAP = 6.dp

/** The decoration between two counts; layout, not a translated string. */
private const val COUNT_SEPARATOR = "·"

/**
 * How many posts the account wrote and how many accounts it follows and is followed by; the last two
 * open their lists through [onOpenFollowList]. A count the account hides reads as a note that it is
 * hidden, and a list it hides cannot be opened.
 */
@Composable
internal fun ProfileCounts(
    profile: Profile,
    onOpenFollowList: (FollowListKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val following =
        if (profile.isFollowingCountHidden) {
            stringResource(R.string.profile_following_hidden)
        } else {
            pluralStringResource(
                id = R.plurals.profile_following,
                count = profile.followingCount,
                profile.followingCount,
            )
        }
    val followers =
        if (profile.isFollowersCountHidden) {
            stringResource(R.string.profile_followers_hidden)
        } else {
            pluralStringResource(
                id = R.plurals.profile_followers,
                count = profile.followersCount,
                profile.followersCount,
            )
        }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(COUNT_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Count(text = pluralStringResource(id = R.plurals.profile_posts, count = profile.postsCount, profile.postsCount))
        CountSeparator()
        Count(
            text = following,
            onClick =
                listOpener(
                    isHidden = profile.areFollowsHidden,
                    kind = FollowListKind.Following,
                    open = onOpenFollowList,
                ),
            clickLabel = stringResource(R.string.profile_open_following),
        )
        CountSeparator()
        Count(
            text = followers,
            onClick =
                listOpener(
                    isHidden = profile.areFollowersHidden,
                    kind = FollowListKind.Followers,
                    open = onOpenFollowList,
                ),
            clickLabel = stringResource(R.string.profile_open_followers),
        )
    }
}

/** The action that opens the list of [kind] through [open], or null when the account hides it ([isHidden]). */
private fun listOpener(
    isHidden: Boolean,
    kind: FollowListKind,
    open: (FollowListKind) -> Unit,
): (() -> Unit)? {
    val opener: () -> Unit = { open(kind) }
    return opener.takeUnless { isHidden }
}

/**
 * One count worded as [text]. With [onClick] it is a button in the accent colour, whose action screen
 * readers call [clickLabel]; without, it is plain dim text.
 */
@Composable
private fun Count(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
) {
    val tap =
        if (onClick == null) {
            Modifier
        } else {
            Modifier
                .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                .minimumInteractiveComponentSize()
        }
    Text(
        text = text,
        modifier = modifier.then(tap),
        color = if (onClick == null) WiredTheme.colors.dim else WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The dot between two counts; decoration, so screen readers skip it. */
@Composable
private fun CountSeparator(modifier: Modifier = Modifier) {
    Text(
        text = COUNT_SEPARATOR,
        modifier = modifier.clearAndSetSemantics { },
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}
