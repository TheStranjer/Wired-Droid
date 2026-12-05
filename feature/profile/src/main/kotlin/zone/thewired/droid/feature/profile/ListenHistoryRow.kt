package zone.thewired.droid.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Scrobble
import kotlin.time.Instant

/** The glyph in front of each listen. */
private const val LISTEN_GLYPH = "♪"

/** How many milliseconds make a second. */
private const val MILLIS_PER_SECOND = 1_000L

/** How many seconds make a minute. */
private const val SECONDS_PER_MINUTE = 60L

/** How many seconds make an hour. */
private const val SECONDS_PER_HOUR = 3_600L

/** The smallest height of a row, so that it is easy to touch. */
private val ROW_MIN_HEIGHT = 48.dp

/** The room at the sides of a row. */
private val ROW_HORIZONTAL_PADDING = 16.dp

/** The room above and below a row. */
private val ROW_VERTICAL_PADDING = 8.dp

/**
 * One listen: `♪ title`, then `artist · from album · 3:34 · via app`, the age at the end; tappable with a link.
 * The app is named only while [isSourceShown].
 */
@Composable
internal fun ListenHistoryRow(
    listen: Scrobble,
    now: Instant,
    onOpenLink: (String) -> Unit,
    isSourceShown: Boolean,
    modifier: Modifier = Modifier,
) {
    val link = listen.externalLink
    val click =
        if (link == null) {
            Modifier
        } else {
            Modifier.clickable(onClickLabel = stringResource(R.string.profile_listen_open), role = Role.Button) {
                onOpenLink(link)
            }
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = ROW_MIN_HEIGHT)
                .then(click)
                .padding(horizontal = ROW_HORIZONTAL_PADDING, vertical = ROW_VERTICAL_PADDING),
    ) {
        ListenDescription(listen = listen, isSourceShown = isSourceShown, modifier = Modifier.weight(1f))
        RelativeTime(then = listen.createdAt, now = now)
    }
}

/** What played: the title above the artist, album, length and, if [isSourceShown], the app, as far as known. */
@Composable
private fun ListenDescription(
    listen: Scrobble,
    isSourceShown: Boolean,
    modifier: Modifier = Modifier,
) {
    val details =
        listOfNotNull(
            listen.artist,
            listen.album?.let { stringResource(R.string.listen_history_album, it) },
            listen.lengthMillis?.let(::formatLength),
            listen.source?.takeIf { isSourceShown }?.let { stringResource(R.string.listen_history_source, it) },
        ).joinToString(separator = " · ")
    Column(modifier = modifier) {
        Text(
            text = "$LISTEN_GLYPH ${listen.title}",
            style = MaterialTheme.typography.bodyLarge,
            color = if (listen.externalLink == null) WiredTheme.colors.foreground else WiredTheme.colors.accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (details.isNotEmpty()) {
            Text(
                text = details,
                style = MaterialTheme.typography.labelMedium,
                color = WiredTheme.colors.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A length of [millis] milliseconds as `m:ss`, or as `h:mm:ss` from one hour; a started second is dropped. */
internal fun formatLength(millis: Long): String {
    val total = millis / MILLIS_PER_SECOND
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = twoDigits(total % SECONDS_PER_MINUTE)
    return if (total < SECONDS_PER_HOUR) "$minutes:$seconds" else "$hours:${twoDigits(minutes)}:$seconds"
}

/** [value] with a leading zero when it has one digit; the same in every locale. */
private fun twoDigits(value: Long): String = value.toString().padStart(length = 2, padChar = '0')
