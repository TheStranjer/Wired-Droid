package zone.thewired.droid.shell

import zone.thewired.droid.core.data.emoji.RecentEmoji
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.protocol.admin.StaffRole

/** What the shell holds about the active account besides the account itself, combined as one value. */
internal data class AccountExtras(
    /** The server's custom emoji. */
    val emojis: List<CustomEmoji>,
    /** The staff role, with the account it belongs to. */
    val role: Pair<AccountKey?, StaffRole>,
    /** The recent emoji, newest first. */
    val recent: List<RecentEmoji>,
    /** The custom emoji of other instances the server knows. */
    val remote: List<CustomEmoji>,
)
