package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.dialect

/** Where WiredBE keeps the token lifetimes only it has. */
internal val WIRED_AUTH_WIRE_FIELDS: Map<ConfigField, WireField> =
    mapOf(
        AuthConfigField.AdminTokenLifetime to lifetime(holder = "admin"),
        AuthConfigField.BotTokenLifetime to lifetime(holder = "bot"),
        AuthConfigField.UserTokenLifetime to lifetime(holder = "user"),
    )

/** How long the token of a [holder] lasts. */
private fun lifetime(holder: String): WireField = dialect(key = ":oauth_token_ttl_secs", path = listOf(holder))
