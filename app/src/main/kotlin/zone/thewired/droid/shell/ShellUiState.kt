package zone.thewired.droid.shell

import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.admin.StaffRole

/** Everything the app's chrome needs to draw itself. */
data class ShellUiState(
    /** The colour theme the app wears. */
    val themeName: ThemeName,
    /** Every signed-in account, in the order they were added. */
    val accounts: List<StoredAccount>,
    /** The account the app acts as, or null when nobody is signed in. */
    val active: StoredAccount?,
    /** Whether the accounts and settings have not been read yet. */
    val isLoading: Boolean,
    /** The active account's custom emoji; empty until loaded. */
    val customEmojis: List<CustomEmoji> = emptyList(),
    /** The active account's recent emoji, newest first. */
    val recentEmojis: List<RecentEmoji> = emptyList(),
    /** The custom emoji of other instances the active account's server knows, for reactions. */
    val remoteEmojis: List<CustomEmoji> = emptyList(),
    /** How many notifications the active account has not read. */
    val unreadNotifications: Int = 0,
    /** An account whose server refused its credentials, the active one first; null when none must sign in again. */
    val signedOut: StoredAccount? = null,
    /** The last known unread notification count of each account; an account that is missing has none known. */
    val unreadByAccount: Map<AccountKey, Int> = emptyMap(),
    /** The app's own text size as a multiplier of the system's (1.0 is the system's). */
    val textScale: Float = 1f,
    /** What the active account may do as staff; none until loaded and for an ordinary account. */
    val staffRole: StaffRole = StaffRole.NONE,
)
