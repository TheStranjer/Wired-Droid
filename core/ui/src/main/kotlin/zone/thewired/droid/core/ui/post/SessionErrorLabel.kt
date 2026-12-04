package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.R

/** The string resource naming this error in one or two words. */
@StringRes
internal fun SessionError.labelRes(): Int =
    when (this) {
        is SessionError.Network -> R.string.error_network
        SessionError.Unauthorized -> R.string.error_unauthorized
        SessionError.Forbidden -> R.string.error_forbidden
        SessionError.NotFound -> R.string.error_not_found
        is SessionError.Unsupported -> R.string.error_unsupported
        is SessionError.Server -> R.string.error_server
        is SessionError.RateLimited -> R.string.error_rate_limited
    }

/** A short word for this error, such as `network`, to put after "couldn't load:"; a known rate-limit wait is named. */
@Composable
public fun SessionError.label(): String {
    val wait = (this as? SessionError.RateLimited)?.retryAfterSeconds
    if (wait == null) return stringResource(labelRes())
    val count = wait.coerceIn(minimumValue = 0, maximumValue = Int.MAX_VALUE.toLong()).toInt()
    return pluralStringResource(R.plurals.error_rate_limited_wait, count, count)
}

/** The session error a paging failure carries; any other failure counts as a network problem. */
public fun Throwable.toSessionError(): SessionError =
    (this as? SessionErrorException)?.error ?: SessionError.Network(detail = message.orEmpty())
