package zone.thewired.droid.feature.admin.users

import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus

/** What the users list can ask for. */
public data class UsersActions(
    /** Leaves the list. */
    val onBack: () -> Unit,
    /** Applies the typed search. */
    val onSearch: () -> Unit,
    /** Shows accounts from this origin. */
    val onSelectOrigin: (AdminUserOrigin) -> Unit,
    /** Shows accounts in this status. */
    val onSelectStatus: (AdminUserStatus) -> Unit,
    /** Shows accounts with this role. */
    val onSelectRole: (AdminUserRole) -> Unit,
    /** Opens the account with this id. */
    val onOpen: (String) -> Unit,
)
