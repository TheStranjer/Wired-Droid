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

    /** Account `a`, on, taking two apps. */
    private val on = settings.copy(accountPlayers = mapOf("a" to setOf("app.one", "app.two")))

    /** [on] with both apps named. */
    private val named = on.copy(accountNamedPlayers = mapOf("a" to setOf("app.one", "app.two")))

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

    @Test
    fun `adds and removes a named app`() {
        val added = on.withAccountPlayerNamed(account = "a", player = "app.one", isNamed = true)
        val removed = named.withAccountPlayerNamed(account = "a", player = "app.one", isNamed = false)

        assertEquals(mapOf("a" to setOf("app.one")), added.accountNamedPlayers)
        assertEquals(mapOf("a" to setOf("app.two")), removed.accountNamedPlayers)
    }

    @Test
    fun `names nothing for an account that is off`() {
        val unchanged = on.withAccountPlayerNamed(account = "b", player = "app.one", isNamed = true)

        assertEquals(on, unchanged)
    }

    @Test
    fun `drops an account's empty set of names`() {
        val one = on.copy(accountNamedPlayers = mapOf("a" to setOf("app.one")))

        val emptied = one.withAccountPlayerNamed(account = "a", player = "app.one", isNamed = false)

        assertEquals(on, emptied)
    }

    @Test
    fun `forgets the names of an account switched off`() {
        val off = named.withAccountOn(account = "a", isOn = false)

        assertEquals(emptyMap(), off.accountNamedPlayers)
    }

    @Test
    fun `forgets the name of an app no longer taken`() {
        val unticked = named.withAccountPlayer(account = "a", player = "app.one", isAllowed = false)

        assertEquals(mapOf("a" to setOf("app.two")), unticked.accountNamedPlayers)
    }
}
