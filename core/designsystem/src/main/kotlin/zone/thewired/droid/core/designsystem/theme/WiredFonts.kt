package zone.thewired.droid.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import zone.thewired.droid.core.designsystem.R

/**
 * The two type families (decision 9): JetBrains Mono for the app's own
 * chrome (titles, labels, handles, timestamps, counts), and the system's
 * proportional font for what people read (posts, bios, body text).
 */
public object WiredFonts {
    /** The monospace family of the chrome. */
    public val mono: FontFamily =
        FontFamily(
            Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
            Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
        )

    /** The proportional family of body text. */
    public val body: FontFamily = FontFamily.Default
}

/** Material's type scale with titles and labels in [WiredFonts.mono] and body text in [WiredFonts.body]. */
internal fun wiredTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.mono(),
        displayMedium = base.displayMedium.mono(),
        displaySmall = base.displaySmall.mono(),
        headlineLarge = base.headlineLarge.mono(),
        headlineMedium = base.headlineMedium.mono(),
        headlineSmall = base.headlineSmall.mono(),
        titleLarge = base.titleLarge.mono(),
        titleMedium = base.titleMedium.mono(),
        titleSmall = base.titleSmall.mono(),
        labelLarge = base.labelLarge.mono(),
        labelMedium = base.labelMedium.mono(),
        labelSmall = base.labelSmall.mono(),
        bodyLarge = base.bodyLarge.copy(fontFamily = WiredFonts.body),
        bodyMedium = base.bodyMedium.copy(fontFamily = WiredFonts.body),
        bodySmall = base.bodySmall.copy(fontFamily = WiredFonts.body),
    )
}

private fun TextStyle.mono(): TextStyle = copy(fontFamily = WiredFonts.mono)
