package zone.thewired.droid.core.data.ranking

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the store of the personal ranking models. */
@Module
@InstallIn(SingletonComponent::class)
internal object PersonalModelModule {
    /** The name of the file, inside the app's DataStore directory, that holds the models. */
    private const val PERSONAL_MODELS_FILE = "personal-models"

    /** The models kept in their DataStore file; one instance, as a file has one DataStore. */
    @Provides
    @Singleton
    fun personalModelStore(
        @ApplicationContext context: Context,
    ): PersonalModelStore =
        DataStorePersonalModelStore(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(PERSONAL_MODELS_FILE) },
        )
}
