package zone.thewired.droid.core.composetesting

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.printToString
import org.junit.runner.Description
import org.junit.runners.model.Statement
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.testing.FailureDiagnostics

/**
 * The Compose test rule every UI test uses: the v2 rule of
 * `androidx.compose.ui.test.junit4.v2`, plus [diagnostics]. A passing test
 * prints nothing; a failing one prints what was on the screen (the semantics
 * tree of every window) next to the trace, the live coroutines and the threads,
 * so a test that timed out waiting for something says why.
 *
 * Pass [log] wherever the code under test takes a `LogSink`.
 */
public open class WiredComposeRule(
    private val compose: ComposeContentTestRule = createComposeRule(),
    /** What the rule prints when a test fails; add sections or follow other logs through it. */
    public val diagnostics: FailureDiagnostics = FailureDiagnostics(),
) : ComposeContentTestRule by compose {
    init {
        diagnostics.section(title = "screen") { screen() }
    }

    /** Where the code under test writes its breadcrumbs, the trace of the report. */
    public val log: LogSink
        get() = diagnostics.log

    /**
     * Runs [base] inside the Compose rule, with the diagnostics inside it so the screen still
     * exists, after putting Compose's main UI dispatcher back to idle ([UiDispatcherReset]).
     */
    override fun apply(
        base: Statement,
        description: Description,
    ): Statement {
        val inner = compose.apply(diagnostics.apply(base, description), description)
        return object : Statement() {
            override fun evaluate() {
                UiDispatcherReset.reset()
                inner.evaluate()
            }
        }
    }

    /**
     * The semantics tree of every root on screen, or why there is none, without the
     * attributes that only say how a node is drawn or which actions it takes.
     */
    private fun screen(): String =
        try {
            onAllNodes(isRoot(), useUnmergedTree = true)
                .printToString(maxDepth = Int.MAX_VALUE)
                .lineSequence()
                .filterNot { DRAWING.containsMatchIn(it) }
                .joinToString(separator = "\n")
        } catch (none: IllegalStateException) {
            "(no Compose content: ${none.message.orEmpty()})"
        }

    /** Other ways to make the rule. */
    public companion object {
        /** Lines of the printed tree that say nothing about what the screen shows. */
        private val DRAWING =
            Regex(
                """^Printing with|""" +
                    """^[\s|]*(?:Actions|Shape|BackgroundColor|Focused|MergeDescendants|IsTraversalGroup) = """,
            )

        /** A rule that launches [activity] and tests the Compose content it shows. */
        public fun <A : ComponentActivity> forActivity(activity: Class<A>): WiredActivityComposeRule<A> =
            WiredActivityComposeRule(compose = createAndroidComposeRule(activity))
    }
}
