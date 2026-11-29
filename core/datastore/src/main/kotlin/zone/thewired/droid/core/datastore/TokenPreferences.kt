package zone.thewired.droid.core.datastore

import javax.inject.Qualifier

/** Marks the DataStore that holds the encrypted tokens. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class TokenPreferences
