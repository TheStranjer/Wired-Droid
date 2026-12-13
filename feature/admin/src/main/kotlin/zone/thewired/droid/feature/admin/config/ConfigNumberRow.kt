package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.feature.admin.R

/**
 * A setting that is a number, whole unless [isDecimal]. Only text that reads as such a number is reported; other
 * text is marked as a mistake.
 */
@Composable
internal fun ConfigNumberRow(
    model: ConfigRowModel,
    isDecimal: Boolean,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.numberTextOrNull(isDecimal),
        modifier = modifier,
        onReset = onReset,
    ) { text ->
        ConfigNumberField(
            text = text,
            isDecimal = isDecimal,
            isEnabled = model.isEnabled,
            onChange = onChange,
            name = model.label,
        )
    }
}

/**
 * The field of a number, over the value spelled as [text]. It keeps what was typed while that still means the
 * value, so `1.` is not rewritten to `1.0` halfway through typing `1.5`. It shows [label] when it has one; else
 * screen readers call it [name] while it is empty.
 */
@Composable
internal fun ConfigNumberField(
    text: String,
    isDecimal: Boolean,
    isEnabled: Boolean,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    name: String? = null,
    label: String? = null,
) {
    var draft by rememberSaveable { mutableStateOf(text) }
    SideEffect(key1 = text) {
        val typed = draft.toNumberValue(isDecimal)
        if (typed == null || typed != text.toNumberValue(isDecimal)) draft = text
    }
    val isInvalid = draft != text && draft.toNumberValue(isDecimal) == null
    val complaint: (@Composable () -> Unit)? =
        if (isInvalid) {
            { Text(text = stringResource(R.string.admin_config_not_a_number)) }
        } else {
            null
        }
    val title: (@Composable () -> Unit)? = label?.let { shown -> { Text(text = shown) } }
    val named = if (name == null) Modifier else Modifier.namedWhenEmpty(name = name, text = draft)
    OutlinedTextField(
        value = draft,
        onValueChange = { next ->
            draft = next
            next.toNumberValue(isDecimal)?.let(onChange)
        },
        modifier = modifier.fillMaxWidth().then(named),
        enabled = isEnabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = title,
        supportingText = complaint,
        isError = isInvalid,
        keyboardOptions =
            KeyboardOptions(keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number),
        singleLine = true,
    )
}

/** This value as the text of a number field: empty for no value, null for a shape that is not such a number. */
private fun ConfigValue.numberTextOrNull(isDecimal: Boolean): String? {
    if (this == ConfigValue.Empty) return ""
    val number: Number? = if (isDecimal) decimalOrNull() else wholeOrNull()
    return number?.toString()
}

/** The number this text spells as a config value, or null when it spells none. */
private fun String.toNumberValue(isDecimal: Boolean): ConfigValue? =
    if (isDecimal) {
        toDoubleOrNull()?.takeIf { it.isFinite() }?.let(ConfigValue::Decimal)
    } else {
        toLongOrNull()?.let(ConfigValue::Whole)
    }
