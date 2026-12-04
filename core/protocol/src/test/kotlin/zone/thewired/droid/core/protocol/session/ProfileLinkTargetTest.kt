package zone.thewired.droid.core.protocol.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileLinkTargetTest {
    private val url = "https://x.example/@a"

    /** A search whose address resolution always answers [answer]. */
    private class StubSearch(
        val answer: Outcome<Author>,
    ) : SearchApi {
        override suspend fun search(query: String): Outcome<SearchResults> = error("unused")

        override suspend fun resolveAccount(url: String): Outcome<Author> = answer

        override suspend fun searchPage(
            query: String,
            type: SearchType,
            offset: Int,
        ): Outcome<SearchResults> = error("unused")
    }

    @Test
    fun `a found account leads to its profile`() =
        runTest {
            val author =
                Author(
                    id = "7",
                    handle = Handle("a", "x.example"),
                    displayName = "",
                    avatarUrl = null,
                    emojis = emptyList(),
                    isBot = false,
                    isLocked = false,
                )

            val target = StubSearch(Outcome.Success(author)).profileLinkTarget(url)

            assertEquals(ProfileLinkTarget.Account("7"), target)
        }

    @Test
    fun `an address with no account leads to the web page`() =
        runTest {
            val target = StubSearch(Outcome.Failure(SessionError.NotFound)).profileLinkTarget(url)

            assertEquals(ProfileLinkTarget.Web(url), target)
        }

    @Test
    fun `any other failure is passed on`() =
        runTest {
            val error = SessionError.Server(500, "x")

            val target = StubSearch(Outcome.Failure(error)).profileLinkTarget(url)

            assertEquals(ProfileLinkTarget.Failed(error), target)
        }

    @Test
    fun `no search fails as unauthorized`() =
        runTest {
            val target = (null as SearchApi?).profileLinkTarget("u")

            assertEquals(ProfileLinkTarget.Failed(SessionError.Unauthorized), target)
        }
}
