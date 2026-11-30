package zone.thewired.droid.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship

/** The gap between the button and the badge. */
private val FOLLOW_GAP = 8.dp

/** The string that names what the follow button does now. */
@StringRes
private fun Relationship.buttonLabel(): Int =
    when {
        isFollowing -> R.string.profile_unfollow
        isRequested -> R.string.profile_requested
        else -> R.string.profile_follow
    }

/**
 * The button that follows the account, unfollows it or, while a request waits, takes the request back,
 * disabled while [isBusy], and a badge when the account follows the reader.
 */
@Composable
internal fun ProfileFollow(
    relationship: Relationship,
    isBusy: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(FOLLOW_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BracketButton(
            label = stringResource(relationship.buttonLabel()),
            onClick = onToggle,
            isActive = relationship.isFollowing,
            enabled = !isBusy,
        )
        if (relationship.isFollowedBy) {
            Text(
                text = stringResource(R.string.profile_follows_you),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
