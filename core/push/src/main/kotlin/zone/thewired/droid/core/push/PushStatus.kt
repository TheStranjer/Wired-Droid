package zone.thewired.droid.core.push

/** Where push stands, as the settings screen shows it. */
public sealed interface PushStatus {
    /** Push is off. */
    public data object Off : PushStatus

    /** Push was asked for, but no distributor app is installed. */
    public data object NoDistributor : PushStatus

    /** Push is on. */
    public data object On : PushStatus

    /** Registering or subscribing failed, for [reason]. */
    public data class Failed(
        /** What went wrong, for the person to read. */
        val reason: String,
    ) : PushStatus
}
