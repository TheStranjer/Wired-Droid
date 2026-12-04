package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space around the form's content. */
private val SCREEN_PADDING = 12.dp

/**
 * The scrobble form: a heading with a close button, the link to look up and how the lookup went, the title,
 * artist, album and length of the track, and a bottom row with the visibility and the post button. Failures
 * show through [snackbar].
 */
@Composable
internal fun ScrobbleScreen(
    state: ScrobbleUiState,
    actions: ScrobbleActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .imePadding(),
    ) {
        ScrobbleTopRow(onClose = actions.onClose)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_PADDING),
            verticalArrangement = Arrangement.spacedBy(SCREEN_PADDING),
        ) {
            if (!state.isSupported) {
                Text(
                    text = stringResource(R.string.scrobble_unsupported),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Column {
                LinkRow(lookup = state.lookup, actions = actions)
                LookupLine(lookup = state.lookup)
            }
            TrackFields(state = state, fields = actions.fields)
        }
        SnackbarHost(hostState = snackbar)
        ScrobbleBottomRow(state = state, actions = actions)
    }
}

/** The heading and the button that closes the form. */
@Composable
private fun ScrobbleTopRow(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PromptHeader(
            title = stringResource(R.string.scrobble_header),
            modifier = Modifier.weight(1f),
        )
        GlyphButton(glyph = Glyph.Close, label = stringResource(R.string.scrobble_close), onClick = onClose)
    }
}

/** The link field and the button that looks it up, which waits while a [lookup] is running. */
@Composable
private fun LinkRow(
    lookup: LookupState,
    actions: ScrobbleActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            state = actions.fields.link,
            modifier = Modifier.weight(1f),
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text(stringResource(R.string.scrobble_link)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            onKeyboardAction = { actions.onLookUp() },
        )
        BracketButton(
            label = stringResource(R.string.scrobble_look_up),
            onClick = actions.onLookUp,
            enabled = lookup != LookupState.Looking,
        )
    }
}

/** What became of the [lookup]; the line is always there, so screen readers announce what appears in it. */
@Composable
private fun LookupLine(
    lookup: LookupState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        lookup.message()?.let { message ->
            Text(
                text = stringResource(message),
                color = if (lookup == LookupState.Failed) WiredTheme.colors.error else WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (lookup == LookupState.Looking) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The string that says where this lookup stands, or null when nothing was looked up. */
private fun LookupState.message(): Int? =
    when (this) {
        LookupState.Idle -> null
        LookupState.Looking -> R.string.scrobble_looking
        is LookupState.Filled -> R.string.scrobble_filled
        LookupState.Unknown -> R.string.scrobble_unknown
        LookupState.Failed -> R.string.scrobble_lookup_failed
    }

/** The title, artist, album and length of the track, with a note on a guessed artist or an unreadable length. */
@Composable
private fun TrackFields(
    state: ScrobbleUiState,
    fields: ScrobbleFields,
    modifier: Modifier = Modifier,
) {
    val isArtistGuessed = (state.lookup as? LookupState.Filled)?.isArtistGuessed == true
    val isLengthReadable = isValidLength(state.lengthText)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SCREEN_PADDING)) {
        WordsField(state = fields.title, label = stringResource(R.string.scrobble_title))
        WordsField(
            state = fields.artist,
            label = stringResource(R.string.scrobble_artist),
            isGuessed = isArtistGuessed,
        )
        WordsField(state = fields.album, label = stringResource(R.string.scrobble_album))
        OutlinedTextField(
            state = fields.length,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text(stringResource(R.string.scrobble_length)) },
            supportingText =
                fieldNote(!isLengthReadable, R.string.scrobble_length_invalid, WiredTheme.colors.error),
            isError = !isLengthReadable,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        )
    }
}

/**
 * A one-line field named [label] that edits [state] and capitalises words. When its value [isGuessed], a note
 * under it asks the reader to check it; only the artist is ever guessed.
 */
@Composable
private fun WordsField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    isGuessed: Boolean = false,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(label) },
        supportingText = fieldNote(isGuessed, R.string.scrobble_artist_guessed, WiredTheme.colors.accent),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
}

/** The supporting text of a field: the string [message] in [color] when [isShown], else nothing. */
private fun fieldNote(
    isShown: Boolean,
    message: Int,
    color: Color,
): (@Composable () -> Unit)? =
    if (isShown) {
        { Text(text = stringResource(message), color = color) }
    } else {
        null
    }

/** The visibility picker and the button that posts the listen. */
@Composable
private fun ScrobbleBottomRow(
    state: ScrobbleUiState,
    actions: ScrobbleActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScrobbleVisibilityPicker(visibility = state.visibility, onSelect = actions.onSelectVisibility)
        Spacer(modifier = Modifier.weight(1f))
        GlyphButton(
            glyph = Glyph.Send,
            label = stringResource(if (state.isSending) R.string.scrobble_posting else R.string.scrobble_post),
            onClick = actions.onSend,
            enabled = state.canSend(),
        )
    }
}
