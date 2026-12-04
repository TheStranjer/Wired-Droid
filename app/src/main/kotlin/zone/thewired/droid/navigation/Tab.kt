package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.model.AccountKey

/** The bottom bar's tabs, in their order; each keeps its own back stack (decision 8). */
enum class Tab {
    /** The home timeline. */
    Home,

    /** The account's notifications. */
    Notifications,

    /** Search. */
    Search,

    /** Direct messages. */
    Messages,

    /** The account's own profile. */
    Me,
}

/** The first screen of [tab] for the account [account]. */
fun tabRoot(
    tab: Tab,
    account: AccountKey,
): NavKey =
    when (tab) {
        Tab.Home -> Home(account.storageKey)
        Tab.Notifications -> Notifications(account.storageKey)
        Tab.Search -> Search(account.storageKey)
        Tab.Messages -> DirectMessages(account.storageKey)
        Tab.Me -> Profile(account = account.storageKey, accountId = account.userId)
    }
