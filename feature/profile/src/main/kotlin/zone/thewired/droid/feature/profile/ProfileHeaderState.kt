package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.SessionError

/** What the top of the profile screen shows: the profile loading, loaded or failed. */
public sealed interface ProfileHeaderState {
    /** The profile is on its way. */
    public data object Loading : ProfileHeaderState

    /** The profile and how the signed-in account relates to it. */
    public data class Loaded(
        /** The account's public page. */
        val profile: Profile,
        /** How the signed-in account relates to this one; null for the account's own profile. */
        val relationship: Relationship?,
        /** Whether this is the signed-in account's own profile. */
        val isSelf: Boolean,
        /** Whether a change to the relationship (follow, mute, block) is waiting for the server. */
        val isFollowBusy: Boolean,
        /** The account's latest listens, newest first; empty when there are none or the server keeps none. */
        val listens: List<Scrobble> = emptyList(),
        /** Whether a newer copy of the profile is being fetched while this one stays on screen. */
        val isRefreshing: Boolean = false,
    ) : ProfileHeaderState

    /** The profile could not be loaded. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : ProfileHeaderState
}
