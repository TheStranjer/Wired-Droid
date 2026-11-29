package zone.thewired.droid.protocol.activitypub.mapping

/** Returns this text, or null when it is null or blank. */
internal fun String?.nullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
