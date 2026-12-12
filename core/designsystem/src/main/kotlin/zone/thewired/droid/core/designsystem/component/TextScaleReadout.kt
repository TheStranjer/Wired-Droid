package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.math.roundToInt

/** The room between the readout and the top of the screen. */
private val READOUT_MARGIN = 16.dp

/** The width of the readout's border. */
private val READOUT_BORDER = 1.dp

/** The room inside the readout's border. */
private val READOUT_PADDING = 8.dp

/** How many percent make a multiplier of one. */
private const val PERCENT_PER_UNIT = 100f

/**
 * The text size [scale] as a percent, `text 120%`, in a bordered box; shown at the top while a pinch changes
 * it. Screen readers hear each new value as it changes.
 */
@Composable
internal fun TextScaleReadout(
    scale: Float,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(R.string.text_scale_readout, (scale * PERCENT_PER_UNIT).roundToInt()),
        modifier =
            modifier
                .safeDrawingPadding()
                .padding(READOUT_MARGIN)
                .background(WiredTheme.colors.barBackground)
                .border(width = READOUT_BORDER, color = WiredTheme.colors.borderFocus)
                .padding(READOUT_PADDING)
                .semantics { liveRegion = LiveRegionMode.Polite },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelLarge,
    )
}
