package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoClient
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoResult

/** The family of [server]'s software, read from its NodeInfo; a software this app does not know is unsupported. */
internal suspend fun NodeInfoClient.family(server: ServerAddress): Outcome<BackendFamily> =
    when (val result = fetch(server)) {
        is NodeInfoResult.Found -> {
            BackendFamily
                .identify(result.document.software.name)
                ?.let { Outcome.Success(it) }
                ?: Outcome.Failure(SessionError.Unsupported(capability = null))
        }

        is NodeInfoResult.Failed -> {
            Outcome.Failure(SessionError.Network(detail = result.detail))
        }
    }
