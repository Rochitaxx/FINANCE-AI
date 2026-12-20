package com.financeai.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthResult
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.auth.AuthValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isSubmitting: Boolean = false,
    val errorBanner: String? = null,
    val infoBanner: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(name = value, nameError = null, errorBanner = null, infoBanner = null)
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(email = value, emailError = null, errorBanner = null, infoBanner = null)
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(password = value, passwordError = null, errorBanner = null, infoBanner = null)
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                errorBanner = null,
                infoBanner = null,
            )
        }
    }

    fun submitLogin(onAuthenticated: () -> Unit) {
        val current = _uiState.value
        val emailErr = AuthValidator.validateEmail(current.email)
        val passErr = if (current.password.isEmpty()) "Introduce tu contraseña." else null
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null, infoBanner = null) }
            when (val result = authRepository.signIn(current.email, current.password)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, password = "") }
                    onAuthenticated()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorBanner = result.message) }
                }
            }
        }
    }

    fun submitRegister(onAuthenticated: () -> Unit) {
        val current = _uiState.value
        val nameErr = AuthValidator.validateName(current.name)
        val emailErr = AuthValidator.validateEmail(current.email)
        val passErr = AuthValidator.validatePassword(current.password)
        val confirmErr = AuthValidator.validatePasswordConfirmation(
            current.password,
            current.confirmPassword,
        )
        if (nameErr != null || emailErr != null || passErr != null || confirmErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    emailError = emailErr,
                    passwordError = passErr,
                    confirmPasswordError = confirmErr,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null, infoBanner = null) }
            when (val result = authRepository.register(current.name, current.email, current.password)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, password = "", confirmPassword = "")
                    }
                    onAuthenticated()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorBanner = result.message) }
                }
            }
        }
    }

    fun submitForgotPassword() {
        val current = _uiState.value
        val emailErr = AuthValidator.validateEmail(current.email)
        if (emailErr != null) {
            _uiState.update { it.copy(emailError = emailErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null, infoBanner = null) }
            when (val result = authRepository.sendPasswordReset(current.email)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            infoBanner = "Si existe una cuenta con ese correo, recibirás un enlace para restablecer tu contraseña.",
                        )
                    }
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorBanner = result.message) }
                }
            }
        }
    }
}
