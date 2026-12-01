package zone.thewired.droid.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import okhttp3.OkHttpClient
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.protocol.activitypub.ActivityPubAdapter
import javax.inject.Singleton

/**
 * Registers every protocol the app is built with (decision 3). Adding a
 * protocol adds one `@IntoSet` provider here; nothing else in core changes.
 */
@Module
@InstallIn(SingletonComponent::class)
object ProtocolModule {
    /** The one OkHttp client the API and images share; debug builds resolve `*.test` through [DevServerDns]. */
    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder().dns(DevServerDns(BuildConfig.DEV_SERVER_ADDRESS)).build()

    /**
     * The one HTTP client every protocol shares, with WebSockets for live streams. It runs on the shared
     * [okHttp] client, so debug builds resolve `*.test` host names to the development machine and release
     * builds resolve everything through the system.
     */
    @Provides
    @Singleton
    fun httpClient(okHttp: OkHttpClient): HttpClient =
        HttpClient(OkHttp) {
            install(WebSockets)
            engine { preconfigured = okHttp }
        }

    /**
     * The fediverse, through the Mastodon client API. It logs to the app's [LogSink].
     */
    @Provides
    @IntoSet
    fun activityPub(
        http: HttpClient,
        logSink: LogSink,
    ): ProtocolAdapter = ActivityPubAdapter(http = http, log = logSink)

    /** Every registered protocol. */
    @Provides
    @Singleton
    fun registry(adapters: Set<@JvmSuppressWildcards ProtocolAdapter>): ProtocolRegistry = ProtocolRegistry(adapters)
}
