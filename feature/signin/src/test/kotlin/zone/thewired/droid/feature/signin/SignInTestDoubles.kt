package zone.thewired.droid.feature.signin

import kotlinx.coroutines.CompletableDeferred
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.model.ServerAddress

/** Shared fakes of the sign-in tests. */
internal object SignInTestDoubles {
    /** A starter that answers [result] once [gate] opens, and records the servers it was asked about. */
    class FakeStarter(
        var result: BeginResult = BeginResult.Unsupported(reasons = emptyList()),
        val gate: CompletableDeferred<Unit> = CompletableDeferred(Unit),
    ) : SignInStarter {
        val servers = mutableListOf<ServerAddress>()

        override suspend fun begin(server: ServerAddress): BeginResult {
            servers += server
            gate.await()
            return result
        }
    }
}
