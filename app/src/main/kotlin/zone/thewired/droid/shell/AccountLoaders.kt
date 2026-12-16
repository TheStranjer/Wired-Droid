package zone.thewired.droid.shell

import zone.thewired.droid.core.data.emoji.RecentEmojis
import javax.inject.Inject

/** What the shell loads for the active account: its server's custom emoji, its staff role and its recent emoji. */
data class AccountLoaders
    @Inject
    constructor(
        /** Loads the custom emoji. */
        val emojis: AccountEmojis,
        /** Loads the staff role. */
        val staffRoles: AccountStaffRoles,
        /** The recent emoji of each account. */
        val recentEmojis: RecentEmojis,
    )
