package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.Capability

/** The custom emoji a server offers. */
public interface EmojiApi {
    /** Every custom emoji of the account's server, in the server's order. */
    public suspend fun customEmojis(): Outcome<List<CustomEmoji>>

    /**
     * A page of the custom emoji of other instances the server knows, newest first, from [cursor] or the newest for
     * null; each has its [CustomEmoji.domain]. Servers without [Capability.RemoteEmojis] answer
     * [SessionError.Unsupported].
     */
    public suspend fun remoteEmojis(cursor: Cursor?): Outcome<Page<CustomEmoji>>
}
