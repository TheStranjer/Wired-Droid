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
import zone.thewired.droid.core.protocol.admin.FederationConfigField
import zone.thewired.droid.core.protocol.admin.HttpConfigField
import zone.thewired.droid.core.protocol.admin.MrfConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the federation, MRF and HTTP tabs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FederationTabsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every federation mrf and http field has exactly one row`() {
        assertEquals<List<ConfigField>>(
            FederationConfigField.entries + MrfConfigField.entries + HttpConfigField.entries,
            (FEDERATION_TAB.rows + MRF_TAB.rows + HTTP_TAB.rows).map { it.field },
        )
    }

    @Test
    fun `security header rows follow their switch`() {
        val rows = HTTP_TAB.rows.filter { it.parent == HttpConfigField.SecurityHeaders }
        val switchedOn =
            ConfigUiState(
                snapshot = ConfigSamples.snapshot(HttpConfigField.entries),
                isLoading = false,
            )
        val switchedOff =
            switchedOn.copy(drafts = mapOf(HttpConfigField.SecurityHeaders to ConfigValue.Flag(false)))

        assertEquals<List<ConfigField>>(
            listOf(
                HttpConfigField.Sts,
                HttpConfigField.StsMaxAge,
                HttpConfigField.CtMaxAge,
                HttpConfigField.ReferrerPolicy,
                HttpConfigField.UnsafeEval,
                HttpConfigField.ReportUrl,
            ),
            rows.map { it.field },
        )
        assertTrue(rows.all { switchedOn.isEnabled(it) })
        assertFalse(rows.any { switchedOff.isEnabled(it) })
    }

    @Test
    fun `the federation tab renders`() {
        render(tab = FEDERATION_TAB, fields = FederationConfigField.entries, name = "federation")
    }

    @Test
    fun `the mrf tab renders`() {
        render(tab = MRF_TAB, fields = MrfConfigField.entries, name = "mrf")
    }

    @Test
    fun `the http tab renders`() {
        render(tab = HTTP_TAB, fields = HttpConfigField.entries, name = "http")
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
