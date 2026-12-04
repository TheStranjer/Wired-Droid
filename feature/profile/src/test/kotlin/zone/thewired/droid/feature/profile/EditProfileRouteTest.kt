package zone.thewired.droid.feature.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ProfileFixtures.FakeImageReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditProfileRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeImageReader()
    private val sent = mutableListOf<ProfileEdit>()
    private var done = 0

    /** Shows the route; every launch of the picker answers with [picked], or with a cancel when it is null. */
    private fun show(picked: Uri? = null) {
        session.profiles.editableProfile =
            { Outcome.Success(EditableProfile("Lain", "Present day", listOf(ProfileFieldEdit("Site", "example.com")))) }
        session.profiles.updateProfile = { edit ->
            sent += edit
            Outcome.Success(ProfileFixtures.profile())
        }
        val viewModel =
            EditProfileViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                reader = reader,
                log = compose.log,
            )
        val owner = pickerOwner(picked)
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    EditProfileRoute(
                        account = key.storageKey,
                        onDone = { done++ },
                        accountHandle = "@me@example.social",
                        viewModelFactory = viewModelFactory { initializer { viewModel } },
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Lain"), timeoutMillis = WAIT_MILLIS)
    }

    /** An owner whose registry answers every launch of a picker with the image at [uri], or with a cancel. */
    private fun pickerOwner(uri: Uri?): ActivityResultRegistryOwner =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I : Any?, O : Any?> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        if (uri == null) {
                            dispatchResult(requestCode, Activity.RESULT_CANCELED, null)
                        } else {
                            dispatchResult(requestCode, Activity.RESULT_OK, Intent().apply { data = uri })
                        }
                    }
                }
        }

    /** Saves and waits until the route has finished. */
    private fun save() {
        compose.onNodeWithContentDescription("save").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { done > 0 }
        compose.waitForIdle()
    }

    @Test
    fun `calls onDone once after saving`() {
        show()
        save()
        assertEquals(1, done)
        assertEquals(1, sent.size)
        assertEquals("Lain", sent.single().displayName)
    }

    @Test
    fun `calls onDone when cancelled without saving`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, done)
        assertEquals(emptyList(), sent)
    }

    @Test
    fun `adds and removes a field`() {
        show()
        compose.onNodeWithContentDescription("add field").performScrollTo().performClick()
        compose.waitUntilNodeCount(hasContentDescription("remove"), 2, timeoutMillis = WAIT_MILLIS)
        compose.onAllNodesWithContentDescription("remove")[0].performScrollTo().performClick()
        compose.waitUntilNodeCount(hasContentDescription("remove"), 1, timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Site").assertDoesNotExist()
    }

    @Test
    fun `saves the avatar the picker returned`() {
        val uri = "content://media/picker/avatar.png".toUri()
        show(picked = uri)
        compose.onNodeWithContentDescription("change avatar").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { reader.reads.isNotEmpty() }
        compose.waitForIdle()
        save()
        assertEquals(listOf("content://media/picker/avatar.png"), reader.reads)
        assertEquals(FakeImageReader.upload("content://media/picker/avatar.png"), sent.single().avatar)
        assertNull(sent.single().header)
    }

    @Test
    fun `saves the header image the picker returned`() {
        val uri = "content://media/picker/header.png".toUri()
        show(picked = uri)
        compose.onNodeWithContentDescription("change header").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { reader.reads.isNotEmpty() }
        compose.waitForIdle()
        save()
        assertNull(sent.single().avatar)
        assertEquals(FakeImageReader.upload("content://media/picker/header.png"), sent.single().header)
    }

    @Test
    fun `backing out of the pickers changes nothing`() {
        show()
        compose.onNodeWithContentDescription("change avatar").performScrollTo().performClick()
        compose.onNodeWithContentDescription("change header").performScrollTo().performClick()
        compose.waitForIdle()
        save()
        assertEquals(emptyList(), reader.reads)
        assertNull(sent.single().avatar)
        assertNull(sent.single().header)
    }
}

/** How long a test lets the view model do its work on its own thread before it gives up. */
private const val WAIT_MILLIS = 10_000L
