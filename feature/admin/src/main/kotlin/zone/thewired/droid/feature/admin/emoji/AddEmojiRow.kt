package zone.thewired.droid.feature.admin.emoji

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The space at the sides of the section. */
private val ADD_SIDE_PADDING = 16.dp

/**
 * Adds an emoji: the field for its shortcode, [newShortcode], and a button that opens the system picker for its
 * image. The button waits for a valid shortcode and while [isBusy]. [onPick] gets the picked image's URI.
 */
@Composable
internal fun AddEmojiRow(
    newShortcode: TextFieldState,
    isBusy: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let { onPick(it.toString()) } }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = ADD_SIDE_PADDING)) {
        PromptHeader(title = stringResource(R.string.admin_emoji_add))
        OutlinedTextField(
            state = newShortcode,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.admin_emoji_shortcode)) },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        Text(
            text = stringResource(R.string.admin_emoji_shortcode_hint),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        BracketButton(
            label = stringResource(R.string.admin_emoji_pick),
            onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            enabled = !isBusy && isValidShortcode(newShortcode.text.toString().trim()),
        )
    }
}
