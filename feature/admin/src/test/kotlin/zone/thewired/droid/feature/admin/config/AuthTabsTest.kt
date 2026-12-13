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
import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.LimitConfigField
import zone.thewired.droid.core.protocol.admin.RateConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the sign-in, limits and rate limits tabs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AuthTabsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every sign-in limit and rate field has exactly one row`() {
        assertEquals<List<ConfigField>>(
            AuthConfigField.entries + LimitConfigField.entries + RateConfigField.entries,
            (AUTH_TAB.rows + LIMITS_TAB.rows + RATES_TAB.rows).map { it.field },
        )
    }

    @Test
    fun `ldap rows follow the ldap switch`() {
        val rows = AUTH_TAB.rows.filter { it.parent == AuthConfigField.Ldap }
        val switchedOn =
            ConfigUiState(
                snapshot = ConfigSamples.snapshot(AuthConfigField.entries),
                isLoading = false,
            )
        val switchedOff = switchedOn.copy(drafts = mapOf(AuthConfigField.Ldap to ConfigValue.Flag(false)))

        assertEquals(
            AuthConfigField.entries.filter { it.name.startsWith("Ldap") && it.name != "Ldap" },
            rows.map { it.field },
        )
        assertTrue(rows.all { switchedOn.isEnabled(it) })
        assertFalse(rows.any { switchedOff.isEnabled(it) })
    }

    @Test
    fun `the sign-in tab renders`() {
        render(tab = AUTH_TAB, fields = AuthConfigField.entries, name = "auth")
    }

    @Test
    fun `the limits tab renders`() {
        render(tab = LIMITS_TAB, fields = LimitConfigField.entries, name = "limits")
    }

    @Test
    fun `the rate limits tab renders`() {
        render(tab = RATES_TAB, fields = RateConfigField.entries, name = "rates")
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
