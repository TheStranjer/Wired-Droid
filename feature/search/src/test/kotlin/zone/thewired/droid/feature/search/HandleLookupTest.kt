package zone.thewired.droid.feature.search

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Which handles are worth a lookup, and how the lookup's answer joins the search results. */
class HandleLookupTest {
    private val mint = Handle(user = "mint", host = "ryona.agency")
    private val other = SearchFixtures.account(id = "2")
    private val named = SearchFixtures.account(id = "3").copy(handle = mint)

    private fun found(vararg accounts: Author): SearchResults =
        SearchFixtures.nothing().copy(accounts = accounts.toList())

    @Test
    fun `a full handle is looked up with or without its at sign`() {
        assertEquals(mint, lookupHandle("mint@ryona.agency"))
        assertEquals(mint, lookupHandle("@mint@ryona.agency"))
    }

    @Test
    fun `a half-typed host and other text are not looked up`() {
        listOf("mint@r", "mint@ryon", "mint@ryona.", "mint@ryona.a", "mint@ryona.4x", "ryona.agency", "#tag", "cats")
            .forEach { assertNull(lookupHandle(it), it) }
    }

    @Test
    fun `an account is named by its handle whatever the case of the user`() {
        assertTrue(named.copy(handle = Handle(user = "Mint", host = "ryona.agency")).isNamed(mint))
        assertEquals(false, other.isNamed(mint))
    }

    @Test
    fun `the resolved author goes first and is not repeated`() {
        assertEquals(listOf(named, other), found(other, named).withAuthorFirst(named).accounts)
        assertEquals(listOf(named, other), found(other).withAuthorFirst(named).accounts)
    }

    @Test
    fun `the accounts the handle names move first`() {
        assertEquals(listOf(named, other), found(other, named).withHandleFirst(mint).accounts)
    }

    @Test
    fun `an account already found cancels the lookup`() =
        runTest {
            val lookup = CompletableDeferred<Outcome<Author>>()
            val notes = mutableListOf<String>()
            val shown = lookedUp(found = found(other, named), handle = mint, lookup = lookup, note = notes::add)
            assertEquals(listOf(named, other), shown.results.accounts)
            assertNull(shown.unfoundHandle)
            assertTrue(lookup.isCancelled)
            assertEquals(listOf("handle already in results"), notes)
        }

    @Test
    fun `a resolved account goes first`() =
        runTest {
            val lookup = CompletableDeferred<Outcome<Author>>(Outcome.Success(named))
            val notes = mutableListOf<String>()
            val shown = lookedUp(found = found(other), handle = mint, lookup = lookup, note = notes::add)
            assertEquals(listOf(named, other), shown.results.accounts)
            assertNull(shown.unfoundHandle)
            assertEquals(listOf("handle resolved"), notes)
        }

    @Test
    fun `a failed lookup with no matching account notes the handle`() =
        runTest {
            val lookup = CompletableDeferred<Outcome<Author>>(Outcome.Failure(SessionError.NotFound))
            val notes = mutableListOf<String>()
            val shown = lookedUp(found = found(other), handle = mint, lookup = lookup, note = notes::add)
            assertEquals(listOf(other), shown.results.accounts)
            assertEquals(mint, shown.unfoundHandle)
            assertEquals(listOf("handle not resolved: ${SessionError.NotFound}"), notes)
        }
}
