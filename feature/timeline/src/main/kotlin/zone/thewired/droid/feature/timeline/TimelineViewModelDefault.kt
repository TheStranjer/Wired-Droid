package zone.thewired.droid.feature.timeline

/** Opens the account's default timeline, unless the reader has already left home. */
public fun TimelineViewModel.openDefault() {
    opener.open()
}
