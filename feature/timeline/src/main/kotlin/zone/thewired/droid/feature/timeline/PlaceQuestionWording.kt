package zone.thewired.droid.feature.timeline

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.model.Post
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/** The words of the question whether to go to a home place read on another device (decision 19). */
public data class PlaceQuestionWording(
    /** What happened. */
    val title: String,
    /** What is asked, naming where "there" is. */
    val text: String,
    /** The answer that goes there. */
    val go: String,
    /** The answer that stays. */
    val stay: String,
)

/**
 * The words of the question about the place at [post], or about a newer post when that could not be fetched.
 * [clock] says which day is today.
 */
@Composable
@ReadOnlyComposable
public fun placeQuestionWording(
    post: Post?,
    clock: Clock,
): PlaceQuestionWording =
    PlaceQuestionWording(
        title = stringResource(R.string.timeline_place_question_title),
        text = destinationQuestion(post = post, clock = clock),
        go = stringResource(R.string.timeline_place_question_go),
        stay = stringResource(R.string.timeline_place_question_stay),
    )

/** The question naming [post] by its author and time; the time alone for a post of today, else with its date. */
@Composable
@ReadOnlyComposable
private fun destinationQuestion(
    post: Post?,
    clock: Clock,
): String {
    if (post == null) return stringResource(R.string.timeline_place_question_unknown)
    val zone = ZoneId.systemDefault()
    val day = if (post.createdAt.dayIn(zone) == clock.now().dayIn(zone)) 0 else DateUtils.FORMAT_SHOW_DATE
    val time =
        DateUtils.formatDateTime(
            LocalContext.current,
            post.createdAt.toEpochMilliseconds(),
            DateUtils.FORMAT_SHOW_TIME or day,
        )
    return stringResource(R.string.timeline_place_question_post, post.author.handle.toString(), time)
}

/** The calendar day this moment falls on in [zone]. */
private fun Instant.dayIn(zone: ZoneId): LocalDate = toJavaInstant().atZone(zone).toLocalDate()
