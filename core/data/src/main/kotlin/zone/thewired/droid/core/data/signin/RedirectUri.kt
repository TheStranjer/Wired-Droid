package zone.thewired.droid.core.data.signin

import javax.inject.Qualifier

/** Marks the `String` address the browser returns to when a sign-in is done; `:app` provides it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class RedirectUri
