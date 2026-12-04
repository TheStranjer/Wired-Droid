package zone.thewired.droid.core.database

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.database.codec.CachedPost
import zone.thewired.droid.core.database.codec.toCached
import zone.thewired.droid.core.database.codec.toPost
import zone.thewired.droid.core.model.Post

/** Turns posts into the text the timeline cache stores, and back. */
public object PostCodec {
    /** The JSON format: lenient about fields it does not know, so older and newer rows both read. */
    private val json = Json { ignoreUnknownKeys = true }

    /** [post] as cache text. */
    public fun encode(post: Post): String = json.encodeToString(CachedPost.serializer(), post.toCached())

    /** The post [text] holds, or null when it is not cache text this version can read. */
    public fun decode(text: String): Post? =
        try {
            json.decodeFromString(CachedPost.serializer(), text).toPost()
        } catch (ignored: SerializationException) {
            null
        } catch (ignored: IllegalArgumentException) {
            null
        }
}
