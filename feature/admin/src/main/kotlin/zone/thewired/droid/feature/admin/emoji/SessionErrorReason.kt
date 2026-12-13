package zone.thewired.droid.feature.admin.emoji

import androidx.compose.runtime.Composable
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.label

/** What to say about this error: the server's own words when it gave some, else the error's short name. */
@Composable
internal fun SessionError.reason(): String {
    val words = (this as? SessionError.Server)?.message.orEmpty()
    return words.ifBlank { label() }
}
