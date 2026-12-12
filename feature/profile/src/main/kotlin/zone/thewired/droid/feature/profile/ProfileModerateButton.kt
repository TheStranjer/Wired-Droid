package zone.thewired.droid.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities

/**
 * The `[moderate]` button under another account's profile, which opens its admin page through [onModerate].
 * It shows only when there is a page to open, the profile is not the reader's own ([isSelf]) and the active
 * account may manage users.
 */
@Composable
internal fun ProfileModerateButton(
    isSelf: Boolean,
    onModerate: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isModeratorAllowed = LocalAccountCapabilities.current.has(Capability.AdminUsers)
    if (onModerate != null && !isSelf && isModeratorAllowed) {
        BracketButton(label = stringResource(R.string.profile_moderate), onClick = onModerate, modifier = modifier)
    }
}
