package zone.thewired.droid.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.protocol.activitypub.ActivityPubAdapter
import java.util.Optional
import javax.inject.Singleton

/**
 * Registers every protocol the app is built with (decision 3). Adding a
 * protocol adds one `@IntoSet` provider here; nothing else in core changes.
 */
@Module
@InstallIn(SingletonComponent::class)
object ProtocolModule {
    /**
     * The one HTTP client every protocol shares, with WebSockets for live streams. Debug builds resolve `*.test`
     * host names to the development machine ([DevServerDns]); release builds
     * resolve everything through the system.
     */
    @Provides
    @Singleton
    fun httpClient(): HttpClient =
        HttpClient(OkHttp) {
            install(WebSockets)
            engine {
                config {
                    dns(DevServerDns(BuildConfig.DEV_SERVER_ADDRESS))
                }
            }
        }

    /**
     * The fediverse, through the Mastodon client API. It logs to the app's [LogSink]
     * when one is provided and discards its log lines otherwise.
     */
    @Provides
    @IntoSet
    fun activityPub(
        http: HttpClient,
        logSink: Optional<@JvmSuppressWildcards LogSink>,
    ): ProtocolAdapter =
        if (logSink.isPresent) {
            ActivityPubAdapter(http = http, log = logSink.get())
        } else {
            ActivityPubAdapter(http = http)
        }

    /** Every registered protocol. */
    @Provides
    @Singleton
    fun registry(adapters: Set<@JvmSuppressWildcards ProtocolAdapter>): ProtocolRegistry = ProtocolRegistry(adapters)
}
