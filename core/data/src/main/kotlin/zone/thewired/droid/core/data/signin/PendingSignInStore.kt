package zone.thewired.droid.core.data.signin

/** Keeps the one sign-in that is waiting for the browser, across process death. */
public interface PendingSignInStore {
    /** Stores [pending], replacing any earlier one. */
    public suspend fun save(pending: PendingSignIn)

    /** The stored sign-in, or null when there is none or it cannot be read. */
    public suspend fun load(): PendingSignIn?

    /** Forgets the stored sign-in. */
    public suspend fun clear()
}
