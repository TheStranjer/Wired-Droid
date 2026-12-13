package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.testing.ConfigSamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The label of the row under test. */
private const val LABEL = "setting"

/** What a row whose value has the wrong shape says. */
private const val UNREADABLE = "the app cannot edit a value of this shape; change it on the web."

/** Tests what the scalar config rows show and report. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConfigScalarRowsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the rows reported, in order. */
    private val reported = mutableListOf<ConfigValue>()

    /** Shows [content] in the default theme. */
    private fun show(content: @Composable () -> Unit) {
        compose.setContent { WiredTheme { content() } }
    }

    /** A row model holding [value], offering the sample options. */
    private fun model(value: ConfigValue): ConfigRowModel =
        ConfigRowModel(label = LABEL, value = value, options = ConfigSamples.OPTIONS)

    /** The one text field on screen. */
    private fun field() = compose.onNode(hasSetTextAction())

    /** Checks that the text field draws [text]. */
    private fun assertDrawn(text: String) {
        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text)))
    }

    /** Types [text] over what the field holds. */
    private fun type(text: String) {
        field().performTextReplacement(text)
    }

    /** Taps what says [text]. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    @Test
    fun `the switch reports its new state`() {
        show { ConfigFlagRow(model = model(ConfigValue.Flag(true)), onChange = { reported += it }) }
        val row = compose.onNodeWithContentDescription(LABEL)
        row.assertIsOn()
        row.performClick()
        assertEquals(listOf<ConfigValue>(ConfigValue.Flag(false)), reported)
    }

    @Test
    fun `a number reports only when it parses`() {
        var value by mutableStateOf<ConfigValue>(ConfigValue.Whole(5))
        var isDecimal by mutableStateOf(false)
        show {
            ConfigNumberRow(model = model(value), isDecimal = isDecimal, onChange = { reported += it })
        }
        assertDrawn("5")
        type("12")
        assertEquals(listOf<ConfigValue>(ConfigValue.Whole(12)), reported)
        compose.onNodeWithText("that is not a number").assertDoesNotExist()
        type("1x")
        assertEquals(1, reported.size)
        compose.onNodeWithText("that is not a number").assertIsDisplayed()
        value = ConfigValue.Empty
        compose.waitForIdle()
        assertDrawn("")
        compose.onNodeWithContentDescription(LABEL).assertIsDisplayed()
        compose.onNodeWithText("that is not a number").assertDoesNotExist()
        isDecimal = true
        type("0.5")
        assertEquals(ConfigValue.Decimal(0.5), reported.last())
        type("NaN")
        assertEquals(2, reported.size)
    }

    @Test
    fun `a typed number is kept while it still means the value`() {
        var value by mutableStateOf<ConfigValue>(ConfigValue.Whole(2))
        show {
            ConfigNumberRow(model = model(value), isDecimal = true, onChange = { value = it })
        }
        assertDrawn("2.0")
        type("1.")
        compose.waitForIdle()
        assertEquals(ConfigValue.Decimal(1.0), value)
        assertDrawn("1.")
        value = ConfigValue.Decimal(2.5)
        compose.waitForIdle()
        assertDrawn("2.5")
    }

    @Test
    fun `text reports what is typed`() {
        var kind by mutableStateOf(ConfigKind.Text)
        var value by mutableStateOf<ConfigValue>(ConfigValue.Empty)
        show {
            ConfigTextRow(model = model(value), kind = kind, onChange = { reported += it })
        }
        compose.onNodeWithContentDescription(LABEL).assertIsDisplayed()
        type("hello")
        value = ConfigValue.Text("old")
        kind = ConfigKind.LongText
        compose.waitForIdle()
        assertDrawn("old")
        type("two\nlines")
        assertEquals(listOf<ConfigValue>(ConfigValue.Text("hello"), ConfigValue.Text("two\nlines")), reported)
    }

    /**
     * Checks that the secret field puts [text] on the screen. It reads the laid-out text, which is where a secure
     * field applies its mask.
     */
    private fun assertLaidOut(text: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        field().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }
        val laidOut = layouts.single().layoutInput.text
        assertEquals(text, laidOut.text)
    }

    @Test
    fun `a secret stays hidden until shown`() {
        var value by mutableStateOf<ConfigValue>(ConfigValue.Text("hunter2"))
        show {
            ConfigTextRow(model = model(value), kind = ConfigKind.Secret, onChange = { reported += it })
        }
        assertLaidOut("•••••••")
        tap("[show]")
        assertLaidOut("hunter2")
        tap("[hide]")
        assertLaidOut("•••••••")
        type("swordfish")
        assertEquals(listOf<ConfigValue>(ConfigValue.Text("swordfish")), reported)
        tap("[show]")
        value = ConfigValue.Text("default")
        compose.waitForIdle()
        assertLaidOut("default")
        assertEquals(1, reported.size)
    }

    @Test
    fun `a choice opens its options and reports the picked one`() {
        show { ConfigChoiceRow(model = model(ConfigValue.Text("first")), onChange = { reported += it }) }
        compose.onNodeWithText("second").assertDoesNotExist()
        tap("[first]")
        tap("second")
        assertEquals(listOf<ConfigValue>(ConfigValue.Text("second")), reported)
        compose.onNodeWithText("second").assertDoesNotExist()
    }

    @Test
    fun `a choice with no value says it is not set`() {
        show { ConfigChoiceRow(model = model(ConfigValue.Empty), onChange = { reported += it }) }
        compose.onNodeWithText("[not set]").assertIsDisplayed()
    }

    @Test
    fun `choices toggle options on and off`() {
        var value by mutableStateOf<ConfigValue>(ConfigValue.Items(listOf(ConfigValue.Text("second"))))
        show {
            ConfigChoicesRow(
                model = model(value),
                onChange = { next ->
                    reported += next
                    value = next
                },
            )
        }
        compose.onNodeWithText("[second]").assertIsSelected()
        compose.onNodeWithText("[first]").assertIsNotSelected()
        tap("[first]")
        tap("[second]")
        assertEquals(listOf(items("first", "second"), items("first")), reported)
    }

    @Test
    fun `a choice the server no longer offers is kept`() {
        show { ConfigChoicesRow(model = model(items("gone")), onChange = { reported += it }) }
        tap("[first]")
        assertEquals(listOf(items("first", "gone")), reported)
    }

    /** A list value of the texts [names]. */
    private fun items(vararg names: String): ConfigValue = ConfigValue.Items(names.map { ConfigValue.Text(it) })

    @Test
    fun `a value of another shape is not editable`() {
        show { ConfigFlagRow(model = model(ConfigValue.Text("x")), onChange = { reported += it }) }
        compose.onNodeWithText(UNREADABLE).assertIsDisplayed()
        compose.onNodeWithContentDescription(LABEL).assertDoesNotExist()
    }

    @Test
    fun `every scalar row falls back to the unreadable text`() {
        val foreign = model(ConfigValue.Tuple(emptyList()))
        show {
            Column {
                ConfigNumberRow(model = foreign, isDecimal = false, onChange = { reported += it })
                ConfigTextRow(model = foreign, kind = ConfigKind.Text, onChange = { reported += it })
                ConfigChoiceRow(model = foreign, onChange = { reported += it })
                ConfigChoicesRow(model = foreign, onChange = { reported += it })
                ConfigUnreadableRow(model = foreign)
            }
        }
        compose.onAllNodesWithText(UNREADABLE).assertCountEquals(5)
        field().assertDoesNotExist()
    }

    @Test
    fun `a bare frame shows its label and content`() {
        show {
            Column {
                ConfigRowFrame(label = LABEL) { Text("inside") }
                ConfigEditorFrame(model = ConfigRowModel(label = "other", value = ConfigValue.Empty), shown = "read") {
                    Text(it)
                }
            }
        }
        listOf(LABEL, "inside", "other", "read").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("[changed]").assertDoesNotExist()
        compose.onNodeWithText("[use default]").assertDoesNotExist()
    }

    @Test
    fun `a changed row is marked and can go back to the default`() {
        var resets = 0
        val changed = model(ConfigValue.Flag(true)).copy(description = "what it does", isChanged = true)
        show {
            ConfigFlagRow(model = changed, onChange = { reported += it }, onReset = { resets++ })
        }
        compose.onNodeWithText("[changed]").assertIsDisplayed()
        compose.onNodeWithText("what it does").assertIsDisplayed()
        tap("[use default]")
        assertEquals(1, resets)
    }

    @Test
    fun `a disabled row reports nothing`() {
        val disabled = model(ConfigValue.Flag(true)).copy(isEnabled = false)
        show { ConfigFlagRow(model = disabled, onChange = { reported += it }) }
        val row = compose.onNodeWithContentDescription(LABEL)
        row.assertIsNotEnabled()
        row.performClick()
        assertEquals(emptyList<ConfigValue>(), reported)
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp")
    fun `scalar rows render`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent { WiredTheme(theme) { EveryScalarRow() } }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ConfigScalarRows_${next.name}.png")
        }
    }

    /** One row of each scalar kind and the unreadable one, the first changed and the last editor disabled. */
    @Composable
    private fun EveryScalarRow() {
        Column {
            ConfigFlagRow(
                model = sample("registrations open", ConfigKind.Flag).copy(isChanged = true),
                onChange = {},
                onReset = {},
            )
            ConfigNumberRow(model = sample("post length", ConfigKind.Whole), isDecimal = false, onChange = {})
            ConfigNumberRow(model = sample("sample rate", ConfigKind.Decimal), isDecimal = true, onChange = {})
            ConfigTextRow(model = sample("name", ConfigKind.Text), kind = ConfigKind.Text, onChange = {})
            ConfigTextRow(model = sample("description", ConfigKind.LongText), kind = ConfigKind.LongText, onChange = {})
            ConfigTextRow(model = sample("secret key", ConfigKind.Secret), kind = ConfigKind.Secret, onChange = {})
            ConfigChoiceRow(model = sample("default scope", ConfigKind.Choice), onChange = {})
            ConfigChoicesRow(model = sample("features", ConfigKind.Choices).copy(isEnabled = false), onChange = {})
            ConfigUnreadableRow(model = sample("mystery", ConfigKind.TextMap))
        }
    }

    /** A row model named [label] holding the sample value of [kind]. */
    private fun sample(
        label: String,
        kind: ConfigKind,
    ): ConfigRowModel =
        ConfigRowModel(
            label = label,
            value = ConfigSamples.value(kind),
            description = "what the server says about it",
            options = ConfigSamples.OPTIONS,
        )
}
