package zone.thewired.droid.feature.notifications

/** What the notifications screen shows besides the notifications themselves. */
public data class NotificationsUiState(
    /** How many notifications arrived that the list does not show yet. */
    val newCount: Int = 0,
    /** The follow requests answered on this screen, by the id of the account that asked. */
    val followAnswers: Map<String, FollowAnswer> = emptyMap(),
    /** The kinds of notifications the list shows. */
    val filter: NotificationFilter = NotificationFilter.All,
    /**
     * The filters the reader can pick, given what the server can do; only [NotificationFilter.All] until it
     * is known.
     */
    val filters: List<NotificationFilter> = listOf(NotificationFilter.All),
)
