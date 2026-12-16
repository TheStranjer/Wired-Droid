package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.EmojiApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [EmojiApi] whose answers a test sets and whose calls it can read back. */
public class FakeEmojiApi : EmojiApi {
    /** Every call so far, e.g. `customEmojis`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [customEmojis]. */
    public var customEmojis: suspend () -> Outcome<List<CustomEmoji>> = { UNSUPPORTED }

    /** The answer to [remoteEmojis], given the cursor asked for. */
    public var remoteEmojis: suspend (Cursor?) -> Outcome<Page<CustomEmoji>> = { UNSUPPORTED }

    override suspend fun customEmojis(): Outcome<List<CustomEmoji>> {
        calls += "customEmojis"
        return customEmojis.invoke()
    }

    override suspend fun remoteEmojis(cursor: Cursor?): Outcome<Page<CustomEmoji>> {
        calls += "remoteEmojis"
        return remoteEmojis.invoke(cursor)
    }
}
