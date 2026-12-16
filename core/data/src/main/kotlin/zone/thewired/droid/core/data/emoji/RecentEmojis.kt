package zone.thewired.droid.core.data.emoji

import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey

/** The emoji each account picked lately, newest first, kept on the phone. */
public interface RecentEmojis {
    /** The recent emoji of [account], newest first; empty until one is picked. */
    public fun observe(account: AccountKey): Flow<List<RecentEmoji>>

    /**
     * Puts [emoji] first in [account]'s recent emoji, taking it out of where it was, and keeps at most the newest 32.
     */
    public suspend fun use(
        account: AccountKey,
        emoji: RecentEmoji,
    )
}
