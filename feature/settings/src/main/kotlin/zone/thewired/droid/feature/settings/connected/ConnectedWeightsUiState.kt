package zone.thewired.droid.feature.settings.connected

import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.SessionError

/** What the Connected weights screen shows. */
public data class ConnectedWeightsUiState(
    /** Whether the weights are still being loaded. */
    val isLoading: Boolean = true,
    /** Whether the server has a Connected timeline to tune; false shows a line saying it has none. */
    val isSupported: Boolean = true,
    /** The weights as the sliders show them, or null until they load. */
    val weights: ConnectedWeights? = null,
    /** Why the last load or save failed, or null when it did not. */
    val error: SessionError? = null,
    /** The reader's Connected preferences, or null until they load. */
    val preferences: ConnectedPreferences? = null,
    /** Whether the on-device ranking model is carried to the reader's other devices. */
    val isModelShared: Boolean = false,
)
