package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between the images and their buttons. */
private val IMAGE_SPACING = 8.dp

/** The side of the avatar. */
private val AVATAR_SIZE = 64.dp

/** The header image is shown sixteen by nine. */
private const val HEADER_RATIO = 16f / 9f

/**
 * The header image with the button that changes it, and the avatar with the button that changes it.
 * Each shows the picked image or else the current one; [actions] opens the pickers.
 */
@Composable
internal fun EditProfileImages(
    state: EditProfileUiState,
    actions: EditProfileActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(IMAGE_SPACING)) {
        AsyncImage(
            model = state.headerPreview,
            contentDescription = stringResource(R.string.profile_edit_header_image),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(HEADER_RATIO)
                    .background(WiredTheme.colors.barBackground),
            contentScale = ContentScale.Crop,
        )
        BracketButton(label = stringResource(R.string.profile_edit_change_header), onClick = actions.onChangeHeader)
        Row(
            horizontalArrangement = Arrangement.spacedBy(IMAGE_SPACING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                url = state.avatarPreview,
                contentDescription = stringResource(R.string.profile_edit_avatar_image),
                size = AVATAR_SIZE,
            )
            BracketButton(label = stringResource(R.string.profile_edit_change_avatar), onClick = actions.onChangeAvatar)
        }
    }
}
