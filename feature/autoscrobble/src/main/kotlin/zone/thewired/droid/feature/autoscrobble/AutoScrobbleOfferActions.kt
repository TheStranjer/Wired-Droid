package zone.thewired.droid.feature.autoscrobble

/** What the auto-scrobble offer reports back: each answer the reader can give. */
internal data class AutoScrobbleOfferActions(
    /** Says yes. */
    val onAccept: () -> Unit,
    /** Says no. */
    val onDecline: () -> Unit,
    /** Ticks or unticks the account with a storage key. */
    val onToggle: (String) -> Unit,
    /** Confirms the ticked accounts. */
    val onConfirmAccounts: () -> Unit,
    /** Goes back from the account choice to the question. */
    val onBack: () -> Unit,
    /** Back or a tap outside: see [AutoScrobbleOfferViewModel.dismiss]. */
    val onDismiss: () -> Unit,
)
