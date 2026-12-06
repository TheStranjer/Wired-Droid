package zone.thewired.droid.core.datastore

import javax.inject.Qualifier

/** Marks the DataStore that holds the progress of the plays under way. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class PlayProgressPreferences
