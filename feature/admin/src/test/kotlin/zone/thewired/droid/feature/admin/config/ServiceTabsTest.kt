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
import zone.thewired.droid.core.protocol.admin.MailerConfigField
import zone.thewired.droid.core.protocol.admin.MonitoringConfigField
import zone.thewired.droid.core.protocol.admin.OtherConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the mailer, monitoring and other tabs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ServiceTabsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every mailer monitoring and other field has exactly one row`() {
        assertEquals<List<ConfigField>>(
            MailerConfigField.entries + MonitoringConfigField.entries + OtherConfigField.entries,
            (MAILER_TAB.rows + MONITORING_TAB.rows + OTHER_TAB.rows).map { it.field },
        )
    }

    @Test
    fun `mailer rows follow the send email switch`() {
        val rows = MAILER_TAB.rows.filter { it.parent == MailerConfigField.Enabled }
        val switchedOn =
            ConfigUiState(
                snapshot = ConfigSamples.snapshot(MailerConfigField.entries),
                isLoading = false,
            )
        val switchedOff = switchedOn.copy(drafts = mapOf(MailerConfigField.Enabled to ConfigValue.Flag(false)))

        assertEquals<List<ConfigField>>(
            MailerConfigField.entries.dropWhile { it != MailerConfigField.Adapter },
            rows.map { it.field },
        )
        assertTrue(rows.all { switchedOn.isEnabled(it) })
        assertFalse(rows.any { switchedOff.isEnabled(it) })
    }

    @Test
    fun `the mailer tab renders`() {
        render(tab = MAILER_TAB, fields = MailerConfigField.entries, name = "mailer")
    }

    @Test
    fun `the monitoring tab renders`() {
        render(tab = MONITORING_TAB, fields = MonitoringConfigField.entries, name = "monitoring")
    }

    @Test
    fun `the other tab renders`() {
        render(tab = OTHER_TAB, fields = OtherConfigField.entries, name = "other")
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
