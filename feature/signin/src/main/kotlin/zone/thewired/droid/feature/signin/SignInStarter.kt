package zone.thewired.droid.feature.signin

import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.model.ServerAddress

/** Starts signing in to a server; the sign-in coordinator is the real one, tests bring their own. */
public fun interface SignInStarter {
    /** Detects what [server] runs and, when it is supported, returns the page to open in the browser. */
    public suspend fun begin(server: ServerAddress): BeginResult
}
