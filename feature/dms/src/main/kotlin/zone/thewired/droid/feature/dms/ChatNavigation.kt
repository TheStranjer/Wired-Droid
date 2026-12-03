package zone.thewired.droid.feature.dms

/** Where a chat can send the reader; the app shell decides what each destination is. */
public data class ChatNavigation(
    /** Opens the profile of the account with this id. */
    val onOpenProfile: (accountId: String) -> Unit,
    /** Opens the timeline of this hashtag, given without its leading `#`. */
    val onOpenHashtag: (name: String) -> Unit,
)

/** Carries out [event] when it is about going somewhere, and says whether it was. */
internal fun ChatNavigation.handle(event: ChatEvent): Boolean {
    when (event) {
        is ChatEvent.OpenProfile -> onOpenProfile(event.accountId)
        is ChatEvent.OpenHashtag -> onOpenHashtag(event.name)
        is ChatEvent.OpenUrl, is ChatEvent.ShowError -> return false
    }
    return true
}
