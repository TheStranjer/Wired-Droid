package zone.thewired.droid.core.nowplaying

/** The players the app knows, by package name. */
public object PlayerCatalogue {
    /** Every known player. */
    public val known: List<PlayerProfile> =
        music(
            "com.spotify.music",
            quirks = setOf(PlayerQuirk.SmartShuffleSuffix),
        ) +
            music(
                "com.apple.android.music",
                "com.apple.android.music.classical",
                "deezer.android.app",
                "com.aspiro.tidal",
                "com.amazon.mp3",
                "com.qobuz.music",
                "com.bandcamp.android",
                "com.pandora.android",
                "ru.yandex.music",
                "com.nintendo.znba",
                "app.symfonik.music.player",
                "tv.plex.labs.plexamp",
                "org.moire.ultrasonic",
                "com.unicornsonlsd.finamp",
                "com.cappielloantonio.tempo",
                "org.oxycblt.auxio",
                "com.maxmpz.audioplayer",
                "in.krosbits.musicolet",
                "code.name.monkey.retromusic",
                "com.piyush.music",
                "com.Project100Pi.themusicplayer",
                "com.metrolist.music",
                "com.dd3boh.outertune",
                // Local and self-hosted library players: Gramophone, Phonograph, Vinyl, Namida and Echo.
                "org.akanework.gramophone",
                "com.kabouzeid.gramophone",
                "com.poupa.vinylmusicplayer",
                "com.msob7y.namida",
                "dev.brahmkshatriya.echo",
                "dev.brahmkshatriya.echo.nightly",
                // Huawei Music, Sonos and Deezer for Android TV.
                "com.android.mediacenter",
                "com.sonos.acr",
                "com.sonos.acr2",
                "deezer.android.tv",
            ) +
            music(
                "com.google.android.apps.youtube.music",
                "app.revanced.android.apps.youtube.music",
                "com.vanced.android.apps.youtube.music",
                "app.morphe.android.apps.youtube.music",
                "com.soundcloud.android",
                // Other YouTube Music clients: InnerTune, Harmony Music and SimpMusic.
                "com.malopieds.innertune",
                "com.anandnet.harmonymusic",
                "com.maxrave.simpmusic",
                mode = PlayerMode.Ask,
                quirks = setOf(PlayerQuirk.ArtistIsUploader),
            ) +
            music(
                // ViMusic, a YouTube Music client whose item ID is only on its queue.
                "it.vfsfitvnm.vimusic",
                mode = PlayerMode.Ask,
                quirks = setOf(PlayerQuirk.ArtistIsUploader, PlayerQuirk.IdInQueue),
            ) +
            music(
                // Yamaha MusicCast shows what networked speakers play, even from another device, so it asks.
                "com.yamaha.av.musiccastcontroller",
                mode = PlayerMode.Ask,
            ) +
            video(
                "com.google.android.youtube",
                "com.google.android.youtube.tv",
                "app.revanced.android.youtube",
                "app.rvx.android.youtube",
                "app.morphe.android.youtube",
                "com.vanced.android.youtube",
                "com.liskovsoft.smarttubetv",
                "com.liskovsoft.smarttubetv.beta",
                "org.schabi.newpipe",
                "org.polymorphicshade.tubular",
                "com.github.libretube",
                "com.futo.platformplayer",
                "com.kapp.youtube.final",
                // Plays films as often as music, and its titles are file names, so it asks.
                "org.videolan.vlc",
                // SmartTube's current packages; the com.liskovsoft ones above are on older installs.
                "app.smarttube",
                "org.smarttube.beta",
                "org.smarttube.stable",
                "app.smarttube.fdroid",
                // YouTube Kids for Android TV.
                "com.google.android.youtube.tvkids",
            ) +
            podcast(
                "de.danoeh.antennapod",
                "au.com.shiftyjelly.pocketcasts",
                "com.bambuna.podcastaddict",
            ) +
            radio(
                "org.y20k.transistor",
                "net.programmierecke.radiodroid2",
                "tunein.player",
                "com.audioaddict.di",
                // BBC Sounds gives the whole programme's length, which radio drops.
                "com.bbc.sounds",
            ) +
            voiceNotes(
                "org.telegram.messenger",
                "org.telegram.messenger.web",
                "com.whatsapp",
                "com.whatsapp.w4b",
                "org.thoughtcrime.securesms",
            )

    /** [known], keyed by package name. */
    private val byPackage: Map<String, PlayerProfile> = known.associateBy { it.packageName }

    /** What is known about [packageName]; an app not in [known] is unknown and left alone. */
    public fun profile(packageName: String): PlayerProfile =
        byPackage[packageName]
            ?: PlayerProfile(packageName = packageName, kind = PlayerKind.Unknown, defaultMode = PlayerMode.Never)
}

/** Profiles for music apps. */
private fun music(
    vararg packages: String,
    mode: PlayerMode = PlayerMode.Always,
    quirks: Set<PlayerQuirk> = emptySet(),
): List<PlayerProfile> = profiles(packages = packages, kind = PlayerKind.Music, mode = mode, quirks = quirks)

/** Profiles for video apps, which ask. */
private fun video(vararg packages: String): List<PlayerProfile> =
    profiles(packages = packages, kind = PlayerKind.Video, mode = PlayerMode.Ask)

/** Profiles for podcast apps, which are left alone. */
private fun podcast(vararg packages: String): List<PlayerProfile> =
    profiles(packages = packages, kind = PlayerKind.Podcast, mode = PlayerMode.Never)

/** Profiles for radio apps, which ask. */
private fun radio(vararg packages: String): List<PlayerProfile> =
    profiles(packages = packages, kind = PlayerKind.Radio, mode = PlayerMode.Ask)

/** Profiles for messengers with voice notes, which are never scrobbled. */
private fun voiceNotes(vararg packages: String): List<PlayerProfile> =
    profiles(packages = packages, kind = PlayerKind.VoiceNotes, mode = PlayerMode.Never)

/** One profile for each of [packages], all alike. */
private fun profiles(
    packages: Array<out String>,
    kind: PlayerKind,
    mode: PlayerMode,
    quirks: Set<PlayerQuirk> = emptySet(),
): List<PlayerProfile> =
    packages.map { PlayerProfile(packageName = it, kind = kind, defaultMode = mode, quirks = quirks) }
