package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.streaming.StreamHub
import javax.inject.Inject

/** What the post store of the app watches, gathered so its provider stays within the parameter limit. */
internal data class PostStoreSources
    @Inject
    constructor(
        /** The signed-in accounts. */
        val accounts: AccountRepository,
        /** The live updates of each account. */
        val hub: StreamHub,
    )
