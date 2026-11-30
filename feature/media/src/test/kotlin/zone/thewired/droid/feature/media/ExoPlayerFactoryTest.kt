package zone.thewired.droid.feature.media

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class ExoPlayerFactoryTest {
    @Test
    fun `builds a player that is idle until it is told to play`() {
        val player = ExoPlayerFactory.create(ApplicationProvider.getApplicationContext())
        try {
            assertEquals(false, player.playWhenReady)
        } finally {
            player.release()
        }
    }
}
