package zone.thewired.droid.core.ui.post

import android.content.res.Resources
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.ui.R

/** The mark before a post's reason line, a prompt like the timeline headings'. */
private const val REASON_GLYPH = ">"

/** How many reasons the line names; the rest stay unsaid so it fits on one line. */
private const val SHOWN_REASONS = 2

/**
 * The line above a post of the Connected timeline that says why the server picked it: the first two of [reasons],
 * joined by a dot, after a `>`. Nothing when [reasons] is empty.
 */
@Composable
internal fun ConnectedReasonLine(
    reasons: ConnectedReasons,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val labels = reasons.items.take(SHOWN_REASONS).map { it.label(resources) }
    val first = labels.firstOrNull() ?: return
    val text = labels.getOrNull(1)?.let { second -> stringResource(R.string.post_reason_pair, first, second) } ?: first
    Text(
        text = "$REASON_GLYPH $text",
        modifier = modifier,
        color = WiredTheme.colors.dim,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium,
    )
}

/**
 * What this reason says on the reason line, read from [resources]. Not composable, because Compose gives a
 * composing `when` an unreachable line no test can run.
 */
private fun ConnectedReason.label(resources: Resources): String =
    when (this) {
        ConnectedReason.Followed -> {
            resources.getString(R.string.post_reason_followed)
        }

        ConnectedReason.Affinity -> {
            resources.getString(R.string.post_reason_affinity)
        }

        is ConnectedReason.SocialProof -> {
            resources.getQuantityString(R.plurals.post_reason_social_proof, count, count)
        }

        is ConnectedReason.Tag -> {
            resources.getString(R.string.post_reason_tag, name)
        }

        ConnectedReason.Exploration -> {
            resources.getString(R.string.post_reason_exploration)
        }

        ConnectedReason.NewAuthor -> {
            resources.getString(R.string.post_reason_new_author)
        }

        ConnectedReason.Similar -> {
            resources.getString(R.string.post_reason_similar)
        }

        is ConnectedReason.Trending -> {
            resources.trendingLabel(domain)
        }
    }

/** "trending here" for the reader's own server ([domain] null), else "trending on" the server [domain]. */
private fun Resources.trendingLabel(domain: String?): String =
    domain?.let { getString(R.string.post_reason_trending_on, it) }
        ?: getString(R.string.post_reason_trending_here)
