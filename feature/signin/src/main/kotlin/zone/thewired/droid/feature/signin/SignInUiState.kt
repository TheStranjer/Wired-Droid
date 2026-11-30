package zone.thewired.droid.feature.signin

/** Everything the sign-in screen shows: the address typed so far and how checking it went. */
public data class SignInUiState(
    /** The text in the address field. */
    val address: String = "",
    /** How checking the address is going. */
    val status: SignInStatus = SignInStatus.Idle,
)
