package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test

/** Draws the users list. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UsersScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private var theme by mutableStateOf(ThemeName.Wired)

    private val actions =
        UsersActions(
            onBack = {},
            onSearch = {},
            onSelectOrigin = {},
            onSelectStatus = {},
            onSelectRole = {},
            onOpen = {},
        )

    /** Shows the list of [shown] in the current theme. */
    private fun show(shown: List<AdminUser>) {
        val data = UsersFixtures.loaded(shown)
        val searchText = TextFieldState()
        compose.setContent {
            val users = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                UsersScreen(
                    account = "@lain@wired.example",
                    query = AdminUserQuery(),
                    searchText = searchText,
                    users = users,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws the accounts in every theme`() {
        val admin = SampleData.adminUser("2").copy(isAdmin = true)
        val pending = SampleData.adminUser("3").copy(isApproved = false)
        val limited = SampleData.adminUser("4").copy(isLocal = false, isSilenced = true)
        show(listOf(admin, pending, limited))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Users_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty users list`() {
        show(emptyList())
        compose.onRoot().captureRoboImage()
    }
}
