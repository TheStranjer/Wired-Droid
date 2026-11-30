package zone.thewired.droid.feature.compose

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable

/** The most files the system picker takes in one go; asking for more makes it fail. */
private const val PICKER_MAX_ITEMS = 100

/** The fewest files the multiple picker is built for; a single slot uses the single picker. */
private const val MULTIPLE_MIN_ITEMS = 2

/**
 * A function that opens the system picker for images and videos and hands the chosen files to [onPick]
 * as URI strings. The picker takes at most [slots] files: with one slot it is the single-file picker.
 */
@Composable
internal fun rememberMediaPicker(
    slots: Int,
    onPick: (List<String>) -> Unit,
): () -> Unit {
    val maxItems = slots.coerceIn(minimumValue = MULTIPLE_MIN_ITEMS, maximumValue = PICKER_MAX_ITEMS)
    val multiple =
        rememberLauncherForActivityResult(PickMultipleVisualMedia(maxItems = maxItems)) { uris ->
            onPick(uris.map { it.toString() })
        }
    val single =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri -> onPick(listOfNotNull(uri?.toString())) }
    val request = PickVisualMediaRequest(PickVisualMedia.ImageAndVideo)
    return { if (slots > 1) multiple.launch(request) else single.launch(request) }
}
