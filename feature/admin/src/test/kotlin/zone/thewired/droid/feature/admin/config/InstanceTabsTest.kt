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
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.admin.RegistrationConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the instance and registrations tabs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class InstanceTabsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every instance and registration field has exactly one row`() {
        assertEquals<List<ConfigField>>(
            InstanceConfigField.entries + RegistrationConfigField.entries,
            (INSTANCE_TAB.rows + REGISTRATIONS_TAB.rows).map { it.field },
        )
    }

    @Test
    fun `invites follow sign-ups inverted`() {
        val invites = REGISTRATIONS_TAB.rows.first { it.field == RegistrationConfigField.Invites }
        val open =
            ConfigUiState(
                snapshot = ConfigSamples.snapshot(RegistrationConfigField.entries),
                isLoading = false,
            )

        assertFalse(open.isEnabled(invites))
        val closed = open.copy(drafts = mapOf(RegistrationConfigField.Open to ConfigValue.Flag(false)))
        assertTrue(closed.isEnabled(invites))
    }

    @Test
    fun `the instance tab renders`() {
        render(tab = INSTANCE_TAB, fields = InstanceConfigField.entries, name = "instance")
    }

    @Test
    fun `the registrations tab renders`() {
        render(tab = REGISTRATIONS_TAB, fields = RegistrationConfigField.entries, name = "registrations")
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
