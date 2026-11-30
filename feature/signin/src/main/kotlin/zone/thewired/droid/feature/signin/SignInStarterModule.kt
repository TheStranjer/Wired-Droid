package zone.thewired.droid.feature.signin

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.signin.SignInCoordinator

/** Binds the sign-in screen's [SignInStarter] to the shared sign-in coordinator. */
@Module
@InstallIn(SingletonComponent::class)
public object SignInStarterModule {
    /** A starter that hands every address to [coordinator]. */
    @Provides
    public fun signInStarter(coordinator: SignInCoordinator): SignInStarter =
        SignInStarter { server -> coordinator.begin(server) }
}
