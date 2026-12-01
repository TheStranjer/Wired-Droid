package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.CustomEmoji

/** The custom emoji a server offers. */
public interface EmojiApi {
    /** Every custom emoji of the account's server, in the server's order. */
    public suspend fun customEmojis(): Outcome<List<CustomEmoji>>
}
