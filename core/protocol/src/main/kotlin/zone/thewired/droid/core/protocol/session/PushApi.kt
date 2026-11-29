package zone.thewired.droid.core.protocol.session

/**
 * Registering the device for push messages.
 */
public interface PushApi {
    /** Registers [subscription] with the server. */
    public suspend fun subscribe(subscription: PushSubscription): Outcome<Unit>

    /** Removes the device's registration. */
    public suspend fun unsubscribe(): Outcome<Unit>

    /** Reads a decrypted push [payload] into a notice; null when the payload is not this protocol's. */
    public fun decode(payload: String): PushNotice?
}
