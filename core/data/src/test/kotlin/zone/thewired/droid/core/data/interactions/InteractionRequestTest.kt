package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.testing.session.FakeInteractionApi
import kotlin.test.Test
import kotlin.test.assertEquals

class InteractionRequestTest {
    private val post = SampleData.post()

    private fun mine(emoji: String) = Reaction(emoji = emoji, url = null, count = 1, isMine = true)

    @Test
    fun `asks for nothing when nothing changed`() {
        assertEquals(emptyList(), post.requestsSince(post))
    }

    @Test
    fun `asks for each flag that differs, favourite first, then boost, then bookmark`() {
        val wanted = post.copy(isFavourited = true, isBoosted = true, isBookmarked = true)
        val expected =
            listOf(
                InteractionRequest.Favourite(isOn = true),
                InteractionRequest.Boost(isOn = true),
                InteractionRequest.Bookmark(isOn = true),
            )
        assertEquals(expected, wanted.requestsSince(post))
    }

    @Test
    fun `asks for each reaction whose own vote differs`() {
        val sent = post.copy(reactions = listOf(mine("🔥"), mine("🎉")))
        val wanted = post.copy(reactions = listOf(mine("🎉"), mine("👍")))
        val expected =
            listOf(
                InteractionRequest.Reaction(emoji = "👍", isOn = true),
                InteractionRequest.Reaction(emoji = "🔥", isOn = false),
            )
        assertEquals(expected, wanted.requestsSince(sent))
    }

    @Test
    fun `sends each request through its own call`() =
        runTest {
            val answer = Outcome.Success(post)
            val api = FakeInteractionApi()
            api.setFavourite = { _, _ -> answer }
            api.setBoost = { _, _ -> answer }
            api.setBookmark = { _, _ -> answer }
            api.setReaction = { _, _, _ -> answer }
            val requests =
                listOf(
                    InteractionRequest.Favourite(isOn = true),
                    InteractionRequest.Boost(isOn = false),
                    InteractionRequest.Bookmark(isOn = true),
                    InteractionRequest.Reaction(emoji = "👍", isOn = false),
                )
            val answers = requests.map { api.send("1", it) }
            assertEquals(List(requests.size) { answer }, answers)
            val calls =
                listOf("setFavourite 1 true", "setBoost 1 false", "setBookmark 1 true", "setReaction 1 👍 false")
            assertEquals(calls, api.calls)
        }
}
