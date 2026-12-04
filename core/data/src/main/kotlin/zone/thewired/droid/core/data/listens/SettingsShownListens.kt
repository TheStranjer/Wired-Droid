package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.listenMaxAge
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/** [ShownListens] from [LatestListens], filtered by the reader's listen settings in [AppSettingsRepository]. */
@Singleton
public class SettingsShownListens
    @Inject
    constructor(
        /** The cache of latest listens. */
        private val latest: LatestListens,
        /** The reader's settings. */
        private val repository: AppSettingsRepository,
        /** Tells how old each listen is. */
        private val clock: Clock,
        /** Where the settings are followed for [request]. */
        @ApplicationScope scope: CoroutineScope,
    ) : ShownListens {
        /** Whether listens are shown; false until the settings are read, so nothing is asked before. */
        private val visibility: StateFlow<Boolean> =
            repository.settings
                .map { it.areListensShown }
                .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = false)

        override fun shown(account: AccountKey): Flow<Map<String, Scrobble>> =
            combine(latest.latest(account), repository.settings) { listens, settings -> listens.recentFor(settings) }

        override fun request(
            account: AccountKey,
            authorId: String,
        ) {
            if (visibility.value) latest.request(account = account, authorId = authorId)
        }

        /** These listens as [settings] lets them show: none while hidden, else those not older than the maximum age. */
        private fun Map<String, Scrobble>.recentFor(settings: AppSettings): Map<String, Scrobble> {
            if (!settings.areListensShown) return emptyMap()
            val oldest = clock.now() - settings.listenMaxAge()
            return filterValues { it.createdAt >= oldest }
        }
    }
