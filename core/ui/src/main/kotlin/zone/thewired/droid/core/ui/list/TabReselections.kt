package zone.thewired.droid.core.ui.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * The taps on the bottom-bar tab a screen belongs to while that screen is the tab's first one. The app
 * provides it for each tab's screens; elsewhere it never emits.
 */
public val LocalTabReselections: ProvidableCompositionLocal<Flow<Unit>> = staticCompositionLocalOf { emptyFlow() }

/**
 * Scrolls [listState] to the top and then calls [onReselect] each time the reader taps this screen's
 * tab again while on it.
 */
@Composable
public fun TabReselectEffect(
    listState: LazyListState,
    onReselect: () -> Unit,
) {
    val reselections = LocalTabReselections.current
    val currentOnReselect by rememberUpdatedState(onReselect)
    LaunchedEffect(reselections, listState) {
        reselections.collect {
            listState.scrollToItem(index = 0)
            currentOnReselect()
        }
    }
}
