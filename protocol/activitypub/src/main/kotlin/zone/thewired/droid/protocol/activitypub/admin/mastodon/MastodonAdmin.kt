package zone.thewired.droid.protocol.activitypub.admin.mastodon

import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.FamilyAdmin
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminReports
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Mastodon's admin API. */
internal class MastodonAdmin(
    /** Calls the server. */
    private val api: ApiClient,
) : FamilyAdmin {
    override val reports: AdminReportsApi = UnsupportedAdminReports

    override suspend fun role(): Outcome<StaffRole> =
        api.get<MastodonOwnAccountEntity>(path = VERIFY_CREDENTIALS_PATH).map { it.body.role.toStaffRole() }
}
