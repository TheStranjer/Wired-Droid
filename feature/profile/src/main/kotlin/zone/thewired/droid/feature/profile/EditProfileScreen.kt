package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.label

/** The space around the form and between its parts. */
private val FORM_SPACING = 12.dp

/** The fewest lines the bio's field shows. */
private const val BIO_MIN_LINES = 4

/**
 * The form that edits the own profile: the display name, the bio and the profile fields, with buttons
 * to add and remove fields and to save, under a header whose back button cancels and which shows the
 * active account's [accountHandle]. It only reports what the person did through [actions];
 * [EditProfileRoute] connects it to the view model.
 */
@Composable
internal fun EditProfileScreen(
    state: EditProfileUiState,
    fields: EditProfileFields,
    actions: EditProfileActions,
    accountHandle: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
    ) {
        // Outside the form's padding: the header brings its own, and the handle needs the width.
        ScreenHeader(
            title = stringResource(R.string.profile_edit),
            onBack = actions.onCancel,
            account = accountHandle,
        )
        EditForm(state = state, fields = fields, actions = actions)
    }
}

/** Everything under the header: the images, the text fields, why saving failed and the save button. */
@Composable
private fun EditForm(
    state: EditProfileUiState,
    fields: EditProfileFields,
    actions: EditProfileActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(start = FORM_SPACING, end = FORM_SPACING, bottom = FORM_SPACING),
        verticalArrangement = Arrangement.spacedBy(FORM_SPACING),
    ) {
        if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        EditProfileImages(state = state, actions = actions)
        EditField(
            state = fields.displayName,
            label = stringResource(R.string.profile_edit_name),
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
        EditField(
            state = fields.note,
            label = stringResource(R.string.profile_edit_bio),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = BIO_MIN_LINES),
            modifier = Modifier.fillMaxWidth(),
        )
        FieldRows(state = state, fields = fields, actions = actions)
        state.error?.let { error ->
            Text(
                text = stringResource(R.string.profile_edit_failed, error.label()),
                color = WiredTheme.colors.error,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        BracketButton(
            label = stringResource(if (state.isSaving) R.string.profile_edit_saving else R.string.profile_edit_save),
            onClick = actions.onSave,
            enabled = !state.isSaving && !state.isLoading,
        )
    }
}

/** The heading, one row of label and content per profile field, and the button that adds a row. */
@Composable
private fun FieldRows(
    state: EditProfileUiState,
    fields: EditProfileFields,
    actions: EditProfileActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(FORM_SPACING)) {
        PromptHeader(title = stringResource(R.string.profile_edit_fields))
        fields.rows.forEachIndexed { index, row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(FORM_SPACING),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditField(
                    state = row.name,
                    label = stringResource(R.string.profile_edit_field_name),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.weight(1f),
                )
                EditField(
                    state = row.value,
                    label = stringResource(R.string.profile_edit_field_value),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.weight(1f),
                    capitalization = KeyboardCapitalization.None,
                )
                BracketButton(
                    label = stringResource(R.string.profile_edit_field_remove),
                    onClick = { actions.onRemoveField(index) },
                )
            }
        }
        BracketButton(
            label = stringResource(R.string.profile_edit_field_add),
            onClick = actions.onAddField,
            enabled = state.hasRoomForField,
        )
    }
}

/**
 * A text field in the Wired colours that edits [state] and is named [label]; the keyboard capitalises as
 * [capitalization] says.
 */
@Composable
private fun EditField(
    state: TextFieldState,
    label: String,
    lineLimits: TextFieldLineLimits,
    modifier: Modifier = Modifier,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        label = { Text(text = label) },
        lineLimits = lineLimits,
        keyboardOptions = KeyboardOptions(capitalization = capitalization),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = WiredTheme.colors.foreground,
                unfocusedTextColor = WiredTheme.colors.foreground,
                focusedBorderColor = WiredTheme.colors.borderFocus,
                unfocusedBorderColor = WiredTheme.colors.borderIdle,
                errorBorderColor = WiredTheme.colors.error,
                focusedLabelColor = WiredTheme.colors.accent,
                unfocusedLabelColor = WiredTheme.colors.dim,
                errorLabelColor = WiredTheme.colors.error,
                cursorColor = WiredTheme.colors.accent,
            ),
    )
}
