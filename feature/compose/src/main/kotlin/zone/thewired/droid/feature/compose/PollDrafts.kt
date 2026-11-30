package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.PollDraft

/** The durations the reader may pick for a poll, in seconds: 5 min, 30 min, 1 h, 6 h, 1 d, 3 d and 7 d. */
private val POLL_DURATIONS = listOf(300, 1_800, 3_600, 21_600, 86_400, 259_200, 604_800)

/** The durations in [POLL_DURATIONS] that this server's range allows. */
internal fun ServerLimits.pollDurations(): List<Int> =
    POLL_DURATIONS.filter { it in minPollExpirationSeconds..maxPollExpirationSeconds }

/** [seconds] moved into the range of this server, the shortest wins when the range is empty. */
internal fun ServerLimits.clampPollDuration(seconds: Int): Int =
    seconds.coerceAtMost(maxPollExpirationSeconds).coerceAtLeast(minPollExpirationSeconds)

/** Whether every option has text, so the poll can be sent. */
internal fun PollEditorState.isComplete(): Boolean = options.all { it.isNotBlank() }

/** The poll as the server takes it. */
internal fun PollEditorState.toDraft(): PollDraft =
    PollDraft(options = options, expiresInSeconds = durationSeconds, isMultipleChoice = isMultipleChoice)

/** The first [limit] code points of this text, so a cut never splits an emoji. */
internal fun String.truncated(limit: Int): String {
    val count = codePointCount(beginIndex = 0, endIndex = length)
    if (count <= limit) return this
    return substring(startIndex = 0, endIndex = offsetByCodePoints(index = 0, codePointOffset = limit))
}
