package zone.thewired.droid.feature.compose

import kotlin.test.Test
import kotlin.test.assertEquals

/** How many buttons the tool row draws. */
class ComposeToolsTest {
    @Test
    fun `a new post with Markdown and polls has eight tools`() {
        assertEquals(
            expected = 8,
            actual = ComposeUiState(isMarkdownAvailable = true, isPollAvailable = true).toolCount(),
        )
    }

    @Test
    fun `a new post without Markdown or polls has six tools`() {
        assertEquals(
            expected = 6,
            actual = ComposeUiState(isMarkdownAvailable = false, isPollAvailable = false).toolCount(),
        )
    }

    @Test
    fun `an edit without Markdown or polls has four tools`() {
        val state = ComposeUiState(isLoadingEdit = true, isMarkdownAvailable = false, isPollAvailable = false)
        assertEquals(expected = 4, actual = state.toolCount())
    }

    @Test
    fun `an edit with Markdown and polls has six tools`() {
        val state = ComposeUiState(isLoadingEdit = true, isMarkdownAvailable = true, isPollAvailable = true)
        assertEquals(expected = 6, actual = state.toolCount())
    }
}
