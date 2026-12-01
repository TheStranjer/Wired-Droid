package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals

class VisibilityGlyphTest {
    @Test
    fun `maps every visibility to its glyph`() {
        val expected =
            mapOf(
                Visibility.Public to Glyph.VisibilityPublic,
                Visibility.Unlisted to Glyph.VisibilityUnlisted,
                Visibility.FollowersOnly to Glyph.VisibilityPrivate,
                Visibility.Direct to Glyph.VisibilityDirect,
                Visibility.LocalOnly to Glyph.Home,
            )
        assertEquals(Visibility.entries.toSet(), expected.keys)
        expected.forEach { (visibility, glyph) -> assertEquals(glyph, visibility.glyph()) }
    }
}
