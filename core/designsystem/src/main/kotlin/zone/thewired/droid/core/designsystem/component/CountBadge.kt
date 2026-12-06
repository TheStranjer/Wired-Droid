package zone.thewired.droid.core.designsystem.component

import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The largest count a badge spells out; above it the badge shows this number and a plus. */
private const val MAX_SHOWN = 999

/**
 * A small accent-coloured badge showing [count], up to 999 and then `999+`. It is decoration: it has no
 * semantics of its own, so the button or glyph that carries it must speak the number.
 */
@Composable
public fun CountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val shown = if (count > MAX_SHOWN) stringResource(R.string.count_badge_overflow, MAX_SHOWN) else count.toString()
    Badge(
        modifier = modifier.clearAndSetSemantics { },
        containerColor = WiredTheme.colors.accent,
        contentColor = WiredTheme.colors.background,
    ) {
        Text(text = shown, style = MaterialTheme.typography.labelSmall)
    }
}
