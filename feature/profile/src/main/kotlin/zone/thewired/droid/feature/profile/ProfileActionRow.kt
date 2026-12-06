package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.ui.richtext.RichLink

/** The gap between two glyphs of the action row. */
private val ACTION_GAP = 8.dp

/**
 * The row of glyph buttons under the relationship line of the profile in [state]. On another account it
 * holds message, mention, the mute toggle and, when the account has a web address, open in browser; on the
 * reader's own profile it holds edit profile and, with a web address, open in browser. Each button does its
 * part of [actions].
 */
@Composable
internal fun ProfileActionRow(
    state: ProfileHeaderState.Loaded,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    val followable = state.relationship.takeUnless { state.isSelf }
    val handle =
        state.profile.author.handle
            .toString()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(ACTION_GAP)) {
        if (followable != null) {
            GlyphButton(
                glyph = Glyph.Messages,
                label = stringResource(R.string.profile_message),
                onClick = { actions.onMessage(handle) },
            )
            GlyphButton(
                glyph = Glyph.Mention,
                label = stringResource(R.string.profile_mention),
                onClick = { actions.onMention(handle) },
            )
            MuteToggle(relationship = followable, isBusy = state.isFollowBusy, onToggle = actions.onToggleMute)
        }
        if (state.isSelf) {
            GlyphButton(
                glyph = Glyph.EditProfile,
                label = stringResource(R.string.profile_edit),
                onClick = actions.onEditProfile,
            )
        }
        state.profile.url?.let { url ->
            GlyphButton(
                glyph = Glyph.OpenInBrowser,
                label = stringResource(R.string.profile_open_in_browser),
                onClick = { actions.onLinkClick(RichLink.Url(url = url)) },
            )
        }
    }
}

/**
 * The glyph that mutes the account of [relationship], bright while the reader mutes it and dark while not;
 * one tap runs [onToggle], with no question asked. Disabled while [isBusy].
 */
@Composable
private fun MuteToggle(
    relationship: Relationship,
    isBusy: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlyphButton(
        glyph = Glyph.Mute,
        label = stringResource(if (relationship.isMuting) R.string.profile_unmute else R.string.profile_mute),
        onClick = onToggle,
        modifier = modifier,
        isActive = relationship.isMuting,
        enabled = !isBusy,
    )
}
