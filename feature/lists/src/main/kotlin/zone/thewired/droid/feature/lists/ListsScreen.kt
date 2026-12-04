package zone.thewired.droid.feature.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.ui.post.label

/** The space beside the rows and around the messages. */
private val SCREEN_PADDING = 12.dp

/** The thickness of the line under each row. */
private val DIVIDER_THICKNESS = 1.dp

/** The key of the row that says there are no lists, or that they are on their way. */
private const val PLACEHOLDER_KEY = "wired:lists:placeholder"

/**
 * The reader's lists: a field to name a new list and a button to create it, then one row per list whose title opens
 * its members, with buttons to rename and delete it. [account] is the handle the header shows.
 */
@Composable
public fun ListsScreen(
    state: ListsUiState,
    newTitle: TextFieldState,
    actions: ListsActions,
    modifier: Modifier = Modifier,
    account: String? = null,
) {
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(title = stringResource(R.string.lists_title), onBack = actions.onBack, account = account)
        state.error?.let { error ->
            ErrorBanner(message = error.label(), onRetry = actions.onRetry, onDismiss = actions.onDismissError)
        }
        NewListRow(newTitle = newTitle, isWorking = state.isWorking, onCreate = actions.onCreate)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(state.lists, key = { it.id }) { list ->
                ListRow(
                    list = list,
                    onOpen = { actions.onOpen(list) },
                    onRename = { renamingId = list.id },
                    onDelete = { deletingId = list.id },
                )
            }
            if (state.lists.isEmpty()) {
                item(key = PLACEHOLDER_KEY) { NoLists(isLoading = state.isLoading) }
            }
        }
    }
    ListDialogs(
        renaming = state.lists.firstOrNull { it.id == renamingId },
        deleting = state.lists.firstOrNull { it.id == deletingId },
        actions = actions,
        onClose = {
            renamingId = null
            deletingId = null
        },
    )
}

/** The field that names a new list and the button that creates it, which waits while a change is on its way. */
@Composable
private fun NewListRow(
    newTitle: TextFieldState,
    isWorking: Boolean,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            state = newTitle,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.lists_new_title)) },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        BracketButton(label = stringResource(R.string.lists_create), onClick = onCreate, enabled = !isWorking)
    }
}

/** One list: its title, which opens it, and the buttons that rename and delete it, over a line. */
@Composable
private fun ListRow(
    list: TimelineList,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BracketButton(label = list.title, onClick = onOpen, modifier = Modifier.weight(1f))
            BracketButton(label = stringResource(R.string.lists_rename), onClick = onRename)
            BracketButton(label = stringResource(R.string.lists_delete), onClick = onDelete)
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** What stands in for the rows: a progress bar while the lists load, else a note that there are none. */
@Composable
private fun NoLists(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isLoading) {
        LinearProgressIndicator(modifier = modifier.fillMaxWidth().padding(SCREEN_PADDING))
    } else {
        Text(
            text = stringResource(R.string.lists_empty),
            modifier = modifier.padding(SCREEN_PADDING),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
