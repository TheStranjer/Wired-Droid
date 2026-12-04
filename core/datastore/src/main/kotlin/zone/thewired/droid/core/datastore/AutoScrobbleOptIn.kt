package zone.thewired.droid.core.datastore

/** Whether the reader wants what they play posted as listens. */
public enum class AutoScrobbleOptIn {
    /** Not asked yet: the app asks when the topic first comes up. */
    Undecided,

    /** Yes. */
    On,

    /** No. */
    Off,
}
