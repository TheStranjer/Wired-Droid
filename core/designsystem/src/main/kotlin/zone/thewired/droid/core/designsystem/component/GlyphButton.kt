package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Horizontal breathing room around the icon and count. */
private val GLYPH_PADDING = 4.dp

/** Gap between the icon and its count. */
private val GLYPH_GAP = 4.dp

/** Thickness of the underline drawn when a button [isMarked][GlyphButton]. */
private val MARK_STROKE = 2.dp

/** Space between the drawn content and the underline of a marked button. */
private val MARK_GAP = 2.dp

/**
 * An icon button: [glyph] tinted [WiredColors.iconIdle] at rest and [WiredColors.borderFocus] when [isActive],
 * dim when not [enabled], with an optional [count] beside it. Screen readers hear [label] (and the count)
 * and whether it is selected. The touch target is at least 48dp. [onLongClick], when given, runs on a
 * long press; screen readers offer it as an action named [longClickLabel]. [text], when given, is drawn
 * after the glyph (and the count) in the glyph's colour; the spoken name stays [label]. With
 * [isCountBadged] a [count] above zero is drawn as a [CountBadge] on the glyph's corner instead of beside
 * it, and the spoken name is [label] alone, since the caller's label already holds the number. A specified
 * [tint] replaces the computed colour of the glyph, count and text, whatever the state. With [isLit] the
 * glyph and its count take the bright colour, as for [isActive], but the button is still not selected
 * for screen readers; a disabled button stays dim. With [isMarked] a 2dp underline in the button's colour
 * is drawn 2dp under the content (not along the touch target); it changes no semantics.
 */
@Composable
public fun GlyphButton(
    glyph: Glyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    text: String? = null,
    isCountBadged: Boolean = false,
    tint: Color = Color.Unspecified,
    isLit: Boolean = false,
    isMarked: Boolean = false,
) {
    val shownCount = count?.takeIf { it > 0 }
    val badgeCount = shownCount.takeIf { isCountBadged }
    val besideCount = shownCount.takeIf { !isCountBadged }
    val spoken = if (besideCount == null) label else "$label $besideCount"
    val colour = if (tint.isSpecified) tint else glyphColor(isActive = isActive || isLit, enabled = enabled)
    Row(
        modifier =
            modifier
                .combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onLongClickLabel = longClickLabel,
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
                // After the click modifier, so the click and long-click actions are kept.
                .glyphSemantics(spoken = spoken, isActive = isActive, enabled = enabled)
                .minimumInteractiveComponentSize()
                .padding(horizontal = GLYPH_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GLYPH_GAP),
    ) {
        val contentModifier =
            if (isMarked) {
                Modifier
                    .padding(bottom = MARK_STROKE + MARK_GAP)
                    .drawBehind {
                        drawLine(
                            color = colour,
                            start = Offset(x = 0f, y = size.height),
                            end = Offset(x = size.width, y = size.height),
                            strokeWidth = MARK_STROKE.toPx(),
                        )
                    }
            } else {
                Modifier
            }
        Row(
            modifier = contentModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GLYPH_GAP),
        ) {
            BadgedGlyphIcon(glyph = glyph, tint = colour, badgeCount = badgeCount)
            if (besideCount != null) {
                Text(text = besideCount.toString(), color = colour, style = MaterialTheme.typography.labelMedium)
            }
            if (text != null) {
                Text(
                    text = text,
                    color = colour,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The icon, [LocalGlyphSize] wide, for [glyph] in [tint], with a [CountBadge] of [badgeCount] on its
 * top-end corner when that is not null. The icon itself is silent; the owner of the icon speaks.
 */
@Composable
internal fun BadgedGlyphIcon(
    glyph: Glyph,
    tint: Color,
    badgeCount: Int?,
) {
    val icon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(glyph.drawable),
            contentDescription = null,
            modifier = Modifier.size(LocalGlyphSize.current),
            tint = tint,
        )
    }
    if (badgeCount == null) {
        icon()
    } else {
        BadgedBox(badge = { CountBadge(count = badgeCount) }, content = { icon() })
    }
}

/**
 * Gives the button one screen-reader node that says [spoken], whether it [isActive] (selected)
 * and, when not [enabled], that it is disabled. It sits outside the size modifier so the node
 * spans the whole touch target, and inside the click modifier so the click action is kept.
 */
private fun Modifier.glyphSemantics(
    spoken: String,
    isActive: Boolean,
    enabled: Boolean,
): Modifier =
    clearAndSetSemantics {
        contentDescription = spoken
        selected = isActive
        role = Role.Button
        if (!enabled) disabled()
    }

/** Picks the tint: dim when disabled, the focus colour when active, the muted accent otherwise. */
@Composable
@ReadOnlyComposable
private fun glyphColor(
    isActive: Boolean,
    enabled: Boolean,
): Color =
    when {
        !enabled -> WiredTheme.colors.dim
        isActive -> WiredTheme.colors.borderFocus
        else -> WiredTheme.colors.iconIdle
    }
