package zone.thewired.droid.core.datastore

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** How many units old a listen may be by default and still show on posts. */
private const val DEFAULT_LISTEN_MAX_AGE = 2

/** The settings that apply to the whole app rather than to one account. */
public data class AppSettings(
    /**
     * The lowercase name of a theme (`wired`, `lain`, `bnet`). Unknown ids
     * fall back to the default when applied.
     */
    val themeId: String = "wired",
    /** Whether avatars are shown. */
    val areAvatarsShown: Boolean = true,
    /** Whether media previews are shown. */
    val isMediaShown: Boolean = true,
    /** The `storageKey` of the active account, or null when there is none. */
    val activeAccount: String? = null,
    /** Whether push notifications are on; a device setting that never syncs. */
    val isPushEnabled: Boolean = false,
    /** Whether post authors' latest listens show on their posts. */
    val areListensShown: Boolean = true,
    /** How many [listenMaxAgeUnit]s old a listen may be and still show on posts; 1 to 99. */
    val listenMaxAgeAmount: Int = DEFAULT_LISTEN_MAX_AGE,
    /** The unit of [listenMaxAgeAmount]. */
    val listenMaxAgeUnit: ListenAgeUnit = ListenAgeUnit.Days,
    /** Whether listen history names the app each listen was played in. */
    val isListenSourceShown: Boolean = true,
    /** Whether the app looks for a newer release by itself, about once a day; a device setting that never syncs. */
    val isUpdateCheckEnabled: Boolean = true,
    /** The version code the reader chose to skip, or null; that release is not offered by the daily check. */
    val skippedUpdateCode: Int? = null,
    /** When the app last asked for the latest release, in epoch milliseconds, or null when it never has. */
    val lastUpdateCheckMillis: Long? = null,
    /**
     * The app's own text size in percent of the system's, [TextScale.MIN_PERCENT] to [TextScale.MAX_PERCENT];
     * a device setting that never syncs.
     */
    val textScalePercent: Int = TextScale.DEFAULT_PERCENT,
)

/** The app's own text size as a multiplier of the system's: 1.0 is the system's size. */
public val AppSettings.textScale: Float
    get() = TextScale.scaleOf(textScalePercent)

/** The oldest age at which a listen still shows on posts. */
public fun AppSettings.listenMaxAge(): Duration =
    when (listenMaxAgeUnit) {
        ListenAgeUnit.Minutes -> listenMaxAgeAmount.minutes
        ListenAgeUnit.Hours -> listenMaxAgeAmount.hours
        ListenAgeUnit.Days -> listenMaxAgeAmount.days
    }
