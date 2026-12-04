package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.PlayerMode
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The choices the auto-scrobble screens share. */
class AutoScrobbleChoicesTest {
    private val settings =
        AutoScrobbleSettings(
            playerModes =
                mapOf(
                    "com.example.asked" to PlayerMode.Ask,
                    "org.telegram.messenger" to PlayerMode.Always,
                ),
            seenPlayers = setOf("com.example.asked", "com.example.unset"),
        )

    @Test
    fun `defaults to every app that is neither off nor ignored`() {
        val players = settings.defaultPlayers()

        assertContains(players, "com.spotify.music")
        assertContains(players, "com.google.android.youtube")
        assertContains(players, "com.example.asked")
        assertFalse("de.danoeh.antennapod" in players)
        assertFalse("org.telegram.messenger" in players)
        assertFalse("com.example.unset" in players)
    }

    @Test
    fun `gives the defaults only to accounts without a list`() {
        val existing = mapOf("a" to setOf("com.spotify.music"))

        val enabled = settings.copy(accountPlayers = existing).enabledFor(listOf("a", "b"))

        assertEquals(AutoScrobbleOptIn.On, enabled.optIn)
        assertEquals(existing + ("b" to settings.defaultPlayers()), enabled.accountPlayers)
    }
}
