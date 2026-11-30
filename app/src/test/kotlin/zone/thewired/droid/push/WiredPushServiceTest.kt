package zone.thewired.droid.push

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.data.PublicKeySet
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import zone.thewired.droid.core.push.PushRegistrar
import zone.thewired.droid.core.push.PushStatus
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class WiredPushServiceTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var registrar: PushRegistrar

    @Before
    fun setUp() {
        hilt.inject()
    }

    /** The service as the system builds it. */
    private fun service(): WiredPushService = Robolectric.buildService(WiredPushService::class.java).create().get()

    @Test
    fun `a failed registration shows in the push status`() {
        service().onRegistrationFailed(FailedReason.NETWORK, "x")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(PushStatus.Failed("NETWORK"), registrar.status.value)
    }

    @Test
    fun `events for an unknown instance are ignored`() {
        val service = service()
        val endpoint =
            PushEndpoint(
                url = "https://push.example/1",
                pubKeySet = PublicKeySet(pubKey = "p", auth = "a"),
                temporary = false,
            )
        service.onNewEndpoint(endpoint, "garbage")
        service.onMessage(PushMessage(content = "{}".toByteArray(), decrypted = true), "garbage")
        service.onUnregistered("garbage")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(PushStatus.Off, registrar.status.value)
    }
}
