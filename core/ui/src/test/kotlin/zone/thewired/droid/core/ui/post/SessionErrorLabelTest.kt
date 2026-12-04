package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SessionErrorLabelTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `names every kind of session error`() {
        val labels =
            listOf(
                SessionError.Network(detail = "down") to "network",
                SessionError.Unauthorized to "unauthorized",
                SessionError.Forbidden to "not allowed",
                SessionError.NotFound to "not found",
                SessionError.Unsupported(capability = null) to "unsupported",
                SessionError.Server(status = 500, message = "") to "server",
                SessionError.RateLimited(retryAfterSeconds = null) to "rate limited",
            )
        compose.setContent {
            WiredTheme {
                Column { labels.forEach { (error, _) -> Text(error.label()) } }
            }
        }
        labels.forEach { (_, word) -> compose.onNodeWithText(word).assertIsDisplayed() }
    }

    @Test
    fun `names the wait of a rate limit`() {
        compose.setContent {
            WiredTheme {
                Column {
                    Text(SessionError.RateLimited(retryAfterSeconds = 1L).label())
                    Text(SessionError.RateLimited(retryAfterSeconds = 42L).label())
                }
            }
        }
        compose.onNodeWithText("rate limited, try in 1 second").assertIsDisplayed()
        compose.onNodeWithText("rate limited, try in 42 seconds").assertIsDisplayed()
    }

    @Test
    fun `unwraps the session error of a paging failure`() {
        val error = SessionError.RateLimited(retryAfterSeconds = 3L)
        assertEquals(error, SessionErrorException(error).toSessionError())
    }

    @Test
    fun `turns any other failure into a network error`() {
        assertEquals(SessionError.Network(detail = "boom"), IllegalStateException("boom").toSessionError())
        assertEquals(SessionError.Network(detail = ""), IllegalStateException().toSessionError())
    }
}
