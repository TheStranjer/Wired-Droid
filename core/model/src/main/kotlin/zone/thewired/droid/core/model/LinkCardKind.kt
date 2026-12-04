package zone.thewired.droid.core.model

/** What a link preview card shows. */
public enum class LinkCardKind {
    /** A page. */
    Link,

    /** A picture. */
    Photo,

    /** A video. */
    Video,

    /** Embedded content; shown like a page, since its markup is never rendered. */
    Rich,
}
