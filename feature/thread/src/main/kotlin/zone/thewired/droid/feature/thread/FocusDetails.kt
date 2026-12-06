package zone.thewired.droid.feature.thread

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.StatusGlyph
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.time.Instant

/** The space beside the details, matching the post card. */
private val DETAILS_PADDING = 12.dp

/** The space between the lines of the details. */
private val LINE_GAP = 4.dp

/** The test tag of the line that says when the post was written. */
internal const val DATE_TAG: String = "focus_date"

/** The test tag of the line that says when the post was edited. */
internal const val EDITED_TAG: String = "focus_edited"

/**
 * What the post-card does not show about [post]: the full date and time it was written (and edited) as
 * text, then one row of glyphs. The first is the post's visibility, dark green with its name spoken. The
 * reply count is a glyph that is not a button. The boost, quote (only when the server counts them) and
 * favourite counts are buttons that call [onAction] with [PostAction.OpenEngagement]. A count of one or
 * more is a bright glyph with a number badge; zero is a dark glyph with none.
 */
@Composable
internal fun FocusDetails(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = DETAILS_PADDING),
        verticalArrangement = Arrangement.spacedBy(LINE_GAP),
    ) {
        DetailText(text = formatMoment(post.createdAt), modifier = Modifier.testTag(DATE_TAG))
        post.editedAt?.let { editedAt ->
            DetailText(
                text = stringResource(R.string.thread_edited_at, formatMoment(editedAt)),
                modifier = Modifier.testTag(EDITED_TAG),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusGlyph(glyph = post.visibility.glyph(), label = stringResource(post.visibility.labelRes()))
            val replies = post.repliesCount
            StatusGlyph(
                glyph = Glyph.Reply,
                label = pluralStringResource(id = R.plurals.thread_replies, count = replies, replies),
                count = replies,
                isLit = replies > 0,
            )
            EngagementButton(
                glyph = Glyph.Boost,
                plural = R.plurals.thread_boosts,
                kind = EngagementKind.Boosts,
                count = post.boostsCount,
                onAction = onAction,
            )
            post.quotesCount?.let { quotes ->
                EngagementButton(
                    glyph = Glyph.Quote,
                    plural = R.plurals.thread_quotes,
                    kind = EngagementKind.Quotes,
                    count = quotes,
                    onAction = onAction,
                )
            }
            EngagementButton(
                glyph = Glyph.Favourite,
                plural = R.plurals.thread_favourites,
                kind = EngagementKind.Favourites,
                count = post.favouritesCount,
                onAction = onAction,
            )
        }
    }
}

/**
 * A badged glyph button for [count] of the [kind] of engagement, named by the plural resource [plural]
 * (such as "3 boosts"); it is bright when [count] is above zero, and opens the list of who engaged.
 */
@Composable
private fun EngagementButton(
    glyph: Glyph,
    plural: Int,
    kind: EngagementKind,
    count: Int,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlyphButton(
        glyph = glyph,
        label = pluralStringResource(id = plural, count = count, count),
        onClick = { onAction(PostAction.OpenEngagement(kind = kind)) },
        modifier = modifier,
        count = count,
        isActive = count > 0,
        isCountBadged = true,
    )
}

/** One line of the details, in the dim label style. */
@Composable
private fun DetailText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** [moment] as a date and time with the year, in the device's locale and time zone. */
@Composable
@ReadOnlyComposable
private fun formatMoment(moment: Instant): String {
    val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_YEAR
    return DateUtils.formatDateTime(LocalContext.current, moment.toEpochMilliseconds(), flags)
}

/** The string that says who may see a post with this visibility. */
private fun Visibility.labelRes(): Int =
    when (this) {
        Visibility.Public -> R.string.thread_visibility_public
        Visibility.Unlisted -> R.string.thread_visibility_unlisted
        Visibility.FollowersOnly -> R.string.thread_visibility_followers
        Visibility.Direct -> R.string.thread_visibility_direct
        Visibility.LocalOnly -> R.string.thread_visibility_local
    }
