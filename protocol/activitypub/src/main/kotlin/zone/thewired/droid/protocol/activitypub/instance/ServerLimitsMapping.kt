package zone.thewired.droid.protocol.activitypub.instance

import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.protocol.activitypub.api.entity.InstanceV1Entity
import zone.thewired.droid.protocol.activitypub.api.entity.InstanceV2ConfigurationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PollsConfigEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusesConfigEntity

/** Builds [ServerLimits] from an instance document's configuration; each missing value comes from the defaults. */
internal fun InstanceV2ConfigurationEntity?.toLimits(): ServerLimits {
    val default = ServerLimits.DEFAULT
    val polls = this?.polls
    return ServerLimits(
        maxCharacters = this?.statuses?.maxCharacters ?: default.maxCharacters,
        maxMediaAttachments = this?.mediaAttachments?.maxMediaAttachments ?: default.maxMediaAttachments,
        maxPollOptions = polls?.maxOptions ?: default.maxPollOptions,
        maxPollOptionCharacters = polls?.maxCharactersPerOption ?: default.maxPollOptionCharacters,
        minPollExpirationSeconds = polls?.minExpiration ?: default.minPollExpirationSeconds,
        maxPollExpirationSeconds = polls?.maxExpiration ?: default.maxPollExpirationSeconds,
    )
}

/** Folds the v1-only `max_toot_chars` and `poll_limits` into the configuration, which wins where it has a value. */
internal fun InstanceV1Entity.toConfiguration(): InstanceV2ConfigurationEntity =
    InstanceV2ConfigurationEntity(
        statuses = StatusesConfigEntity(maxCharacters = configuration?.statuses?.maxCharacters ?: maxTootChars),
        mediaAttachments = configuration?.mediaAttachments,
        polls =
            PollsConfigEntity(
                maxOptions = configuration?.polls?.maxOptions ?: pollLimits?.maxOptions,
                maxCharactersPerOption = configuration?.polls?.maxCharactersPerOption ?: pollLimits?.maxOptionChars,
                minExpiration = configuration?.polls?.minExpiration ?: pollLimits?.minExpiration,
                maxExpiration = configuration?.polls?.maxExpiration ?: pollLimits?.maxExpiration,
            ),
    )
