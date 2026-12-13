package zone.thewired.droid.feature.settings.connected

import zone.thewired.droid.core.protocol.session.ConnectedWeights
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ConnectedWeightTest {
    @Test
    fun `sets and reads back every weight alone`() {
        val defaults = ConnectedWeights()
        ConnectedWeight.entries.forEach { weight ->
            val changed = defaults.withWeight(weight, 0.4)
            assertEquals(0.4, changed.weightOf(weight))
            ConnectedWeight.entries.filter { it != weight }.forEach { other ->
                assertEquals(defaults.weightOf(other), changed.weightOf(other))
            }
        }
    }

    @Test
    fun `content and visual are multipliers up to three`() {
        listOf(ConnectedWeight.Content, ConnectedWeight.Visual).forEach { weight ->
            assertEquals(3f, weight.max)
            assertEquals(29, weight.steps)
            assertFalse(weight.isShare)
        }
    }
}
