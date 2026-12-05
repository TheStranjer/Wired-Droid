package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import kotlin.time.Clock

/** What the composer's view model is built from, besides its arguments; Hilt provides it. */
public data class ComposeDependencies
    @Inject
    constructor(
        /** Opens the session of the writing account. */
        val sessions: SessionProvider,
        /** Knows the server's limits and capabilities of the account. */
        val accounts: AccountRepository,
        /** Reads the files the reader picks. */
        val reader: MediaReader,
        /** Keeps the drafts on the device. */
        val drafts: DraftStore,
        /** Tells the time a draft is saved at. */
        val clock: Clock,
        /** Where breadcrumbs go. */
        val log: LogSink,
        /** Where an edited post goes so every list shows it. */
        val posts: PostStore,
    )
