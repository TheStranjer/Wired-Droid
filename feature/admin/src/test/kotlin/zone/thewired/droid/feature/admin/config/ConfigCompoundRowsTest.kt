package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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

/** The label of the row under test. */
private const val LABEL = "setting"

/** What a row whose value has the wrong shape says. */
private const val UNREADABLE = "the app cannot edit a value of this shape; change it on the web."

/** What an empty list or map says. */
private const val NOTHING = "nothing listed."

/** The label of the switch that limits a rate. */
private const val LIMITED = "limited"

/** The label of the switch that splits a rate. */
private const val SPLIT = "signed-in users get their own limit"

/** Tests what the compound config rows and the row dispatcher show and report. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConfigCompoundRowsTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the rows reported, in order. */
    private val reported = mutableListOf<ConfigValue>()

    /** The value of the row under test, which follows what the row reports. */
    private var value by mutableStateOf<ConfigValue>(ConfigValue.Empty)

    /** Notes that a row reported [next] and shows it. */
    private fun record(next: ConfigValue) {
        reported += next
        value = next
    }

    /** Shows [content] in the default theme. */
    private fun show(content: @Composable () -> Unit) {
        compose.setContent { WiredTheme { content() } }
    }

    /** A row model holding [held]. */
    private fun model(held: ConfigValue): ConfigRowModel = ConfigRowModel(label = LABEL, value = held)

    /** Taps what says [text]. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    /** Taps the button that removes the entry [name]. */
    private fun remove(name: String) {
        compose.onNodeWithContentDescription("remove $name").performClick()
    }

    /** Types [text] into the field labelled [label]. */
    private fun enter(
        label: String,
        text: String,
    ) {
        compose.onNodeWithText(label).performTextInput(text)
    }

    /** Replaces the text of the field at [index] among those labelled [label] with [text]. */
    private fun replace(
        label: String,
        index: Int,
        text: String,
    ) {
        compose.onAllNodesWithText(label)[index].performTextReplacement(text)
    }

    /** A text value of [text]. */
    private fun text(text: String): ConfigValue = ConfigValue.Text(text)

    /** A list of the texts [names]. */
    private fun items(vararg names: String): ConfigValue = ConfigValue.Items(names.map { text(it) })

    /** A tuple of the texts [first] and [second]. */
    private fun pair(
        first: String,
        second: String,
    ): ConfigValue = ConfigValue.Tuple(listOf(text(first), text(second)))

    /** A rate limit of [requests] every [window] milliseconds, as a tuple. */
    private fun limit(
        window: Long,
        requests: Long,
    ): ConfigValue = ConfigValue.Tuple(listOf(ConfigValue.Whole(window), ConfigValue.Whole(requests)))

    /** The names and texts [entries] as map values. */
    private fun entries(vararg entries: Pair<String, String>): Map<String, ConfigValue> =
        entries.associate { (name, held) -> name to text(held) }

    @Test
    fun `a list adds and removes items`() {
        value = items("one", "two")
        show { ConfigListRow(model = model(value), onChange = ::record) }
        compose.onNodeWithText(NOTHING).assertDoesNotExist()
        enter("new entry", " three ")
        tap("[add]")
        assertEquals(items("one", "two", "three"), value)
        compose.onNodeWithText(" three ").assertDoesNotExist()
        remove("one")
        assertEquals(items("two", "three"), value)
        assertEquals(2, reported.size)
    }

    @Test
    fun `a blank entry is not added`() {
        show { ConfigListRow(model = model(value), onChange = ::record) }
        compose.onNodeWithText(NOTHING).assertIsDisplayed()
        tap("[add]")
        enter("new entry", "   ")
        tap("[add]")
        assertEquals(emptyList<ConfigValue>(), reported)
    }

    @Test
    fun `a pair reports both halves`() {
        show { ConfigPairRow(model = model(value), labels = PairLabels.NameAddress, onChange = ::record) }
        enter("name", "Wired")
        enter("address", "admin@example.social")
        assertEquals(listOf(pair("Wired", ""), pair("Wired", "admin@example.social")), reported)
    }

    @Test
    fun `a pair list adds a domain with or without a reason`() {
        show { ConfigPairListRow(model = model(value), labels = PairLabels.DomainReason, onChange = ::record) }
        compose.onNodeWithText(NOTHING).assertIsDisplayed()
        enter("reason", "no domain")
        tap("[add]")
        assertEquals(emptyList<ConfigValue>(), reported)
        compose.onNodeWithText("no domain").performTextReplacement("")
        enter("domain", "spam.example")
        tap("[add]")
        assertEquals(items("spam.example"), value)
        enter("domain", "bad.example")
        enter("reason", "abuse")
        tap("[add]")
        assertEquals(ConfigValue.Items(listOf(text("spam.example"), pair("bad.example", "abuse"))), value)
        compose.onNodeWithText("— abuse").assertIsDisplayed()
        remove("spam.example")
        assertEquals(ConfigValue.Items(listOf(pair("bad.example", "abuse"))), value)
    }

    @Test
    fun `a map edits keeps its type`() {
        value = ConfigValue.Dictionary(entries("verify" to "peer"))
        show { ConfigMapRow(model = model(value), onChange = ::record) }
        enter("name", "depth")
        enter("value", "2")
        tap("[add]")
        assertEquals(ConfigValue.Dictionary(entries("verify" to "peer", "depth" to "2")), value)
        enter("name", "verify")
        enter("value", "none")
        tap("[add]")
        assertEquals(ConfigValue.Dictionary(entries("verify" to "none", "depth" to "2")), value)
        remove("depth")
        assertEquals(ConfigValue.Dictionary(entries("verify" to "none")), value)
        value = ConfigValue.Keyword(entries("verify" to "peer"))
        compose.waitForIdle()
        remove("verify")
        assertEquals(ConfigValue.Keyword(emptyMap()), value)
        compose.onNodeWithText(NOTHING).assertIsDisplayed()
        value = ConfigValue.Items(emptyList())
        compose.waitForIdle()
        enter("name", "depth")
        tap("[add]")
        assertEquals(ConfigValue.Keyword(entries("depth" to "")), value)
    }

    @Test
    fun `a rate turns on splits and turns off`() {
        show { ConfigRateRow(model = model(value), onChange = ::record) }
        compose.onNodeWithText(SPLIT).assertDoesNotExist()
        tap(LIMITED)
        assertEquals(limit(1_000, 10), value)
        compose.onNodeWithText("signed out").assertDoesNotExist()
        tap(SPLIT)
        assertEquals(ConfigValue.Items(listOf(limit(1_000, 10), limit(1_000, 10))), value)
        compose.onNodeWithText("signed out").assertIsDisplayed()
        compose.onNodeWithText("signed in").assertIsDisplayed()
        replace(label = "requests", index = 1, text = "30")
        assertEquals(ConfigValue.Items(listOf(limit(1_000, 10), limit(1_000, 30))), value)
        replace(label = "every (milliseconds)", index = 1, text = "2000")
        assertEquals(ConfigValue.Items(listOf(limit(1_000, 10), limit(2_000, 30))), value)
        replace(label = "requests", index = 0, text = "5")
        replace(label = "every (milliseconds)", index = 0, text = "500")
        assertEquals(ConfigValue.Items(listOf(limit(500, 5), limit(2_000, 30))), value)
        tap(SPLIT)
        assertEquals(limit(500, 5), value)
        tap(LIMITED)
        assertEquals(ConfigValue.Empty, value)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `disabled compound rows take no input`() {
        val list = model(items("one")).copy(isEnabled = false)
        val rate = model(limit(1_000, 10)).copy(isEnabled = false)
        show {
            Column {
                ConfigListRow(model = list, onChange = ::record)
                ConfigRateRow(model = rate, onChange = ::record)
            }
        }
        compose.onNodeWithContentDescription("remove one").assertIsNotEnabled()
        compose.onNodeWithText("new entry").assertIsNotEnabled()
        compose.onNodeWithText("[add]").assertIsNotEnabled()
        compose.onNodeWithText(LIMITED).assertIsNotEnabled()
        compose.onNodeWithText(SPLIT).assertIsNotEnabled()
        compose.onNodeWithText("requests").assertIsNotEnabled()
        compose.onNodeWithText("every (milliseconds)").assertIsNotEnabled()
    }

    @Test
    fun `disabled pair and map rows take no input`() {
        val pairs = model(items("spam.example")).copy(isEnabled = false)
        val both = model(pair("a", "b")).copy(isEnabled = false)
        show {
            Column {
                ConfigPairRow(model = both, labels = PairLabels.PatternReplacement, onChange = ::record)
                ConfigPairListRow(model = pairs, labels = PairLabels.DomainReason, onChange = ::record)
            }
        }
        listOf("pattern", "replacement", "domain", "reason", "[add]")
            .forEach { compose.onNodeWithText(it).assertIsNotEnabled() }
        compose.onNodeWithContentDescription("remove spam.example").assertIsNotEnabled()
    }

    @Test
    fun `every compound row falls back to the unreadable text`() {
        val foreign = model(ConfigValue.Flag(true))
        show {
            Column {
                ConfigListRow(model = foreign, onChange = ::record)
                ConfigPairRow(model = foreign, labels = PairLabels.NameValue, onChange = ::record)
                ConfigPairListRow(model = foreign, labels = PairLabels.NameValue, onChange = ::record)
                ConfigMapRow(model = foreign, onChange = ::record)
                ConfigRateRow(model = foreign, onChange = ::record)
            }
        }
        compose.onAllNodesWithText(UNREADABLE).assertCountEquals(5)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `every kind has an editor`() {
        var kind by mutableStateOf(ConfigKind.Flag)
        var resets = 0
        show {
            key(kind) {
                ConfigFieldRow(
                    kind = kind,
                    model =
                        ConfigRowModel(
                            label = kind.name,
                            value = ConfigSamples.value(kind),
                            options = ConfigSamples.OPTIONS,
                        ),
                    onChange = ::record,
                    onReset = { resets++ },
                )
            }
        }
        ConfigKind.entries.forEach { next ->
            kind = next
            compose.waitForIdle()
            compose.onNodeWithText(next.name).assertIsDisplayed()
            compose.onNodeWithText(UNREADABLE).assertDoesNotExist()
        }
        tap("[use default]")
        assertEquals(1, resets)
    }

    @Test
    @Config(qualifiers = "w360dp-h1800dp")
    fun `compound rows render`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent { WiredTheme(theme) { EveryCompoundRow() } }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ConfigCompoundRows_${next.name}.png")
        }
    }

    /** One row of each compound kind, holding its sample value. */
    @Composable
    private fun EveryCompoundRow() {
        Column {
            val kinds =
                listOf(
                    ConfigKind.TextList,
                    ConfigKind.TextPair,
                    ConfigKind.PairList,
                    ConfigKind.Rate,
                    ConfigKind.TextMap,
                )
            kinds.forEach { kind ->
                ConfigFieldRow(
                    kind = kind,
                    model = ConfigRowModel(label = kind.name, value = ConfigSamples.value(kind)),
                    onChange = {},
                    labels = PairLabels.DomainReason,
                )
            }
        }
    }
}
