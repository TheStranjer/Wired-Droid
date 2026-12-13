package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** Turns a dialect's config JSON into the neutral tree and back. */
internal interface ConfigCodec {
    /** The neutral value of [json]. */
    fun decode(json: JsonElement): ConfigValue

    /** The JSON the server reads [value] from. */
    fun encode(value: ConfigValue): JsonElement
}
