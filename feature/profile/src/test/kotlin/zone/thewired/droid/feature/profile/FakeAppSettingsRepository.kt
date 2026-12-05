package zone.thewired.droid.feature.profile

import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository

/** An app settings repository held in memory. */
internal class FakeAppSettingsRepository : AppSettingsRepository {
    /** The settings as they are now. */
    override val settings = MutableStateFlow(AppSettings())

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }
}
