package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** A destination of the admin panel, for one account. */
sealed interface AdminDestination : NavKey {
    /** The `storageKey` of the account whose server is administered. */
    val account: String
}

/** The admin panel's home, for the account whose `storageKey` is [account]. */
@Serializable
data class AdminHome(
    /** The `storageKey` of the account whose server is administered. */
    override val account: String,
) : AdminDestination

/** The reports of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminReports(
    /** The `storageKey` of the account whose server's reports these are. */
    override val account: String,
) : AdminDestination

/** One report, [reportId], of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminReportPage(
    /** The `storageKey` of the account. */
    override val account: String,
    /** The server's id for the report. */
    val reportId: String,
) : AdminDestination

/** The instance config of the server of the account whose `storageKey` is [account], for admins. */
@Serializable
data class AdminConfig(
    /** The `storageKey` of the account. */
    override val account: String,
    /** Whether the screen starts on its connected tab. */
    val isOpenedOnConnected: Boolean = false,
) : AdminDestination

/** The accounts of the server of the account whose `storageKey` is [account], for staff. */
@Serializable
data class AdminUsers(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** One account, [userId], as staff of the server of the account whose `storageKey` is [account] see it. */
@Serializable
data class AdminUserPage(
    /** The `storageKey` of the account. */
    override val account: String,
    /** The server's id for the account shown. */
    val userId: String,
) : AdminDestination

/** The emoji packs of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminEmojiPacks(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The emoji pack [pack] of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminEmojiPackPage(
    /** The `storageKey` of the account. */
    override val account: String,
    /** The pack's name. */
    val pack: String,
) : AdminDestination

/** Where the admin of the account whose `storageKey` is [account] gets packs from elsewhere. */
@Serializable
data class AdminEmojiRemote(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The announcements of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminAnnouncements(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The announcement editor for the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminAnnouncementPage(
    /** The `storageKey` of the account. */
    override val account: String,
    /** The announcement edited, or null for a new one. */
    val announcementId: String? = null,
) : AdminDestination

/** The web frontends of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminFrontends(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The relays the server of the account whose `storageKey` is [account] follows. */
@Serializable
data class AdminRelays(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The numbers of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminStats(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** The moderation log of the server of the account whose `storageKey` is [account]. */
@Serializable
data class AdminModerationLog(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination

/** How the Connected ranking of the server of the account whose `storageKey` is [account] is doing. */
@Serializable
data class AdminConnected(
    /** The `storageKey` of the account. */
    override val account: String,
) : AdminDestination
