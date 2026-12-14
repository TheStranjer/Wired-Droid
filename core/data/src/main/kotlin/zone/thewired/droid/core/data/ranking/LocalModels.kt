package zone.thewired.droid.core.data.ranking

import javax.inject.Qualifier

/** Marks the store of the personal models that only reads and writes this phone. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class LocalModels
