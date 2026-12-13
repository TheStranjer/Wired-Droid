package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminFrontendsApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminFrontendsApi : AdminFrontendsApi {
    /** Every call so far, e.g. `install admin-fe default`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [frontends]. */
    public var frontends: suspend () -> Outcome<List<AdminFrontend>> = { UNSUPPORTED }

    /** The answer to [install]. */
    public var install: suspend (String, String?) -> Outcome<List<AdminFrontend>> = { _, _ -> UNSUPPORTED }

    /** The answer to [makePrimary]. */
    public var makePrimary: suspend (String, String) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    override suspend fun frontends(): Outcome<List<AdminFrontend>> {
        calls += "frontends"
        return frontends.invoke()
    }

    override suspend fun install(
        name: String,
        ref: String?,
    ): Outcome<List<AdminFrontend>> {
        calls += "install $name ${ref ?: "default"}"
        return install.invoke(name, ref)
    }

    override suspend fun makePrimary(
        name: String,
        ref: String,
    ): Outcome<Unit> {
        calls += "makePrimary $name $ref"
        return makePrimary.invoke(name, ref)
    }
}
