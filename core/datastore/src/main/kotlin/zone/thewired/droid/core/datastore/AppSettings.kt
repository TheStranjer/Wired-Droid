package zone.thewired.droid.core.datastore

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
)
