package zone.thewired.droid.core.data.signin

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.protocol.ProtocolRegistry
import javax.inject.Singleton

/** Provides the sign-in coordinator. Public so that tests can replace it. */
@Module
@InstallIn(SingletonComponent::class)
public object SignInCoordinatorModule {
    /** The coordinator the sign-in screen and the redirect activity share. */
    @Provides
    @Singleton
    public fun signInCoordinator(
        registry: ProtocolRegistry,
        accounts: AccountRepository,
        pending: PendingSignInStore,
        @RedirectUri redirectUri: String,
    ): SignInCoordinator =
        SignInCoordinator(
            registry = registry,
            accounts = accounts,
            pending = pending,
            redirectUri = redirectUri,
        )
}
