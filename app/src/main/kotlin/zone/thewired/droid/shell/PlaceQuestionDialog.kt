package zone.thewired.droid.shell

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.feature.timeline.placeQuestionWording
import kotlin.time.Clock

/**
 * Asks whether to go to the place read on another device, naming it by [post] when that could be fetched; [onGo]
 * goes there, [onStay] stays, as do the system back and a tap outside. [clock] says which day is today.
 */
@Composable
internal fun PlaceQuestionDialog(
    post: Post?,
    onGo: () -> Unit,
    onStay: () -> Unit,
    modifier: Modifier = Modifier,
    clock: Clock = Clock.System,
) {
    OverlayPresence()
    val wording = placeQuestionWording(post = post, clock = clock)
    WiredAlertDialog(
        onDismissRequest = onStay,
        confirmButton = { BracketButton(label = wording.go, onClick = onGo) },
        modifier = modifier,
        dismissButton = { BracketButton(label = wording.stay, onClick = onStay) },
        title = { PromptHeader(title = wording.title) },
        text = {
            Text(
                text = wording.text,
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
    )
}
