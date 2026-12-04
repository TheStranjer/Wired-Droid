package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.MediaAttachment

/** Whether the server has finished processing this file, so a post can show it: it has a url. */
public val MediaAttachment.isProcessed: Boolean
    get() = url.isNotEmpty()
