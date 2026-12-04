package zone.thewired.droid.core.nowplaying

import zone.thewired.droid.core.trackinfo.TitleCleaner

/** A shuffle marker some players append to the artist, such as ` • Smart Shuffle`. */
private val SMART_SHUFFLE = Regex("""\s*[•·]\s*smart\s+shuffle\s*$""", RegexOption.IGNORE_CASE)

/** Reads a player's raw fields into a [PlayedTrack], by what sort of player it is. */
public object TrackReader {
    /** [track] as played by the player [profile] describes, or null when it must not be scrobbled. */
    public fun read(
        track: RawTrack,
        profile: PlayerProfile,
    ): PlayedTrack? {
        val title = track.title.trim()
        if (profile.isIgnored || title.isEmpty()) return null
        // The fields as every kind of player reads them, before its own rules.
        val fields =
            PlayedTrack(
                title = title,
                artist = track.artist.trimmedOrNull() ?: track.albumArtist.trimmedOrNull(),
                album = track.album.trimmedOrNull(),
                lengthMillis = track.lengthMillis?.takeIf { it > 0 },
                isArtistGuessed = false,
            )
        return when (profile.kind) {
            // A video's album holds playlist names.
            PlayerKind.Video -> {
                readVideo(fields.copy(album = null))
            }

            PlayerKind.Podcast -> {
                readPodcast(fields)
            }

            PlayerKind.Radio -> {
                readRadio(fields)
            }

            PlayerKind.Music, PlayerKind.Unknown, PlayerKind.VoiceNotes -> {
                if (PlayerQuirk.ArtistIsUploader in profile.quirks) {
                    readVideo(fields)
                } else {
                    readMusic(fields = fields, quirks = profile.quirks)
                }
            }
        }
    }

    /**
     * [fields] of an upload: the title often reads "Artist - Title", and the artist field holds the channel.
     * Either way the artist is a guess. A title that is nothing but upload tags is kept as it is.
     */
    private fun readVideo(fields: PlayedTrack): PlayedTrack {
        val split = TitleCleaner.splitArtist(fields.title)
        return fields.copy(
            title = split?.second ?: TitleCleaner.cleanTitle(fields.title).ifBlank { fields.title },
            artist = split?.first ?: fields.artist?.let { TitleCleaner.cleanChannel(it).ifBlank { null } },
            isArtistGuessed = true,
        )
    }

    /** [fields] of an episode: the show stands in for a missing artist or album. */
    private fun readPodcast(fields: PlayedTrack): PlayedTrack {
        val show = fields.artist ?: fields.album
        return fields.copy(artist = show, album = fields.album ?: show)
    }

    /**
     * [fields] of a stream: without an artist, the title may read "Artist - Title" or name only the station, so
     * the reader checks it. Lengths of streams are meaningless and dropped.
     */
    private fun readRadio(fields: PlayedTrack): PlayedTrack {
        val stream = fields.copy(lengthMillis = null)
        if (stream.artist != null) return stream
        val split = TitleCleaner.splitArtist(stream.title)
        return stream.copy(
            title = split?.second ?: stream.title,
            artist = split?.first,
            isArtistGuessed = true,
        )
    }

    /** [fields] of a music app, taken as they are apart from its [quirks]; a missing artist is flagged. */
    private fun readMusic(
        fields: PlayedTrack,
        quirks: Set<PlayerQuirk>,
    ): PlayedTrack {
        val artist =
            if (PlayerQuirk.SmartShuffleSuffix in quirks) {
                fields.artist?.run { replace(regex = SMART_SHUFFLE, replacement = "").ifBlank { null } }
            } else {
                fields.artist
            }
        return fields.copy(artist = artist, isArtistGuessed = artist == null)
    }
}

/** This field without surrounding white space, or null when nothing is left. */
private fun String.trimmedOrNull(): String? = trim().ifBlank { null }
