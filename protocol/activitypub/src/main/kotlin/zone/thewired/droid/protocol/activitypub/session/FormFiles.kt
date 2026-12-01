package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.forms.FormBuilder
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import zone.thewired.droid.core.protocol.session.MediaUpload

/** Adds [upload] to this multipart form as a file part named [key], with its MIME type and file name. */
internal fun FormBuilder.appendFile(
    key: String,
    upload: MediaUpload,
) {
    append(
        key = key,
        value = upload.bytes,
        headers =
            Headers.build {
                append(name = HttpHeaders.ContentType, value = upload.mimeType)
                append(
                    name = HttpHeaders.ContentDisposition,
                    value = """filename="${upload.fileName.replace(oldChar = '"', newChar = '_')}"""",
                )
            },
    )
}
