package zone.thewired.droid.shell

import javax.inject.Inject

/** What the shell loads for the active account: its server's custom emoji and its staff role. */
data class AccountLoaders
    @Inject
    constructor(
        /** Loads the custom emoji. */
        val emojis: AccountEmojis,
        /** Loads the staff role. */
        val staffRoles: AccountStaffRoles,
    )
