package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.feature.admin.R

/** The least lines a long text shows. */
private const val LONG_TEXT_MIN_LINES = 3

/** The most lines a long text shows before it scrolls. */
private const val LONG_TEXT_MAX_LINES = 8

/**
 * A setting that is text. [kind] is `Text` (one line), `LongText` (several) or `Secret` (one line, masked until
 * shown).
 */
@Composable
internal fun ConfigTextRow(
    model: ConfigRowModel,
    kind: ConfigKind,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.textOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { text ->
        if (kind == ConfigKind.Secret) {
            SecretField(model = model, onChange = onChange, text = text)
        } else {
            PlainField(model = model, onChange = onChange, text = text, isLong = kind == ConfigKind.LongText)
        }
    }
}

/** The field of a text that is no secret, several lines tall when [isLong]. */
@Composable
private fun PlainField(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    text: String,
    isLong: Boolean,
) {
    OutlinedTextField(
        value = text,
        onValueChange = { onChange(ConfigValue.Text(it)) },
        modifier = Modifier.fillMaxWidth().namedWhenEmpty(name = model.label, text = text),
        enabled = model.isEnabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = !isLong,
        minLines = if (isLong) LONG_TEXT_MIN_LINES else 1,
        maxLines = if (isLong) LONG_TEXT_MAX_LINES else 1,
    )
}

/** The field of a password or a key, masked until its button shows it. */
@Composable
private fun SecretField(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    text: String,
) {
    var isShown by rememberSaveable { mutableStateOf(false) }
    // Not saveable, so that the secret never goes into the saved instance state.
    val state = remember { TextFieldState(initialText = text) }
    SideEffect(key1 = text) {
        if (!state.text.contentEquals(text)) state.setTextAndPlaceCursorAtEnd(text)
    }
    OutlinedSecureTextField(
        state = state,
        modifier = Modifier.fillMaxWidth().namedWhenEmpty(name = model.label, text = text),
        enabled = model.isEnabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        trailingIcon = {
            BracketButton(
                label = stringResource(if (isShown) R.string.admin_config_hide else R.string.admin_config_show),
                onClick = { isShown = !isShown },
            )
        },
        inputTransformation = reportingTo(onChange),
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
    )
}

/** Reports to [onChange] each edit the user makes to a field's text; text set by the app is not reported. */
private fun reportingTo(onChange: (ConfigValue) -> Unit): InputTransformation =
    InputTransformation {
        val typed = asCharSequence()
        if (!typed.contentEquals(originalText)) onChange(ConfigValue.Text(typed.toString()))
    }
