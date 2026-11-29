package zone.thewired.droid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.WiredDroidApp

/** The only activity: draws edge to edge and hands everything to Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WiredTheme {
                WiredDroidApp()
            }
        }
    }
}
