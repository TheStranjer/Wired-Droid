package zone.thewired.droid.core.model

/** What a matching content filter does to a post. */
public enum class FilterAction {
    /** The post is collapsed behind the filter's title until the reader asks to see it. */
    Warn,

    /** The post is not shown at all. */
    Hide,
}
