package zone.thewired.droid

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.autoscrobble.ListenPromptHost
import zone.thewired.droid.navigation.WiredDroidApp
import zone.thewired.droid.shell.ShellViewModel
import zone.thewired.droid.shell.sharedLink

/** The only activity: draws edge to edge and hands everything to Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: ShellViewModel by viewModels()

    /** A link shared with this activity that has not been opened yet. */
    private val sharedLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // A recreated activity must not reopen a share it has already seen.
        if (savedInstanceState == null) sharedLink.value = intent.sharedLink()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val link by sharedLink.collectAsStateWithLifecycle()
            var isWriting by rememberSaveable { mutableStateOf(false) }
            WiredTheme(state.themeName) {
                WiredDroidApp(
                    state = state,
                    onSwitchAccount = viewModel::switchTo,
                    onSignOut = viewModel::signOut,
                    sharedLink = link,
                    onSharedLinkOpen = { sharedLink.value = null },
                    onPostPublish = viewModel::onPostPublished,
                    onWritingChange = { isWriting = it },
                )
                ListenPromptHost(isPaused = isWriting)
            }
        }
    }
}
