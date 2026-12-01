package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals

class CompleteShortcodeTest {
    @Test
    fun `replaces the typed fragment with the whole shortcode`() {
        val field = TextFieldState("hi :wir", initialSelection = TextRange(7))

        field.completeShortcode(ShortcodeQuery("wir", 3), CustomEmoji("wiredcat", "https://x.test/wiredcat.png"))

        assertEquals("hi :wiredcat: ", field.text.toString())
        assertEquals(TextRange(14), field.selection)
    }
}
