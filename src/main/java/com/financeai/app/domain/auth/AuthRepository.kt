package com.financeai.app.domain.auth

import com.financeai.app.core.model.CurrencyCode
import kotlinx.coroutines.flow.StateFlow

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object FirebaseNotConfigured : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: UserProfile) : AuthSessionState
}

sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Error(val message: String) : AuthResult<Nothing>
}

interface AuthRepository {
    val sessionState: StateFlow<AuthSessionState>

    suspend fun signIn(email: String, password: String): AuthResult<UserProfile>
    suspend fun register(name: String, email: String, password: String): AuthResult<UserProfile>
    suspend fun sendPasswordReset(email: String): AuthResult<Unit>
    suspend fun updatePreferredCurrency(currency: CurrencyCode): AuthResult<Unit>
    suspend fun signOut()
    suspend fun deleteAccount(): AuthResult<Unit>
}
