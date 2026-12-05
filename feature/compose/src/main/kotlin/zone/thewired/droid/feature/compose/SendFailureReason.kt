package zone.thewired.droid.feature.compose

import androidx.compose.runtime.Composable
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.label

/** The first status with which a server says the request itself was at fault. */
private const val FIRST_REFUSAL_STATUS = 400

/** The last status with which a server says the request itself was at fault. */
private const val LAST_REFUSAL_STATUS = 499

/**
 * Why a send failed, to put after "couldn’t send:". A server that refused the post (a 4xx status) is quoted
 * in its own words, which are untrusted and must only be shown as plain text; any other failure, or a
 * refusal without words, gets its short [label].
 */
@Composable
internal fun SessionError.sendReason(): String {
    val isRefusal = this is SessionError.Server && status in FIRST_REFUSAL_STATUS..LAST_REFUSAL_STATUS
    return if (isRefusal && message.isNotBlank()) message.trim() else label()
}
