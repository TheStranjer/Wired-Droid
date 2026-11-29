package zone.thewired.droid.signin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import zone.thewired.droid.MainActivity

/**
 * Receives the address the browser returns to after a sign-in, hands it to [OAuthRedirectViewModel],
 * then brings the app's one screen to the front and goes away. It has no UI of its own.
 */
@AndroidEntryPoint
class OAuthRedirectActivity : ComponentActivity() {
    private val viewModel: OAuthRedirectViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            viewModel.result.filterNotNull().first()
            openMainScreen()
        }
        deliver(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deliver(intent)
    }

    /** Hands the address [intent] carries to the view model; an intent without one just ends this screen. */
    private fun deliver(intent: Intent) {
        val callbackUri = intent.data?.toString()
        if (callbackUri == null) {
            openMainScreen()
        } else {
            viewModel.handle(callbackUri)
        }
    }

    /** Brings [MainActivity] to the front and finishes this activity. */
    private fun openMainScreen() {
        val main = Intent(this, MainActivity::class.java)
        main.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(main)
        finish()
    }
}
