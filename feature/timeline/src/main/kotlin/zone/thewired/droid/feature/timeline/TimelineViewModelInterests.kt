package zone.thewired.droid.feature.timeline

/** Picks or unpicks the trending tag [tag] in the interest picker. */
public fun TimelineViewModel.toggleInterest(tag: String) {
    interests.toggle(tag)
}

/** Follows the tags picked in the interest picker, then loads the timeline again. */
public fun TimelineViewModel.followInterests() {
    interests.follow()
}

/** Hides the interest picker. */
public fun TimelineViewModel.skipInterests() {
    interests.skip()
}
