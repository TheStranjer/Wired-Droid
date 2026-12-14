package zone.thewired.droid.feature.admin.connected

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.protocol.admin.EmbeddingRun
import zone.thewired.droid.core.protocol.admin.EmbeddingStatus
import zone.thewired.droid.core.protocol.admin.LearningStatus
import zone.thewired.droid.core.protocol.admin.TrainedModel
import zone.thewired.droid.feature.admin.R

/** How much of a model's fingerprint is shown. */
private const val FINGERPRINT_LENGTH = 12

/** The kilobytes in a megabyte. */
private const val KILOBYTES_PER_MEGABYTE = 1024

/** One embedding model under the heading [title]: how it is set up, how far it got and how its last run went. */
@Composable
internal fun EmbeddingGroup(
    @StringRes title: Int,
    status: EmbeddingStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        GroupHeader(title = title)
        StatusRow(label = stringResource(R.string.admin_connected_set_up), value = yesNo(status.isConfigured))
        StatusRow(label = stringResource(R.string.admin_connected_switched_on), value = yesNo(status.isEnabled))
        StatusRow(
            label = stringResource(R.string.admin_connected_model),
            value = status.model?.take(FINGERPRINT_LENGTH) ?: stringResource(R.string.admin_connected_none),
        )
        StatusRow(label = stringResource(R.string.admin_connected_embedded), value = status.embedded.grouped())
        status.lastRun?.let { RunRows(run = it) }
    }
}

/** The learned ranking: whether it is on, the model in use and the last training. */
@Composable
internal fun LearningGroup(
    learning: LearningStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        GroupHeader(title = R.string.admin_connected_learning)
        StatusRow(
            label = stringResource(R.string.admin_connected_learned),
            value =
                stringResource(
                    if (learning.isEnabled) R.string.admin_connected_on else R.string.admin_connected_off,
                ),
        )
        TrainingRows(label = R.string.admin_connected_active_model, model = learning.activeModel)
        TrainingRows(label = R.string.admin_connected_last_training, model = learning.lastTraining)
    }
}

/** The last embedding run [run]; the error row shows only when the run failed. */
@Composable
private fun RunRows(
    run: EmbeddingRun,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StatusRow(label = stringResource(R.string.admin_connected_last_run), value = utcLabel(run.ranAt))
        StatusRow(label = stringResource(R.string.admin_connected_run_embedded), value = run.embedded.grouped())
        StatusRow(
            label = stringResource(R.string.admin_connected_took),
            value = stringResource(R.string.admin_connected_millis, run.millis.grouped()),
        )
        StatusRow(
            label = stringResource(R.string.admin_connected_memory),
            value =
                run.peakMemoryKb?.let {
                    stringResource(R.string.admin_connected_megabytes, (it / KILOBYTES_PER_MEGABYTE).grouped())
                } ?: stringResource(R.string.admin_connected_not_measured),
        )
        run.error?.let {
            StatusRow(label = stringResource(R.string.admin_connected_error), value = it, isError = true)
        }
    }
}

/** When [model] was trained and how it scored, under [label]; only "none" when there is no such model. */
@Composable
private fun TrainingRows(
    @StringRes label: Int,
    model: TrainedModel?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StatusRow(
            label = stringResource(label),
            value = model?.let { utcLabel(it.trainedAt) } ?: stringResource(R.string.admin_connected_none),
        )
        model?.let { ScoreRows(model = it) }
    }
}

/** What [model] learned from and how it scored; whether it was activated shows only for a training. */
@Composable
private fun ScoreRows(
    model: TrainedModel,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StatusRow(label = stringResource(R.string.admin_connected_rows), value = model.rows.grouped())
        StatusRow(
            label = stringResource(R.string.admin_connected_auc),
            value = stringResource(R.string.admin_connected_auc_scores, model.aucModel, model.aucBaseline),
        )
        model.isActivated?.let {
            StatusRow(label = stringResource(R.string.admin_connected_activated), value = yesNo(it))
        }
    }
}
