package zone.thewired.droid.protocol.activitypub

import io.ktor.client.HttpClient
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.UnauthorizedListener
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.instance.InstanceClient
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoClient
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoDocument
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoResult
import zone.thewired.droid.protocol.activitypub.oauth.OAuthSignInFlow
import zone.thewired.droid.protocol.activitypub.session.ActivityPubSession

/** The tag of the breadcrumbs detection leaves. */
private const val LOG_TAG = "detect"

/**
 * The fediverse, reached through the Mastodon client API that Wired,
 * Mastodon, Pleroma and Akkoma serve (decision 3). The app never speaks
 * server-to-server ActivityPub itself; the server federates.
 */
public class ActivityPubAdapter(
    private val http: HttpClient,
    private val log: LogSink = LogSink { _, _, _ -> },
    /** Hears every request a session's server refused for bad credentials. */
    private val unauthorized: UnauthorizedListener = UnauthorizedListener { },
) : ProtocolAdapter {
    private val nodeInfo = NodeInfoClient(http)
    private val instance = InstanceClient(http)

    override val id: ProtocolId = ActivityPub.ID

    override val signIn: SignInFlow = OAuthSignInFlow(http)

    override suspend fun detect(server: ServerAddress): Detection =
        when (val result = nodeInfo.fetch(server)) {
            is NodeInfoResult.Found -> {
                noteDelegation(probed = server, found = result.server)
                detectionFor(result.server, result.document)
            }

            is NodeInfoResult.Failed -> {
                Detection.Unsupported(id, UnsupportedReason.Unreachable(result.detail))
            }
        }

    override fun openSession(
        account: AccountKey,
        token: String,
        capabilities: Capabilities,
    ): AccountSession =
        ActivityPubSession(
            account = account,
            capabilities = capabilities,
            api =
                ApiClient(
                    http = http,
                    server = account.server,
                    token = token,
                    log = log,
                    onUnauthorized = { unauthorized.onUnauthorized(account) },
                ),
            http = http,
            token = token,
        )

    /** Leaves a breadcrumb when [probed] hands its discovery documents to another server. */
    private fun noteDelegation(
        probed: ServerAddress,
        found: ServerAddress,
    ) {
        if (found == probed) return
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "detect: ${probed.host} delegates to ${found.host}")
    }

    private suspend fun detectionFor(
        server: ServerAddress,
        document: NodeInfoDocument,
    ): Detection {
        val software = ServerSoftware(name = document.software.name.lowercase(), version = document.software.version)
        val family =
            BackendFamily.identify(software.name)
                ?: return Detection.Unsupported(id, UnsupportedReason.UnknownSoftware(software))
        val version = SoftwareVersion.parse(software.version)
        if (version != null && version < family.minimumVersion) {
            return Detection.Unsupported(
                id,
                UnsupportedReason.SoftwareTooOld(software, family.minimumVersion.toString()),
            )
        }
        return Detection.Supported(
            protocol = id,
            server = server,
            software = software,
            capabilities =
                CapabilityMap.capabilitiesOf(
                    family = family,
                    version = version,
                    features = document.features,
                    postFormats = document.postFormats,
                ),
            limits = instance.limits(server),
        )
    }
}
