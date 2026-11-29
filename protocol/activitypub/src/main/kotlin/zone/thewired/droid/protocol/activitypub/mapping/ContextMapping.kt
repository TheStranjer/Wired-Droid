package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.protocol.activitypub.api.entity.ContextEntity

/** Maps this context to a [PostThread] around the already mapped [focus] post. */
internal fun ContextEntity.toThread(
    focus: Post,
    localHost: String,
): PostThread =
    PostThread(
        ancestors = ancestors.map { it.toPost(localHost) },
        focus = focus,
        descendants = descendants.map { it.toPost(localHost) },
    )
