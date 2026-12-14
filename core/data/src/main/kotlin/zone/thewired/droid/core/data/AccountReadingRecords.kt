package zone.thewired.droid.core.data

import zone.thewired.droid.core.database.SeenPostDao
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject

/** What the phone alone keeps of each account's reading. */
internal class AccountReadingRecords
    @Inject
    constructor(
        /** What was learned from the account's reading. */
        private val impressions: DeviceImpressionDao,
        /** Which posts the account saw. */
        private val seen: SeenPostDao,
    ) {
        /** Deletes everything kept of the reading of [account]. */
        suspend fun forget(account: AccountKey) {
            val _ = impressions.deleteAccount(account.storageKey)
            val _ = seen.deleteAccount(account.storageKey)
        }
    }
