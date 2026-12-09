package zone.thewired.droid.core.ui.media

import androidx.core.content.FileProvider
import zone.thewired.droid.core.ui.R

/**
 * Hands a downloaded attachment to the app the reader shares it with. A subclass of its own, because the
 * settings screen declares the plain [FileProvider] and two providers of one class clash in the manifest.
 */
internal class MediaFileProvider : FileProvider(R.xml.media_paths)
