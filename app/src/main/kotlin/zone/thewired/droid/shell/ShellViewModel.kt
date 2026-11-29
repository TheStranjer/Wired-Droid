package zone.thewired.droid.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject

/** Holds what the app's chrome shows: the theme, the accounts and the active one. */
@HiltViewModel
class ShellViewModel
    @Inject
    constructor(
        private val accounts: AccountRepository,
        settings: AppSettingsRepository,
    ) : ViewModel() {
        /** The chrome's state; it starts out loading until the accounts and settings are read. */
        val state: StateFlow<ShellUiState> =
            combine(accounts.accounts, accounts.activeAccount, settings.settings) { list, active, current ->
                ShellUiState(
                    themeName = themeNamed(current.themeId),
                    accounts = list,
                    active = active,
                    isLoading = false,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue =
                    ShellUiState(
                        themeName = ThemeName.Wired,
                        accounts = emptyList(),
                        active = null,
                        isLoading = true,
                    ),
            )

        /** Makes [key] the active account. */
        fun switchTo(key: AccountKey) {
            viewModelScope.launch { accounts.setActive(key) }
        }

        /** Signs [key] out: its token and the account are removed. */
        fun signOut(key: AccountKey) {
            viewModelScope.launch { accounts.remove(key) }
        }

        private companion object {
            /** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
            const val STOP_TIMEOUT_MILLIS = 5_000L

            /** The theme whose lowercase name is [id]; the default theme when there is none. */
            fun themeNamed(id: String): ThemeName =
                ThemeName.entries.firstOrNull { it.name.lowercase() == id } ?: ThemeName.Wired
        }
    }
