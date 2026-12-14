package zone.thewired.droid.feature.timeline.impressions

/** A part of a post the reader can open. */
internal enum class OpenedPart {
    /** The post's thread. */
    Thread,

    /** The post's media. */
    Media,

    /** The author's profile. */
    Profile,

    /** A link in the post. */
    Link,
}
