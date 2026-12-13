package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.saveable.SaverScope
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TimelineKindSaverTest {
    private fun save(kind: TimelineKind): String? = with(timelineKindSaver) { SaverScope { true }.save(kind) }

    @Test
    fun `saves and restores each switchable timeline`() {
        listOf(
            TimelineKind.Home,
            TimelineKind.Local,
            TimelineKind.Federated,
            TimelineKind.Connected,
            TimelineKind.Trending,
        ).forEach { kind ->
            assertEquals(kind, timelineKindSaver.restore(assertNotNull(save(kind))))
        }
    }

    @Test
    fun `saves and restores a list timeline with its title`() {
        val list = TimelineKind.List("7", "friends\nand family")
        assertEquals(list, timelineKindSaver.restore(assertNotNull(save(list))))
    }

    @Test
    fun `saves nothing for a hashtag or the bookmarks`() {
        assertNull(save(TimelineKind.Hashtag("wired")))
        assertNull(save(TimelineKind.Bookmarks))
    }

    @Test
    fun `restores nothing from an unknown name`() {
        assertNull(timelineKindSaver.restore("lists"))
    }
}
