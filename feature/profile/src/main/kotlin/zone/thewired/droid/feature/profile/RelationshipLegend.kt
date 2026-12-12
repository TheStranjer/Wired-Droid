package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.StatusGlyph
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The gap between a glyph of the legend and its words. */
private val LEGEND_GAP = 8.dp

/** The space between the parts of the legend. */
private val LEGEND_SPACING = 4.dp

/** The tint of the glyph of [this] standing: bright red for blocks, the theme's own otherwise. */
@Composable
internal fun RelationshipStanding.tint(): Color = if (isBlock) WiredTheme.colors.error else Color.Unspecified

/**
 * The dialog that shows each of the eight relationship glyphs with the words for it, in a note that a
 * block shows only when the other server says so, and one button that closes it with [onDismiss].
 */
@Composable
internal fun RelationshipLegend(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(label = stringResource(R.string.profile_relationship_legend_close), onClick = onDismiss)
        },
        modifier = modifier,
        title = { PromptHeader(title = stringResource(R.string.profile_relationship_legend_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LEGEND_SPACING),
            ) {
                RelationshipStanding.entries.forEach { LegendRow(standing = it) }
                Text(
                    text = stringResource(R.string.profile_relationship_legend_note),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
    )
}

/** One line of the legend: the glyph of [standing] and the words for it. */
@Composable
private fun LegendRow(
    standing: RelationshipStanding,
    modifier: Modifier = Modifier,
) {
    val sentence = stringResource(standing.sentence)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LEGEND_GAP),
    ) {
        StatusGlyph(
            glyph = standing.glyph,
            label = sentence,
            isLit = standing.isLit,
            tint = standing.tint(),
        )
        Text(
            text = sentence,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
