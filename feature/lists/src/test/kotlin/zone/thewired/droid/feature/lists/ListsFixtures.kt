package zone.thewired.droid.feature.lists

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.SampleData

/** The lists and accounts the screen and route tests show. */
internal object ListsFixtures {
    val friends = TimelineList("7", "friends")
    val music = TimelineList("8", "music")
    val ada = author(id = "1", name = "Ada")
    val bob = author(id = "2", name = "Bob")
    val carol = author(id = "3", name = "Carol")

    /** An account without pictures, so nothing is fetched to draw it. */
    private fun author(
        id: String,
        name: String,
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emptyList())
}
