package zone.thewired.droid.feature.thread

/** What the engagement list can ask for, bundled so the screen takes one parameter for them. */
public data class EngagementActions(
    /** Opens the profile of the account with this id. */
    val onOpenProfile: (accountId: String) -> Unit,
    /** Loads the list again after a failed first load. */
    val onRetry: () -> Unit,
    /** Loads the next page. */
    val onLoadMore: () -> Unit,
    /** Fetches the list again while the shown accounts stay. */
    val onRefresh: () -> Unit,
    /** Leaves the list. */
    val onBack: () -> Unit,
)
