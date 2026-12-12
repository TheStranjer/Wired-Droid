package zone.thewired.droid.core.protocol.session

/**
 * Everything one signed-in account can do, grouped by area (decision 3).
 *
 * A protocol module implements it; features only ever see this interface.
 * The members come from three parts: [AccountIdentity] (`account`,
 * `capabilities`), [ContentAreas] (`timelines`, `profiles`, `notifications`,
 * `search`, `publishing`, `interactions`, `scrobbles`, and through
 * [CurationAreas] `filters`, `lists`, `discovery`) and [ServiceAreas]
 * (`directMessages`, `streaming`, `push`, `settingsStore`, `admin`). An area
 * the server cannot serve answers with [SessionError.Unsupported].
 */
public interface AccountSession :
    AccountIdentity,
    ContentAreas,
    ServiceAreas
