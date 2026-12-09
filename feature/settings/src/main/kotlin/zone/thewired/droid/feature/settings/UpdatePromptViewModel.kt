package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import zone.thewired.droid.core.update.LatestRelease
import zone.thewired.droid.core.update.UpdateCoordinator
import zone.thewired.droid.core.update.UpdateStatus
import javax.inject.Inject

/** What the update prompt shows and does; the [UpdateCoordinator] decides all of it. */
@HiltViewModel
public class UpdatePromptViewModel
    @Inject
    constructor(
        private val updates: UpdateCoordinator,
    ) : ViewModel() {
        /** The release to prompt the reader about, or null when there is none to offer now. */
        public val offer: StateFlow<LatestRelease?> = updates.offer

        /** Where the updater stands. */
        public val status: StateFlow<UpdateStatus> = updates.status

        /** Checks for a newer release when one is due; the app has come to the front. */
        public fun onForeground() {
            updates.onForeground()
        }

        /** Downloads and installs the release that is out. */
        public fun install() {
            updates.install()
        }

        /** Stops offering the release for now. */
        public fun later() {
            updates.later()
        }

        /** Never offers this release again by the daily check. */
        public fun skip() {
            updates.skip()
        }
    }
