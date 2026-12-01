package zone.thewired.droid.feature.signin

/** Everything the sign-in screen shows besides the address field: how checking the address went. */
public data class SignInUiState(
    /** How checking the address is going. */
    val status: SignInStatus = SignInStatus.Idle,
)
