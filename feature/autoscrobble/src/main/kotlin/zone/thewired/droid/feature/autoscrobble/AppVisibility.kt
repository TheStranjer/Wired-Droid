package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Whether a Wired Droid screen is in front of the reader; the in-app prompt sets it. */
@Singleton
public class AppVisibility
    @Inject
    constructor() {
        /** True while the app's activity is started. */
        public val visible: MutableStateFlow<Boolean> = MutableStateFlow(false)

        /** Records whether the app's activity is started, as [isShown] says. */
        public fun update(isShown: Boolean) {
            visible.value = isShown
        }
    }
