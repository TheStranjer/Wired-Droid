package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.data.StoredAccount

/** Tells [onWritingChange] whether [currentKey] is a screen the reader writes in: [Compose] or [Scrobble]. */
@Composable
internal fun WritingEffect(
    currentKey: NavKey,
    onWritingChange: (Boolean) -> Unit,
) {
    val isWriting = currentKey is Compose || currentKey is Scrobble
    val currentOnWritingChange by rememberUpdatedState(onWritingChange)
    SideEffect(key1 = isWriting) { currentOnWritingChange(isWriting) }
}

/** Goes back from [SignInAgain] once no account must sign in again, so a finished sign-in returns to the app. */
@Composable
internal fun SignedInAgainEffect(
    signedOut: StoredAccount?,
    top: NavKey?,
    navigator: Navigator,
) {
    SideEffect(key1 = signedOut, key2 = top) {
        if (top is SignInAgain && signedOut == null) navigator.back()
    }
}

/** Opens [link] in the scrobble form for [account] once both are known, then reports it through [onOpen]. */
@Composable
internal fun SharedLinkEffect(
    link: String?,
    account: String?,
    navigator: Navigator,
    onOpen: () -> Unit,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    SideEffect(key1 = link, key2 = account) {
        if (link != null && account != null) {
            navigator.open(Scrobble(account = account, link = link))
            currentOnOpen()
        }
    }
}
