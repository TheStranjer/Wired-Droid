package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.PlayerCatalogue
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.isIgnored

/** The mode of [player]: the reader's choice, else the catalogue default. */
internal fun AutoScrobbleSettings.modeOf(player: String): PlayerMode =
    playerModes[player] ?: PlayerCatalogue.profile(player).defaultMode

/**
 * The apps an account takes listens from when it is first switched on: every app, known or seen, that is not off or
 * ignored.
 */
internal fun AutoScrobbleSettings.defaultPlayers(): Set<String> =
    (PlayerCatalogue.known.asSequence().map { it.packageName } + seenPlayers)
        .filterNot { PlayerCatalogue.profile(it).isIgnored }
        .filter { modeOf(it) != PlayerMode.Never }
        .toSet()

/** These settings opted in, with each of [accounts] (storage keys) given [defaultPlayers] unless it has a list. */
internal fun AutoScrobbleSettings.enabledFor(accounts: Collection<String>): AutoScrobbleSettings {
    val players = defaultPlayers()
    val added = accounts.filterNot { it in accountPlayers }.associateWith { players }
    return copy(optIn = AutoScrobbleOptIn.On, accountPlayers = accountPlayers + added)
}
