package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class TinkTokenCipherTest {
    private val cipher = TinkTokenCipher(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun `encrypt then decrypt round-trips`() {
        val ciphertext = cipher.encrypt("s3cret-token", "account")
        assertEquals("s3cret-token", cipher.decrypt(ciphertext, "account"))
    }

    @Test
    fun `the ciphertext hides the plaintext`() {
        val ciphertext = cipher.encrypt("s3cret-token", "account")
        assertNotEquals("s3cret-token", ciphertext)
        assertFalse(ciphertext.contains("s3cret-token"))
    }

    @Test
    fun `decrypt with other associated data returns null`() {
        val ciphertext = cipher.encrypt("s3cret-token", "account")
        assertNull(cipher.decrypt(ciphertext, "other account"))
    }

    @Test
    fun `decrypt of garbage Base64 returns null`() {
        assertNull(cipher.decrypt("not base64 !!!", "account"))
    }

    @Test
    fun `decrypt of Base64 that is not a ciphertext returns null`() {
        assertNull(cipher.decrypt(Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3)), "account"))
    }

    @Test
    fun `decrypt of a tampered ciphertext returns null`() {
        val bytes = Base64.getDecoder().decode(cipher.encrypt("s3cret-token", "account"))
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        assertNull(cipher.decrypt(Base64.getEncoder().encodeToString(bytes), "account"))
    }
}
