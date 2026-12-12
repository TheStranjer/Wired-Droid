package zone.thewired.droid.di

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.gif.AnimatedImageDecoder
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageModuleTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val png = Base64.decode(PNG_BASE64, Base64.DEFAULT)

    @Test
    fun `fetches https images over the shared client`() =
        runTest {
            val loader = ImageModule.imageLoader(context, clientAnswering(code = 200))
            val request = ImageRequest.Builder(context).data("https://example.test/a.png").build()
            assertIs<SuccessResult>(loader.execute(request))
        }

    @Test
    fun `reports an error when the server answers not found`() =
        runTest {
            val loader = ImageModule.imageLoader(context, clientAnswering(code = 404))
            val request = ImageRequest.Builder(context).data("https://example.test/missing.png").build()
            assertIs<ErrorResult>(loader.execute(request))
        }

    @Test
    fun `plays animated images with the platform's animated decoder`() {
        val loader = ImageModule.imageLoader(context, clientAnswering(code = 200))
        assertTrue(loader.components.decoderFactories.any { it is AnimatedImageDecoder.Factory })
    }

    private fun clientAnswering(code: Int): OkHttpClient {
        val answer =
            Interceptor { chain ->
                Response
                    .Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("answer")
                    .header("Content-Type", "image/png")
                    .body(png.toResponseBody("image/png".toMediaType()))
                    .build()
            }
        return OkHttpClient.Builder().addInterceptor(answer).build()
    }

    private companion object {
        /** A 1x1 PNG. */
        const val PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg=="
    }
}
