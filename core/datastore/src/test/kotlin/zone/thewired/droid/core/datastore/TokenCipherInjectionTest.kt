package zone.thewired.droid.core.datastore

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class TokenCipherInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var cipher: TokenCipher

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides a working cipher`() {
        assertEquals("token", cipher.decrypt(cipher.encrypt("token", "account"), "account"))
    }
}
