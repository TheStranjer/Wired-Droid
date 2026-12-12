package zone.thewired.droid.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.datastore.TextScale
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * The app's own text size: `[smaller] 100% [larger] [reset]`, stepping [percent] by [TextScale.STEP_PERCENT]
 * within its range, with a sample line of body text and a hint that a two-finger pinch anywhere does the same.
 * Each choice goes to [onSetTextScale] as a percent. The buttons wrap when large text leaves them no room.
 */
@Composable
internal fun TextSizeSection(
    percent: Int,
    onSetTextScale: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PromptHeader(title = stringResource(R.string.settings_text_size))
        FlowRow {
            BracketButton(
                label = stringResource(R.string.settings_text_smaller),
                onClick = { onSetTextScale(percent - TextScale.STEP_PERCENT) },
                enabled = percent > TextScale.MIN_PERCENT,
            )
            Text(
                text = stringResource(R.string.settings_text_percent, percent),
                modifier = Modifier.align(Alignment.CenterVertically),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.labelLarge,
            )
            BracketButton(
                label = stringResource(R.string.settings_text_larger),
                onClick = { onSetTextScale(percent + TextScale.STEP_PERCENT) },
                enabled = percent < TextScale.MAX_PERCENT,
            )
            BracketButton(
                label = stringResource(R.string.settings_text_reset),
                onClick = { onSetTextScale(TextScale.DEFAULT_PERCENT) },
                enabled = percent != TextScale.DEFAULT_PERCENT,
            )
        }
        Text(
            text = stringResource(R.string.settings_theme_sample),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.settings_text_pinch_hint),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
