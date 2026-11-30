package zone.thewired.droid.core.push

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.unifiedpush.android.connector.keys.KeyManager
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Checks the gateway against the real connector, which has no distributor under Robolectric. */
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ConnectorPushGatewayTest {
    /** Runs every connector call in one method, because the connector keeps a process-wide database. */
    @Test
    fun `talks to the connector without a distributor installed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gateway = PushModule.gateway(context, FakeKeyManager())

        assertNull(gateway.savedDistributor())
        assertNull(gateway.defaultDistributor())
        assertTrue(gateway.installedDistributors().isEmpty())

        gateway.useDistributor("org.example.distributor")
        gateway.register("instance-1")
        gateway.unregister("instance-1")

        assertNotNull(PushModule.keyManager(context))
    }

    /** A key manager that holds no keys, because the Android Keystore is missing under Robolectric. */
    private class FakeKeyManager : KeyManager {
        /** The instances a key was generated for. */
        val generated = mutableListOf<String>()

        /** The instances whose key was deleted. */
        val deleted = mutableListOf<String>()

        override fun decrypt(
            instance: String,
            sealed: ByteArray,
        ): ByteArray? = null

        override fun getPublicKeySet(instance: String) = null

        override fun exists(instance: String): Boolean = false

        override fun generate(instance: String) {
            generated += instance
        }

        override fun delete(instance: String) {
            deleted += instance
        }
    }
}
