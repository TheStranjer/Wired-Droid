package zone.thewired.droid.core.push

/** The few UnifiedPush calls the app makes, behind an interface so tests can fake them. */
public interface UnifiedPushGateway {
    /** The distributor app the person picked before, or null when none is saved or it is gone. */
    public fun savedDistributor(): String?

    /** The system's default distributor app, or null when there is none or the person must choose. */
    public fun defaultDistributor(): String?

    /** Every installed distributor app, by package name. */
    public fun installedDistributors(): List<String>

    /** Makes [packageName] the distributor to register with. */
    public fun useDistributor(packageName: String)

    /** Asks the distributor for an endpoint for [instance], one account's storage key. */
    public fun register(instance: String)

    /** Drops the registration of [instance]. */
    public fun unregister(instance: String)
}
