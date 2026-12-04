package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility

/** One choice of who sees listens: a radio button and its name, selectable as a whole row at least 48dp tall. */
@Composable
internal fun VisibilityRow(
    visibility: Visibility,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Local-only is refused for listens, so it is never offered; it only needs some name here.
    val label =
        when (visibility) {
            Visibility.Public, Visibility.LocalOnly -> R.string.autoscrobble_visibility_public
            Visibility.Unlisted -> R.string.autoscrobble_visibility_unlisted
            Visibility.FollowersOnly -> R.string.autoscrobble_visibility_followers
            Visibility.Direct -> R.string.autoscrobble_visibility_direct
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(
            text = stringResource(label),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
