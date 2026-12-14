package zone.thewired.droid.feature.settings.connected

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import kotlin.test.Test
import kotlin.test.assertEquals

/** The words the settings have for each choice of consent. */
@RunWith(AndroidJUnit4::class)
class ConnectedPreferencesSectionTest {
    @Test
    fun `offers off, connected, learning and on-device in that order`() {
        val offered =
            listOf(
                ConnectedConsent.Off,
                ConnectedConsent.Connected,
                ConnectedConsent.Learning,
                ConnectedConsent.Device,
            )
        assertEquals(offered, SETTINGS_CONSENTS)
    }

    @Test
    fun `every consent has a settings name and explanation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val names = ConnectedConsent.entries.map { context.getString(it.settingsName()) }
        val explanations = ConnectedConsent.entries.map { context.getString(it.settingsExplanation()) }
        assertEquals(ConnectedConsent.entries.size, names.toSet().size)
        assertEquals(ConnectedConsent.entries.size, explanations.toSet().size)
    }
}
