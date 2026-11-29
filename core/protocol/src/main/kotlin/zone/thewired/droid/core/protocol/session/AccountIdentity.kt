package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities

/**
 * Who a session acts as and what that account's server can do.
 */
public interface AccountIdentity {
    /** The account this session acts as. */
    public val account: AccountKey

    /** What the account's server can do. */
    public val capabilities: Capabilities
}
