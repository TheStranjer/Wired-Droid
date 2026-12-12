package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.feature.admin.R

/** How far the badges sit from the start of the row. */
private val BADGE_INDENT = 16.dp

/** The space between two badges. */
private val BADGE_SPACING = 8.dp

/**
 * One account: its avatar, name and handle (tap opens it), then its badges: admin, moderator, deactivated, pending,
 * limited.
 */
@Composable
internal fun UserRow(
    user: AdminUser,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        AccountRow(account = user.author, onClick = onOpen)
        Row(
            modifier = Modifier.padding(start = BADGE_INDENT),
            horizontalArrangement = Arrangement.spacedBy(BADGE_SPACING),
        ) {
            badges(user).forEach { badge ->
                Text(
                    text = stringResource(badge),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** The labels of the badges [user] has earned, in the order they show. */
internal fun badges(user: AdminUser): List<Int> =
    listOfNotNull(
        R.string.admin_user_badge_admin.takeIf { user.isAdmin },
        R.string.admin_user_badge_moderator.takeIf { user.isModerator },
        R.string.admin_user_badge_inactive.takeIf { !user.isActive },
        R.string.admin_user_badge_pending.takeIf { !user.isApproved },
        R.string.admin_user_badge_limited.takeIf { user.isSilenced },
    )
