package zone.thewired.droid.core.data.sync

import javax.inject.Qualifier

/** Marks the coroutine scope that lives as long as the app does. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class ApplicationScope
