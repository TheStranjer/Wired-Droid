package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Profile

/** The side of the avatar. */
private val AVATAR_SIZE = 64.dp

/** How far the avatar reaches below the header image. */
private val AVATAR_OVERLAP = AVATAR_SIZE / 2

/** The space between the screen's edge and the avatar. */
private val AVATAR_MARGIN = 12.dp

/** The header image is three times as wide as it is high. */
private const val IMAGE_RATIO = 3f

/**
 * The header image of [profile], cropped to three by one, or a bar-coloured box without one, with
 * the avatar over its bottom edge.
 */
@Composable
internal fun ProfileBanner(
    profile: Profile,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().padding(bottom = AVATAR_OVERLAP)) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(IMAGE_RATIO)
                    .background(WiredTheme.colors.barBackground),
        ) {
            profile.headerUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Avatar(
            url = profile.author.avatarUrl,
            contentDescription = profile.author.shownName(),
            modifier = Modifier.align(Alignment.BottomStart).offset(x = AVATAR_MARGIN, y = AVATAR_OVERLAP),
            size = AVATAR_SIZE,
        )
    }
}
