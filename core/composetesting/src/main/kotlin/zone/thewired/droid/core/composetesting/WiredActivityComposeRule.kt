package zone.thewired.droid.core.composetesting

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import zone.thewired.droid.core.testing.FailureDiagnostics

/**
 * A [WiredComposeRule] that launches an activity of type [A] and tests the
 * Compose content it shows; make it with [WiredComposeRule.forActivity].
 */
public class WiredActivityComposeRule<A : ComponentActivity> internal constructor(
    private val compose: AndroidComposeTestRule<*, A>,
    diagnostics: FailureDiagnostics = FailureDiagnostics(),
) : WiredComposeRule(compose = compose, diagnostics = diagnostics) {
    /** The activity the rule launched. */
    public val activity: A
        get() = compose.activity
}
