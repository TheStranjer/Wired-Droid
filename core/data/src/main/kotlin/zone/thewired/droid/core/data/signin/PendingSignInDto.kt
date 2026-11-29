package zone.thewired.droid.core.data.signin

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.data.ServerLimitsDto
import zone.thewired.droid.core.data.toCapabilities
import zone.thewired.droid.core.data.toDto
import zone.thewired.droid.core.data.toLimits
import zone.thewired.droid.core.data.toNames
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.signin.SignInState

/** The stored form of a [PendingSignIn], which the core types cannot be serialized as directly. */
@Serializable
internal data class PendingSignInDto(
    /** The id of the protocol that began the sign-in. */
    val protocol: String,
    /** The origin of the server being signed in to. */
    val server: String,
    /** The address the browser returns to. */
    val redirectUri: String,
    /** The protocol's own data; holds the client secret and the PKCE verifier. */
    val values: Map<String, String>,
    /** The names of the server's capabilities. */
    val capabilities: List<String> = emptyList(),
    /** The server's limits. */
    val limits: ServerLimitsDto,
)

/** This sign-in in its stored form. */
internal fun PendingSignIn.toDto(): PendingSignInDto =
    PendingSignInDto(
        protocol = state.protocol.value,
        server = state.server.origin,
        redirectUri = state.redirectUri,
        values = state.values,
        capabilities = capabilities.toNames(),
        limits = limits.toDto(),
    )

/** The sign-in this stored form describes, or null when its protocol or server cannot be read. */
internal fun PendingSignInDto.toPending(): PendingSignIn? {
    val address = ServerAddress.parse(server) ?: return null
    val id =
        try {
            ProtocolId(protocol)
        } catch (ignored: IllegalArgumentException) {
            return null
        }
    return PendingSignIn(
        state = SignInState(protocol = id, server = address, redirectUri = redirectUri, values = values),
        capabilities = capabilities.toCapabilities(),
        limits = limits.toLimits(),
    )
}
