package zone.thewired.droid.feature.settings.connected

/** What the Connected weights screen can ask for. */
internal data class ConnectedWeightsActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Moves a slider: shows the new value at once, without saving it. */
    val onPreview: (ConnectedWeight, Double) -> Unit,
    /** Saves the weights as the sliders show them; called when the reader lets go of a slider. */
    val onSave: () -> Unit,
    /** Puts every weight back to the server's default and saves. */
    val onReset: () -> Unit,
    /** Loads the weights again after a failure. */
    val onRetry: () -> Unit,
    /** Hides the error. */
    val onDismissError: () -> Unit,
)
