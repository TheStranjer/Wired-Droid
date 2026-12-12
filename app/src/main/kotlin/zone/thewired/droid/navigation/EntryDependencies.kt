package zone.thewired.droid.navigation

import androidx.lifecycle.ViewModelProvider
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.navigation.entries.AdminFactories
import zone.thewired.droid.place.ReadingPlaceSync
import zone.thewired.droid.signin.BrowserLauncher

/**
 * What the destinations' entries need from outside the navigation. A view model factory that is null
 * means Hilt builds that screen's view model; tests pass factories of fakes.
 */
internal data class EntryDependencies(
    /** Opens web addresses, such as the page a sign-in continues on. */
    val browserLauncher: BrowserLauncher,
    /** Builds the composer's view model, or null to let Hilt do it. */
    val composeViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the drafts list, or null to let Hilt do it. */
    val draftsViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the scrobble form, or null to let Hilt do it. */
    val scrobbleViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the auto-scrobble offer, or null to let Hilt do it. */
    val autoScrobbleOfferViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the media viewer, or null to let Hilt do it. */
    val mediaViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the search view model, or null to let Hilt do it. */
    val searchViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view models of the settings and of the accounts screen, or null to let Hilt do it. */
    val settingsViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the auto-scrobble settings, or null to let Hilt do it. */
    val autoScrobbleSettingsViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the content filters, or null to let Hilt do it. */
    val filtersViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the filter editor, or null to let Hilt do it. */
    val filterEditorViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the Connected weights, or null to let Hilt do it. */
    val connectedWeightsViewModelFactory: ViewModelProvider.Factory? = null,
    /** Builds the sign-in view model, or null to let Hilt do it. */
    val signInViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of a timeline, or null to let Hilt do it. */
    val timelineViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the list of messages, or null to let Hilt do it. */
    val messagesViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of a chat, or null to let Hilt do it. */
    val chatViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of a thread, or null to let Hilt do it. */
    val threadViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the notifications view model, or null to let Hilt do it. */
    val notificationsViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of a profile, or null to let Hilt do it. */
    val profileViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the engagement list, or null to let Hilt do it. */
    val engagementViewModelFactory: ViewModelProvider.Factory?,
    /** Told when the composer published a post: the `storageKey` of the account and the post. */
    val onPostPublished: (account: String, post: Post) -> Unit,
    /** Builds the view model of a profile's listens, or null to let Hilt do it. */
    val listenHistoryViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of the lists, or null to let Hilt do it. */
    val listsViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the view model of a list's members, or null to let Hilt do it. */
    val listMembersViewModelFactory: ViewModelProvider.Factory?,
    /** Builds the follow requests' view model, or null to let Hilt do it. */
    val followRequestsViewModelFactory: ViewModelProvider.Factory? = null,
    /** Builds the admin screens' view models, or Hilt does where a factory is null. */
    val admin: AdminFactories = AdminFactories(),
    /** Told where the reader is and what they have going on. */
    val tracker: NavigationTracker,
    /** Asks about a place read on another device; null asks nothing. */
    val placeSync: ReadingPlaceSync? = null,
)
