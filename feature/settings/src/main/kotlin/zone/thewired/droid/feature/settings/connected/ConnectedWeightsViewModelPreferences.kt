package zone.thewired.droid.feature.settings.connected

import zone.thewired.droid.core.protocol.session.ConnectedConsent

/** Saves [consent] as how far the reader opts in to Connected. */
public fun ConnectedWeightsViewModel.setConsent(consent: ConnectedConsent) {
    preferencesEditor.setConsent(consent)
}

/** Saves whether Connected keeps only posts in the reader's languages. */
public fun ConnectedWeightsViewModel.setLanguageFilter(isOn: Boolean) {
    preferencesEditor.setLanguageFilter(isOn)
}
