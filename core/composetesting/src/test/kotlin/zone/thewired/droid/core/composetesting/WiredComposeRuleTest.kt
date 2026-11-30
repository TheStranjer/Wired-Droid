package zone.thewired.droid.core.composetesting

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.testing.FailureDiagnostics
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** By name: the `Charset` overloads of the streams need a newer Android than the minimum. */
private const val UTF_8 = "UTF-8"

@RunWith(AndroidJUnit4::class)
class WiredComposeRuleTest {
    @get:Rule
    val activity = WiredComposeRule.forActivity(ComponentActivity::class.java)

    private val bytes = ByteArrayOutputStream()
    private val diagnostics = FailureDiagnostics(out = PrintStream(bytes, true, UTF_8))
    private val inner = WiredComposeRule(diagnostics = diagnostics)
    private val description = Description.createTestDescription("zone.Example", "shows the posts")

    private fun printed(): String = bytes.toString(UTF_8)

    private fun evaluate(body: () -> Unit) {
        val statement =
            object : Statement() {
                override fun evaluate() = body()
            }
        inner.apply(statement, description).evaluate()
    }

    @Test
    fun `tests the content of the activity it launches`() {
        activity.setContent { BasicText("hello") }

        activity.onNodeWithText("hello").assertIsDisplayed()
        assertTrue(activity.activity.hasWindowFocus() || !activity.activity.isFinishing)
    }

    @Test
    fun `prints nothing when the test passes`() {
        evaluate {
            inner.setContent { BasicText("hello") }
            inner.onNodeWithText("hello").assertIsDisplayed()
        }

        assertEquals("", printed())
    }

    @Test
    fun `prints the screen and the trace when the test fails`() {
        assertFailsWith<AssertionError> {
            evaluate {
                inner.setContent { BasicText("hello") }
                inner.log.log(LogLevel.Debug, "timeline", "load requested")
                inner.onNodeWithText("Body 1").assertIsDisplayed()
            }
        }

        assertTrue("DEBUG timeline: load requested\n" in printed(), printed())
        assertTrue("-- screen\n" in printed(), printed())
        assertTrue("Text = '[hello]'" in printed(), printed())
        assertTrue("Actions = " !in printed(), printed())
        assertTrue("Printing with" !in printed(), printed())
    }

    @Test
    fun `says so when the test failed before any content was set`() {
        assertFailsWith<AssertionError> {
            evaluate { throw AssertionError("too early") }
        }

        assertTrue("-- screen\n(no Compose content: " in printed(), printed())
    }
}
