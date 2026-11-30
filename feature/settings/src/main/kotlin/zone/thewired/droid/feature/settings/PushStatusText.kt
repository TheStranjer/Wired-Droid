package zone.thewired.droid.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.push.PushStatus

/** The sentence that tells the person where push stands. */
@Composable
@ReadOnlyComposable
internal fun pushStatusText(status: PushStatus): String =
    when {
        status is PushStatus.Failed -> stringResource(R.string.settings_push_failed, status.reason)
        status == PushStatus.Off -> stringResource(R.string.settings_push_off)
        status == PushStatus.On -> stringResource(R.string.settings_push_on)
        else -> stringResource(R.string.settings_push_no_distributor)
    }
