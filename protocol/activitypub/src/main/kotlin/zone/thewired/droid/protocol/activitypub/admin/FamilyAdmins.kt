package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdmin
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdmin
import zone.thewired.droid.protocol.activitypub.admin.wired.WiredAdmin
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** The admin API of [family], calling the server through [api]. */
internal fun familyAdminFor(
    family: BackendFamily,
    api: ApiClient,
): FamilyAdmin =
    when (family) {
        BackendFamily.Wired -> WiredAdmin(pleroma = PleromaAdmin(api = api))
        BackendFamily.Pleroma, BackendFamily.Akkoma -> PleromaAdmin(api = api)
        BackendFamily.Mastodon -> MastodonAdmin(api = api)
    }
