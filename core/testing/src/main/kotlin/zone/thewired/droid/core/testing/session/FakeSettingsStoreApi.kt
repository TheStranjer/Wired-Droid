package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SettingsStoreApi
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [SettingsStoreApi] whose answers a test sets and whose calls it can read back. */
public class FakeSettingsStoreApi : SettingsStoreApi {
    /** Every call so far, e.g. `read droid`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [read]. */
    public var read: suspend (String) -> Outcome<String?> = { UNSUPPORTED }

    /** The answer to [write]. */
    public var write: suspend (String, String) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    override suspend fun read(app: String): Outcome<String?> {
        calls += "read $app"
        return read.invoke(app)
    }

    override suspend fun write(
        app: String,
        json: String,
    ): Outcome<Unit> {
        calls += "write $app $json"
        return write.invoke(app, json)
    }
}
