package com.financeai.app.data.auth

import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthResult
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.auth.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val gateway: FirebaseAuthGateway,
    private val preferencesRepository: AppPreferencesRepository,
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sessionState = MutableStateFlow<AuthSessionState>(
        if (gateway.isFirebaseConfigured) {
            AuthSessionState.Loading
        } else {
            AuthSessionState.FirebaseNotConfigured
        },
    )
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        if (gateway.isFirebaseConfigured) {
            scope.launch {
                gateway.observeAuthUser().collectLatest { account ->
                    if (account == null) {
                        _sessionState.value = AuthSessionState.Unauthenticated
                    } else {
                        runCatching {
                            gateway.fetchOrCreateUserProfile(
                                account = account,
                                defaultCurrency = preferencesRepository.preferences.value.currency,
                            )
                        }.onSuccess { profile ->
                            preferencesRepository.updateCurrency(profile.preferredCurrency)
                            _sessionState.value = AuthSessionState.Authenticated(profile)
                        }.onFailure {
                            // Mantiene el usuario autenticado con su perfil básico si falla la red inicial
                            _sessionState.value = AuthSessionState.Authenticated(
                                UserProfile(
                                    uid = account.uid,
                                    displayName = account.displayName.ifBlank {
                                        account.email.substringBefore('@')
                                    },
                                    email = account.email,
                                    preferredCurrency = preferencesRepository.preferences.value.currency,
                                    createdAtEpochMillis = 0L,
                                    updatedAtEpochMillis = 0L,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    override suspend fun signIn(email: String, password: String): AuthResult<UserProfile> {
        if (!gateway.isFirebaseConfigured) {
            return AuthResult.Error(
                "Firebase aún no está configurado. Añade android/app/google-services.json siguiendo docs/FIREBASE_SETUP_GUIDE.md.",
            )
        }
        return try {
            val account = gateway.signIn(email, password)
            val profile = gateway.fetchOrCreateUserProfile(
                account = account,
                defaultCurrency = preferencesRepository.preferences.value.currency,
            )
            preferencesRepository.updateCurrency(profile.preferredCurrency)
            _sessionState.value = AuthSessionState.Authenticated(profile)
            AuthResult.Success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AuthResult.Error(gateway.mapSafeErrorMessage(t))
        }
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
    ): AuthResult<UserProfile> {
        if (!gateway.isFirebaseConfigured) {
            return AuthResult.Error(
                "Firebase aún no está configurado. Añade android/app/google-services.json siguiendo docs/FIREBASE_SETUP_GUIDE.md.",
            )
        }
        return try {
            val account = gateway.register(name, email, password)
            val profile = gateway.fetchOrCreateUserProfile(
                account = account,
                defaultCurrency = preferencesRepository.preferences.value.currency,
            )
            _sessionState.value = AuthSessionState.Authenticated(profile)
            AuthResult.Success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AuthResult.Error(gateway.mapSafeErrorMessage(t))
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult<Unit> {
        if (!gateway.isFirebaseConfigured) {
            return AuthResult.Error(
                "Firebase aún no está configurado. Añade android/app/google-services.json siguiendo docs/FIREBASE_SETUP_GUIDE.md.",
            )
        }
        return try {
            gateway.sendPasswordReset(email)
            AuthResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AuthResult.Error(gateway.mapSafeErrorMessage(t))
        }
    }

    override suspend fun updatePreferredCurrency(currency: CurrencyCode): AuthResult<Unit> {
        preferencesRepository.updateCurrency(currency)
        val current = _sessionState.value
        if (current is AuthSessionState.Authenticated) {
            return try {
                gateway.updatePreferredCurrency(current.user.uid, currency)
                _sessionState.value = AuthSessionState.Authenticated(
                    current.user.copy(
                        preferredCurrency = currency,
                        updatedAtEpochMillis = System.currentTimeMillis(),
                    ),
                )
                AuthResult.Success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AuthResult.Error(gateway.mapSafeErrorMessage(t))
            }
        }
        return AuthResult.Success(Unit)
    }

    override suspend fun signOut() {
        gateway.signOut()
        _sessionState.value = if (gateway.isFirebaseConfigured) {
            AuthSessionState.Unauthenticated
        } else {
            AuthSessionState.FirebaseNotConfigured
        }
    }

    override suspend fun deleteAccount(): AuthResult<Unit> {
        if (!gateway.isFirebaseConfigured) {
            return AuthResult.Error("Firebase no está configurado.")
        }
        return try {
            gateway.deleteAccount()
            _sessionState.value = AuthSessionState.Unauthenticated
            AuthResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AuthResult.Error(gateway.mapSafeErrorMessage(t))
        }
    }
}
