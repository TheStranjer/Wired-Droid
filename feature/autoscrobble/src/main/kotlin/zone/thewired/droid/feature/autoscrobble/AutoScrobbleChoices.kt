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

/**
 * These settings with the app [player] set to [mode]. An app turned on from off joins every account that is on; an
 * app turned off stays in the lists, since its mode already stops it.
 */
internal fun AutoScrobbleSettings.withPlayerMode(
    player: String,
    mode: PlayerMode,
): AutoScrobbleSettings {
    val isTurnedOn = modeOf(player) == PlayerMode.Never && mode != PlayerMode.Never
    val lists = if (isTurnedOn) accountPlayers.mapValues { (_, players) -> players + player } else accountPlayers
    return copy(playerModes = playerModes + (player to mode), accountPlayers = lists)
}

/** These settings with [account] (a storage key) taking listens, as [enabledFor] gives it, or none at all. */
internal fun AutoScrobbleSettings.withAccountOn(
    account: String,
    isOn: Boolean,
): AutoScrobbleSettings = if (isOn) enabledFor(listOf(account)) else copy(accountPlayers = accountPlayers - account)

/** These settings with [player] allowed or not for [account]; unchanged when the account is off. */
internal fun AutoScrobbleSettings.withAccountPlayer(
    account: String,
    player: String,
    isAllowed: Boolean,
): AutoScrobbleSettings {
    val players = accountPlayers[account] ?: return this
    val changed = if (isAllowed) players + player else players - player
    return copy(accountPlayers = accountPlayers + (account to changed))
}
