package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.ListenLinks
import zone.thewired.droid.core.nowplaying.PlayerCatalogue
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.TrackReader
import zone.thewired.droid.core.protocol.session.ScrobbleDraft

/** The accounts among [signedIn] (storage keys) whose allow list holds [player]. */
internal fun AutoScrobbleSettings.accountsFor(
    player: String,
    signedIn: Set<String>,
): Set<String> = accountPlayers.filter { (account, players) -> account in signedIn && player in players }.keys

/**
 * The listen this play makes for [accounts], or null when its fields can't be read (voice notes, no title). It is
 * confirmed at once only for an app in [PlayerMode.Always] whose artist was not guessed. It carries the app's name,
 * [label], only when one of [accounts] sends it.
 */
internal fun CompletedPlay.toListen(
    settings: AutoScrobbleSettings,
    accounts: Set<String>,
    label: String,
): PendingListen? {
    val read = TrackReader.read(track = track, profile = PlayerCatalogue.profile(player)) ?: return null
    val namedFor = accounts.filter { player in settings.accountNamedPlayers[it].orEmpty() }.toSet()
    val draft =
        ScrobbleDraft(
            title = read.title,
            artist = read.artist.orEmpty(),
            album = read.album.orEmpty(),
            lengthMillis = read.lengthMillis,
            visibility = settings.visibility,
            externalLink = ListenLinks.linkFor(track = track, player = player).orEmpty(),
            source = if (namedFor.isEmpty()) "" else label,
        )
    return PendingListen(
        id = "${countedAt.toEpochMilliseconds()}-$player",
        player = player,
        draft = draft,
        accounts = accounts,
        isConfirmed = settings.modeOf(player) == PlayerMode.Always && !read.isArtistGuessed,
        queuedAt = countedAt,
        namedFor = namedFor,
    )
}
