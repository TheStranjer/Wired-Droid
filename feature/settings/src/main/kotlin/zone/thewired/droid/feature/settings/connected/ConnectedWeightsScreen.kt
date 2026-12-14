package zone.thewired.droid.feature.settings.connected

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.settings.R
import kotlin.math.roundToInt

/** The space beside the screen's text and sliders. */
private val SCREEN_PADDING = 12.dp

/** The space between one part of the screen and the next. */
private val ROW_GAP = 8.dp

/** What a share is multiplied by to show it as a percentage. */
private const val PERCENT = 100

/**
 * The reader's Connected weights as sliders, one per [ConnectedWeight], each with its value; letting go of a slider
 * saves. [account] is the handle the header shows.
 */
@Composable
internal fun ConnectedWeightsScreen(
    state: ConnectedWeightsUiState,
    actions: ConnectedWeightsActions,
    modifier: Modifier = Modifier,
    account: String? = null,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.connected_weights_title),
            onBack = actions.onBack,
            account = account,
        )
        WeightsBody(state = state, actions = actions, modifier = Modifier.weight(1f))
    }
}

/** The scrolling part under the header: the error, then the sliders or what stands in for them. */
@Composable
private fun WeightsBody(
    state: ConnectedWeightsUiState,
    actions: ConnectedWeightsActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_PADDING),
        verticalArrangement = Arrangement.spacedBy(ROW_GAP),
    ) {
        state.error?.let {
            ErrorBanner(message = it.label(), onRetry = actions.onRetry, onDismiss = actions.onDismissError)
        }
        if (state.isSupported && state.preferences != null) {
            ConnectedPreferencesSection(
                preferences = state.preferences,
                actions = actions,
                isModelShared = state.isModelShared,
            )
        }
        when {
            state.isLoading -> Note(text = stringResource(R.string.accounts_defaults_loading))
            !state.isSupported -> Note(text = stringResource(R.string.connected_weights_unsupported))
            state.weights != null -> WeightSliders(weights = state.weights, actions = actions)
        }
    }
}

/** A dim line standing in for the sliders, saying why there are none. */
@Composable
private fun Note(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** What the sliders do, one slider per weight, and the button that puts them all back. */
@Composable
private fun WeightSliders(
    weights: ConnectedWeights,
    actions: ConnectedWeightsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
        Text(
            text = stringResource(R.string.connected_weights_intro),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        ConnectedWeight.entries.forEach { weight ->
            WeightSlider(
                weight = weight,
                value = weights.weightOf(weight),
                onPreview = { actions.onPreview(weight, it) },
                onSave = actions.onSave,
            )
        }
        BracketButton(label = stringResource(R.string.connected_weights_reset), onClick = actions.onReset)
    }
}

/** One weight's slider under its label and value; moving it calls [onPreview], letting go calls [onSave]. */
@Composable
private fun WeightSlider(
    weight: ConnectedWeight,
    value: Double,
    onPreview: (Double) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(weight.label)
    val valueText =
        if (weight.isShare) {
            stringResource(R.string.connected_weight_percent, (value * PERCENT).roundToInt())
        } else {
            stringResource(R.string.connected_weight_multiplier, value)
        }
    val slider = rememberSliderState(value = value.toFloat(), steps = weight.steps, trackRange = 0f..weight.max)
    // The view model owns the value: a preview, a save's answer or a reset moves the thumb from here.
    slider.value = value.toFloat()
    Column(modifier = modifier.fillMaxWidth()) {
        Row {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(text = valueText, color = WiredTheme.colors.accent, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            state = slider,
            onValueChange = { onPreview(it.toDouble()) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            onValueChangeFinished = onSave,
            colors =
                SliderDefaults.colors(
                    thumbColor = WiredTheme.colors.accent,
                    activeTrackColor = WiredTheme.colors.accent,
                    inactiveTrackColor = WiredTheme.colors.borderIdle,
                ),
        )
    }
}
