package zone.thewired.droid.feature.admin.announcements

import androidx.annotation.StringRes
import zone.thewired.droid.feature.admin.R

/** The sentence that says what the editor found wrong. */
@StringRes
internal fun AnnouncementProblem.messageRes(): Int =
    when (this) {
        AnnouncementProblem.EmptyText -> R.string.admin_announcement_problem_text
        AnnouncementProblem.UnreadableTime -> R.string.admin_announcement_problem_time
        AnnouncementProblem.EndsBeforeStart -> R.string.admin_announcement_problem_order
    }
