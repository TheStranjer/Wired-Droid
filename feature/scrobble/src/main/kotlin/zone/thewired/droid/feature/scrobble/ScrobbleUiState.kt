package zone.thewired.droid.feature.scrobble

import zone.thewired.droid.core.model.Visibility

/** What the scrobble form shows besides its text fields. */
public data class ScrobbleUiState(
    /** Where the link lookup stands. */
    val lookup: LookupState = LookupState.Idle,
    /** Who may see the listen. */
    val visibility: Visibility = Visibility.Public,
    /** The title as typed, mirrored from the field. */
    val title: String = "",
    /** The length as typed, mirrored from the field. */
    val lengthText: String = "",
    /** Whether the listen is on its way. */
    val isSending: Boolean = false,
    /** Whether the account's server keeps listens; false while unknown or without a session. */
    val isSupported: Boolean = false,
)

/** The visibilities a listen may have. */
public val SCROBBLE_VISIBILITIES: List<Visibility> =
    listOf(Visibility.Public, Visibility.Unlisted, Visibility.FollowersOnly, Visibility.Direct)

/**
 * Whether the listen may be posted: the server keeps listens, it has a title, a readable length and is not on
 * its way.
 */
public fun ScrobbleUiState.canSend(): Boolean =
    isSupported && title.isNotBlank() && isValidLength(lengthText) && !isSending
