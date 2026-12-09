package zone.thewired.droid.core.update

import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest

/** The tag the breadcrumbs of the downloader are written under. */
private const val TAG = "ApkDownloader"

/** How many bytes are read and written at a time. */
private const val CHUNK_SIZE = 64 * 1024

/** The hash the releases list for their files. */
private const val HASH_ALGORITHM = "SHA-256"

/**
 * Downloads the APK of a release through [http] into [directory], which it
 * empties first, and checks it against the release's SHA-256. It writes
 * breadcrumbs to [log] and does its blocking file work on [dispatcher].
 *
 * An [IOException] from the file system is reported as
 * [DownloadFailure.Storage]; any other one, from connecting or reading, as
 * [DownloadFailure.Network]. No failed download leaves its file behind.
 */
public class ApkDownloader(
    private val http: HttpClient,
    private val directory: File,
    private val log: LogSink,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Downloads the APK of [release], telling [onProgress] how many bytes have arrived so far. */
    public suspend fun download(
        release: LatestRelease,
        onProgress: (Long) -> Unit,
    ): DownloadResult =
        withContext(dispatcher) {
            val file = File(directory, release.apkName)
            try {
                emptyDirectory()
                fetch(release = release, file = file, onProgress = onProgress)
            } catch (e: FileNotFoundException) {
                // The file couldn't be opened; the network never throws this.
                discard(file = file, reason = DownloadFailure.Storage, detail = e.javaClass.simpleName)
            } catch (e: StorageException) {
                discard(file = file, reason = DownloadFailure.Storage, detail = e.message.orEmpty())
            } catch (e: IOException) {
                discard(file = file, reason = DownloadFailure.Network, detail = e.javaClass.simpleName)
            }
        }

    /** Removes whatever an earlier download left and makes sure [directory] is there. */
    private fun emptyDirectory() {
        directory.deleteRecursively()
        directory.mkdirs()
    }

    /** Streams the APK of [release] into [file] and checks what arrived. */
    private suspend fun fetch(
        release: LatestRelease,
        file: File,
        onProgress: (Long) -> Unit,
    ): DownloadResult =
        http.prepareGet(release.apkUrl).execute { response ->
            if (response.status.isSuccess()) {
                val hash = copy(channel = response.bodyAsChannel(), file = file, onProgress = onProgress)
                verify(release = release, file = file, hash = hash)
            } else {
                discard(file = file, reason = DownloadFailure.Refused, detail = "${response.status.value}")
            }
        }

    /** Writes all of [channel] to [file] and answers the lowercase hex hash of what was written. */
    private suspend fun copy(
        channel: ByteReadChannel,
        file: File,
        onProgress: (Long) -> Unit,
    ): String {
        val digest = MessageDigest.getInstance(HASH_ALGORITHM)
        val buffer = ByteArray(CHUNK_SIZE)
        var total = 0L
        file.outputStream().use { out ->
            var count = channel.readAvailable(buffer)
            while (count >= 0) {
                onDisk { out.write(buffer, 0, count) }
                digest.update(buffer, 0, count)
                total += count
                onProgress(total)
                count = channel.readAvailable(buffer)
            }
        }
        return digest.digest().toHexString()
    }

    /** [file] when its [hash] is the one [release] lists, otherwise a mismatch with the file removed. */
    private fun verify(
        release: LatestRelease,
        file: File,
        hash: String,
    ): DownloadResult =
        if (hash == release.sha256) {
            crumb("downloaded ${file.length()} bytes, checksum ok")
            DownloadResult.Done(file)
        } else {
            discard(file = file, reason = DownloadFailure.ChecksumMismatch, detail = "checksum mismatch")
        }

    /** Removes [file] and answers a failure for [reason], noting [detail] in the breadcrumb. */
    private fun discard(
        file: File,
        reason: DownloadFailure,
        detail: String,
    ): DownloadResult {
        file.delete()
        crumb("download failed: $reason ($detail)")
        return DownloadResult.Failed(reason)
    }

    /** Runs the file system [work], marking its [IOException] as a storage one. */
    private fun <T> onDisk(work: () -> T): T =
        try {
            work()
        } catch (e: IOException) {
            throw StorageException(e)
        }

    /** Writes [message] to the log at debug level. */
    private fun crumb(message: String) {
        log.log(level = LogLevel.Debug, tag = TAG, message = message)
    }

    /** An [IOException] that came from the file system rather than the network. */
    private class StorageException(
        cause: IOException,
    ) : IOException(cause.javaClass.simpleName, cause)
}
