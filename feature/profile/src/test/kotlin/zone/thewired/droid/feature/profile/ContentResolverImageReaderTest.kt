package zone.thewired.droid.feature.profile

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import zone.thewired.droid.core.protocol.session.MediaUpload
import java.io.File
import java.io.FileNotFoundException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ContentResolverImageReaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val bytes = byteArrayOf(1, 2, 3)

    @Before
    fun setUp() {
        served = folder.newFile("served.bin").apply { writeBytes(bytes) }
        Robolectric.setupContentProvider(StubImageProvider::class.java, AUTHORITY)
    }

    /** The upload the reader should make of the stub's file, named [fileName] and typed [mimeType]. */
    private fun expected(
        fileName: String,
        mimeType: String = "image/png",
    ) = MediaUpload(fileName = fileName, mimeType = mimeType, description = "", bytes = bytes)

    private fun read(name: String): MediaUpload? {
        var upload: MediaUpload? = null
        runTest {
            val reader =
                ContentResolverImageReader(
                    resolver = RuntimeEnvironment.getApplication().contentResolver,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            upload = reader.read("content://$AUTHORITY/$name")
        }
        return upload
    }

    @Test
    fun `reads the content, the name and the type of a file`() {
        assertEquals(expected("cat.png"), read("photo"))
    }

    @Test
    fun `falls back to the last path segment and a generic type`() {
        assertEquals(expected("plain", mimeType = "application/octet-stream"), read("plain"))
    }

    @Test
    fun `falls back when the provider has no name column`() {
        assertEquals(expected("nocolumn"), read("nocolumn"))
    }

    @Test
    fun `falls back when the provider has no query`() {
        assertEquals(expected("noquery"), read("noquery"))
    }

    @Test
    fun `falls back when the provider refuses the query`() {
        assertEquals(expected("noaccess"), read("noaccess"))
    }

    @Test
    fun `gives nothing for a file that is not there or not allowed`() {
        assertNull(read("missing"))
        assertNull(read("denied"))
    }

    /**
     * A provider that behaves by the last segment of the URI: `photo` is a named PNG, `plain` has no name
     * and no type, `nocolumn` answers its query without the name column, `noquery` has no query at all,
     * `noaccess` refuses to answer the query, `denied` refuses to open and `missing` has no file.
     */
    class StubImageProvider : ContentProvider() {
        override fun onCreate(): Boolean = true

        override fun getType(uri: Uri): String? = if (uri.lastPathSegment == "plain") null else "image/png"

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor? =
            when (uri.lastPathSegment) {
                "photo" -> MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf("cat.png")) }
                "nocolumn" -> MatrixCursor(arrayOf("other")).apply { addRow(arrayOf("x")) }
                "noaccess" -> throw SecurityException("no query for you")
                "noquery" -> null
                else -> MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME))
            }

        override fun openFile(
            uri: Uri,
            mode: String,
        ): ParcelFileDescriptor =
            when (uri.lastPathSegment) {
                "denied" -> throw SecurityException("no file for you")
                "missing" -> throw FileNotFoundException("no such file")
                else -> ParcelFileDescriptor.open(checkNotNull(served), ParcelFileDescriptor.MODE_READ_ONLY)
            }

        override fun insert(
            uri: Uri,
            values: ContentValues?,
        ): Uri? = null

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int = 0

        override fun delete(
            uri: Uri,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int = 0
    }

    private companion object {
        /** The authority the stub provider answers to. */
        const val AUTHORITY = "zone.thewired.droid.feature.profile.test"

        /** The file the stub provider serves, set by each test. */
        var served: File? = null
    }
}
