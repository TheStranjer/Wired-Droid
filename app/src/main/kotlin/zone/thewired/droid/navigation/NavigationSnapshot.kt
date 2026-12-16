package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey

/** Where the reader is and what they have going on, at one moment. */
data class NavigationSnapshot(
    /** The tab shown. */
    val selectedTab: Tab,
    /** Each tab's back stack, its first screen first; empty until the navigation is shown. */
    val stacks: Map<Tab, List<NavKey>>,
    /** Whether a dialog, bottom sheet or menu is open. */
    val isDialogOpen: Boolean,
    /** Whether a composer in any back stack holds text, a warning, media or a poll that was not sent. */
    val hasUnsentText: Boolean,
    /** Whether a post is being sent or a file uploaded. */
    val isSendInFlight: Boolean,
)

/**
 * Whether the reader is in the middle of something, so the app must ask before it moves them (decision 11).
 * They are not only when Home is selected and shows its first screen alone, no overlay is open, nothing is
 * unsent and nothing is on its way. How far Home is scrolled does not count.
 */
fun NavigationSnapshot.isInTheMiddle(): Boolean {
    val isAtHomeRoot = selectedTab == Tab.Home && stacks[Tab.Home]?.singleOrNull() is Home
    return !isAtHomeRoot || isDialogOpen || hasUnsentText || isSendInFlight
}

/** Whether the selected tab shows the full-screen media viewer or a single image, where a pinch zooms the picture. */
fun NavigationSnapshot.isShowingMedia(): Boolean =
    stacks[selectedTab]?.lastOrNull().let { it is Media || it is ImageView }
