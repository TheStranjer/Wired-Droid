package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import java.time.ZoneId
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Tests what the announcement editor's view model loads, checks and saves. */
@OptIn(ExperimentalCoroutinesApi::class)
class AnnouncementEditorViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The drafts sent to the server, in order. */
    private val drafts = mutableListOf<AdminAnnouncementDraft>()

    /** Points the main dispatcher at the test one and serves one announcement that accepts changes. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val announcements = session.admin.announcements
        announcements.announcement = { Outcome.Success(AdminSamples.announcement(it)) }
        announcements.create = { draft ->
            drafts += draft
            Outcome.Success(AdminSamples.announcement("2"))
        }
        announcements.update = { id, draft ->
            drafts += draft
            Outcome.Success(AdminSamples.announcement(id))
        }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account editing [announcementId], or writing a new announcement. */
    private fun newViewModel(
        announcementId: String? = null,
        sessions: SessionProvider = SessionProvider { session },
    ) = AnnouncementEditorViewModel(
        account = key.storageKey,
        announcementId = announcementId,
        sessions = sessions,
        zone = ZoneId.of("UTC"),
        log = diagnostics.log,
    )

    /** A view model of a new announcement with the fields typed. */
    private fun typed(
        text: String = "Hello",
        starts: String = "",
        ends: String = "",
    ): AnnouncementEditorViewModel {
        val viewModel = newViewModel()
        viewModel.text.setTextAndPlaceCursorAtEnd(text)
        viewModel.starts.setTextAndPlaceCursorAtEnd(starts)
        viewModel.ends.setTextAndPlaceCursorAtEnd(ends)
        return viewModel
    }

    /** Saves what [viewModel] holds and lets the work finish. */
    private fun TestScope.saveAndRun(viewModel: AnnouncementEditorViewModel) {
        viewModel.save()
        runCurrent()
    }

    @Test
    fun `a new announcement starts empty and loads nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertFalse(viewModel.isEditing)
            assertEquals(AnnouncementEditorUiState(), viewModel.state.value)
            assertEquals("", viewModel.text.text.toString())
            viewModel.reload()
            runCurrent()
            assertTrue(
                session.admin.announcements.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `editing loads the announcement into the fields`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(announcementId = "1")
            assertTrue(viewModel.isEditing)
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertFalse(viewModel.state.value.isLoading)
            assertEquals("Maintenance tonight", viewModel.text.text.toString())
            assertEquals("2026-12-24 18:00", viewModel.starts.text.toString())
            assertEquals("", viewModel.ends.text.toString())
            assertEquals(listOf("announcement 1"), session.admin.announcements.calls)
        }

    @Test
    fun `editing fills the end time and the all-day switch`() =
        runTest(dispatcher) {
            session.admin.announcements.announcement = { id ->
                Outcome.Success(
                    AdminSamples.announcement(id).copy(
                        startsAt = null,
                        endsAt = Instant.parse("2026-12-31T00:00:00Z"),
                        isAllDay = true,
                    ),
                )
            }
            val viewModel = newViewModel(announcementId = "1")
            runCurrent()
            assertEquals("", viewModel.starts.text.toString())
            assertEquals("2026-12-31 00:00", viewModel.ends.text.toString())
            assertTrue(viewModel.state.value.isAllDay)
        }

    @Test
    fun `a failed load keeps the error and a reload tries again`() =
        runTest(dispatcher) {
            session.admin.announcements.announcement = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(announcementId = "1")
            runCurrent()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.announcements.announcement = { Outcome.Success(AdminSamples.announcement(it)) }
            viewModel.reload()
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals("Maintenance tonight", viewModel.text.text.toString())
            assertEquals(listOf("announcement 1", "announcement 1"), session.admin.announcements.calls)
        }

    @Test
    fun `saves a new announcement with its times`() =
        runTest(dispatcher) {
            val viewModel = typed(starts = "2026-12-24 18:00", ends = "2026-12-25 18:00")
            viewModel.setAllDay(true)
            viewModel.save()
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            val expected =
                AdminAnnouncementDraft(
                    text = "Hello",
                    startsAt = Instant.parse("2026-12-24T18:00:00Z"),
                    endsAt = Instant.parse("2026-12-25T18:00:00Z"),
                    isAllDay = true,
                )
            assertEquals(listOf(expected), drafts)
            assertEquals(
                "create Hello",
                session.admin.announcements.calls
                    .last(),
            )
            assertTrue(viewModel.state.value.isSaved)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `empty times are sent as none`() =
        runTest(dispatcher) {
            saveAndRun(typed())
            assertEquals(listOf(AdminAnnouncementDraft("Hello")), drafts)
        }

    @Test
    fun `saves an edited announcement`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(announcementId = "1")
            runCurrent()
            viewModel.text.setTextAndPlaceCursorAtEnd("Moved")
            saveAndRun(viewModel)
            assertEquals(
                "update 1 Moved",
                session.admin.announcements.calls
                    .last(),
            )
            assertTrue(viewModel.state.value.isSaved)
        }

    @Test
    fun `a blank text is caught`() =
        runTest(dispatcher) {
            val viewModel = typed(text = "  ")
            saveAndRun(viewModel)
            assertEquals(AnnouncementProblem.EmptyText, viewModel.state.value.problem)
            assertTrue(
                session.admin.announcements.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `an unreadable time is caught`() =
        runTest(dispatcher) {
            val badStart = typed(starts = "tomorrow")
            saveAndRun(badStart)
            assertEquals(AnnouncementProblem.UnreadableTime, badStart.state.value.problem)
            val badEnd = typed(ends = "x")
            saveAndRun(badEnd)
            assertEquals(AnnouncementProblem.UnreadableTime, badEnd.state.value.problem)
            assertTrue(drafts.isEmpty())
        }

    @Test
    fun `an end before the start is caught`() =
        runTest(dispatcher) {
            val viewModel = typed(starts = "2026-12-24 18:00", ends = "2026-12-24 18:00")
            saveAndRun(viewModel)
            assertEquals(AnnouncementProblem.EndsBeforeStart, viewModel.state.value.problem)
            assertTrue(drafts.isEmpty())
        }

    @Test
    fun `a refused save shows the server's reason and stays open`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(400, "no")
            session.admin.announcements.create = { Outcome.Failure(refusal) }
            val viewModel = typed()
            saveAndRun(viewModel)
            assertEquals(refusal, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isSaved)
            assertFalse(viewModel.state.value.isBusy)
            assertEquals("Hello", viewModel.text.text.toString())
        }

    @Test
    fun `a second save while busy is ignored`() =
        runTest(dispatcher) {
            val viewModel = typed()
            viewModel.save()
            saveAndRun(viewModel)
            assertEquals(listOf("create Hello"), session.admin.announcements.calls)
        }

    @Test
    fun `dismissing clears the problem and the error`() =
        runTest(dispatcher) {
            session.admin.announcements.create = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = typed()
            saveAndRun(viewModel)
            viewModel.text.setTextAndPlaceCursorAtEnd("")
            viewModel.save()
            assertEquals(AnnouncementProblem.EmptyText, viewModel.state.value.problem)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            viewModel.dismissError()
            assertNull(viewModel.state.value.problem)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(announcementId = "1", sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.announcements.calls
                    .isEmpty(),
            )
        }
}
