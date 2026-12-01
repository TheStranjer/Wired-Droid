package zone.thewired.droid.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable

/**
 * A function that opens the system picker for one image and hands the chosen file to [onPick], or null
 * when the person backed out.
 */
@Composable
internal fun rememberImagePicker(onPick: (Uri?) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(PickVisualMedia(), onPick)
    val request = PickVisualMediaRequest(PickVisualMedia.ImageOnly)
    return { launcher.launch(request) }
}
