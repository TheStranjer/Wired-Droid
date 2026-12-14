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

/** Saves whether the on-device ranking model is carried to the reader's other devices. */
public fun ConnectedWeightsViewModel.setModelShared(isShared: Boolean) {
    preferencesEditor.setModelShared(isShared)
}

/** Saves [codes] as the languages Connected keeps when the filter is on. */
public fun ConnectedWeightsViewModel.setLanguages(codes: List<String>) {
    preferencesEditor.setLanguages(codes)
}
