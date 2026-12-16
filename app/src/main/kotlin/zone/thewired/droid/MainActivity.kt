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
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.datastore.TextScale
import zone.thewired.droid.core.designsystem.component.TextScaleFrame
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.di.RefreshEntryPoint
import zone.thewired.droid.feature.autoscrobble.ListenPromptHost
import zone.thewired.droid.feature.settings.UpdatePromptHost
import zone.thewired.droid.navigation.WiredDroidApp
import zone.thewired.droid.navigation.isShowingMedia
import zone.thewired.droid.push.PendingPushTarget
import zone.thewired.droid.shell.ShellViewModel
import zone.thewired.droid.shell.sharedLink

/** The only activity: draws edge to edge and hands everything to Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: ShellViewModel by viewModels()

    /** A link shared with this activity that has not been opened yet. */
    private val sharedLink = MutableStateFlow<String?>(null)

    /** A tapped push notification that has not been opened yet. */
    private val pushTarget = PendingPushTarget()

    /** Asks about a home place read on another device; the application's one, which checks for it. */
    private val placeSync by lazy {
        EntryPointAccessors.fromApplication(this, RefreshEntryPoint::class.java).readingPlaceSync()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // A recreated activity must not reopen a share or a notification it has already seen.
        if (savedInstanceState == null) {
            sharedLink.value = intent.sharedLink()
            pushTarget.receive(intent)
        }
        // A notification tapped while the app is open arrives here.
        addOnNewIntentListener(pushTarget::receive)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val link by sharedLink.collectAsStateWithLifecycle()
            val target by pushTarget.current.collectAsStateWithLifecycle()
            var isWriting by rememberSaveable { mutableStateOf(false) }
            val navigation by viewModel.navigationTracker.snapshot.collectAsStateWithLifecycle()
            WiredTheme(state.themeName) {
                TextScaleFrame(
                    scale = state.textScale,
                    snapScale = if (navigation.isShowingMedia()) null else TextScale::snapScale,
                    onPinchEnd = viewModel::setTextScale,
                ) {
                    WiredDroidApp(
                        state = state,
                        onSwitchAccount = viewModel::switchTo,
                        onSignOut = viewModel::signOut,
                        onRefreshUnread = viewModel::refreshUnread,
                        onEmojiUse = viewModel::useEmoji,
                        sharedLink = link,
                        onSharedLinkOpen = { sharedLink.value = null },
                        onPostPublish = viewModel::onPostPublished,
                        pushTarget = target,
                        onPushTargetOpen = pushTarget::opened,
                        onWritingChange = { isWriting = it },
                        navigationTracker = viewModel.navigationTracker,
                        placeSync = placeSync,
                    )
                    ListenPromptHost(isPaused = isWriting)
                    UpdatePromptHost()
                }
            }
        }
    }
}
