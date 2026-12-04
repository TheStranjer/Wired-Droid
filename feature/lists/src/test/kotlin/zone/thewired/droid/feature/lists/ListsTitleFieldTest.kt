package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** The title of a new list as a text field edits it, before there is a screen around it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListsTitleFieldTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `creates a list from what a field holds and empties the field`() {
        val key = SampleData.accountKey()
        val session = FakeAccountSession(key)
        session.lists.lists = { Outcome.Success(emptyList()) }
        session.lists.create = { title -> Outcome.Success(TimelineList("7", title)) }
        val viewModel =
            ListsViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent { BasicTextField(state = viewModel.newTitle) }

        compose.onNode(hasSetTextAction()).performTextInput("friends")
        compose.runOnIdle { viewModel.create() }
        compose.waitForIdle()

        assertEquals(listOf("lists", "create friends"), session.lists.calls)
        assertEquals("", viewModel.newTitle.text.toString())
        compose.onRoot().captureRoboImage()
    }
}
