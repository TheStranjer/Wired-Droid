package zone.thewired.droid.core.data.refresh

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import kotlin.time.Duration

/** A reason for screens to load their data again. */
public sealed interface RefreshSignal {
    /** The app came back to the front after [awayFor] in the background. */
    public data class Resumed(
        /** How long the app was in the background. */
        val awayFor: Duration,
    ) : RefreshSignal

    /** The live updates of [account] were cut off and are flowing again; what came meanwhile was missed. */
    public data class StreamReconnected(
        /** The account whose stream reconnected. */
        val account: AccountKey,
    ) : RefreshSignal

    /** [account] published [post]: a new post, a reply or a quote. */
    public data class PostPublished(
        /** The account that published. */
        val account: AccountKey,
        /** The post as the server answered it. */
        val post: Post,
    ) : RefreshSignal
}
