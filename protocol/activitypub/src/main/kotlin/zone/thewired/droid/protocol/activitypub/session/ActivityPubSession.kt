package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.protocol.activitypub.admin.ActivityPubAdmin
import zone.thewired.droid.protocol.activitypub.admin.AdminFamilies
import zone.thewired.droid.protocol.activitypub.admin.family
import zone.thewired.droid.protocol.activitypub.admin.familyAdminFor
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoClient

/**
 * One signed-in account on a server of the fediverse; every area is a class of its own,
 * so the areas are built one at a time without touching each other.
 *
 * The token reaches only [api] and the streaming area; no area hands it out.
 */
internal class ActivityPubSession(
    override val account: AccountKey,
    override val capabilities: Capabilities,
    api: ApiClient,
    http: HttpClient,
    token: String,
) : AccountSession {
    override val timelines = ActivityPubTimelines(api = api, account = account, capabilities = capabilities)
    override val profiles = ActivityPubProfiles(api = api, account = account)
    override val notifications = ActivityPubNotifications(api = api, account = account, capabilities = capabilities)
    override val search = ActivityPubSearch(api = api, account = account)
    override val emojis = ActivityPubEmojis(api = api, capabilities = capabilities)
    override val publishing = ActivityPubPublishing(api = api, account = account, capabilities = capabilities)
    override val interactions = ActivityPubInteractions(api = api, account = account, capabilities = capabilities)
    override val scrobbles = ActivityPubScrobbles(api = api, account = account, capabilities = capabilities)
    override val filters = ActivityPubFilters(api = api, capabilities = capabilities)
    override val lists = ActivityPubLists(api = api, account = account)
    override val discovery = ActivityPubDiscovery(api = api, capabilities = capabilities)
    override val directMessages = ActivityPubDirectMessages(api = api, account = account, capabilities = capabilities)
    override val streaming =
        ActivityPubStreaming(api = api, account = account, capabilities = capabilities, http = http, token = token)
    override val push = ActivityPubPush(api = api, account = account)
    override val settingsStore = ActivityPubSettingsStore(api = api, account = account, capabilities = capabilities)
    override val admin =
        ActivityPubAdmin(
            families =
                AdminFamilies(
                    lookup = { NodeInfoClient(http).family(account.server) },
                    build = { family -> familyAdminFor(family = family, api = api, localHost = account.server.host) },
                    log = api.log,
                ),
        )
}
