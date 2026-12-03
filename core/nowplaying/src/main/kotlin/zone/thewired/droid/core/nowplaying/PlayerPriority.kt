package zone.thewired.droid.core.nowplaying

/** The tier of a music app whose artist field can be trusted. */
private const val TIER_MUSIC = 0

/** The tier of a music app whose artist may be the uploader. */
private const val TIER_UPLOADER_MUSIC = 1

/** The tier of a video app. */
private const val TIER_VIDEO = 2

/** The tier of a podcast app. */
private const val TIER_PODCAST = 3

/** The tier of a radio app. */
private const val TIER_RADIO = 4

/** The tier of an app the catalogue does not know. */
private const val TIER_UNKNOWN = 5

/** The tier of a messenger's voice notes. */
private const val TIER_VOICE_NOTES = 6

/**
 * Ranks players for when several play at once; a lower rank wins. Packages in [order] come first, in that
 * order; every other player ranks by its kind, after them.
 */
public class PlayerPriority(
    /** Package names the reader (or a later default) put first, best first. */
    private val order: List<String> = emptyList(),
) {
    /** The rank of [packageName]; lower wins. */
    public fun rank(packageName: String): Int {
        val index = order.indexOf(packageName)
        return if (index >= 0) index else order.size + tier(PlayerCatalogue.profile(packageName))
    }

    /** Where [profile] ranks by its kind, among the players [order] leaves out. */
    private fun tier(profile: PlayerProfile): Int =
        when (profile.kind) {
            PlayerKind.Music -> {
                if (PlayerQuirk.ArtistIsUploader in profile.quirks) TIER_UPLOADER_MUSIC else TIER_MUSIC
            }

            PlayerKind.Video -> {
                TIER_VIDEO
            }

            PlayerKind.Podcast -> {
                TIER_PODCAST
            }

            PlayerKind.Radio -> {
                TIER_RADIO
            }

            PlayerKind.Unknown -> {
                TIER_UNKNOWN
            }

            PlayerKind.VoiceNotes -> {
                TIER_VOICE_NOTES
            }
        }
}
