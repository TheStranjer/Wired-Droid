package zone.thewired.droid.feature.admin.emoji

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zone.thewired.droid.core.protocol.session.MediaUpload
import java.io.IOException

/** The name given to a file whose provider names it nothing. */
private const val FALLBACK_NAME = "image"

/** The type given to a file whose provider says nothing about it. */
private const val FALLBACK_TYPE = "application/octet-stream"

/** An [AdminFileReader] that opens the picked files through [resolver], reading on [dispatcher]. */
public class ContentResolverAdminFileReader(
    private val resolver: ContentResolver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AdminFileReader {
    override suspend fun read(uri: String): MediaUpload? = withContext(dispatcher) { readNow(uri.toUri()) }

    /** The file at [uri], read on the calling thread, or null when it cannot be opened or read. */
    private fun readNow(uri: Uri): MediaUpload? {
        val bytes = readBytes(uri) ?: return null
        return MediaUpload(
            fileName = displayName(uri) ?: uri.lastPathSegment ?: FALLBACK_NAME,
            mimeType = resolver.getType(uri) ?: FALLBACK_TYPE,
            description = "",
            bytes = bytes,
        )
    }

    /** The content of the file at [uri], or null when the provider refuses or fails. */
    private fun readBytes(uri: Uri): ByteArray? =
        try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (ignored: IOException) {
            null
        } catch (ignored: SecurityException) {
            null
        }

    /** The name the provider shows for [uri], or null when it shows none. */
    private fun displayName(uri: Uri): String? =
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
            }
        } catch (ignored: SecurityException) {
            null
        }
}
