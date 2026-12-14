package zone.thewired.droid.core.testing

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeDiscoveryApiTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val discovery = FakeAccountSession(SampleData.accountKey()).discovery

    @Test
    fun `answers unsupported until a test sets an answer`() =
        runTest {
            assertEquals(unsupported, discovery.showLess("1"))
            assertEquals(unsupported, discovery.connectedWeights())
            assertEquals(unsupported, discovery.saveConnectedWeights(ConnectedWeights()))
            assertEquals(unsupported, discovery.trendingTags())
            assertEquals(unsupported, discovery.followedTags())
            assertEquals(unsupported, discovery.followTag("lain"))

            assertEquals(
                listOf(
                    "showLess 1",
                    "connectedWeights",
                    "saveConnectedWeights",
                    "trendingTags",
                    "followedTags",
                    "followTag lain",
                ),
                discovery.calls,
            )
        }

    @Test
    fun `answers what a test sets`() =
        runTest {
            val weights = ConnectedWeights(affinity = 2.0)
            discovery.showLess = { Outcome.Success(Unit) }
            discovery.connectedWeights = { Outcome.Success(weights) }
            discovery.saveConnectedWeights = { Outcome.Success(it) }
            discovery.trendingTags = { Outcome.Success(listOf("frieren")) }
            discovery.followedTags = { Outcome.Success(listOf("synthwave")) }
            discovery.followTag = { Outcome.Success(Unit) }

            assertEquals(Outcome.Success(Unit), discovery.showLess("1"))
            assertEquals(Outcome.Success(weights), discovery.connectedWeights())
            assertEquals(Outcome.Success(weights), discovery.saveConnectedWeights(weights))
            assertEquals(Outcome.Success(listOf("frieren")), discovery.trendingTags())
            assertEquals(Outcome.Success(listOf("synthwave")), discovery.followedTags())
            assertEquals(Outcome.Success(Unit), discovery.followTag("lain"))
        }

    @Test
    fun `impressions answer what the test set and record the count`() =
        runTest {
            val impressions = listOf(Impression("1", 600L), Impression("2", 700L))
            assertEquals(unsupported, discovery.reportImpressions(impressions))

            discovery.reportImpressions = { Outcome.Success(it.size) }

            assertEquals(Outcome.Success(2), discovery.reportImpressions(impressions))
            assertEquals(listOf("reportImpressions 2", "reportImpressions 2"), discovery.calls)
        }

    @Test
    fun `candidates answer what the test set and record the limit`() =
        runTest {
            assertEquals(unsupported, discovery.connectedCandidates(500))

            val batch = CandidateBatch(schema = 1, featureNames = emptyList(), candidates = emptyList())
            discovery.connectedCandidates = { Outcome.Success(batch) }

            assertEquals(Outcome.Success(batch), discovery.connectedCandidates(20))
            assertEquals(listOf("connectedCandidates 500", "connectedCandidates 20"), discovery.calls)
        }

    @Test
    fun `the Connected preferences answer what the test set and record the calls`() =
        runTest {
            val change = ConnectedPreferencesChange(consent = ConnectedConsent.Learning)
            assertEquals(unsupported, discovery.connectedPreferences())
            assertEquals(unsupported, discovery.saveConnectedPreferences(change))

            val preferences = ConnectedPreferences(consent = null)
            discovery.connectedPreferences = { Outcome.Success(preferences) }
            discovery.saveConnectedPreferences = { Outcome.Success(preferences.copy(consent = it.consent)) }

            assertEquals(Outcome.Success(preferences), discovery.connectedPreferences())
            assertEquals(
                Outcome.Success(preferences.copy(consent = ConnectedConsent.Learning)),
                discovery.saveConnectedPreferences(change),
            )
            assertEquals(
                listOf(
                    "connectedPreferences",
                    "saveConnectedPreferences",
                    "connectedPreferences",
                    "saveConnectedPreferences",
                ),
                discovery.calls,
            )
        }
}
