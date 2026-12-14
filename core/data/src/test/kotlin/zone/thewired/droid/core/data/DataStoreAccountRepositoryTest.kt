package zone.thewired.droid.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.data.TestDoubles.RecordingDeviceImpressionDao
import zone.thewired.droid.core.data.TestDoubles.RecordingSeenPostDao
import zone.thewired.droid.core.data.TestDoubles.RecordingTimelineCache
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.datastore.DataStoreAppSettingsRepository
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.signin.AdminAccess
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DataStoreAccountRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val tokens = RecordingTokenStore()
    private val cache = RecordingTimelineCache()
    private val impressions = RecordingDeviceImpressionDao()
    private val seen = RecordingSeenPostDao()
    private val alice = account("1")
    private val bob = account("2")

    private fun TestScope.openStore(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "$name.preferences_pb") }

    private fun TestScope.openRepository(accounts: DataStore<Preferences> = openStore("accounts")) =
        DataStoreAccountRepository(
            dataStore = accounts,
            tokens = tokens,
            settings = DataStoreAppSettingsRepository(openStore("settings")),
            cache = cache,
            reading = AccountReadingRecords(impressions, seen),
        )

    private suspend fun DataStore<Preferences>.store(json: String) {
        edit { it[stringPreferencesKey("accounts")] = json }
    }

    @Test
    fun `starts empty`() =
        runTest {
            val repository = openRepository()
            assertEquals(emptyList(), repository.accounts.first())
            assertNull(repository.activeAccount.first())
        }

    @Test
    fun `add stores the account, saves the token and activates it`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(listOf(alice.key), tokens.saved)
            assertEquals("token-a", tokens.tokens[alice.key])
            assertEquals(alice, repository.activeAccount.first())
            repository.add(bob, "token-b")
            assertEquals(listOf(alice, bob), repository.accounts.first())
            assertEquals(bob, repository.activeAccount.first())
        }

    @Test
    fun `adding the same key replaces the account in place`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            val renamed = alice.copy(displayName = "Renamed")
            repository.add(renamed, "token-c")
            assertEquals(listOf(renamed, bob), repository.accounts.first())
            assertEquals(renamed, repository.activeAccount.first())
            assertEquals("token-c", tokens.tokens[alice.key])
        }

    @Test
    fun `setActive picks the active account`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            repository.setActive(alice.key)
            assertEquals(alice, repository.activeAccount.first())
        }

    @Test
    fun `the first account is active when the setting names no account`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.setActive(bob.key)
            assertEquals(alice, repository.activeAccount.first())
        }

    @Test
    fun `removing the active account activates the next and deletes its token`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            repository.remove(bob.key)
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(alice, repository.activeAccount.first())
            assertEquals(listOf(bob.key), tokens.deleted)
            assertNull(tokens.load(bob.key))
        }

    @Test
    fun `removing an account forgets its saved timelines`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.remove(alice.key)
            assertEquals(listOf("forgetAccount ${alice.key.storageKey}"), cache.calls)
        }

    @Test
    fun `removing an account deletes only its impressions`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            repository.remove(alice.key)
            assertEquals(listOf(alice.key.storageKey), impressions.deleted)
        }

    @Test
    fun `removing an account deletes only its seen posts`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            repository.remove(alice.key)
            assertEquals(listOf(alice.key.storageKey), seen.deleted)
        }

    @Test
    fun `removing an account that is not active keeps the active one`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            repository.setActive(alice.key)
            repository.remove(bob.key)
            assertEquals(alice, repository.activeAccount.first())
        }

    @Test
    fun `removing the last account leaves none active`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.remove(alice.key)
            assertEquals(emptyList(), repository.accounts.first())
            assertNull(repository.activeAccount.first())
        }

    @Test
    fun `capabilities and limits survive a round trip through a new repository`() =
        runTest {
            val accounts = openStore("accounts")
            openRepository(accounts).add(alice, "token-a")
            val loaded = openRepository(accounts).accounts.first().single()
            assertEquals(alice, loaded)
            assertEquals(alice.capabilities, loaded.capabilities)
            assertEquals(alice.limits, loaded.limits)
        }

    @Test
    fun `an unknown capability name is dropped`() =
        runTest {
            val accounts = openStore("accounts")
            accounts.store("[${storedJson(key = alice.key.storageKey, handle = "@user1@example.social")}]")
            val loaded = openRepository(accounts).accounts.first().single()
            assertEquals(Capabilities(setOf(Capability.Polls)), loaded.capabilities)
            assertNull(loaded.avatarUrl)
        }

    @Test
    fun `entries whose key or handle cannot be read are dropped`() =
        runTest {
            val accounts = openStore("accounts")
            val good = storedJson(key = alice.key.storageKey, handle = "@user1@example.social")
            val badKey = storedJson(key = "garbage", handle = "@user1@example.social")
            val badHandle = storedJson(key = alice.key.storageKey, handle = "nope")
            accounts.store("[$badKey,$badHandle,$good]")
            assertEquals(1, openRepository(accounts).accounts.first().size)
        }

    @Test
    fun `corrupt JSON reads as an empty list`() =
        runTest {
            val accounts = openStore("accounts")
            accounts.store("{this is not json")
            val repository = openRepository(accounts)
            assertEquals(emptyList(), repository.accounts.first())
            assertNull(repository.activeAccount.first())
        }

    @Test
    fun `updateServer replaces the capabilities and limits and stamps the check`() =
        runTest {
            val accounts = openStore("accounts")
            val repository = openRepository(accounts)
            repository.add(alice, "token-a")
            repository.add(bob, "token-b")
            val capabilities = Capabilities(setOf(Capability.Streaming))
            val limits = alice.limits.copy(maxCharacters = 5_000)
            val checkedAt = Instant.fromEpochMilliseconds(1_000)
            repository.updateServer(
                key = alice.key,
                capabilities = capabilities,
                limits = limits,
                checkedAt = checkedAt,
                checkedBy = 7,
            )
            val updated =
                alice.copy(
                    capabilities = capabilities,
                    limits = limits,
                    serverCheckedAt = checkedAt,
                    serverCheckedBy = 7,
                )
            assertEquals(listOf(updated, bob), openRepository(accounts).accounts.first())
        }

    @Test
    fun `updateServer leaves the list alone for an unknown account`() =
        runTest {
            val repository = openRepository()
            repository.add(alice, "token-a")
            repository.updateServer(
                key = bob.key,
                capabilities = Capabilities.NONE,
                limits = bob.limits,
                checkedAt = Instant.fromEpochMilliseconds(1_000),
                checkedBy = 7,
            )
            val stored = repository.accounts.first()
            assertEquals(listOf(alice), stored)
            assertNull(stored.single().serverCheckedBy)
        }

    @Test
    fun `the checking version survives a round trip through a new repository`() =
        runTest {
            val accounts = openStore("accounts")
            openRepository(accounts).add(alice.copy(serverCheckedBy = 42), "token-a")
            val loaded = openRepository(accounts).accounts.first().single()
            assertEquals(42, loaded.serverCheckedBy)
        }

    @Test
    fun `an account stored without a checking version reads as unknown`() =
        runTest {
            val accounts = openStore("accounts")
            accounts.store("[${storedJson(key = alice.key.storageKey, handle = "@user1@example.social")}]")
            assertNull(
                openRepository(accounts)
                    .accounts
                    .first()
                    .single()
                    .serverCheckedBy,
            )
        }

    @Test
    fun `admin access survives a round trip through a new repository`() =
        runTest {
            val accounts = openStore("accounts")
            val repository = openRepository(accounts)
            repository.add(alice.copy(adminAccess = AdminAccess.Granted), "token-a")
            repository.add(bob.copy(adminAccess = AdminAccess.NotGranted), "token-b")
            val loaded = openRepository(accounts).accounts.first()
            assertEquals(listOf(AdminAccess.Granted, AdminAccess.NotGranted), loaded.map { it.adminAccess })
        }

    @Test
    fun `admin access that is missing or unknown reads as unknown`() =
        runTest {
            val accounts = openStore("accounts")
            val missing = storedJson(key = alice.key.storageKey, handle = "@user1@example.social")
            val unknown =
                storedJson(key = bob.key.storageKey, handle = "@user2@example.social")
                    .replace(""""extra":true""", """"adminAccess":"Superuser"""")
            accounts.store("[$missing,$unknown]")
            val loaded = openRepository(accounts).accounts.first()
            assertEquals(listOf(AdminAccess.Unknown, AdminAccess.Unknown), loaded.map { it.adminAccess })
        }

    @Test
    fun `an account stored without a check time reads as never checked`() =
        runTest {
            val accounts = openStore("accounts")
            accounts.store("[${storedJson(key = alice.key.storageKey, handle = "@user1@example.social")}]")
            assertNull(
                openRepository(accounts)
                    .accounts
                    .first()
                    .single()
                    .serverCheckedAt,
            )
        }

    private fun storedJson(
        key: String,
        handle: String,
    ): String =
        """{"key":"$key","handle":"$handle","displayName":"User","capabilities":["Polls","Teleportation"],""" +
            """"limits":{"maxCharacters":1,"maxMediaAttachments":2,"maxPollOptions":3,""" +
            """"maxPollOptionCharacters":4,"minPollExpirationSeconds":5,"maxPollExpirationSeconds":6},"extra":true}"""
}
