package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The frontends of a server family without a frontend admin API: every call is unsupported. */
internal object UnsupportedAdminFrontends : AdminFrontendsApi {
    /** Unsupported: the server has no frontend admin API. */
    override suspend fun frontends(): Outcome<List<AdminFrontend>> = UNSUPPORTED

    /** Unsupported: the server has no frontend admin API. */
    override suspend fun install(
        name: String,
        ref: String?,
    ): Outcome<List<AdminFrontend>> = UNSUPPORTED

    /** Unsupported: the server has no frontend admin API. */
    override suspend fun makePrimary(
        name: String,
        ref: String,
    ): Outcome<Unit> = UNSUPPORTED
}
