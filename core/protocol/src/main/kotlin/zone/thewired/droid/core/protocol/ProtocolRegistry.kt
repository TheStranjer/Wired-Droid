package zone.thewired.droid.core.protocol

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress

/** Every protocol adapter the app was built with, looked up by id (decision 3). */
public class ProtocolRegistry(
    adapters: Set<ProtocolAdapter>,
) {
    private val byId: Map<ProtocolId, ProtocolAdapter> = adapters.associateBy { it.id }

    init {
        require(byId.size == adapters.size) { "Two protocol adapters share an id: ${adapters.map { it.id }}" }
    }

    /** The ids of every registered protocol. */
    public val ids: Set<ProtocolId>
        get() = byId.keys

    /** The adapter for [id], or null when no such protocol is registered. */
    public fun adapter(id: ProtocolId): ProtocolAdapter? = byId[id]

    /** Asks every adapter about [server] at once, in registration order. */
    public suspend fun detect(server: ServerAddress): List<Detection> =
        coroutineScope {
            byId.values.map { adapter -> async { adapter.detect(server) } }.awaitAll()
        }
}
