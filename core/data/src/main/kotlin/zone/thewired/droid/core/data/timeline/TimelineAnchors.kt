package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.model.AccountKey

/** Where the reader was in each saved timeline: the post at the top of the screen. */
public interface TimelineAnchors {
    /** The key of the post at the top of the screen when the reader last left [timeline], or null for its top. */
    public suspend fun anchor(
        account: AccountKey,
        timeline: String,
    ): String?

    /** Remembers [postKey] as the post at the top of the screen in [timeline]; null means its top. */
    public suspend fun saveAnchor(
        account: AccountKey,
        timeline: String,
        postKey: String?,
    )
}
