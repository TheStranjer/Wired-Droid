package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.encodeURLPath
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji

/** This metadata in the neutral model; missing text becomes empty. */
internal fun EmojiPackMetadataEntity.toMetadata(): AdminEmojiPackMetadata =
    AdminEmojiPackMetadata(
        description = description.orEmpty(),
        license = license.orEmpty(),
        homepage = homepage.orEmpty(),
        fallbackSource = fallbackSource.orEmpty(),
        isShared = isShared,
        isDownloadable = isDownloadable,
    )

/** This pack, called [name], in the neutral model. */
internal fun EmojiPackEntity.toPack(name: String): AdminEmojiPack =
    AdminEmojiPack(name = name, metadata = pack.toMetadata(), emojiCount = filesCount)

/** These files of the pack [pack] on [host] as emoji, ordered by shortcode. */
internal fun Map<String, String>.toEmoji(
    host: String,
    pack: String,
): List<AdminPackEmoji> =
    entries
        .sortedBy { it.key }
        .map { (shortcode, file) ->
            AdminPackEmoji(
                shortcode = shortcode,
                fileName = file,
                url = "https://$host/emoji/${pack.encodeURLPathPart()}/${file.encodeURLPath()}",
            )
        }

/** The metadata object the server takes: every text field that is not blank, and `share-files`. */
internal fun AdminEmojiPackMetadata.toJson(): JsonObject =
    JsonObject(
        listOf(
            "description" to description,
            "license" to license,
            "homepage" to homepage,
            "fallback-src" to fallbackSource,
        ).asSequence()
            .filter { (_, value) -> value.isNotBlank() }
            .map { (key, value) -> key to JsonPrimitive(value.trim()) }
            .toMap() + ("share-files" to JsonPrimitive(isShared)),
    )
