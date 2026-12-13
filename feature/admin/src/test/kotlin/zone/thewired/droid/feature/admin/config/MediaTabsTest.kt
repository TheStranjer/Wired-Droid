package zone.thewired.droid.feature.admin.config

import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.LinkConfigField
import zone.thewired.droid.core.protocol.admin.MediaProxyConfigField
import zone.thewired.droid.core.protocol.admin.PostConfigField
import zone.thewired.droid.core.protocol.admin.UploadConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the posts, link previews, uploads and media proxy tabs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class MediaTabsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every post link upload and media proxy field has exactly one row`() {
        assertEquals<List<ConfigField>>(
            PostConfigField.entries + LinkConfigField.entries + UploadConfigField.entries +
                MediaProxyConfigField.entries,
            (POSTS_TAB.rows + LINKS_TAB.rows + UPLOADS_TAB.rows + MEDIA_PROXY_TAB.rows).map { it.field },
        )
    }

    @Test
    fun `cache clearing rows follow the invalidation switch`() {
        val rows = MEDIA_PROXY_TAB.rows.filter { it.parent == MediaProxyConfigField.Invalidation }
        val switchedOn =
            ConfigUiState(
                snapshot = ConfigSamples.snapshot(MediaProxyConfigField.entries),
                isLoading = false,
            )
        val switchedOff =
            switchedOn.copy(drafts = mapOf(MediaProxyConfigField.Invalidation to ConfigValue.Flag(false)))

        assertEquals<List<ConfigField>>(
            listOf(
                MediaProxyConfigField.InvalidationProvider,
                MediaProxyConfigField.HttpMethod,
                MediaProxyConfigField.HttpHeaders,
                MediaProxyConfigField.ScriptPath,
                MediaProxyConfigField.UrlFormat,
            ),
            rows.map { it.field },
        )
        assertTrue(rows.all { switchedOn.isEnabled(it) })
        assertFalse(rows.any { switchedOff.isEnabled(it) })
    }

    @Test
    fun `the posts tab renders`() {
        render(tab = POSTS_TAB, fields = PostConfigField.entries, name = "posts")
    }

    @Test
    fun `the link previews tab renders`() {
        render(tab = LINKS_TAB, fields = LinkConfigField.entries, name = "links")
    }

    @Test
    fun `the uploads tab renders`() {
        render(tab = UPLOADS_TAB, fields = UploadConfigField.entries, name = "uploads")
    }

    @Test
    fun `the media proxy tab renders`() {
        render(tab = MEDIA_PROXY_TAB, fields = MediaProxyConfigField.entries, name = "media_proxy")
    }

    /** Draws the screen showing [tab] over a config of [fields], and records it as [name]. */
    private fun render(
        tab: ConfigTab,
        fields: List<ConfigField>,
        name: String,
    ) {
        val state = ConfigUiState(snapshot = ConfigSamples.snapshot(fields), isLoading = false)
        compose.setContent {
            WiredTheme {
                ConfigScreen(
                    state = state,
                    handle = "@admin@example.social",
                    actions = ConfigActions(),
                    tabs = ConfigTabList(listOf(tab)),
                )
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_$name.png")
    }
}
