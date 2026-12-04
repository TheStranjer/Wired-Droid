package zone.thewired.droid.core.datastore

import javax.inject.Qualifier

/** Marks the DataStore that holds the auto-scrobble settings. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class AutoScrobblePreferences
