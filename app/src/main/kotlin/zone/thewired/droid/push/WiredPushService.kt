package zone.thewired.droid.push

import dagger.hilt.android.EntryPointAccessors
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import zone.thewired.droid.core.push.PushEvents
import zone.thewired.droid.di.PushEntryPoint

/** The service the UnifiedPush distributor calls; it hands every event to [PushEvents]. */
class WiredPushService : PushService() {
    /** The handler of every event, from the app's object graph. */
    private val events: PushEvents by lazy {
        EntryPointAccessors.fromApplication(applicationContext, PushEntryPoint::class.java).pushEvents()
    }

    override fun onNewEndpoint(
        endpoint: PushEndpoint,
        instance: String,
    ) {
        events.onNewEndpoint(
            url = endpoint.url,
            publicKey = endpoint.pubKeySet?.pubKey,
            authSecret = endpoint.pubKeySet?.auth,
            instance = instance,
        )
    }

    override fun onMessage(
        message: PushMessage,
        instance: String,
    ) {
        events.onMessage(content = message.content, instance = instance)
    }

    override fun onRegistrationFailed(
        reason: FailedReason,
        instance: String,
    ) {
        events.onRegistrationFailed(reason = reason.name, instance = instance)
    }

    override fun onUnregistered(instance: String) {
        events.onUnregistered(instance)
    }
}
