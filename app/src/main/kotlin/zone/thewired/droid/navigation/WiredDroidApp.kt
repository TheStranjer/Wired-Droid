package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import zone.thewired.droid.home.HomeScreen

/** The app's navigation (decision 8): one Navigation 3 back stack, starting at [Home]. */
@Composable
fun WiredDroidApp(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Home)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryProvider =
            entryProvider {
                entry<Home> { HomeScreen() }
            },
    )
}
