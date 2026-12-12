package zone.thewired.droid.feature.admin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities

/**
 * The admin panel's home for the active account, whose handle is [account]: it shows the sections of [available]
 * (those the app can open) that the account may use, read from `LocalAccountCapabilities`. [onOpen] opens one,
 * [onBack] leaves.
 */
@Composable
public fun AdminHomeRoute(
    account: String?,
    available: AdminSections,
    onOpen: (AdminSection) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val capabilities = LocalAccountCapabilities.current
    val sections = AdminSection.entries.filter { it in available.items && capabilities.has(it.capability) }
    AdminHomeScreen(
        sections = AdminSections(sections),
        account = account,
        onOpen = onOpen,
        onBack = onBack,
        modifier = modifier,
    )
}
