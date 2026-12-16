package zone.thewired.droid.shell

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ui.emoji.EmojiChoice

/** What the account switcher can ask the app to do with an account. */
data class AccountActions(
    /** Makes the account the active one. */
    val onSwitchAccount: (AccountKey) -> Unit,
    /** Signs the account out. */
    val onSignOut: (AccountKey) -> Unit,
    /** Asks for fresh unread counts of the other accounts. */
    val onRefreshUnread: () -> Unit = {},
    /** Remembers an emoji the reader picked. */
    val onEmojiUsed: (EmojiChoice) -> Unit = {},
)
