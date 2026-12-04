package zone.thewired.droid.core.database.codec

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.LinkCardKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.model.Visibility
import kotlin.time.Instant

/** The cached kind of a [Quote.Shown]. */
private const val SHOWN = "shown"

/** The cached kind of [Quote.Pending]. */
private const val PENDING = "pending"

/** The cached kind of [Quote.Removed]. */
private const val REMOVED = "removed"

/** The cached kind of [Quote.Hidden]. */
private const val HIDDEN = "hidden"

/** This post in its cached form. */
internal fun Post.toCached(): CachedPost =
    CachedPost(
        id = id,
        url = url,
        author = author.toCached(),
        createdAt = createdAt.toString(),
        editedAt = editedAt?.toString(),
        content = content,
        spoilerText = spoilerText,
        isSensitive = isSensitive,
        visibility = visibility.name,
        media = media.map { it.toCached() },
        poll = poll?.toCached(),
        mentions = mentions.map { it.toCached() },
        tags = tags,
        emojis = emojis.map { it.toCached() },
        replyToId = replyToId,
        replyTo = replyTo?.toCached(),
        repliesCount = repliesCount,
        boostsCount = boostsCount,
        favouritesCount = favouritesCount,
        isFavourited = isFavourited,
        isBoosted = isBoosted,
        isBookmarked = isBookmarked,
        reactions = reactions.map { it.toCached() },
        boost = boost?.toCached(),
        quote = quote?.toCached(),
        filters = filters.map { it.toCached() },
        isPinned = isPinned,
        card = card?.toCached(),
    )

/** The post this holds; throws [IllegalArgumentException] for a value the model does not accept. */
internal fun CachedPost.toPost(): Post =
    Post(
        id = id,
        url = url,
        author = author.toAuthor(),
        createdAt = Instant.parse(createdAt),
        editedAt = editedAt?.let { Instant.parse(it) },
        content = content,
        spoilerText = spoilerText,
        isSensitive = isSensitive,
        visibility = Visibility.valueOf(visibility),
        media = media.map { it.toMedia() },
        poll = poll?.toPoll(),
        mentions = mentions.map { it.toHandle() },
        tags = tags,
        emojis = emojis.map { it.toEmoji() },
        replyToId = replyToId,
        replyTo = replyTo?.toHandle(),
        repliesCount = repliesCount,
        boostsCount = boostsCount,
        favouritesCount = favouritesCount,
        isFavourited = isFavourited,
        isBoosted = isBoosted,
        isBookmarked = isBookmarked,
        reactions = reactions.map { it.toReaction() },
        boost = boost?.toBoost(),
        quote = quote?.toQuote(),
        filters = filters.map { it.toFilter() },
        isPinned = isPinned,
        card = card?.toCard(),
    )

/** This quote in its cached form. */
internal fun Quote.toCached(): CachedQuote =
    when (this) {
        is Quote.Shown -> CachedQuote(kind = SHOWN, post = post.toCached())
        Quote.Pending -> CachedQuote(kind = PENDING)
        Quote.Removed -> CachedQuote(kind = REMOVED)
        Quote.Hidden -> CachedQuote(kind = HIDDEN)
    }

/** The quote this holds; an unknown kind, or a shown one without its post, is [Quote.Hidden]. */
internal fun CachedQuote.toQuote(): Quote =
    when (kind) {
        SHOWN -> post?.let { Quote.Shown(post = it.toPost()) } ?: Quote.Hidden
        PENDING -> Quote.Pending
        REMOVED -> Quote.Removed
        else -> Quote.Hidden
    }

/** This filter in its cached form. */
internal fun PostFilter.toCached(): CachedFilter =
    CachedFilter(
        id = id,
        title = title,
        action = action.name,
        contexts = contexts.map { it.name }.sorted(),
    )

/** The filter this holds. */
internal fun CachedFilter.toFilter(): PostFilter =
    PostFilter(
        id = id,
        title = title,
        action = FilterAction.valueOf(action),
        contexts = contexts.map { FilterContext.valueOf(it) }.toSet(),
    )

/** This card in its cached form. */
internal fun LinkCard.toCached(): CachedCard =
    CachedCard(
        url = url,
        title = title,
        description = description,
        imageUrl = imageUrl,
        imageDescription = imageDescription,
        providerName = providerName,
        kind = kind.name,
    )

/** The card this holds. */
internal fun CachedCard.toCard(): LinkCard =
    LinkCard(
        url = url,
        title = title,
        description = description,
        imageUrl = imageUrl,
        imageDescription = imageDescription,
        providerName = providerName,
        kind = LinkCardKind.valueOf(kind),
    )
