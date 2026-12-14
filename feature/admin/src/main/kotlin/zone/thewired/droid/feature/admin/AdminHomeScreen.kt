package zone.thewired.droid.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * The admin panel's home: a header with a back button and [account], then one button per section of
 * [sections], in order, each opening its section through [onOpen]; with no sections it says there is nothing to
 * administer. A hint under the buttons explains what to do when the server refuses access.
 *
 * When [isGrantNeeded], the account's token has no admin access, so instead of the sections it offers the admin
 * sign-in through [onGrant]: its button is disabled while [isStarting], and [hasError] says the start failed.
 */
@Composable
public fun AdminHomeScreen(
    sections: AdminSections,
    account: String?,
    onOpen: (AdminSection) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isGrantNeeded: Boolean = false,
    isStarting: Boolean = false,
    hasError: Boolean = false,
    onGrant: () -> Unit = {},
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.admin_home_title), onBack = onBack, account = account)
        when {
            isGrantNeeded -> {
                AdminAccessPrompt(isStarting = isStarting, hasError = hasError, onGrant = onGrant)
            }

            sections.items.isEmpty() -> {
                Text(
                    text = stringResource(R.string.admin_home_empty),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> {
                PromptHeader(title = stringResource(R.string.admin_home_sections))
                sections.items.forEach { section ->
                    BracketButton(label = stringResource(section.label), onClick = { onOpen(section) })
                }
            }
        }
        Text(
            text = stringResource(R.string.admin_home_hint),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * The offer of the admin sign-in: why it is needed and the button that calls [onGrant], disabled while
 * [isStarting]; [hasError] adds that the last start failed.
 */
@Composable
private fun ColumnScope.AdminAccessPrompt(
    isStarting: Boolean,
    hasError: Boolean,
    onGrant: () -> Unit,
) {
    PromptHeader(title = stringResource(R.string.admin_access_title))
    Text(
        text = stringResource(R.string.admin_access_body),
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.bodyMedium,
    )
    BracketButton(label = stringResource(R.string.admin_access_grant), onClick = onGrant, enabled = !isStarting)
    if (hasError) {
        Text(
            text = stringResource(R.string.admin_access_failed),
            color = WiredTheme.colors.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
