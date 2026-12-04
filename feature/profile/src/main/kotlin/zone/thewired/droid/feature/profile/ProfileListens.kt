package zone.thewired.droid.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.ui.richtext.RichLink

/** The glyph in front of each listen. */
private const val LISTEN_GLYPH = "♪"

/**
 * The account's latest [listens] under a small heading, with a button below them that opens every listen
 * through [onOpenAll]; a listen with a link opens it through [onLinkClick].
 */
@Composable
internal fun ProfileListens(
    listens: RecentListens,
    onLinkClick: (RichLink) -> Unit,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.profile_listens),
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.semantics { heading() },
        )
        listens.items.forEach { listen -> ListenLine(listen = listen, onLinkClick = onLinkClick) }
        BracketButton(label = stringResource(R.string.profile_listens_all), onClick = onOpenAll)
    }
}

/** One listen, `♪ title by artist`; tappable when it has a link. */
@Composable
private fun ListenLine(
    listen: Scrobble,
    onLinkClick: (RichLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artist = listen.artist
    val label = if (artist == null) listen.title else stringResource(R.string.profile_listen_by, listen.title, artist)
    val link = listen.externalLink
    val clickable =
        if (link == null) {
            Modifier
        } else {
            Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClickLabel = stringResource(R.string.profile_listen_open)) {
                    onLinkClick(RichLink.Url(url = link))
                }
        }
    Text(
        text = "$LISTEN_GLYPH $label",
        modifier = modifier.then(clickable),
        color = if (link == null) WiredTheme.colors.foreground else WiredTheme.colors.accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
    )
}
