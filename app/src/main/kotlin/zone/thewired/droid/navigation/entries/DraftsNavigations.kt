package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.compose.DraftTarget
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Navigator

/**
 * Opens the composer of [account] on the draft [target] in place of the list and the composer it was opened
 * from, so back from the resumed composer returns to where the first one was opened.
 */
internal fun resumeDraft(
    navigator: Navigator,
    account: String,
    target: DraftTarget,
) {
    navigator.back()
    navigator.back()
    navigator.open(Compose(account = account, replyToId = target.replyToId, quoteId = target.quoteId))
}
