package zone.thewired.droid.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every text colour of every theme clears WCAG AA (4.5:1) against both backgrounds. */
class WiredColorsContrastTest {
    @Test
    fun `text colours clear 4_5 to 1 on the background and on bars`() {
        val failures =
            ThemeName.entries.flatMap { theme ->
                val colors = Palettes.forTheme(theme)
                textColors(colors).flatMap { (name, text) ->
                    listOf("background" to colors.background, "barBackground" to colors.barBackground)
                        .filter { (_, background) -> contrast(text, background) < MINIMUM }
                        .map { (backgroundName, _) -> "$theme.$name on $backgroundName" }
                }
            }
        assertTrue(failures.isEmpty(), "Below 4.5:1: $failures")
    }

    @Test
    fun `borders clear 3 to 1 on the background`() {
        val failures =
            ThemeName.entries.filter { theme ->
                val colors = Palettes.forTheme(theme)
                contrast(colors.borderIdle, colors.background) < BORDER_MINIMUM ||
                    contrast(colors.borderFocus, colors.background) < BORDER_MINIMUM
            }
        assertTrue(failures.isEmpty(), "Borders below 3:1: $failures")
    }

    @Test
    fun `icon and focus colours clear 3 to 1 on the background and on bars`() {
        val failures =
            ThemeName.entries.flatMap { theme ->
                val colors = Palettes.forTheme(theme)
                listOf("iconIdle" to colors.iconIdle, "borderFocus" to colors.borderFocus).flatMap { (name, icon) ->
                    listOf("background" to colors.background, "barBackground" to colors.barBackground)
                        .filter { (_, background) -> contrast(icon, background) < BORDER_MINIMUM }
                        .map { (backgroundName, _) -> "$theme.$name on $backgroundName" }
                }
            }
        assertTrue(failures.isEmpty(), "Below 3:1: $failures")
    }

    @Test
    fun `visibility colours clear 3 to 1 on the background and on bars`() {
        val failures =
            ThemeName.entries.flatMap { theme ->
                val colors = Palettes.forTheme(theme)
                listOf(
                    "visibilityPublic" to colors.visibilityPublic,
                    "visibilityUnlisted" to colors.visibilityUnlisted,
                    "visibilityFollowers" to colors.visibilityFollowers,
                    "visibilityLocal" to colors.visibilityLocal,
                    "visibilityDirect" to colors.visibilityDirect,
                ).flatMap { (name, colour) ->
                    listOf("background" to colors.background, "barBackground" to colors.barBackground)
                        .filter { (_, background) -> contrast(colour, background) < BORDER_MINIMUM }
                        .map { (backgroundName, _) -> "$theme.$name on $backgroundName" }
                }
            }
        assertTrue(failures.isEmpty(), "Below 3:1: $failures")
    }

    private fun textColors(colors: WiredColors): List<Pair<String, Color>> =
        listOf(
            "foreground" to colors.foreground,
            "dim" to colors.dim,
            "accent" to colors.accent,
            "barForeground" to colors.barForeground,
            "ok" to colors.ok,
            "warn" to colors.warn,
            "error" to colors.error,
        )

    private fun contrast(
        first: Color,
        second: Color,
    ): Double {
        val lighter = maxOf(first.luminance(), second.luminance()).toDouble()
        val darker = minOf(first.luminance(), second.luminance()).toDouble()
        return (lighter + FLARE) / (darker + FLARE)
    }

    private companion object {
        const val MINIMUM = 4.5
        const val BORDER_MINIMUM = 3.0
        const val FLARE = 0.05
    }
}
