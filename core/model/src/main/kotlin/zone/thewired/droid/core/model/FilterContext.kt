package zone.thewired.droid.core.model

/** Where a content filter applies. */
public enum class FilterContext {
    /** The home timeline and lists. */
    Home,

    /** Notifications. */
    Notifications,

    /** Public timelines: local, federated and hashtags. */
    Public,

    /** The replies and ancestors around an opened post. */
    Thread,

    /** A profile's posts. */
    Account,
}
