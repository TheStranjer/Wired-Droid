package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * The live updates of the account [key] for as long as the home timeline is the shown one; for any
 * other timeline, or without a valid key, there are none.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<TimelineKind>.liveEvents(
    key: AccountKey?,
    hub: StreamHub,
): Flow<StreamEvent> =
    flatMapLatest { shown -> if (key != null && shown == TimelineKind.Home) hub.events(key) else emptyFlow() }

/** Whether this is a timeline the reader may switch to or from: home, local or federated. */
internal fun TimelineKind.isSwitchable(): Boolean =
    this == TimelineKind.Home || this == TimelineKind.Local || this == TimelineKind.Federated
