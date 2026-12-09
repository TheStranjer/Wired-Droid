package zone.thewired.droid.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import zone.thewired.droid.navigation.NavigationTracker
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Thread
import zone.thewired.droid.place.ReadingPlaceSync

/**
 * Ties [sync] to the navigation on screen: it tells it where the reader is through [tracker], and shows its
 * question while it is about [account], the active account's storage key. Going there shows the first screen of
 * Home through [navigator] and, when the question could name the post, opens that post's thread on top of it; the
 * other tabs keep their screens. A boost opens the boosted post's thread, never the boost's.
 */
@Composable
internal fun PlaceQuestionHost(
    sync: ReadingPlaceSync,
    tracker: NavigationTracker,
    navigator: Navigator,
    account: String?,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(sync, tracker) {
        sync.follow(tracker.snapshot)
        onDispose { sync.unfollow(tracker.snapshot) }
    }
    val question by sync.question.collectAsStateWithLifecycle()
    val asked = question?.takeIf { it.account.storageKey == account }
    if (asked != null) {
        PlaceQuestionDialog(
            post = asked.post,
            onGo = {
                navigator.showHomeRoot()
                sync.goThere(asked)
                asked.post?.let { navigator.open(Thread(account = asked.account.storageKey, postId = it.id)) }
            },
            onStay = { sync.stayHere(asked) },
            modifier = modifier,
        )
    }
}
