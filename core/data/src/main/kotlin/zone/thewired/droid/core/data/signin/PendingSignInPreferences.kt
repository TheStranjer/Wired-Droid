package zone.thewired.droid.core.data.signin

import javax.inject.Qualifier

/** Marks the DataStore that holds the sign-in waiting for the browser. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class PendingSignInPreferences
