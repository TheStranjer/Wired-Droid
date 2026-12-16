package zone.thewired.droid.feature.settings.connected

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.settings.connected.ConnectedDoubles.MemoryModels
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectedWeightsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.ConnectedTimeline)))
    private val models = MemoryModels()
    private val factory =
        viewModelFactory {
            initializer {
                ConnectedWeightsViewModel(
                    account = key.storageKey,
                    sessions = SessionProvider { session },
                    connected = ConnectedPreferencesRepository(sessions = { session }, log = compose.log),
                    sharing = ModelSharing({ session }, models, compose.log),
                    log = compose.log,
                )
            }
        }

    @Test
    fun `shows the account's weights and goes back`() {
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights(affinity = 1.5)) }
        var backs = 0
        compose.setContent {
            WiredTheme {
                ConnectedWeightsRoute(account = key.storageKey, onBack = { backs++ }, viewModelFactory = factory)
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("×1.5"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }

    /** The route hands the consent choices and the language switch to the view model. */
    @Test
    fun `choosing a consent and switching the filter save them`() {
        val saved = mutableListOf<ConnectedPreferencesChange>()
        val kept = ConnectedPreferences(ConnectedConsent.Learning)
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights()) }
        session.discovery.connectedPreferences = { Outcome.Success(kept) }
        session.discovery.saveConnectedPreferences = { change ->
            saved += change
            Outcome.Success(kept)
        }
        compose.setContent {
            WiredTheme {
                ConnectedWeightsRoute(account = key.storageKey, onBack = {}, viewModelFactory = factory)
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("only show posts in my languages"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("off").performScrollTo().performClick()
        compose.onNodeWithText("only show posts in my languages").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { saved.size == 2 }
        assertEquals(
            listOf(
                ConnectedPreferencesChange(consent = ConnectedConsent.Off),
                ConnectedPreferencesChange(isLanguageFilterOn = false),
            ),
            saved,
        )
    }

    /** The route hands the share switch to the view model. */
    @Test
    fun `switching the share switch keeps the choice`() {
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights()) }
        session.discovery.connectedPreferences = {
            Outcome.Success(ConnectedPreferences(ConnectedConsent.Device))
        }
        compose.setContent {
            WiredTheme {
                ConnectedWeightsRoute(account = key.storageKey, onBack = {}, viewModelFactory = factory)
            }
        }
        val label = "carry my model to my other devices"
        compose.waitUntilAtLeastOneExists(hasText(label), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText(label).performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { key in models.shared }
        compose.onNodeWithText(label).assertIsOn()
    }

    /** The on-device row is there, and tapping it writes that consent to the server. */
    @Test
    fun `on-device ranking can be chosen in settings`() {
        val saved = showConsent(ConnectedConsent.Learning)
        compose.onNodeWithText("on this phone").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("on this phone") and isSelected(), timeoutMillis = WAIT_MILLIS)
        assertEquals(listOf(ConnectedPreferencesChange(consent = ConnectedConsent.Device)), saved)
    }

    /** Ranking on the phone brings up the choice of carrying its model. */
    @Test
    fun `choosing on-device ranking shows the share switch`() {
        val _ = showConsent(ConnectedConsent.Learning)
        compose.onNodeWithText(SHARE_LABEL).assertDoesNotExist()
        compose.onNodeWithText("on this phone").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText(SHARE_LABEL), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText(SHARE_LABEL).performScrollTo().assertIsDisplayed()
    }

    /** Ranking elsewhere takes the choice of carrying a model away. */
    @Test
    fun `leaving on-device ranking hides the share switch`() {
        val _ = showConsent(ConnectedConsent.Device)
        compose.onNodeWithText(SHARE_LABEL).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("learning").performScrollTo().performClick()
        compose.waitUntilDoesNotExist(hasText(SHARE_LABEL), timeoutMillis = WAIT_MILLIS)
    }

    /**
     * Shows the loaded route of a reader whose server keeps [consent] and whatever is saved after it; answers
     * with the changes the server was asked to save, as they come in.
     */
    private fun showConsent(consent: ConnectedConsent): List<ConnectedPreferencesChange> {
        val saved = mutableListOf<ConnectedPreferencesChange>()
        val kept = ConnectedPreferences(consent)
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights()) }
        session.discovery.connectedPreferences = { Outcome.Success(kept) }
        session.discovery.saveConnectedPreferences = { change ->
            saved += change
            Outcome.Success(kept.copy(consent = change.consent))
        }
        compose.setContent {
            WiredTheme {
                ConnectedWeightsRoute(account = key.storageKey, onBack = {}, viewModelFactory = factory)
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("on this phone"), timeoutMillis = WAIT_MILLIS)
        return saved
    }
}

/** What the share switch is labelled. */
private const val SHARE_LABEL = "carry my model to my other devices"

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
