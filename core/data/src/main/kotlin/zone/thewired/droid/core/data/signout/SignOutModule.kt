package zone.thewired.droid.core.data.signout

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/** Declares the set of [SignOutStep]s, which may be empty. */
@Module
@InstallIn(SingletonComponent::class)
internal interface SignOutModule {
    /** The steps other modules contribute with `@IntoSet`. */
    @Multibinds
    fun signOutSteps(): Set<SignOutStep>
}
