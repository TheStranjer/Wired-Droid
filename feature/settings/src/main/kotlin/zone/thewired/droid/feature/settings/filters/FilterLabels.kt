package zone.thewired.droid.feature.settings.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.feature.settings.R

/** The name of this place a filter applies in. */
@Composable
@ReadOnlyComposable
internal fun FilterContext.label(): String =
    stringResource(
        when (this) {
            FilterContext.Home -> R.string.filter_context_home
            FilterContext.Notifications -> R.string.filter_context_notifications
            FilterContext.Public -> R.string.filter_context_public
            FilterContext.Thread -> R.string.filter_context_thread
            FilterContext.Account -> R.string.filter_context_account
        },
    )

/** The name of what a filter does to a matching post. */
@Composable
@ReadOnlyComposable
internal fun FilterAction.label(): String =
    stringResource(
        when (this) {
            FilterAction.Warn -> R.string.filter_action_warn
            FilterAction.Hide -> R.string.filter_action_hide
        },
    )

/** The name of this choice of how long a filter applies. */
@Composable
@ReadOnlyComposable
internal fun FilterExpiry.label(): String =
    stringResource(
        when (this) {
            FilterExpiry.Never -> R.string.filter_expiry_never
            FilterExpiry.HalfHour -> R.string.filter_expiry_half_hour
            FilterExpiry.Hour -> R.string.filter_expiry_hour
            FilterExpiry.SixHours -> R.string.filter_expiry_six_hours
            FilterExpiry.Day -> R.string.filter_expiry_day
            FilterExpiry.Week -> R.string.filter_expiry_week
            FilterExpiry.Kept -> R.string.filter_expiry_kept
        },
    )

/** What to tell the reader about this reason the filter cannot be saved. */
@Composable
@ReadOnlyComposable
internal fun FilterProblem.label(): String =
    stringResource(
        when (this) {
            FilterProblem.NoTitle -> R.string.filter_problem_title
            FilterProblem.NoKeyword -> R.string.filter_problem_keyword
            FilterProblem.NoContext -> R.string.filter_problem_context
        },
    )
