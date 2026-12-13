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
import zone.thewired.droid.core.protocol.admin.JobQueueConfigField
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the job queues tab. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class JobQueuesTabTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `every job queue field has exactly one row`() {
        assertEquals<List<ConfigField>>(JobQueueConfigField.entries, JOB_QUEUES_TAB.rows.map { it.field })
    }

    @Test
    fun `the job queues tab sits between mailer and monitoring`() {
        val index = CONFIG_TABS.indexOf(JOB_QUEUES_TAB)

        assertEquals(CONFIG_TABS.indexOf(MAILER_TAB) + 1, index)
        assertEquals(CONFIG_TABS.indexOf(MONITORING_TAB) - 1, index)
    }

    @Test
    fun `the job queues tab renders`() {
        val state = ConfigUiState(snapshot = ConfigSamples.snapshot(JobQueueConfigField.entries), isLoading = false)
        compose.setContent {
            WiredTheme {
                ConfigScreen(
                    state = state,
                    handle = "@admin@example.social",
                    actions = ConfigActions(),
                    tabs = ConfigTabList(listOf(JOB_QUEUES_TAB)),
                )
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Config_job_queues.png")
    }
}
