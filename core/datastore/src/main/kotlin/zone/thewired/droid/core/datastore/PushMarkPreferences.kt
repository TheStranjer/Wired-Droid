package zone.thewired.droid.core.datastore

import javax.inject.Qualifier

/** Marks the DataStore that holds the newest notification push has shown per account. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class PushMarkPreferences
