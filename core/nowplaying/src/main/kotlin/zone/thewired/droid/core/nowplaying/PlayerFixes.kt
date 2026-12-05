package zone.thewired.droid.core.nowplaying

/** Pandora's package. */
private const val PANDORA = "com.pandora.android"

/** Podcast Addict's package. */
private const val PODCAST_ADDICT = "com.bambuna.podcastaddict"

/** The older Sonos app's package. */
private const val SONOS_S1 = "com.sonos.acr"

/** The newer Sonos app's package. */
private const val SONOS_S2 = "com.sonos.acr2"

/** Digitally Imported's package. */
private const val DIGITALLY_IMPORTED = "com.audioaddict.di"

/** Huawei Music's package. */
private const val HUAWEI_MUSIC = "com.android.mediacenter"

/** Yandex Music's package. */
private const val YANDEX_MUSIC = "ru.yandex.music"

/** Apple Music Classical's package. */
private const val APPLE_CLASSICAL = "com.apple.android.music.classical"

/** Apple Music's package. */
private const val APPLE_MUSIC = "com.apple.android.music"

/** BBC Sounds' package. */
private const val BBC_SOUNDS = "com.bbc.sounds"

/** What Pandora puts before the artist of a track it plays offline. */
private val PANDORA_OFFLINE_PREFIX = Regex("^Ofln - ")

/** What Podcast Addict and Sonos put between the parts of a joined field. */
private const val BULLET = " • "

/** What Digitally Imported and Huawei Music put between the artist and the album. */
private const val DASH = " - "

/** The longest Apple Music length that can only be a count of seconds. */
private const val LONGEST_LENGTH_IN_SECONDS = 999L

/** The milliseconds in a second. */
private const val MILLIS_PER_SECOND = 1_000L

/** Repairs what particular players put in the wrong field, before the play is tracked. */
public object PlayerFixes {
    /** [track] as [player] meant it. */
    public fun apply(
        track: RawTrack,
        player: String,
    ): RawTrack {
        val clean = track.withoutUrls()
        return fixNames(track = clean, player = player)
    }

    /** The fix for the apps that misplace names; other apps go on to [fixOthers]. */
    private fun fixNames(
        track: RawTrack,
        player: String,
    ): RawTrack =
        when (player) {
            PANDORA -> pandora(track)
            PODCAST_ADDICT -> podcastAddict(track)
            SONOS_S1 -> sonosS1(track)
            SONOS_S2 -> sonosS2(track)
            DIGITALLY_IMPORTED -> digitallyImported(track)
            HUAWEI_MUSIC -> huawei(track)
            else -> fixOthers(track = track, player = player)
        }

    /** The fix for the remaining apps; an app with none keeps [track]. */
    private fun fixOthers(
        track: RawTrack,
        player: String,
    ): RawTrack =
        when (player) {
            YANDEX_MUSIC -> track.copy(albumArtist = "")
            APPLE_CLASSICAL -> track.withAlbumArtistAsArtist()
            APPLE_MUSIC -> appleMusic(track)
            BBC_SOUNDS -> track.copy(lengthMillis = null)
            else -> track
        }

    /** Pandora marks offline tracks in the artist. */
    private fun pandora(track: RawTrack): RawTrack =
        track.copy(artist = track.artist.replace(regex = PANDORA_OFFLINE_PREFIX, replacement = ""), albumArtist = "")

    /** Podcast Addict puts the artist in the album artist and joins more onto it. */
    private fun podcastAddict(track: RawTrack): RawTrack {
        val moved = track.withAlbumArtistAsArtist()
        return moved.copy(artist = moved.artist.substringBeforeLast(BULLET))
    }

    /** The older Sonos app puts the artist in the composer. */
    private fun sonosS1(track: RawTrack): RawTrack =
        if (track.composer.isBlank()) track else track.copy(artist = track.composer, albumArtist = "")

    /** The newer Sonos app joins the artist and album in the artist. */
    private fun sonosS2(track: RawTrack): RawTrack {
        val parts = track.artist.split(BULLET)
        if (parts.size < 2) return track
        val (artist, album) = parts
        return track.copy(artist = artist, album = album, albumArtist = "")
    }

    /** Digitally Imported puts the song in the album and repeats it after the artist. */
    private fun digitallyImported(track: RawTrack): RawTrack {
        if (track.album.isBlank()) return track
        return track.copy(
            title = track.album,
            artist = track.artist.removeSuffix(DASH + track.album),
            album = "",
            albumArtist = "",
        )
    }

    /** Huawei Music repeats the album after the artist. */
    private fun huawei(track: RawTrack): RawTrack {
        val artist = if (track.album.isBlank()) track.artist else track.artist.removeSuffix(DASH + track.album)
        return track.copy(artist = artist, albumArtist = "")
    }

    /** Apple Music has been reported to send the length in seconds. */
    private fun appleMusic(track: RawTrack): RawTrack {
        val length = track.lengthMillis
        if (length == null || length !in 1..LONGEST_LENGTH_IN_SECONDS) return track
        return track.copy(lengthMillis = length * MILLIS_PER_SECOND)
    }
}

/** This track with every name field that holds a URL blanked; a stream URL can carry a password. */
private fun RawTrack.withoutUrls(): RawTrack =
    copy(
        artist = withoutUrl(artist),
        album = withoutUrl(album),
        albumArtist = withoutUrl(albumArtist),
        composer = withoutUrl(composer),
    )

/** [field], or blank when it is a URL. */
private fun withoutUrl(field: String): String {
    val value = field.trim()
    val isUrl =
        value.startsWith(prefix = "http://", ignoreCase = true) ||
            value.startsWith(prefix = "https://", ignoreCase = true)
    return if (isUrl) "" else field
}

/** This track with its album artist, when it has one, moved to the artist. */
private fun RawTrack.withAlbumArtistAsArtist(): RawTrack =
    if (albumArtist.isBlank()) this else copy(artist = albumArtist, albumArtist = "")
