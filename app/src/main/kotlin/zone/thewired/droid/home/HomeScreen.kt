package zone.thewired.droid.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.R
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The placeholder home screen: the app's name, a line of text and the version. */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PromptHeader(title = stringResource(R.string.home_title))
        Text(
            text = stringResource(R.string.home_body),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.home_version, BuildConfig.VERSION_NAME),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
