package zone.thewired.droid.core.push

import android.content.Context
import org.unifiedpush.android.connector.UnifiedPush
import org.unifiedpush.android.connector.data.ResolvedDistributor
import org.unifiedpush.android.connector.keys.KeyManager

/** A [UnifiedPushGateway] over the UnifiedPush connector library. */
internal class ConnectorPushGateway(
    /** The application context the connector stores its state with. */
    private val context: Context,
    /** Keeps the Web Push keys of each registration. */
    private val keyManager: KeyManager,
) : UnifiedPushGateway {
    override fun savedDistributor(): String? = UnifiedPush.getSavedDistributor(context)

    override fun defaultDistributor(): String? =
        (UnifiedPush.resolveDefaultDistributor(context) as? ResolvedDistributor.Found)?.packageName

    override fun installedDistributors(): List<String> = UnifiedPush.getDistributors(context)

    override fun useDistributor(packageName: String) {
        UnifiedPush.saveDistributor(context = context, distributor = packageName)
    }

    override fun register(instance: String) {
        UnifiedPush.register(
            context = context,
            instance = instance,
            messageForDistributor = null,
            vapid = null,
            keyManager = keyManager,
        )
    }

    override fun unregister(instance: String) {
        UnifiedPush.unregister(context = context, instance = instance, keyManager = keyManager)
    }
}
