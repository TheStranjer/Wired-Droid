package zone.thewired.droid.shell

import android.app.Application
import android.content.Context
import android.text.format.DateUtils
import androidx.activity.ComponentDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaceQuestionDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val post = SampleData.post("200")
    private val answers = mutableListOf<String>()
    private val theme = mutableStateOf(ThemeName.Wired)

    /** Shows the question about [asked], read [later] than the sample post was written. */
    private fun show(
        asked: Post?,
        later: Duration = 3.days,
    ) {
        val clock =
            object : Clock {
                override fun now(): Instant = post.createdAt + later
            }
        compose.setContent {
            WiredTheme(theme.value) {
                PlaceQuestionDialog(
                    post = asked,
                    onGo = { answers += "go" },
                    onStay = { answers += "stay" },
                    clock = clock,
                )
            }
        }
    }

    /** The question naming [asked], whose time is written with [flags]. */
    private fun question(
        asked: Post,
        flags: Int,
    ): String {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val time = DateUtils.formatDateTime(context, asked.createdAt.toEpochMilliseconds(), flags)
        return "Go to ${asked.author.handle}’s post from $time in Home?"
    }

    @Test
    fun `names the author, date and time of an older post, in every theme`() {
        show(post)
        compose.onNodeWithText("> You read further on another device").assertIsDisplayed()
        val flags = DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE
        compose.onNodeWithText(question(post, flags)).assertIsDisplayed()
        ThemeName.entries.forEach { next ->
            compose.runOnIdle { theme.value = next }
            compose.onNode(isDialog()).captureRoboImage()
        }
    }

    @Test
    fun `names only the time of a post of today`() {
        show(post, later = Duration.ZERO)
        compose.onNodeWithText(question(post, DateUtils.FORMAT_SHOW_TIME)).assertIsDisplayed()
    }

    @Test
    fun `speaks of a newer post when it could not be fetched`() {
        show(null)
        compose.onNodeWithText("Go to a newer post in Home?").assertIsDisplayed()
    }

    @Test
    fun `has two buttons that are large enough to touch`() {
        show(post)
        compose.onNodeWithContentDescription("Go there").assertTouchHeightIsEqualTo(48.dp).performClick()
        compose.onNodeWithContentDescription("Stay here").assertTouchHeightIsEqualTo(48.dp).performClick()
        assertEquals(listOf("go", "stay"), answers)
    }

    @Test
    fun `counts the system back as staying`() {
        show(post)
        compose.waitForIdle()
        compose.runOnIdle {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()
        assertEquals(listOf("stay"), answers)
    }
}
