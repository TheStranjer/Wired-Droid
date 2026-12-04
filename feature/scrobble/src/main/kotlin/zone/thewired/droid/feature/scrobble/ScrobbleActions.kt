package zone.thewired.droid.feature.scrobble

import zone.thewired.droid.core.model.Visibility

/** What the scrobble screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ScrobbleActions(
    /** The fields the reader types into; they are edited directly, so no keystroke is lost. */
    val fields: ScrobbleFields,
    /** Looks up what the link plays. */
    val onLookUp: () -> Unit,
    /** Picks who may see the listen. */
    val onSelectVisibility: (Visibility) -> Unit,
    /** Posts the listen. */
    val onSend: () -> Unit,
    /** Leaves the form without posting. */
    val onClose: () -> Unit,
)

/** The actions of the screen of this view model; [onClose] leaves the form. */
internal fun ScrobbleViewModel.toActions(onClose: () -> Unit): ScrobbleActions =
    ScrobbleActions(
        fields =
            ScrobbleFields(
                link = linkField,
                title = titleField,
                artist = artistField,
                album = albumField,
                length = lengthField,
            ),
        onLookUp = this::lookUp,
        onSelectVisibility = this::selectVisibility,
        onSend = this::send,
        onClose = onClose,
    )
