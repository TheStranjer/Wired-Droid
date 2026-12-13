package zone.thewired.droid.feature.admin.emoji

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.feature.admin.R

/** The space at the sides of a section. */
private val SECTION_SIDE_PADDING = 16.dp

/** The packs already on the server's disk: a button that registers them; it waits while [isBusy]. */
@Composable
internal fun DiskSection(
    isBusy: Boolean,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_PADDING)) {
        PromptHeader(title = stringResource(R.string.admin_emoji_disk_section))
        BracketButton(
            label = stringResource(R.string.admin_emoji_import),
            onClick = onImport,
            enabled = !isBusy,
        )
    }
}

/**
 * A pack from a zip file: the field for its name, [archiveName], and a button that opens the system picker. The
 * button waits for a name and while [isBusy]. [onPick] gets the picked zip's URI.
 */
@Composable
internal fun ZipSection(
    archiveName: TextFieldState,
    isBusy: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picker = rememberLauncherForActivityResult(OpenDocument()) { uri -> uri?.let { onPick(it.toString()) } }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_PADDING)) {
        PromptHeader(title = stringResource(R.string.admin_emoji_zip_section))
        OutlinedTextField(
            state = archiveName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.admin_emoji_pack_name)) },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        BracketButton(
            label = stringResource(R.string.admin_emoji_pick_zip),
            onClick = { picker.launch(arrayOf("application/zip")) },
            enabled = !isBusy && archiveName.text.isNotBlank(),
        )
    }
}

/** Another server's packs: the field for the server, [serverField], and a button that lists what it shares. */
@Composable
internal fun ServerSection(
    serverField: TextFieldState,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_PADDING)) {
        PromptHeader(title = stringResource(R.string.admin_emoji_remote_section))
        OutlinedTextField(
            state = serverField,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.admin_emoji_remote_server)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            onKeyboardAction = { onBrowse() },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        BracketButton(label = stringResource(R.string.admin_emoji_browse), onClick = onBrowse)
    }
}
