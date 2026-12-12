package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class PleromaUserCallsTest {
    /** One account for every combination of the states that decide which actions apply. */
    private fun everyState(): List<AdminUser> {
        val states =
            listOf<AdminUser.(Boolean) -> AdminUser>(
                { copy(isActive = it) },
                { copy(isLocal = it) },
                { copy(isConfirmed = it) },
                { copy(isApproved = it) },
                { copy(isSuggested = it) },
                { copy(isModerator = it) },
                { copy(isAdmin = it) },
            )
        return states.fold(listOf(SampleData.adminUser())) { users, set ->
            users.flatMap { listOf(it.set(true), it.set(false)) }
        }
    }

    @Test
    fun `every action pleroma offers has a request`() {
        everyState().forEach { user ->
            val missing = pleromaActions(user).filterNot { it in PLEROMA_USER_CALLS }

            assertEquals(emptyList(), missing, "actions without a request for $user")
        }
    }
}
