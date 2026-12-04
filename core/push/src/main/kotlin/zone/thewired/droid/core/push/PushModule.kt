package zone.thewired.droid.core.push

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.unifiedpush.android.connector.keys.DefaultKeyManager
import org.unifiedpush.android.connector.keys.KeyManager
import zone.thewired.droid.core.data.signout.SignOutStep
import javax.inject.Singleton

/** Provides the UnifiedPush gateway. */
@Module
@InstallIn(SingletonComponent::class)
internal object PushModule {
    /** The connector's own store of Web Push keys, in the Android Keystore. */
    @Provides
    @Singleton
    fun keyManager(
        @ApplicationContext context: Context,
    ): KeyManager = DefaultKeyManager(context)

    /** The gateway over the connector. */
    @Provides
    @Singleton
    fun gateway(
        @ApplicationContext context: Context,
        keyManager: KeyManager,
    ): UnifiedPushGateway = ConnectorPushGateway(context = context, keyManager = keyManager)

    /** The registrar, as the switch the settings screen uses. */
    @Provides
    fun pushSwitch(registrar: PushRegistrar): PushSwitch = registrar

    /** Posts push notices to the system. */
    @Provides
    fun notifier(
        @ApplicationContext context: Context,
    ): PushNotifier = SystemPushNotifier(context)

    /** The wake lock push work holds; one, so that its count spans every message. */
    @Provides
    @Singleton
    fun keepAwake(
        @ApplicationContext context: Context,
    ): KeepAwake = WakeLockKeepAwake(context)

    /** Ends push for an account that signs out. */
    @Provides
    @IntoSet
    fun signOutStep(step: PushSignOutStep): SignOutStep = step
}
