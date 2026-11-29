package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Checks the value semantics of an entity: it survives an encode and decode round trip, both with every
 * field set ([full]) and with only the required ones ([minimal]); equality, hash code and text form
 * agree with that; and each of the [variants] (the full value with one field changed) differs from it.
 */
internal inline fun <reified T : Any> assertValueSemantics(
    full: T,
    minimal: T,
    variants: List<T>,
) {
    for (value in listOf(full, minimal)) {
        val decoded = ApiJson.decodeFromString<T>(ApiJson.encodeToString(value))
        assertEquals(value, decoded)
        assertEquals(value.hashCode(), decoded.hashCode())
        assertEquals(value.toString(), decoded.toString())
        assertTrue(value.toString().isNotEmpty())
        assertNotEquals<Any?>(value, null)
        assertNotEquals<Any?>(value, "not an entity")
    }
    assertNotEquals(full, minimal)
    for (variant in variants) {
        assertNotEquals(full, variant)
    }
}
