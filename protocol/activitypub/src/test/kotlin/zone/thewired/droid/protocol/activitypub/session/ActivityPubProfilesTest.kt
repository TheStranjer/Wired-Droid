package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ProfileEdit
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.SAMPLE_HOST
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toProfile
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubProfilesTest {
    private val accountId = "109301234567890456"
    private val accountPath = "/api/v1/accounts/$accountId"
    private val following =
        Relationship(
            accountId = accountId,
            isFollowing = true,
            isFollowedBy = true,
            isRequested = false,
            isBlocking = false,
            isMuting = false,
        )

    private fun profiles(vararg answers: Pair<String, MockAnswer>): Pair<MockApi, ActivityPubProfiles> {
        val mock = MockApi(answers.toMap())
        return mock to ActivityPubProfiles(api = mock.client, account = mock.account)
    }

    /** Profiles whose account statuses answer the home timeline fixture. */
    private fun statuses(): Pair<MockApi, ActivityPubProfiles> =
        profiles("$accountPath/statuses" to MockAnswer(body = Fixtures.read("api/timeline-home.json")))

    @Test
    fun `profile reads the account and maps it`() =
        runTest {
            val body = Fixtures.read("api/account.json")
            val (mock, profiles) = profiles(accountPath to MockAnswer(body = body))
            val expected = ApiJson.decodeFromString<AccountEntity>(body).toProfile(SAMPLE_HOST)
            assertEquals(Outcome.Success(expected), profiles.profile(accountId))
            assertEquals(HttpMethod.Get, mock.requests.single().method)
        }

    @Test
    fun `profile passes a failure through`() =
        runTest {
            val (_, profiles) = profiles(accountPath to MockAnswer(body = "", status = HttpStatusCode.NotFound))
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.profile(accountId))
        }

    @Test
    fun `editableProfile reads the plain note and fields from the source`() =
        runTest {
            val (mock, profiles) =
                profiles(VERIFY_PATH to MockAnswer(body = Fixtures.read("api/verify-credentials.json")))
            val expected =
                EditableProfile(
                    displayName = "Ada",
                    note = "Writes compilers & bad puns.\nSecond line",
                    fields =
                        listOf(
                            ProfileFieldEdit(name = "Website", value = "https://ada.example"),
                            ProfileFieldEdit(name = "Pronouns", value = "she/her"),
                        ),
                    defaultVisibility = Visibility.Public,
                    defaultLanguage = "en",
                    isSensitiveByDefault = false,
                )
            assertEquals(Outcome.Success(expected), profiles.editableProfile())
            assertEquals(HttpMethod.Get, mock.requests.single().method)
        }

    @Test
    fun `editableProfile reads a followers-only default`() =
        runTest {
            val body =
                Fixtures
                    .read("api/verify-credentials.json")
                    .replace(""""privacy": "public"""", """"privacy": "private"""")
            val (_, profiles) = profiles(VERIFY_PATH to MockAnswer(body = body))
            val profile = assertIs<Outcome.Success<EditableProfile>>(profiles.editableProfile()).value
            assertEquals(Visibility.FollowersOnly, profile.defaultVisibility)
        }

    @Test
    fun `editableProfile treats an empty language and privacy as unknown`() =
        runTest {
            val body =
                Fixtures
                    .read("api/verify-credentials.json")
                    .replace(""""language": "en"""", """"language": """"")
                    .replace(""""privacy": "public"""", """"privacy": """"")
            val (_, profiles) = profiles(VERIFY_PATH to MockAnswer(body = body))
            val profile = assertIs<Outcome.Success<EditableProfile>>(profiles.editableProfile()).value
            assertNull(profile.defaultVisibility)
            assertNull(profile.defaultLanguage)
        }

    @Test
    fun `editableProfile without a source has an empty note and no fields`() =
        runTest {
            val (_, profiles) = profiles(VERIFY_PATH to MockAnswer(body = Fixtures.read("api/account.json")))
            val expected = EditableProfile(displayName = "Ada :wave:", note = "", fields = emptyList())
            assertEquals(Outcome.Success(expected), profiles.editableProfile())
        }

    @Test
    fun `editableProfile passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Unauthorized)
            val (_, profiles) = profiles(VERIFY_PATH to failing)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), profiles.editableProfile())
        }

    @Test
    fun `updateProfile patches the text parts and the fields in order and maps the answer`() =
        runTest {
            val body = Fixtures.read("api/verify-credentials.json")
            val (mock, profiles) = profiles(UPDATE_PATH to MockAnswer(body = body))
            val edit =
                ProfileEdit(
                    displayName = "Ada L",
                    note = "line one\nline two",
                    fields =
                        listOf(
                            ProfileFieldEdit(name = "Website", value = "https://ada.example"),
                            ProfileFieldEdit(name = "", value = ""),
                        ),
                )
            val expected = ApiJson.decodeFromString<AccountEntity>(body).toProfile(SAMPLE_HOST)
            assertEquals(Outcome.Success(expected), profiles.updateProfile(edit))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals(UPDATE_PATH, request.url.encodedPath)
            val text = bodyText(request)
            assertEquals(
                listOf(
                    "display_name",
                    "note",
                    "fields_attributes[0][name]",
                    "fields_attributes[0][value]",
                    "fields_attributes[1][name]",
                    "fields_attributes[1][value]",
                ),
                partNames(text),
            )
            assertTrue(text.contains("Ada L"), text)
            assertTrue(text.contains("line one\nline two"), text)
            assertTrue(text.contains("https://ada.example"), text)
        }

    @Test
    fun `updateProfile sends the avatar and header as files with their types`() =
        runTest {
            val (mock, profiles) =
                profiles(UPDATE_PATH to MockAnswer(body = Fixtures.read("api/verify-credentials.json")))
            val edit =
                ProfileEdit(
                    displayName = "Ada",
                    note = "",
                    fields = emptyList(),
                    avatar =
                        MediaUpload(
                            fileName = "me.png",
                            mimeType = "image/png",
                            description = "",
                            bytes = "PNGDATA".toByteArray(),
                        ),
                    header =
                        MediaUpload(
                            fileName = "wide.jpg",
                            mimeType = "image/jpeg",
                            description = "",
                            bytes = "JPGDATA".toByteArray(),
                        ),
                )
            assertIs<Outcome.Success<*>>(profiles.updateProfile(edit))
            val text = bodyText(mock.requests.single())
            assertEquals(listOf("display_name", "note", "avatar", "header"), partNames(text))
            assertTrue(text.contains("filename=me.png"), text)
            assertTrue(text.contains("${HttpHeaders.ContentType}: image/png"), text)
            assertTrue(text.contains("PNGDATA"), text)
            assertTrue(text.contains("filename=wide.jpg"), text)
            assertTrue(text.contains("${HttpHeaders.ContentType}: image/jpeg"), text)
            assertTrue(text.contains("JPGDATA"), text)
        }

    @Test
    fun `updateProfile leaves out the images when there are none`() =
        runTest {
            val (mock, profiles) =
                profiles(UPDATE_PATH to MockAnswer(body = Fixtures.read("api/verify-credentials.json")))
            assertIs<Outcome.Success<*>>(
                profiles.updateProfile(ProfileEdit(displayName = "Ada", note = "", fields = emptyList())),
            )
            val text = bodyText(mock.requests.single())
            assertEquals(listOf("display_name", "note"), partNames(text))
            assertFalse(text.contains("filename"), text)
        }

    @Test
    fun `updateProfile maps a rejected edit to the server's message`() =
        runTest {
            val failing =
                MockAnswer(body = """{"error": "Validation failed"}""", status = HttpStatusCode.UnprocessableEntity)
            val (_, profiles) = profiles(UPDATE_PATH to failing)
            val edit = ProfileEdit(displayName = "Ada", note = "", fields = emptyList())
            assertEquals(Outcome.Failure(SessionError.Server(422, "Validation failed")), profiles.updateProfile(edit))
        }

    @Test
    fun `updateProfile reports an answer that is not an account`() =
        runTest {
            val (_, profiles) = profiles(UPDATE_PATH to MockAnswer(body = """{"ok":true}"""))
            val edit = ProfileEdit(displayName = "Ada", note = "", fields = emptyList())
            assertEquals(Outcome.Failure(SessionError.Server(200, "unreadable answer")), profiles.updateProfile(edit))
        }

    @Test
    fun `posts reads the statuses with a page size, a cursor and the link header`() =
        runTest {
            val body = Fixtures.read("api/timeline-home.json")
            val link =
                """<https://example.social$accountPath/statuses?max_id=100>; rel="next", """ +
                    """<https://example.social$accountPath/statuses?min_id=200>; rel="prev""""
            val (mock, profiles) = profiles("$accountPath/statuses" to MockAnswer(body = body, link = link))
            val expected = ApiJson.decodeFromString<List<StatusEntity>>(body).map { it.toPost(SAMPLE_HOST) }
            assertEquals(
                Outcome.Success(Page(items = expected, next = Cursor("max_id=100"), previous = Cursor("min_id=200"))),
                profiles.posts(accountId, Cursor("max_id=50")),
            )
            val parameters = mock.parameters()
            assertEquals("20", parameters["limit"])
            assertEquals("50", parameters["max_id"])
        }

    @Test
    fun `posts without a cursor sends only the page size`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/statuses" to MockAnswer(body = "[]"))
            assertEquals(Outcome.Success(Page(emptyList(), null, null)), profiles.posts(accountId, cursor = null))
            assertEquals(setOf("limit"), mock.parameters().names())
        }

    @Test
    fun `posts without replies asks to exclude them`() =
        runTest {
            val (mock, profiles) = statuses()
            assertIs<Outcome.Success<*>>(
                profiles.posts(accountId, cursor = null, filter = AccountPostsFilter.Posts),
            )
            val parameters = mock.parameters()
            assertEquals(setOf("limit", "exclude_replies"), parameters.names())
            assertEquals("true", parameters["exclude_replies"])
        }

    @Test
    fun `media posts ask for media only`() =
        runTest {
            val (mock, profiles) = statuses()
            assertIs<Outcome.Success<*>>(
                profiles.posts(accountId, cursor = null, filter = AccountPostsFilter.Media),
            )
            val parameters = mock.parameters()
            assertEquals(setOf("limit", "only_media"), parameters.names())
            assertEquals("true", parameters["only_media"])
        }

    @Test
    fun `pinned posts ask for the pinned ones`() =
        runTest {
            val (mock, profiles) = statuses()
            assertIs<Outcome.Success<*>>(
                profiles.posts(accountId, cursor = null, filter = AccountPostsFilter.Pinned),
            )
            val parameters = mock.parameters()
            assertEquals(setOf("limit", "pinned"), parameters.names())
            assertEquals("true", parameters["pinned"])
        }

    @Test
    fun `a filter goes with a cursor`() =
        runTest {
            val (mock, profiles) = statuses()
            assertIs<Outcome.Success<*>>(
                profiles.posts(accountId, Cursor("max_id=5"), AccountPostsFilter.Pinned),
            )
            val parameters = mock.parameters()
            assertEquals("true", parameters["pinned"])
            assertEquals("5", parameters["max_id"])
            assertEquals("20", parameters["limit"])
        }

    @Test
    fun `posts passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Unauthorized)
            val (_, profiles) = profiles("$accountPath/statuses" to failing)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), profiles.posts(accountId, cursor = null))
        }

    @Test
    fun `followers reads a page of accounts with the link header`() =
        runTest {
            val body = Fixtures.read("api/favourited-by.json")
            val link = """<https://example.social$accountPath/followers?max_id=900>; rel="next""""
            val (mock, profiles) = profiles("$accountPath/followers" to MockAnswer(body = body, link = link))
            val expected = ApiJson.decodeFromString<List<AccountEntity>>(body).map { it.toAuthor(SAMPLE_HOST) }
            assertEquals(
                Outcome.Success(Page(items = expected, next = Cursor("max_id=900"), previous = null)),
                profiles.followers(accountId, Cursor("max_id=50")),
            )
            assertEquals("$accountPath/followers", mock.path())
            val parameters = mock.parameters()
            assertEquals("20", parameters["limit"])
            assertEquals("50", parameters["max_id"])
        }

    @Test
    fun `following reads a page of accounts from its own path`() =
        runTest {
            val body = Fixtures.read("api/favourited-by.json")
            val link = """<https://example.social$accountPath/following?max_id=900>; rel="next""""
            val (mock, profiles) = profiles("$accountPath/following" to MockAnswer(body = body, link = link))
            val expected = ApiJson.decodeFromString<List<AccountEntity>>(body).map { it.toAuthor(SAMPLE_HOST) }
            assertEquals(
                Outcome.Success(Page(items = expected, next = Cursor("max_id=900"), previous = null)),
                profiles.following(accountId, Cursor("max_id=50")),
            )
            assertEquals("$accountPath/following", mock.path())
            val parameters = mock.parameters()
            assertEquals("20", parameters["limit"])
            assertEquals("50", parameters["max_id"])
        }

    @Test
    fun `an empty list answers an empty last page`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/followers" to MockAnswer(body = "[]"))
            assertEquals(Outcome.Success(Page(emptyList(), null, null)), profiles.followers(accountId, cursor = null))
            assertEquals(setOf("limit"), mock.parameters().names())
        }

    @Test
    fun `followers passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Forbidden)
            val (_, profiles) = profiles("$accountPath/followers" to failing)
            assertEquals(Outcome.Failure(SessionError.Forbidden), profiles.followers(accountId, cursor = null))
        }

    @Test
    fun `following passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.NotFound)
            val (_, profiles) = profiles("$accountPath/following" to failing)
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.following(accountId, cursor = null))
        }

    @Test
    fun `relationship maps the first element of the list`() =
        runTest {
            val (mock, profiles) =
                profiles("/api/v1/accounts/relationships" to MockAnswer(body = Fixtures.read("api/relationships.json")))
            assertEquals(Outcome.Success(following), profiles.relationship(accountId))
            assertEquals(accountId, mock.parameters()["id[]"])
        }

    @Test
    fun `relationship fails with not found on an empty list`() =
        runTest {
            val (_, profiles) = profiles("/api/v1/accounts/relationships" to MockAnswer(body = "[]"))
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.relationship(accountId))
        }

    @Test
    fun `relationship passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.TooManyRequests)
            val (_, profiles) = profiles("/api/v1/accounts/relationships" to failing)
            assertEquals(
                Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = null)),
                profiles.relationship(accountId),
            )
        }

    @Test
    fun `setFollowing true posts to follow`() =
        runTest {
            val body = """{"id":"$accountId","following":true,"followed_by":true}"""
            val (mock, profiles) = profiles("$accountPath/follow" to MockAnswer(body = body))
            assertEquals(Outcome.Success(following), profiles.setFollowing(accountId, follow = true))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("$accountPath/follow", request.url.encodedPath)
        }

    @Test
    fun `setFollowing false posts to unfollow`() =
        runTest {
            val body = """{"id":"$accountId","following":false,"followed_by":true}"""
            val (mock, profiles) = profiles("$accountPath/unfollow" to MockAnswer(body = body))
            assertEquals(
                Outcome.Success(following.copy(isFollowing = false)),
                profiles.setFollowing(accountId, follow = false),
            )
            assertEquals("$accountPath/unfollow", mock.path())
        }

    @Test
    fun `setFollowing passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Forbidden)
            val (_, profiles) = profiles("$accountPath/follow" to failing)
            assertEquals(Outcome.Failure(SessionError.Forbidden), profiles.setFollowing(accountId, follow = true))
        }

    private suspend fun bodyText(request: HttpRequestData): String =
        request.body
            .toByteArray()
            .toString(Charsets.ISO_8859_1)
            .replace("\"", "")

    private fun partNames(text: String): List<String> =
        Regex("""(?<=[ ;])name=([^\r\n;]+)""").findAll(text).map { it.groupValues[1] }.toList()

    private companion object {
        const val VERIFY_PATH = "/api/v1/accounts/verify_credentials"
        const val UPDATE_PATH = "/api/v1/accounts/update_credentials"
    }
}
