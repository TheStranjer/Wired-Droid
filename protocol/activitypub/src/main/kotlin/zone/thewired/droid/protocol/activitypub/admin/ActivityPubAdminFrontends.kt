package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's frontends: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminFrontends(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminFrontendsApi {
    override suspend fun frontends(): Outcome<List<AdminFrontend>> = families.call { it.frontends.frontends() }

    override suspend fun install(
        name: String,
        ref: String?,
    ): Outcome<List<AdminFrontend>> = families.call { it.frontends.install(name = name, ref = ref) }

    override suspend fun makePrimary(
        name: String,
        ref: String,
    ): Outcome<Unit> = families.call { it.frontends.makePrimary(name = name, ref = ref) }
}
