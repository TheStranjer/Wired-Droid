package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.feature.admin.R

/** The space beside the filter buttons. */
private val FILTER_PADDING = 12.dp

/** The buttons of one filter row, as one stable value: Compose cannot tell that a plain [List] never changes. */
@Immutable
private data class FilterChoices<T>(
    /** Each choice with its label, in order; the list is never changed after it is wrapped. */
    val items: List<Pair<T, Int>>,
)

/** The origin buttons. */
private val ORIGINS: FilterChoices<AdminUserOrigin> =
    FilterChoices(
        listOf(
            AdminUserOrigin.Any to R.string.admin_reports_filter_all,
            AdminUserOrigin.Local to R.string.admin_users_origin_local,
            AdminUserOrigin.Remote to R.string.admin_users_origin_remote,
        ),
    )

/** The status buttons. */
private val STATUSES: FilterChoices<AdminUserStatus> =
    FilterChoices(
        listOf(
            AdminUserStatus.Any to R.string.admin_reports_filter_all,
            AdminUserStatus.Active to R.string.admin_users_status_active,
            AdminUserStatus.Pending to R.string.admin_users_status_pending,
            AdminUserStatus.Deactivated to R.string.admin_users_status_deactivated,
        ),
    )

/** The role buttons. */
private val ROLES: FilterChoices<AdminUserRole> =
    FilterChoices(
        listOf(
            AdminUserRole.Any to R.string.admin_reports_filter_all,
            AdminUserRole.Admins to R.string.admin_users_role_admins,
            AdminUserRole.Moderators to R.string.admin_users_role_moderators,
        ),
    )

/** Three rows of filter buttons (origin, status, role) with the choices of [query] lit. */
@Composable
internal fun UserFilters(
    query: AdminUserQuery,
    actions: UsersActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FilterRow(choices = ORIGINS, selected = query.origin, onSelect = actions.onSelectOrigin)
        FilterRow(choices = STATUSES, selected = query.status, onSelect = actions.onSelectStatus)
        FilterRow(choices = ROLES, selected = query.role, onSelect = actions.onSelectRole)
    }
}

/** One button per choice, with the [selected] one lit; the row scrolls when they do not fit. */
@Composable
private fun <T> FilterRow(
    choices: FilterChoices<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = FILTER_PADDING)) {
        choices.items.forEach { (choice, label) ->
            BracketButton(
                label = stringResource(label),
                onClick = { onSelect(choice) },
                isActive = selected == choice,
            )
        }
    }
}
