package zone.thewired.droid.shell

/** Whether the account switcher's menu is showing, and how it closes. */
data class SwitcherMenu(
    /** Whether the menu is showing. */
    val isOpen: Boolean,
    /** Closes the menu. */
    val onDismiss: () -> Unit,
)
