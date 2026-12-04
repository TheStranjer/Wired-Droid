package zone.thewired.droid.core.ui.list

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class TabReselectEffectTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val listState = LazyListState()
    private var reselected = 0

    /** A list of numbered rows that listens for its tab being tapped again. */
    @Composable
    private fun Rows() {
        TabReselectEffect(listState = listState, onReselect = { reselected++ })
        LazyColumn(modifier = Modifier.testTag("list"), state = listState) {
            items(ROWS) { Text("row $it", Modifier.height(48.dp)) }
        }
    }

    private fun scrollDown() {
        compose.onNodeWithTag("list").performScrollToIndex(TARGET)
        compose.runOnIdle { assertEquals(TARGET, listState.firstVisibleItemIndex) }
    }

    @Test
    fun `scrolls to the top and reports a reselection`() {
        val flow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        compose.setContent {
            CompositionLocalProvider(LocalTabReselections provides flow) { Rows() }
        }
        scrollDown()
        compose.runOnIdle { flow.tryEmit(Unit) }
        compose.waitUntil { reselected == 1 }
        compose.runOnIdle { assertEquals(0, listState.firstVisibleItemIndex) }
    }

    @Test
    fun `does nothing without a provider`() {
        compose.setContent { Rows() }
        scrollDown()
        compose.runOnIdle {
            assertEquals(0, reselected)
            assertEquals(TARGET, listState.firstVisibleItemIndex)
        }
    }
}

/** More rows than the screen holds. */
private const val ROWS = 50

/** The row the tests scroll to. */
private const val TARGET = 30
