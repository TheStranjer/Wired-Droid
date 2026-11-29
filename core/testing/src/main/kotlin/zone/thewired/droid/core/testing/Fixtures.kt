package zone.thewired.droid.core.testing

/** Recorded server responses kept under a module's `src/test/resources`. */
public object Fixtures {
    /** The text of the classpath resource at [path], e.g. `server/answer.json`. */
    public fun read(path: String): String =
        checkNotNull(Fixtures::class.java.classLoader.getResource(path)) { "No fixture at '$path'" }.readText()
}
