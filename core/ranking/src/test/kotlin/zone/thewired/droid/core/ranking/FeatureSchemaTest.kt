package zone.thewired.droid.core.ranking

import zone.thewired.droid.core.protocol.session.CandidateBatch
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which batches this module can score. */
class FeatureSchemaTest {
    /** A batch of this module's schema, with no candidates. */
    private val batch =
        CandidateBatch(
            schema = FeatureSchema.VERSION,
            featureNames = FeatureSchema.NAMES,
            candidates = emptyList(),
        )

    @Test
    fun `a batch of this schema can be scored`() {
        assertTrue(batch.isScorable())
    }

    @Test
    fun `another schema or other names cannot`() {
        assertFalse(batch.copy(schema = 2).isScorable())
        assertFalse(batch.copy(featureNames = FeatureSchema.NAMES.reversed()).isScorable())
    }
}
