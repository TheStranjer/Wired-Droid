package zone.thewired.droid.feature.profile

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ProfileFixtures.FakeImageReader
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class EditProfileViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val reader = FakeImageReader()
    private val editable =
        EditableProfile(
            displayName = "Lain",
            note = "Present day",
            fields = listOf(ProfileFieldEdit("Site", "example.com"), ProfileFieldEdit("Lang", "Kotlin")),
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.editableProfile = { Outcome.Success(editable) }
        session.profiles.updateProfile = { Outcome.Success(ProfileFixtures.profile()) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        EditProfileViewModel(account = key.storageKey, sessions = sessions, reader = reader, log = diagnostics.log)

    /** Makes the account's profile have the avatar [avatarUrl] and the header [headerUrl]. */
    private fun serveImages(
        avatarUrl: String?,
        headerUrl: String?,
    ) {
        val author = ProfileFixtures.author().copy(avatarUrl = avatarUrl)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile(author).copy(headerUrl = headerUrl)) }
    }

    private fun TestScope.collectEvents(viewModel: EditProfileViewModel): List<EditProfileEvent> {
        val events = mutableListOf<EditProfileEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    private fun EditProfileViewModel.contents() = fields.map { it.name.text.toString() to it.value.text.toString() }

    @Test
    fun `loads the name, the bio and the fields`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals("Lain", viewModel.displayName.text.toString())
            assertEquals("Present day", viewModel.note.text.toString())
            assertEquals(listOf("Site" to "example.com", "Lang" to "Kotlin"), viewModel.contents())
            assertEquals(EditProfileUiState(isLoading = false, hasRoomForField = true), viewModel.state.value)
            assertEquals(listOf("editableProfile", "profile ${key.userId}"), session.profiles.calls)
        }

    @Test
    fun `shows the current avatar and header image`() =
        runTest(dispatcher) {
            serveImages(avatarUrl = "https://x.test/a.png", headerUrl = "https://x.test/h.png")
            val viewModel = newViewModel()
            runCurrent()
            assertEquals("https://x.test/a.png", viewModel.state.value.avatarPreview)
            assertEquals("https://x.test/h.png", viewModel.state.value.headerPreview)
            assertNull(viewModel.state.value.pendingAvatar)
            assertNull(viewModel.state.value.pendingHeader)
        }

    @Test
    fun `a picked image is not replaced by the current one arriving late`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            session.profiles.profile = {
                gate.await()
                Outcome.Success(ProfileFixtures.profile().copy(headerUrl = "https://x.test/h.png"))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onAvatarPicked("content://media/picker/avatar".toUri())
            runCurrent()
            gate.complete(Unit)
            runCurrent()
            assertEquals("content://media/picker/avatar", viewModel.state.value.avatarPreview)
            assertEquals("https://x.test/h.png", viewModel.state.value.headerPreview)
        }

    @Test
    fun `picking an avatar keeps it and its preview`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onAvatarPicked("content://media/picker/avatar.png".toUri())
            runCurrent()
            val state = viewModel.state.value
            assertEquals(FakeImageReader.upload("content://media/picker/avatar.png"), state.pendingAvatar)
            assertEquals("content://media/picker/avatar.png", state.avatarPreview)
            assertNull(state.pendingHeader)
            assertNull(state.headerPreview)
            assertNull(state.error)
        }

    @Test
    fun `picking a header image keeps it and its preview`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onHeaderPicked("content://media/picker/header.png".toUri())
            runCurrent()
            val state = viewModel.state.value
            assertEquals(FakeImageReader.upload("content://media/picker/header.png"), state.pendingHeader)
            assertEquals("content://media/picker/header.png", state.headerPreview)
            assertNull(state.pendingAvatar)
            assertNull(state.avatarPreview)
        }

    @Test
    fun `saves the picked avatar and no header`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onAvatarPicked("content://media/picker/avatar.png".toUri())
            runCurrent()
            var sent: ProfileEdit? = null
            session.profiles.updateProfile = { edit ->
                sent = edit
                Outcome.Success(ProfileFixtures.profile())
            }
            viewModel.save()
            runCurrent()
            assertEquals(FakeImageReader.upload("content://media/picker/avatar.png"), sent?.avatar)
            assertNull(sent?.header)
        }

    @Test
    fun `saves the picked header and no avatar`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onHeaderPicked("content://media/picker/header.png".toUri())
            runCurrent()
            var sent: ProfileEdit? = null
            session.profiles.updateProfile = { edit ->
                sent = edit
                Outcome.Success(ProfileFixtures.profile())
            }
            viewModel.save()
            runCurrent()
            assertNull(sent?.avatar)
            assertEquals(FakeImageReader.upload("content://media/picker/header.png"), sent?.header)
        }

    @Test
    fun `an image that cannot be read sets the error and keeps nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            reader.unreadable += "content://media/picker/gone.png"
            viewModel.onAvatarPicked("content://media/picker/gone.png".toUri())
            runCurrent()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertNull(viewModel.state.value.pendingAvatar)
            assertNull(viewModel.state.value.avatarPreview)
        }

    @Test
    fun `a good pick clears an earlier read error`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            reader.unreadable += "content://media/picker/gone.png"
            viewModel.onHeaderPicked("content://media/picker/gone.png".toUri())
            runCurrent()
            viewModel.onHeaderPicked("content://media/picker/header.png".toUri())
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals("content://media/picker/header.png", viewModel.state.value.headerPreview)
        }

    @Test
    fun `a picker result without an image changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onAvatarResult(null)
            viewModel.onHeaderResult(null)
            runCurrent()
            assertEquals(emptyList(), reader.reads)
            assertNull(viewModel.state.value.pendingAvatar)
            assertNull(viewModel.state.value.pendingHeader)
        }

    @Test
    fun `a picker result with an image picks it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onAvatarResult("content://media/picker/a.png".toUri())
            viewModel.onHeaderResult("content://media/picker/h.png".toUri())
            runCurrent()
            assertEquals(listOf("content://media/picker/a.png", "content://media/picker/h.png"), reader.reads)
            assertEquals("content://media/picker/a.png", viewModel.state.value.avatarPreview)
            assertEquals("content://media/picker/h.png", viewModel.state.value.headerPreview)
        }

    @Test
    fun `cannot add a field when the profile already has four`() =
        runTest(dispatcher) {
            val many = editable.copy(fields = List(4) { ProfileFieldEdit("n$it", "v$it") })
            session.profiles.editableProfile = { Outcome.Success(many) }
            val viewModel = newViewModel()
            runCurrent()
            assertFalse(viewModel.state.value.hasRoomForField)
        }

    @Test
    fun `a failed load sets the error`() =
        runTest(dispatcher) {
            session.profiles.editableProfile = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(EditProfileUiState(isLoading = false, error = SessionError.NotFound), viewModel.state.value)
            assertTrue(viewModel.fields.isEmpty())
        }

    @Test
    fun `adds fields up to four and removes them again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.addField()
            assertEquals(3, viewModel.fields.size)
            assertTrue(viewModel.state.value.hasRoomForField)
            viewModel.addField()
            assertEquals(4, viewModel.fields.size)
            assertFalse(viewModel.state.value.hasRoomForField)
            viewModel.addField()
            assertEquals(4, viewModel.fields.size)
            viewModel.removeField(0)
            assertEquals(3, viewModel.fields.size)
            assertEquals("Lang", viewModel.contents().first().first)
            assertTrue(viewModel.state.value.hasRoomForField)
        }

    @Test
    fun `removing a row that does not exist changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.removeField(5)
            viewModel.removeField(-1)
            assertEquals(2, viewModel.fields.size)
        }

    @Test
    fun `saves the edited values without the empty rows and emits Saved`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            runCurrent()
            viewModel.displayName.setTextAndPlaceCursorAtEnd("Lain Iwakura")
            viewModel.note.setTextAndPlaceCursorAtEnd("Let's all love Lain")
            viewModel.fields[1].value.setTextAndPlaceCursorAtEnd("Rust")
            viewModel.addField()
            viewModel.fields[2].name.setTextAndPlaceCursorAtEnd("  ")
            viewModel.addField()
            viewModel.fields[3].value.setTextAndPlaceCursorAtEnd("only a value")
            var sent: ProfileEdit? = null
            session.profiles.updateProfile = { edit ->
                sent = edit
                Outcome.Success(ProfileFixtures.profile())
            }
            viewModel.save()
            assertTrue(viewModel.state.value.isSaving)
            runCurrent()
            val expected =
                ProfileEdit(
                    displayName = "Lain Iwakura",
                    note = "Let's all love Lain",
                    fields =
                        listOf(
                            ProfileFieldEdit("Site", "example.com"),
                            ProfileFieldEdit("Lang", "Rust"),
                            ProfileFieldEdit("", "only a value"),
                        ),
                )
            assertEquals(expected, sent)
            assertEquals(listOf(EditProfileEvent.Saved), events)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a failed save sets the error and stops saving`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            runCurrent()
            val failure = SessionError.Server(status = 422, message = "Validation failed")
            session.profiles.updateProfile = { Outcome.Failure(failure) }
            viewModel.save()
            runCurrent()
            assertEquals(EditProfileUiState(isLoading = false, error = failure), viewModel.state.value)
            assertTrue(events.isEmpty())
        }

    @Test
    fun `a save while another is running is ignored`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Unit>()
            session.profiles.updateProfile = {
                gate.await()
                Outcome.Success(ProfileFixtures.profile())
            }
            viewModel.save()
            runCurrent()
            viewModel.save()
            runCurrent()
            assertEquals(1, session.profiles.calls.count { it.startsWith("updateProfile") })
            gate.complete(Unit)
            runCurrent()
            assertEquals(1, session.profiles.calls.count { it.startsWith("updateProfile") })
        }

    @Test
    fun `a missing session is unauthorized when loading and when saving`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            viewModel.save()
            runCurrent()
            assertEquals(
                EditProfileUiState(isLoading = false, error = SessionError.Unauthorized),
                viewModel.state.value,
            )
        }
}
