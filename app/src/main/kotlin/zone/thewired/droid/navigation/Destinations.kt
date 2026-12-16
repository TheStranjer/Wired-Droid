package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.feature.profile.FollowListKind

/** The sign-in flow: the first screen when no account exists, and the way to add another. */
@Serializable
data object SignIn : NavKey

/** The sign-in screen, started at once for [server], to sign an account in again. */
@Serializable
data class SignInAgain(
    /** The origin of the account's server, `https://host[:port]`. */
    val server: String,
) : NavKey

/** An account's home timeline. */
@Serializable
data class Home(
    /** The `storageKey` of the account whose timeline this is. */
    val account: String,
) : NavKey

/** An account's notifications. */
@Serializable
data class Notifications(
    /** The `storageKey` of the account whose notifications these are. */
    val account: String,
) : NavKey

/** Search, run as an account. */
@Serializable
data class Search(
    /** The `storageKey` of the account that searches. */
    val account: String,
) : NavKey

/** An account's direct messages. */
@Serializable
data class DirectMessages(
    /** The `storageKey` of the account whose messages these are. */
    val account: String,
) : NavKey

/** A profile, seen as an account. */
@Serializable
data class Profile(
    /** The `storageKey` of the account that looks at the profile. */
    val account: String,
    /** The server's id for the profile's owner. */
    val accountId: String,
) : NavKey

/** A post with its conversation. */
@Serializable
data class Thread(
    /** The `storageKey` of the account that reads the thread. */
    val account: String,
    /** The server's id for the post the thread is opened at. */
    val postId: String,
) : NavKey

/** Who favourited, boosted, quoted or reacted to a post, seen as an account. */
@Serializable
data class Engagement(
    /** The `storageKey` of the account that looks. */
    val account: String,
    /** The server's id for the post. */
    val postId: String,
    /** Which engagement to list. */
    val kind: EngagementKind,
) : NavKey

/** Every listen of a profile, seen as an account. */
@Serializable
data class ListenHistory(
    /** The `storageKey` of the account that looks. */
    val account: String,
    /** The server's id for the profile's owner. */
    val accountId: String,
) : NavKey

/** The followers or the follows of one account, seen by the account whose `storageKey` is [account]. */
@Serializable
data class FollowList(
    /** The `storageKey` of the account that looks at the list. */
    val account: String,
    /** The server's id for the account whose list it is. */
    val accountId: String,
    /** Which list it is. */
    val kind: FollowListKind,
) : NavKey

/** The composer, for a new post, a reply or a quote. */
@Serializable
data class Compose(
    /** The `storageKey` of the account that writes. */
    val account: String,
    /** The id of the post being replied to, or null for a new post. */
    val replyToId: String? = null,
    /** The id of the post being quoted, or null. */
    val quoteId: String? = null,
    /** Whether the post starts as a direct message. */
    val isDirect: Boolean = false,
    /** A handle the text starts with, such as `@lain@wired.test`, or null. */
    val mention: String? = null,
    /** The id of the reader's own post to edit, or null. */
    val editId: String? = null,
) : NavKey

/** The kept drafts of an account, to resume or delete. */
@Serializable
data class Drafts(
    /** The `storageKey` of the account whose drafts these are. */
    val account: String,
) : NavKey

/** The scrobble form: post what an account is listening to, starting from the link [link] when it is given. */
@Serializable
data class Scrobble(
    /** The `storageKey` of the account that posts. */
    val account: String,
    /** A link to what is playing, to look up at once, or null. */
    val link: String? = null,
) : NavKey

/** The editor of an account's own profile. */
@Serializable
data class EditProfile(
    /** The `storageKey` of the account. */
    val account: String,
) : NavKey

/** The app's settings. */
@Serializable
data object Settings : NavKey

/** The accounts screen: every signed-in account, to switch, sign out or add. */
@Serializable
data object Accounts : NavKey

/** The auto-scrobble settings, opened from Settings. */
@Serializable
data object AutoScrobbleSettings : NavKey

/** The content filters of an account, opened from Settings. */
@Serializable
data class Filters(
    /** The `storageKey` of the account. */
    val account: String,
) : NavKey

/** The editor of one content filter of an account. */
@Serializable
data class FilterEditor(
    /** The `storageKey` of the account. */
    val account: String,
    /** The server's id for the filter, or null for a new one. */
    val filterId: String? = null,
) : NavKey

/** The Connected timeline weights of an account, opened from Settings. */
@Serializable
data class ConnectedWeights(
    /** The `storageKey` of the account. */
    val account: String,
) : NavKey

/** One attachment of a post, shown full screen. */
@Serializable
data class Media(
    /** The `storageKey` of the account that views the media. */
    val account: String,
    /** The server's id for the post that carries the media. */
    val postId: String,
    /** The position of the attachment among the post's media. */
    val index: Int,
) : NavKey

/** One image shown full screen by its URL, such as an account's avatar. */
@Serializable
data class ImageView(
    /** The image's URL. */
    val url: String,
    /** What the image shows, read out and shown under it. */
    val description: String,
) : NavKey

/** The posts with one hashtag, read as an account. */
@Serializable
data class Hashtag(
    /** The `storageKey` of the account that reads the timeline. */
    val account: String,
    /** The hashtag without its leading `#`. */
    val name: String,
) : NavKey

/** The reader's lists of an account, to create, rename and delete them. */
@Serializable
data class Lists(
    /** The `storageKey` of the account. */
    val account: String,
) : NavKey

/** The members of one list of an account. */
@Serializable
data class ListMembers(
    /** The `storageKey` of the account. */
    val account: String,
    /** The server's id for the list. */
    val listId: String,
    /** The list's title, for the header. */
    val title: String,
) : NavKey

/** The posts that the account whose `storageKey` is [account] bookmarked, newest bookmark first. */
@Serializable
data class Bookmarks(
    /** The `storageKey` of the account whose bookmarks these are. */
    val account: String,
) : NavKey

/** The follow requests waiting for an account. */
@Serializable
data class FollowRequests(
    /** The `storageKey` of the account they wait for. */
    val account: String,
) : NavKey

/** One chat with another account, read and written as an account. */
@Serializable
data class Chat(
    /** The `storageKey` of the account that takes part in the chat. */
    val account: String,
    /** The server's id for the chat. */
    val chatId: String,
) : NavKey
