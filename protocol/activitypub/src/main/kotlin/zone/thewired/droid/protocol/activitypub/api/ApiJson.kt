package zone.thewired.droid.protocol.activitypub.api

import kotlinx.serialization.json.Json

/** The JSON configuration for every Mastodon-API answer: lenient, because servers add and omit fields. */
internal val ApiJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
