package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Holds whether the system has the media listener bound right now. */
@Singleton
public class ListenerConnection
    @Inject
    constructor() {
        /** Whether the listener is bound, as last reported. */
        private val connected = MutableStateFlow(false)

        /** True while the system has the listener bound. */
        public val hasConnection: StateFlow<Boolean> = connected.asStateFlow()

        /** Records that the system bound the listener. */
        public fun markConnected() {
            connected.value = true
        }

        /** Records that the system unbound the listener. */
        public fun markDisconnected() {
            connected.value = false
        }
    }
