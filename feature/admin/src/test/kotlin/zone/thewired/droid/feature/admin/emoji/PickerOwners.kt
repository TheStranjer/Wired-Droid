package zone.thewired.droid.feature.admin.emoji

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat

/** An owner whose registry answers every launch of a picker with the file at [uri], or with a cancel. */
internal fun pickerOwner(uri: Uri?): ActivityResultRegistryOwner =
    object : ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry =
            object : ActivityResultRegistry() {
                override fun <I : Any?, O : Any?> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    if (uri == null) {
                        dispatchResult(requestCode, Activity.RESULT_CANCELED, null)
                    } else {
                        dispatchResult(requestCode, Activity.RESULT_OK, Intent().apply { data = uri })
                    }
                }
            }
    }
