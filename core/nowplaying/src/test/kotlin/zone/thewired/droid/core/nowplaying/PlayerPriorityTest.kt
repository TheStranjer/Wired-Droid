package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals

/** How [PlayerPriority] ranks players. */
class PlayerPriorityTest {
    @Test
    fun `ranks players by tier`() {
        val priority = PlayerPriority()
        val bestFirst =
            listOf(
                "com.spotify.music",
                "com.google.android.apps.youtube.music",
                "com.google.android.youtube",
                "de.danoeh.antennapod",
                "org.y20k.transistor",
                "com.example.player",
                "org.telegram.messenger",
            )

        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), bestFirst.map { priority.rank(it) })
    }

    @Test
    fun `puts the listed packages first`() {
        val priority = PlayerPriority(listOf("org.schabi.newpipe"))

        assertEquals(0, priority.rank("org.schabi.newpipe"))
        assertEquals(1, priority.rank("com.spotify.music"))
    }
}
