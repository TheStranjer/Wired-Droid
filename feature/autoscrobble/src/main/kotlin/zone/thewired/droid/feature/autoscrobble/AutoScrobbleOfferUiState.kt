package zone.thewired.droid.feature.autoscrobble

/** The auto-scrobble offer as the dialog shows it. */
public data class AutoScrobbleOfferUiState(
    /** Whether to show it: the reader hasn't decided, and an account is signed in. */
    val isShown: Boolean = false,
    /** Whether it is asking which accounts, rather than whether at all. */
    val isChoosingAccounts: Boolean = false,
    /** The signed-in accounts, for the choice. */
    val accounts: List<AccountChoice> = emptyList(),
)
