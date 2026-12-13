package zone.thewired.droid.feature.admin.frontends

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.feature.admin.R

/** The space at the sides of a row. */
private val ROW_SIDE_PADDING = 16.dp

/** The space above and below a row. */
private val ROW_END_PADDING = 8.dp

/** What a row's button asks before it acts. */
private enum class FrontendQuestion(
    /** The question, which takes the frontend's name. */
    @param:StringRes val title: Int,
    /** What saying yes does. */
    @param:StringRes val body: Int,
) {
    /** Whether to install or reinstall. */
    Install(R.string.admin_frontend_install_title, R.string.admin_frontend_install_body),

    /** Whether to make it the default. */
    MakeDefault(R.string.admin_frontend_default_title, R.string.admin_frontend_default_body),
}

/**
 * One frontend: its name, whether and which versions are installed, and install and make-default buttons that ask
 * first.
 */
@Composable
internal fun FrontendRow(
    frontend: AdminFrontend,
    isBusy: Boolean,
    onInstall: () -> Unit,
    onMakeDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by rememberSaveable { mutableStateOf<FrontendQuestion?>(null) }
    val installLabel =
        stringResource(
            if (frontend.isInstalled) R.string.admin_frontend_reinstall else R.string.admin_frontend_install,
        )
    val defaultLabel = stringResource(R.string.admin_frontend_make_default)
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = ROW_SIDE_PADDING, vertical = ROW_END_PADDING)) {
        FrontendDetails(frontend = frontend)
        FlowRow {
            BracketButton(
                label = installLabel,
                onClick = { question = FrontendQuestion.Install },
                enabled = !isBusy,
            )
            if (frontend.isInstalled) {
                BracketButton(
                    label = defaultLabel,
                    onClick = { question = FrontendQuestion.MakeDefault },
                    enabled = !isBusy,
                )
            }
        }
        question?.let { asked ->
            val (confirmLabel, confirm) =
                when (asked) {
                    FrontendQuestion.Install -> installLabel to onInstall
                    FrontendQuestion.MakeDefault -> defaultLabel to onMakeDefault
                }
            FrontendQuestionDialog(
                question = asked,
                name = frontend.name,
                confirmLabel = confirmLabel,
                onConfirm = {
                    confirm()
                    question = null
                },
                onDismiss = { question = null },
            )
        }
    }
}

/** What the server says about [frontend]: its name, whether it is installed, its versions and its source. */
@Composable
private fun FrontendDetails(
    frontend: AdminFrontend,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = frontend.name,
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.titleSmall,
            )
            Detail(
                text =
                    stringResource(
                        if (frontend.isInstalled) {
                            R.string.admin_frontend_installed
                        } else {
                            R.string.admin_frontend_not_installed
                        },
                    ),
            )
        }
        frontend.ref?.let { Detail(text = stringResource(R.string.admin_frontend_ref, it)) }
        if (frontend.installedRefs.isNotEmpty()) {
            val refs = frontend.installedRefs.joinToString(separator = ", ")
            Detail(text = stringResource(R.string.admin_frontend_installed_refs, refs))
        }
        frontend.repository?.let { address ->
            Text(
                text = address,
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A short dim line about a frontend. */
@Composable
private fun Detail(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Asks [question] about the frontend [name]: confirming runs [onConfirm]; anything else runs [onDismiss]. */
@Composable
private fun FrontendQuestionDialog(
    question: FrontendQuestion,
    name: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = confirmLabel, onClick = onConfirm) },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(question.title, name)) },
        text = {
            Text(
                text = stringResource(question.body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
