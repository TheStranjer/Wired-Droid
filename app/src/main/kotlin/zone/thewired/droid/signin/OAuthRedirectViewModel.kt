package zone.thewired.droid.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.core.data.signin.SignInCoordinator
import javax.inject.Inject

/** Finishes the sign-in with the address the browser returned to, once. */
@HiltViewModel
class OAuthRedirectViewModel
    @Inject
    constructor(
        private val coordinator: SignInCoordinator,
        /** Told when an account has signed in, so it no longer has to. */
        private val authState: AccountAuthState,
    ) : ViewModel() {
        /** The writable side of [result]. */
        private val mutableResult = MutableStateFlow<CompleteResult?>(null)

        /** Whether an address has been taken already. */
        private var isHandled = false

        /** How finishing the sign-in ended; null until it has. */
        val result: StateFlow<CompleteResult?> = mutableResult

        /** Finishes the sign-in with [callbackUri]. Only the first address is used; later ones are ignored. */
        fun handle(callbackUri: String) {
            if (isHandled) return
            isHandled = true
            viewModelScope.launch {
                val outcome = coordinator.complete(callbackUri)
                (outcome as? CompleteResult.Done)?.let { authState.clear(it.account.key) }
                mutableResult.value = outcome
            }
        }
    }
