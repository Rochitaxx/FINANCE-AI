package com.financeai.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferences
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.ThemeMode
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthResult
import com.financeai.app.domain.auth.AuthSessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _deleteError = MutableStateFlow<String?>(null)
    val deleteError: StateFlow<String?> = _deleteError.asStateFlow()

    fun onCurrencySelected(currency: CurrencyCode) {
        viewModelScope.launch {
            authRepository.updatePreferredCurrency(currency)
        }
    }

    fun onThemeModeSelected(themeMode: ThemeMode) {
        preferencesRepository.updateThemeMode(themeMode)
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onSignedOut()
        }
    }

    fun clearDeleteError() {
        _deleteError.value = null
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            _deleteError.value = null
            when (val res = authRepository.deleteAccount()) {
                is AuthResult.Success -> {
                    _isDeletingAccount.value = false
                    onDeleted()
                }
                is AuthResult.Error -> {
                    _isDeletingAccount.value = false
                    _deleteError.value = res.message
                }
            }
        }
    }
}
