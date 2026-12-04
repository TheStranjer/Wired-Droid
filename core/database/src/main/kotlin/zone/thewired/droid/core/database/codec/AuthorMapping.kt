package zone.thewired.droid.core.database.codec

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import kotlin.time.Instant

/** This author in its cached form. */
internal fun Author.toCached(): CachedAuthor =
    CachedAuthor(
        id = id,
        handle = handle.toCached(),
        displayName = displayName,
        avatarUrl = avatarUrl,
        emojis = emojis.map { it.toCached() },
        isBot = isBot,
        isLocked = isLocked,
    )

/** The author this holds. */
internal fun CachedAuthor.toAuthor(): Author =
    Author(
        id = id,
        handle = handle.toHandle(),
        displayName = displayName,
        avatarUrl = avatarUrl,
        emojis = emojis.map { it.toEmoji() },
        isBot = isBot,
        isLocked = isLocked,
    )

/** This handle in its cached form. */
internal fun Handle.toCached(): CachedHandle = CachedHandle(user = user, host = host)

/** The handle this holds; throws [IllegalArgumentException] when [Handle] refuses it. */
internal fun CachedHandle.toHandle(): Handle = Handle(user = user, host = host)

/** This emoji in its cached form. */
internal fun CustomEmoji.toCached(): CachedEmoji =
    CachedEmoji(
        shortcode = shortcode,
        url = url,
        category = category,
        isVisibleInPicker = isVisibleInPicker,
    )

/** The emoji this holds. */
internal fun CachedEmoji.toEmoji(): CustomEmoji =
    CustomEmoji(
        shortcode = shortcode,
        url = url,
        category = category,
        isVisibleInPicker = isVisibleInPicker,
    )

/** This boost in its cached form. */
internal fun Boost.toCached(): CachedBoost = CachedBoost(id = id, by = by.toCached(), createdAt = createdAt.toString())

/** The boost this holds. */
internal fun CachedBoost.toBoost(): Boost = Boost(id = id, by = by.toAuthor(), createdAt = Instant.parse(createdAt))
