package zone.thewired.droid.shell

import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import zone.thewired.droid.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The largest unread count a badge spells out; above it the badge says there are more. */
internal const val MAX_SHOWN = 99

/** The number [count] of unread items on a tab's icon, read out as such. */
@Composable
internal fun UnreadBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val described = pluralStringResource(R.plurals.tab_unread, count, count)
    Badge(
        modifier = modifier.clearAndSetSemantics { contentDescription = described },
        containerColor = WiredTheme.colors.accent,
        contentColor = WiredTheme.colors.background,
    ) {
        Text(
            text = if (count > MAX_SHOWN) stringResource(R.string.tab_badge_overflow) else count.toString(),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
