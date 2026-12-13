package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** How each kind is edited. */
private typealias ConfigEditor =
    @Composable (
        model: ConfigRowModel,
        labels: PairLabels,
        onChange: (ConfigValue) -> Unit,
        onReset: (() -> Unit)?,
    ) -> Unit

/** Gives [content] the type of an editor, so that its lambda is read as a composable one. */
private fun editor(content: ConfigEditor): ConfigEditor = content

/** The editor of each kind. */
private val EDITORS: Map<ConfigKind, ConfigEditor> =
    mapOf(
        ConfigKind.Flag to
            editor { m, _, change, reset -> ConfigFlagRow(model = m, onChange = change, onReset = reset) },
        ConfigKind.Whole to
            editor { m, _, change, reset ->
                ConfigNumberRow(model = m, isDecimal = false, onChange = change, onReset = reset)
            },
        ConfigKind.Decimal to
            editor { m, _, change, reset ->
                ConfigNumberRow(model = m, isDecimal = true, onChange = change, onReset = reset)
            },
        ConfigKind.Text to
            editor { m, _, change, reset ->
                ConfigTextRow(model = m, kind = ConfigKind.Text, onChange = change, onReset = reset)
            },
        ConfigKind.LongText to
            editor { m, _, change, reset ->
                ConfigTextRow(model = m, kind = ConfigKind.LongText, onChange = change, onReset = reset)
            },
        ConfigKind.Secret to
            editor { m, _, change, reset ->
                ConfigTextRow(model = m, kind = ConfigKind.Secret, onChange = change, onReset = reset)
            },
        ConfigKind.Choice to
            editor { m, _, change, reset -> ConfigChoiceRow(model = m, onChange = change, onReset = reset) },
        ConfigKind.Choices to
            editor { m, _, change, reset -> ConfigChoicesRow(model = m, onChange = change, onReset = reset) },
        ConfigKind.TextList to
            editor { m, _, change, reset -> ConfigListRow(model = m, onChange = change, onReset = reset) },
        ConfigKind.TextPair to
            editor { m, labels, change, reset ->
                ConfigPairRow(model = m, labels = labels, onChange = change, onReset = reset)
            },
        ConfigKind.PairList to
            editor { m, labels, change, reset ->
                ConfigPairListRow(model = m, labels = labels, onChange = change, onReset = reset)
            },
        ConfigKind.Rate to
            editor { m, _, change, reset -> ConfigRateRow(model = m, onChange = change, onReset = reset) },
        ConfigKind.TextMap to
            editor { m, _, change, reset -> ConfigMapRow(model = m, onChange = change, onReset = reset) },
    )

/** The row that edits a value of [kind]. */
@Composable
internal fun ConfigFieldRow(
    kind: ConfigKind,
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    labels: PairLabels = PairLabels.NameValue,
    onReset: (() -> Unit)? = null,
) {
    Box(modifier = modifier) {
        EDITORS.getValue(kind)(model, labels, onChange, onReset)
    }
}
