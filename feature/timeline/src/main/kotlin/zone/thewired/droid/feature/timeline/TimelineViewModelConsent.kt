package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.session.ConnectedConsent

/** Saves [consent] as how far the reader opts in to Connected. */
public fun TimelineViewModel.chooseConsent(consent: ConnectedConsent) {
    this.consent.choose(consent)
}

/** Puts the consent question off until the app restarts. */
public fun TimelineViewModel.postponeConsent() {
    consent.postpone()
}
