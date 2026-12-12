package zone.thewired.droid.feature.settings.connected

import zone.thewired.droid.core.protocol.session.ConnectedWeights
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
