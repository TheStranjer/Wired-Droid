package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.ProfileField
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.FieldEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MentionEntity

/** The characters a handle's user part may hold; anything else is replaced when sanitising. */
private val INVALID_USER_CHARACTERS = Regex("[^A-Za-z0-9_.-]")

/** The user part used when sanitising leaves nothing to build a handle from. */
private const val UNKNOWN_USER = "unknown"

/** Builds the handle for an `acct` value, placing a local one (no `@`) on [localHost]; never throws on odd input. */
internal fun handleFromAcct(
    acct: String,
    username: String,
    localHost: String,
): Handle {
    val host = localHost.lowercase()
    val remoteHost = if ('@' in acct) acct.substringAfter('@').lowercase() else host
    val parsed = Handle.parse("${acct.substringBefore('@')}@$remoteHost")
    if (parsed != null) return parsed
    val user = username.replace(regex = INVALID_USER_CHARACTERS, replacement = "_").ifEmpty { UNKNOWN_USER }
    return Handle(user = user, host = host)
}

/** Maps this account to a [Handle]: its `fqn` when the server sent a usable one, else `acct` on [localHost]. */
internal fun AccountEntity.toHandle(localHost: String): Handle =
    Handle.parse(fqn) ?: handleFromAcct(acct, username, localHost)

/** Maps this mention's `acct` to a [Handle], using [localHost] for local accounts. */
internal fun MentionEntity.toHandle(localHost: String): Handle = handleFromAcct(acct, username, localHost)

/** Maps this account to the compact [Author] shown on posts. */
internal fun AccountEntity.toAuthor(localHost: String): Author =
    Author(
        id = id,
        handle = toHandle(localHost),
        displayName = displayName,
        avatarUrl = avatarStatic.nullIfBlank() ?: avatar.nullIfBlank(),
        emojis = emojis.map { it.toCustomEmoji() },
        isBot = isBot,
        isLocked = isLocked,
    )

/** Maps this account to the full [Profile]. */
internal fun AccountEntity.toProfile(localHost: String): Profile =
    Profile(
        author = toAuthor(localHost),
        note = note,
        headerUrl = header.nullIfBlank(),
        url = url.nullIfBlank(),
        fields = fields.map { it.toProfileField() },
        followersCount = followersCount,
        followingCount = followingCount,
        postsCount = statusesCount,
        createdAt = parseInstantOrNull(createdAt),
        isFollowersCountHidden = pleroma?.isFollowersCountHidden == true,
        isFollowingCountHidden = pleroma?.isFollowingCountHidden == true,
        areFollowersHidden = pleroma?.areFollowersHidden == true,
        areFollowsHidden = pleroma?.areFollowsHidden == true,
    )

/** Maps this profile field, parsing its verification time. */
internal fun FieldEntity.toProfileField(): ProfileField =
    ProfileField(name = name, value = value, verifiedAt = parseInstantOrNull(verifiedAt))
