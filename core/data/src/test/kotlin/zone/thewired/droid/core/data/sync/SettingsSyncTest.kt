package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.sync.SyncDoubles.Harness
import zone.thewired.droid.core.data.sync.SyncDoubles.document
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsSyncTest {
    /** Starts the sync of [harness] and lets its first work run. */
    private fun TestScope.started(harness: Harness) {
        harness.sync.start()
        runCurrent()
    }

    /** Lets [millis] of virtual time pass, running everything that falls due. */
    private fun TestScope.pass(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    /** The document the sync writes for the given values. */
    private fun json(
        theme: String,
        avatars: Boolean,
        media: Boolean,
        at: Long,
    ): String = """{"version":1,"themeId":"$theme","areAvatarsShown":$avatars,"isMediaShown":$media,"updatedAt":$at}"""

    @Test
    fun `nothing syncs while the active account's server has no settings store`() =
        runTest {
            val harness = Harness(this)
            val bare = harness.addAccount("1", hasStore = false)
            harness.active.value = bare
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(10_000)
            assertTrue(harness.requested.isEmpty())
            assertTrue(harness.calls(bare).isEmpty())
        }

    @Test
    fun `nothing syncs without an active account`() =
        runTest {
            val harness = Harness(this)
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(10_000)
            assertTrue(harness.requested.isEmpty())
        }

    @Test
    fun `starting twice starts once`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            assertFalse(harness.sync.isStarted)
            started(harness)
            harness.sync.start()
            runCurrent()
            assertTrue(harness.sync.isStarted)
            assertEquals(listOf("read wired-droid"), harness.calls(alice))
        }

    @Test
    fun `a newer document is applied and not sent back`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1", document = document("lain", updatedAt = 5_000, areAvatarsShown = false))
            harness.settings.state.value = AppSettings(activeAccount = "kept")
            harness.active.value = alice
            started(harness)
            assertEquals(
                AppSettings(themeId = "lain", areAvatarsShown = false, isMediaShown = true, activeAccount = "kept"),
                harness.settings.state.value,
            )
            pass(10_000)
            assertTrue(harness.writes(alice).isEmpty())
        }

    @Test
    fun `a document that is not newer than the local stamp is ignored`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1", document = document("lain", updatedAt = 0))
            harness.active.value = alice
            started(harness)
            assertEquals(0, harness.settings.updates)
            assertEquals(AppSettings(), harness.settings.state.value)
        }

    @Test
    fun `a document older than the last local change is ignored`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            val bob = harness.addAccount("2", document = document("bnet", updatedAt = 1_000))
            harness.active.value = alice
            started(harness)
            pass(10_000)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(3_000)
            assertEquals(1, harness.writes(alice).size)
            harness.active.value = bob
            pass(1_000)
            assertEquals("lain", harness.settings.state.value.themeId)
            assertEquals(listOf("read wired-droid"), harness.calls(bob))
        }

    @Test
    fun `a local change is sent once after three seconds and not before`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain", isMediaShown = false)
            pass(2_999)
            assertTrue(harness.writes(alice).isEmpty())
            pass(1)
            assertEquals(listOf(json(theme = "lain", avatars = true, media = false, at = 3_000)), harness.writes(alice))
            pass(10_000)
            assertEquals(1, harness.writes(alice).size)
        }

    @Test
    fun `rapid changes are sent as one`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(1_000)
            harness.settings.state.value = AppSettings(themeId = "bnet")
            pass(1_000)
            harness.settings.state.value = AppSettings(themeId = "wired", areAvatarsShown = false)
            pass(10_000)
            assertEquals(
                listOf(json(theme = "wired", avatars = false, media = true, at = 5_000)),
                harness.writes(alice),
            )
        }

    @Test
    fun `changing the active account setting does not send anything`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            started(harness)
            harness.settings.state.value = AppSettings(activeAccount = "other")
            pass(10_000)
            assertTrue(harness.writes(alice).isEmpty())
        }

    @Test
    fun `a local change after a pulled document is sent`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1", document = document("lain", updatedAt = 5_000))
            harness.active.value = alice
            started(harness)
            harness.settings.state.value =
                harness.settings.state.value
                    .copy(themeId = "bnet")
            pass(3_000)
            assertEquals(1, harness.writes(alice).size)
        }

    @Test
    fun `switching the active account pulls again`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1", document = document("lain", updatedAt = 1_000))
            val bob = harness.addAccount("2", document = document("bnet", updatedAt = 2_000, isMediaShown = false))
            harness.active.value = alice
            started(harness)
            assertEquals("lain", harness.settings.state.value.themeId)
            harness.active.value = bob
            runCurrent()
            assertEquals(AppSettings(themeId = "bnet", isMediaShown = false), harness.settings.state.value)
            assertEquals(listOf("read wired-droid"), harness.calls(bob))
            pass(10_000)
            assertTrue(harness.writes(bob).isEmpty())
        }

    @Test
    fun `the same account again does not pull again`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            started(harness)
            harness.active.value = alice.copy(displayName = "Renamed")
            runCurrent()
            assertEquals(listOf("read wired-droid"), harness.calls(alice))
        }

    @Test
    fun `changes are sent to the account that is active when they are due`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            val bob = harness.addAccount("2")
            harness.active.value = alice
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(1_000)
            harness.active.value = bob
            pass(5_000)
            assertTrue(harness.writes(alice).isEmpty())
            assertEquals(1, harness.writes(bob).size)
        }

    @Test
    fun `unreadable or unusable documents are ignored`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1", document = Outcome.Success("not json"))
            harness.active.value = alice
            started(harness)
            val unusable =
                listOf(
                    Outcome.Success("[]"),
                    Outcome.Success("""{"themeId":"lain"}"""),
                    Outcome.Success(null),
                    Outcome.Failure(SessionError.Unauthorized),
                )
            unusable.forEachIndexed { index, answer ->
                harness.active.value = harness.addAccount("${index + 2}", document = answer)
                runCurrent()
            }
            assertEquals(0, harness.settings.updates)
            assertEquals(AppSettings(), harness.settings.state.value)
        }

    @Test
    fun `a document with extra fields is read`() =
        runTest {
            val harness = Harness(this)
            val text =
                """{"version":2,"themeId":"bnet","areAvatarsShown":false,""" +
                    """"isMediaShown":true,"updatedAt":9,"x":1}"""
            harness.active.value = harness.addAccount("1", document = Outcome.Success(text))
            started(harness)
            assertEquals(AppSettings(themeId = "bnet", areAvatarsShown = false), harness.settings.state.value)
        }

    @Test
    fun `a failed send does not crash and the next change sends again`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.active.value = alice
            harness.writeResult = Outcome.Failure(SessionError.Network("down"))
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(3_000)
            harness.writeResult = Outcome.Success(Unit)
            harness.settings.state.value = AppSettings(themeId = "bnet")
            pass(3_000)
            assertEquals(2, harness.writes(alice).size)
            assertTrue(harness.writes(alice).last().contains(""""themeId":"bnet""""))
        }

    @Test
    fun `an account whose session cannot be opened is skipped`() =
        runTest {
            val harness = Harness(this)
            val alice = harness.addAccount("1")
            harness.sessions -= alice.key
            harness.active.value = alice
            started(harness)
            harness.settings.state.value = AppSettings(themeId = "lain")
            pass(10_000)
            assertEquals(listOf(alice.key, alice.key), harness.requested)
        }
}
