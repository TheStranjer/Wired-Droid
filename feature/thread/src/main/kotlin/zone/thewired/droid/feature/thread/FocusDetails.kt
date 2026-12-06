package zone.thewired.droid.feature.thread

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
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
 * What the post card does not show about [post]: the full date and time it was written, and when it was
 * edited, as dim text. The card's own action row carries the visibility and the engagement counts.
 */
@Composable
internal fun FocusDetails(
    post: Post,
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
    }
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
