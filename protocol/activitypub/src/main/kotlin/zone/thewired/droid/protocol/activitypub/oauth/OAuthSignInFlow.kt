package zone.thewired.droid.protocol.activitypub.oauth

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.URLBuilder
import kotlinx.serialization.SerializationException
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.AppRegistrationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.TokenEntity
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/**
 * OAuth 2 sign-in with PKCE against the Mastodon client API (decision 7).
 *
 * [start] registers this app with the server and builds the address to open in the browser;
 * [finish] trades the code the browser returned for a token and reads the account it belongs to.
 * The registration is kept in memory per server and redirect address, so retries reuse one app.
 * [revoke] invalidates a token on the server when the account signs out.
 * The client secret and the token never appear in an error or a log.
 */
internal class OAuthSignInFlow(
    private val http: HttpClient,
    private val random: SecureRandom = SecureRandom(),
) : SignInFlow {
    /** The apps this flow registered, by server and redirect address, kept while the app runs. */
    private val registrations = ConcurrentHashMap<Pair<ServerAddress, String>, AppRegistrationEntity>()

    override suspend fun start(
        server: ServerAddress,
        redirectUri: String,
        access: SignInAccess,
    ): Outcome<SignInStart> {
        val key = server to redirectUri
        val scopes = OAuthScopes.requestedFor(access)
        registrations[key]?.let { cached ->
            return Outcome.Success(begin(server = server, redirectUri = redirectUri, app = cached, scopes = scopes))
        }
        val registration =
            mapOf(
                "client_name" to CLIENT_NAME,
                "redirect_uris" to redirectUri,
                "scopes" to OAuthScopes.REGISTERED_SCOPES,
                "website" to WEBSITE,
            )
        return postForm(http = http, url = "${server.origin}$APPS_PATH", values = registration)
            .decoded<AppRegistrationEntity>()
            .map { app ->
                registrations[key] = app
                begin(server = server, redirectUri = redirectUri, app = app, scopes = scopes)
            }
    }

    override suspend fun finish(
        state: SignInState,
        callbackUri: String,
    ): Outcome<SignedIn> {
        val code =
            authorizationCode(
                callbackUri = callbackUri,
                redirectUri = state.redirectUri,
                expectedState = state.values[KEY_STATE],
            ) ?: return Outcome.Failure(SessionError.Unauthorized)
        return requestToken(state, code).andThen { token -> verify(state, token) }
    }

    override suspend fun revoke(
        server: ServerAddress,
        token: String,
        clientCredentials: String?,
    ): Outcome<Unit> {
        val app = clientCredentials?.let { readCredentials(it) }
        val form =
            buildMap {
                put(key = PARAM_TOKEN, value = token)
                app?.let { credentials ->
                    put(key = KEY_CLIENT_ID, value = credentials.clientId)
                    put(key = KEY_CLIENT_SECRET, value = credentials.clientSecret)
                }
            }
        return postForm(http = http, url = "${server.origin}$REVOKE_PATH", values = form).map { }
    }

    /** The app's credentials in [values] as the JSON [revoke] reads back, or null when the sign-in has none. */
    private fun clientCredentialsOf(values: Map<String, String>): String? {
        val id = values[KEY_CLIENT_ID] ?: return null
        val secret = values[KEY_CLIENT_SECRET] ?: return null
        return ApiJson.encodeToString(AppRegistrationEntity(clientId = id, clientSecret = secret))
    }

    /** The credentials [text] holds, or null when it is not what [clientCredentialsOf] wrote. */
    private fun readCredentials(text: String): AppRegistrationEntity? =
        try {
            ApiJson.decodeFromString<AppRegistrationEntity>(text)
        } catch (ignored: SerializationException) {
            null
        }

    /** The start of a sign-in on [server] asking for [scopes], with the credentials the server gave this app. */
    private fun begin(
        server: ServerAddress,
        redirectUri: String,
        app: AppRegistrationEntity,
        scopes: String,
    ): SignInStart {
        val verifier = random.newCodeVerifier()
        val state = random.newState()
        val authorizeUrl =
            authorizeUrl(
                server = server,
                parameters =
                    mapOf(
                        "response_type" to RESPONSE_TYPE_CODE,
                        KEY_CLIENT_ID to app.clientId,
                        PARAM_REDIRECT_URI to redirectUri,
                        PARAM_SCOPE to scopes,
                        KEY_STATE to state,
                        "code_challenge" to codeChallengeOf(verifier),
                        "code_challenge_method" to "S256",
                    ),
            )
        val values =
            mapOf(
                KEY_CLIENT_ID to app.clientId,
                KEY_CLIENT_SECRET to app.clientSecret,
                KEY_CODE_VERIFIER to verifier,
                KEY_STATE to state,
                KEY_SCOPE to scopes,
            )
        return SignInStart(
            authorizeUrl = authorizeUrl,
            state = SignInState(protocol = ActivityPub.ID, server = server, redirectUri = redirectUri, values = values),
        )
    }

    /** Trades [code] for an access token. */
    private suspend fun requestToken(
        state: SignInState,
        code: String,
    ): Outcome<TokenEntity> {
        val values = state.values
        val grant =
            mapOf(
                "grant_type" to "authorization_code",
                PARAM_CODE to code,
                KEY_CLIENT_ID to values[KEY_CLIENT_ID].orEmpty(),
                KEY_CLIENT_SECRET to values[KEY_CLIENT_SECRET].orEmpty(),
                PARAM_REDIRECT_URI to state.redirectUri,
                KEY_CODE_VERIFIER to values[KEY_CODE_VERIFIER].orEmpty(),
                PARAM_SCOPE to OAuthScopes.requestedIn(values[KEY_SCOPE]),
            )
        val outcome =
            postForm(http = http, url = "${state.server.origin}$TOKEN_PATH", values = grant)
                .decoded<TokenEntity>()
        if (outcome == Outcome.Failure(SessionError.Unauthorized)) {
            registrations.remove(state.server to state.redirectUri)
        }
        return outcome
    }

    /** Reads the account [token] belongs to and completes the sign-in. */
    private suspend fun verify(
        state: SignInState,
        token: TokenEntity,
    ): Outcome<SignedIn> =
        callApi {
            http.get("${state.server.origin}$VERIFY_PATH") {
                bearerAuth(token.accessToken)
                accept(ContentType.Application.Json)
            }
        }.decoded<AccountEntity>().andThen { entity -> signedIn(state, entity, token) }

    /** The signed-in account for [entity], or a failure when the server's account id is not usable as a key. */
    private fun signedIn(
        state: SignInState,
        entity: AccountEntity,
        token: TokenEntity,
    ): Outcome<SignedIn> =
        try {
            val account = AccountKey(protocol = ActivityPub.ID, server = state.server, userId = entity.id)
            val author = entity.toAuthor(localHost = state.server.host)
            val credentials = clientCredentialsOf(state.values)
            val requested = OAuthScopes.requestedIn(state.values[KEY_SCOPE])
            Outcome.Success(
                SignedIn(
                    account = account,
                    author = author,
                    token = token.accessToken,
                    clientCredentials = credentials,
                    adminAccess = OAuthScopes.adminAccess(requested = requested, granted = token.scope),
                ),
            )
        } catch (ignored: IllegalArgumentException) {
            Outcome.Failure(SessionError.Server(status = STATUS_OK, message = UNREADABLE_ANSWER))
        }

    /** The address on [server] where the user authorizes this app, with every parameter encoded. */
    private fun authorizeUrl(
        server: ServerAddress,
        parameters: Map<String, String>,
    ): String {
        val builder = URLBuilder(urlString = "${server.origin}$AUTHORIZE_PATH")
        parameters.forEach { (name, value) -> builder.parameters.append(name = name, value = value) }
        return builder.buildString()
    }

    private companion object {
        const val CLIENT_NAME = "Wired Droid"
        const val WEBSITE = "https://github.com/TheStranjer/Wired-Droid"
        const val APPS_PATH = "/api/v1/apps"
        const val AUTHORIZE_PATH = "/oauth/authorize"
        const val TOKEN_PATH = "/oauth/token"
        const val REVOKE_PATH = "/oauth/revoke"
        const val PARAM_TOKEN = "token"
        const val VERIFY_PATH = "/api/v1/accounts/verify_credentials"
        const val KEY_CLIENT_ID = "client_id"
        const val KEY_CLIENT_SECRET = "client_secret"
        const val KEY_CODE_VERIFIER = "code_verifier"
        const val KEY_STATE = "state"
        const val PARAM_REDIRECT_URI = "redirect_uri"
        const val PARAM_SCOPE = "scope"
        const val KEY_SCOPE = PARAM_SCOPE
        const val PARAM_CODE = "code"
        const val RESPONSE_TYPE_CODE = PARAM_CODE
    }
}
