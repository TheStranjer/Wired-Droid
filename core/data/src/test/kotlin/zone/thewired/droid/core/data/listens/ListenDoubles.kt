package zone.thewired.droid.core.data.listens

import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Samples of the listen tests. */
internal object ListenDoubles {
    /** A draft with every field set. */
    val draft =
        ScrobbleDraft(
            title = "Duvet",
            artist = "bôa",
            album = "Twilight",
            lengthMillis = 205_000L,
            externalLink = "https://example.com/duvet",
            visibility = Visibility.Unlisted,
        )

    /** A listen with the id [id] waiting for [accounts]. */
    fun listen(
        id: String = "1",
        accounts: Set<String> = setOf(SampleData.accountKey().storageKey),
        isConfirmed: Boolean = false,
    ): PendingListen =
        PendingListen(
            id = id,
            player = "com.example.player",
            draft = draft,
            accounts = accounts,
            isConfirmed = isConfirmed,
            queuedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        )
}
