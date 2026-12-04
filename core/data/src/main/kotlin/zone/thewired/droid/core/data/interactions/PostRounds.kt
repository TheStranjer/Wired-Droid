package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/**
 * Opens the account's session with [open] and runs the rounds for the post of [base]; without a session puts
 * [base] back. Always clears the in-flight mark.
 */
internal suspend fun AccountPosts.sync(
    base: Post,
    log: LogSink,
    open: suspend () -> InteractionApi?,
): PostChange =
    try {
        val api = open()
        if (api == null) {
            log.debug("no session for the account")
            store(base)
            PostChange.Failed(SessionError.Unauthorized)
        } else {
            rounds(api = api, base = base, log = log)
        }
    } finally {
        inFlight.remove(base.id)
    }

/**
 * Sends rounds of requests for the post of [base], the copy the server held before the first tap, until the
 * reader's intent stops changing: each round sends [requestsSince] the intent the round before sent, so the
 * taps made during a round go out together in the next. The first failure stops the rounds and puts back the
 * copy the server last confirmed; success keeps the server's last answer.
 */
private suspend fun AccountPosts.rounds(
    api: InteractionApi,
    base: Post,
    log: LogSink,
): PostChange {
    var sent = base
    var confirmed = base
    var failure: SessionError? = null
    var wanted = wanted(base)
    var requests = wanted.requestsSince(sent)
    while (failure == null && requests.isNotEmpty()) {
        log.debug("round sent (${base.id}): ${requests.joinToString()}")
        when (val outcome = api.sendAll(postId = base.id, requests = requests)) {
            is Outcome.Success -> confirmed = outcome.value.copy(boost = base.boost)
            is Outcome.Failure -> failure = outcome.error
        }
        sent = wanted
        wanted = wanted(base)
        requests = wanted.requestsSince(sent)
    }
    store(confirmed)
    log.debug(failure?.let { "changes failed (${base.id}): $it" } ?: "changes confirmed (${base.id})")
    return failure?.let { PostChange.Failed(it) } ?: PostChange.Applied(confirmed)
}

/** Sends [requests] one after another; the last answer, or the first failure, which stops the rest. */
private suspend fun InteractionApi.sendAll(
    postId: String,
    requests: List<InteractionRequest>,
): Outcome<Post> {
    var last = send(postId = postId, request = requests.first())
    for (request in requests.drop(n = 1)) {
        if (last is Outcome.Failure) break
        last = send(postId = postId, request = request)
    }
    return last
}
