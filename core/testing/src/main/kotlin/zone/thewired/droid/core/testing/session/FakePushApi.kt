package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushApi
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.PushSubscription
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [PushApi] whose answers a test sets and whose calls it can read back. */
public class FakePushApi : PushApi {
    /** Every call so far, e.g. `subscribe https://push.example/1`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [subscribe]. */
    public var subscribe: suspend (PushSubscription) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [unsubscribe]. */
    public var unsubscribe: suspend () -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [decode]. */
    public var decode: (String) -> PushNotice? = { null }

    override suspend fun subscribe(subscription: PushSubscription): Outcome<Unit> {
        calls += "subscribe ${subscription.endpoint}"
        return subscribe.invoke(subscription)
    }

    override suspend fun unsubscribe(): Outcome<Unit> {
        calls += "unsubscribe"
        return unsubscribe.invoke()
    }

    override fun decode(payload: String): PushNotice? {
        calls += "decode $payload"
        return decode.invoke(payload)
    }
}
