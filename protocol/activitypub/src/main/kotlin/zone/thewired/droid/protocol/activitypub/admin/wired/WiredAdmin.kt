package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.protocol.activitypub.admin.FamilyAdmin
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminFrontends
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdmin
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminConfig
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/**
 * Wired's admin API: the Pleroma dialect's ([pleroma]), with Wired's own additions overriding single members.
 * Today: reports can be assigned to a moderator, the config API has Wired's spelling and fields, there
 * is a Connected report, and there is no frontends API.
 */
internal class WiredAdmin(
    /** The Pleroma-dialect admin API underneath. */
    private val pleroma: PleromaAdmin,
    /** Calls the server, for what only Wired has. */
    api: ApiClient,
) : FamilyAdmin by pleroma {
    override val reports: AdminReportsApi = WiredAdminReports(dialect = pleroma.reports, api = api)

    /** The config API, with WiredBE's tuple spelling and its own fields. */
    override val config: AdminConfigApi =
        PleromaAdminConfig(api = api, codec = WIRED_CONFIG_CODEC, fields = WIRED_CONFIG_FIELDS, isPathRequired = true)

    /** Wired hosts no web frontends, so it has no frontends API. */
    override val frontends: AdminFrontendsApi = UnsupportedAdminFrontends

    override val connected: AdminConnectedApi = WiredAdminConnected(api = api)
}
