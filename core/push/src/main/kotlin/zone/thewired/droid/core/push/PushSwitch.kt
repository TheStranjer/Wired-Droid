package zone.thewired.droid.core.push

import kotlinx.coroutines.flow.StateFlow

/** Turns push on and off and tells where it stands. */
public interface PushSwitch {
    /** Where push stands now. */
    public val status: StateFlow<PushStatus>

    /** Turns push on, or reports [PushStatus.NoDistributor]. */
    public suspend fun enable()

    /** Turns push off for every account. */
    public suspend fun disable()
}
