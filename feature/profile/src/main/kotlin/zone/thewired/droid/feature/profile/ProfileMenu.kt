package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship

/**
 * The `more` button of another account's profile and its menu: mute or unmute, as [relationship] stands,
 * in one tap. Blocking lives in the menu of the relationship glyph. Disabled while [isBusy].
 */
@Composable
internal fun ProfileMenu(
    relationship: Relationship,
    isBusy: Boolean,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.More,
            label = stringResource(R.string.profile_more),
            onClick = { isOpen = true },
            enabled = !isBusy,
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = WiredTheme.colors.barBackground,
        ) {
            ProfileMenuEntry(
                label = stringResource(if (relationship.isMuting) R.string.profile_unmute else R.string.profile_mute),
                onClick = {
                    isOpen = false
                    actions.onToggleMute()
                },
            )
        }
    }
}

/** The menu's line that reads [label]; a tap runs [onClick]. */
@Composable
internal fun ProfileMenuEntry(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = WiredTheme.colors.foreground,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}
