package zone.thewired.droid.core.protocol.session

/**
 * Saving how the signed-in account's new posts start; part of [ProfileApi].
 */
public interface PostingDefaultsApi {
    /** Saves [defaults] as how the account's new posts start, on every client the account uses. */
    public suspend fun updatePostingDefaults(defaults: PostingDefaults): Outcome<Unit>
}
