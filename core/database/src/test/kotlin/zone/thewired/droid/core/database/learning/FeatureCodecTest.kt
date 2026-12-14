package zone.thewired.droid.core.database.learning

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Tests how features are stored as text. */
class FeatureCodecTest {
    @Test
    fun `features round-trip`() {
        val features = listOf(-1.0, 0.0, 0.25, 1.0)
        assertEquals(features, decodeFeatures(encodeFeatures(features)))
    }

    @Test
    fun `broken text decodes to nothing`() {
        assertNull(decodeFeatures("[1,"))
        assertNull(decodeFeatures(""""x""""))
    }
}
