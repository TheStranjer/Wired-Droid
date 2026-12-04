package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.time.Instant

/** The glyph in front of a listen. */
private const val LISTEN_GLYPH = "♪"

/** The gap between the listen and its age. */
private val LISTEN_GAP = 4.dp

/**
 * The author's latest [listen], as one line under the author: `♪ artist — title ·` in the monospace label
 * style and the accent colour, then its age against [now]. When the listen has an external link, the line
 * opens it through [onAction] ([PostAction.OpenLink]); otherwise it is plain text.
 */
@Composable
internal fun ListenLine(
    listen: Scrobble,
    now: Instant,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = listen.artist?.let { stringResource(R.string.post_listen, it, listen.title) } ?: listen.title
    val spoken = stringResource(R.string.post_listen_description, label)
    val openLabel = stringResource(R.string.post_listen_open)
    val link = listen.externalLink
    // The minimum size comes after the click, so the clickable node itself is that tall.
    val tap =
        if (link == null) {
            Modifier
        } else {
            val openLink = { onAction(PostAction.OpenLink(RichLink.Url(url = link))) }
            Modifier
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = openLink)
                .minimumInteractiveComponentSize()
        }
    Row(
        modifier = modifier.then(tap).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LISTEN_GAP),
    ) {
        Text(
            text = "$LISTEN_GLYPH $label ·",
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 1f, fill = false),
        )
        RelativeTime(then = listen.createdAt, now = now)
    }
}
