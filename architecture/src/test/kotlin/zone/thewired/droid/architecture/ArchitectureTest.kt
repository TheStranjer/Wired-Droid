package zone.thewired.droid.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The layering, isolation and naming rules of docs/ARCHITECTURE.md, checked
 * against every Kotlin source file. Each failure names the files that broke
 * the rule and the decision it comes from.
 */
class ArchitectureTest {
    private val project: KoScope = Konsist.scopeFromProject()

    private val production: List<KoFileDeclaration> =
        project.files.filterNot { it.path.contains("/src/test/") || it.path.contains("/build-logic/") }

    private fun inModule(prefix: String): List<KoFileDeclaration> =
        production.filter { it.moduleName.startsWith(prefix) }

    private fun List<KoFileDeclaration>.paths(): List<String> = map { it.path.substringAfter("wired-droid/") }

    private fun assertNone(
        rule: String,
        offenders: List<KoFileDeclaration>,
    ) = assertTrue(offenders.isEmpty(), "$rule\n  ${offenders.paths().joinToString("\n  ")}")

    @Test
    fun `pure modules never import android or androidx (decision 2)`() {
        val pure = PURE_MODULES.flatMap { inModule(it) }
        assertNone(
            "Pure Kotlin modules must not depend on Android:",
            pure.filter { file ->
                file.imports.any { it.name.startsWith("android.") || it.name.startsWith("androidx.") }
            },
        )
    }

    @Test
    fun `core never imports a protocol module (decision 3)`() {
        assertNone(
            "core/ must not import protocol/:",
            inModule("core").filter { file -> file.imports.any { it.name.startsWith("$ROOT.protocol.") } },
        )
    }

    @Test
    fun `core never names a protocol or a server brand (decision 3)`() {
        assertNone(
            "core/ must not name a protocol or server software:",
            inModule("core").filter { BRANDS.containsMatchIn(it.text) },
        )
    }

    @Test
    fun `features never import a protocol module (decision 3)`() {
        assertNone(
            "feature/ must reach protocols through core/protocol only:",
            inModule("feature").filter { file -> file.imports.any { it.name.startsWith("$ROOT.protocol.") } },
        )
    }

    @Test
    fun `protocol modules never import each other (decision 3)`() {
        assertNone(
            "A protocol module must not import another protocol module:",
            inModule("protocol").filter { file ->
                val own =
                    file.packagee
                        ?.name
                        .orEmpty()
                        .split('.')
                        .take(PROTOCOL_PACKAGE_DEPTH)
                        .joinToString(".")
                file.imports.any { it.name.startsWith("$ROOT.protocol.") && !it.name.startsWith(own) }
            },
        )
    }

    @Test
    fun `colour literals live only in the design system (decision 9)`() {
        assertNone(
            "Color(0x...) is allowed only in core/designsystem:",
            production.filter { file ->
                !file.moduleName.startsWith("core/designsystem") && COLOR_LITERAL.containsMatchIn(file.text)
            },
        )
    }

    @Test
    fun `dialogs, menus and sheets keep the app's text size (decision 9)`() {
        assertNone(
            "Use WiredAlertDialog, WiredDropdownMenu or WiredModalBottomSheet from core/designsystem:",
            production.filter { file ->
                !file.moduleName.startsWith("core/designsystem") &&
                    file.imports.any { WINDOW_COMPOSABLE.matches(it.name) }
            },
        )
    }

    @Test
    fun `user-facing text comes from string resources (decision 10)`() {
        assertNone(
            "Literal user-facing text; put it in strings.xml and use stringResource():",
            production.filter { LITERAL_UI_TEXT.containsMatchIn(it.text) },
        )
    }

    @Test
    fun `every file's package matches its directory`() {
        assertNone(
            "Package does not match the directory:",
            project.files.filter { file -> file.packagee?.hasMatchingPath == false },
        )
    }

    @Test
    fun `Compose tests use WiredComposeRule, which explains its failures`() {
        assertNone(
            "Make the rule with WiredComposeRule() or WiredComposeRule.forActivity() (core/composetesting):",
            project.files.filter { file ->
                !file.moduleName.startsWith("core/composetesting") &&
                    file.imports.any { COMPOSE_RULE_FACTORY.matches(it.name) }
            },
        )
    }

    @Test
    fun `test classes end with Test`() {
        val badNames =
            project.files
                .asSequence()
                .filter { it.path.contains("/src/test/") && !it.path.contains("/build-logic/") }
                .flatMap { it.classes() }
                .filter { it.isTopLevel && !it.name.endsWith("Test") }
                .toList()
        assertTrue(badNames.isEmpty(), "Top-level test classes must end with Test: ${badNames.map { it.name }}")
    }

    private companion object {
        const val ROOT = "zone.thewired.droid"

        /** Compose's own test rule factories; only core/composetesting may call them. */
        val COMPOSE_RULE_FACTORY =
            Regex("""androidx\.compose\.ui\.test\.junit4\.(?:v2\.)?create(?:Android|Empty)?ComposeRule""")

        /** `zone.thewired.droid.protocol.<name>`. */
        const val PROTOCOL_PACKAGE_DEPTH = 5

        val PURE_MODULES =
            listOf(
                "core/emoji",
                "core/logging",
                "core/model",
                "core/nowplaying",
                "core/protocol",
                "core/ranking",
                "core/richtext",
                "core/testing",
                "core/trackinfo",
                "protocol",
            )
        val BRANDS = Regex("""(?i)activity\s*pub|mastodon|pleroma|akkoma|misskey|matrix|nodeinfo""")
        val COLOR_LITERAL = Regex("""\bColor\(\s*0x""")

        /** Material 3 composables that draw in their own window and so drop the app's text size. */
        val WINDOW_COMPOSABLE = Regex("""androidx\.compose\.material3\.(?:AlertDialog|DropdownMenu|ModalBottomSheet)""")
        val LITERAL_UI_TEXT =
            Regex(
                """\b(?:Text|contentDescription\s*=|text\s*=|label\s*=|placeholder\s*=)\s*\(?\s*"[^"$]*[A-Za-z]{2}""",
            )
    }
}
