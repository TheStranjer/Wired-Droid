package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey

/** Which timeline each account opens on: kept on the phone, and in the server's `wired` settings where it has them. */
public interface DefaultTimelines {
    /** The choice for [account] as it changes; home until one is made. */
    public fun observe(account: AccountKey): Flow<DefaultTimeline>

    /** Reads the choice from [account]'s server, where it keeps settings, and keeps it on the phone. */
    public suspend fun sync(account: AccountKey)

    /** Keeps [choice] for [account] on the phone and on its server, where it keeps settings. */
    public suspend fun set(
        account: AccountKey,
        choice: DefaultTimeline,
    )
}
