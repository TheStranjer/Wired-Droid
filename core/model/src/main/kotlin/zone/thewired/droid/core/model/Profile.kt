package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * The full public page of an account: who it is, its bio and its counts.
 */
public data class Profile(
    /** The account the profile belongs to. */
    val author: Author,
    /** The bio, as HTML exactly as the server sent it; it is hostile. */
    val note: String,
    /** The URL of the header image, or null when there is none. */
    val headerUrl: String?,
    /** The URL of the profile's web page, or null when unknown. */
    val url: String?,
    /** The labelled fields the account set. */
    val fields: List<ProfileField>,
    /** How many accounts follow this one. */
    val followersCount: Int,
    /** How many accounts this one follows. */
    val followingCount: Int,
    /** How many posts this account wrote. */
    val postsCount: Int,
    /** When the account was created, or null when the server does not say. */
    val createdAt: Instant?,
    /** Whether the account's server hides how many accounts follow it. */
    val isFollowersCountHidden: Boolean = false,
    /** Whether the account's server hides how many accounts it follows. */
    val isFollowingCountHidden: Boolean = false,
    /** Whether the account's server hides the list of accounts that follow it. */
    val areFollowersHidden: Boolean = false,
    /** Whether the account's server hides the list of accounts it follows. */
    val areFollowsHidden: Boolean = false,
)
