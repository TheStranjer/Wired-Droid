package zone.thewired.droid.feature.autoscrobble

/** Where the media listener stands. */
public enum class ListenerStatus {
    /** Notification access is off. */
    NotGranted,

    /** Notification access is on, but the system has not bound the listener. */
    Stopped,

    /** The listener is bound and reading media sessions. */
    Running,
}
