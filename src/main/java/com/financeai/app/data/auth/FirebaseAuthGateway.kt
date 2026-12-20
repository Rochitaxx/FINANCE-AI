package com.financeai.app.data.auth

import com.financeai.app.BuildConfig
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.data.ai.AiHttpCodec
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.auth.UserProfile
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class AuthenticatedAccountRecord(
    val uid: String,
    val email: String,
    val displayName: String,
)

/**
 * Abstracción testeable sobre Firebase Auth + documento privado `users/{uid}`.
 */
interface FirebaseAuthGateway {
    val isFirebaseConfigured: Boolean
    fun observeAuthUser(): Flow<AuthenticatedAccountRecord?>
    suspend fun signIn(email: String, password: String): AuthenticatedAccountRecord
    suspend fun register(name: String, email: String, password: String): AuthenticatedAccountRecord
    suspend fun sendPasswordReset(email: String)
    suspend fun signOut()
    suspend fun deleteAccount()
    suspend fun fetchOrCreateUserProfile(
        account: AuthenticatedAccountRecord,
        defaultCurrency: CurrencyCode,
    ): UserProfile
    suspend fun updatePreferredCurrency(uid: String, currency: CurrencyCode)
    fun mapSafeErrorMessage(error: Throwable): String
}

@Singleton
class RealFirebaseAuthGateway @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : FirebaseAuthGateway {

    override val isFirebaseConfigured: Boolean
        get() = clientProvider.isConfigured

    override fun observeAuthUser(): Flow<AuthenticatedAccountRecord?> {
        val auth = clientProvider.authOrNull() ?: return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                trySend(
                    user?.let {
                        AuthenticatedAccountRecord(
                            uid = it.uid,
                            email = it.email.orEmpty(),
                            displayName = it.displayName.orEmpty(),
                        )
                    },
                )
            }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }

    override suspend fun signIn(email: String, password: String): AuthenticatedAccountRecord {
        val auth = requireNotNull(clientProvider.authOrNull()) {
            "Firebase no está configurado en este dispositivo."
        }
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = requireNotNull(result.user) { "No se pudo obtener la sesión del usuario." }
        return AuthenticatedAccountRecord(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty(),
        )
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
    ): AuthenticatedAccountRecord {
        val auth = requireNotNull(clientProvider.authOrNull()) {
            "Firebase no está configurado en este dispositivo."
        }
        val cleanName = name.trim()
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = requireNotNull(result.user) { "No se pudo crear el usuario." }
        user.updateProfile(
            userProfileChangeRequest { displayName = cleanName },
        ).await()
        return AuthenticatedAccountRecord(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = cleanName,
        )
    }

    override suspend fun sendPasswordReset(email: String) {
        val auth = requireNotNull(clientProvider.authOrNull()) {
            "Firebase no está configurado en este dispositivo."
        }
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override suspend fun signOut() {
        clientProvider.authOrNull()?.signOut()
    }

    override suspend fun deleteAccount() {
        val auth = requireNotNull(clientProvider.authOrNull()) {
            "Firebase no está configurado en este dispositivo."
        }
        val user = requireNotNull(auth.currentUser) {
            "No hay ninguna sesión activa para eliminar."
        }

        val baseUrl = AiHttpCodec.normalizeBaseUrl(BuildConfig.AI_BACKEND_BASE_URL)
        val useHttp = baseUrl.startsWith("https://") || (BuildConfig.DEBUG && baseUrl.startsWith("http://"))

        if (useHttp) {
            val token = user.getIdToken(true).await().token
                ?: throw IllegalStateException("No se pudo verificar la sesión del usuario.")
            val url = URL(AiHttpCodec.endpointUrl(baseUrl, "/api/deleteAccount"))
            withContext(Dispatchers.IO) {
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 35_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    connection.outputStream.use { it.write("{}".toByteArray(Charsets.UTF_8)) }
                    val status = connection.responseCode
                    val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        .orEmpty()
                    if (status !in 200..299) {
                        throw IllegalStateException(
                            AiHttpCodec.decodeErrorMessage(
                                body,
                                "No se pudo eliminar la cuenta en el servidor ($status).",
                            ),
                        )
                    }
                } finally {
                    connection.disconnect()
                }
            }
            auth.signOut()
        } else {
            user.delete().await()
            auth.signOut()
        }
    }

    override suspend fun fetchOrCreateUserProfile(
        account: AuthenticatedAccountRecord,
        defaultCurrency: CurrencyCode,
    ): UserProfile {
        val firestore = requireNotNull(clientProvider.firestoreOrNull()) {
            "Firestore no está configurado."
        }
        val safeUid = FirestoreUserPaths.requireValidUid(account.uid)
        val docRef = firestore.document(FirestoreUserPaths.userDoc(safeUid))
        val snapshot = docRef.get().await()

        val existing = snapshot.toObject(UserProfileDto::class.java)
        if (snapshot.exists() && existing != null) {
            return existing.copy(uid = safeUid).toDomain()
        }

        val now = System.currentTimeMillis()
        val profile = UserProfile(
            uid = safeUid,
            displayName = account.displayName.ifBlank { account.email.substringBefore('@') },
            email = account.email,
            preferredCurrency = defaultCurrency,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
        )
        docRef.set(UserProfileDto.fromDomain(profile), SetOptions.merge()).await()
        return profile
    }

    override suspend fun updatePreferredCurrency(uid: String, currency: CurrencyCode) {
        val firestore = clientProvider.firestoreOrNull() ?: return
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        val updates = mapOf(
            "preferredCurrency" to currency.code,
            "updatedAtEpochMillis" to System.currentTimeMillis(),
        )
        firestore.document(FirestoreUserPaths.userDoc(safeUid))
            .set(updates, SetOptions.merge())
            .await()
    }

    override fun mapSafeErrorMessage(error: Throwable): String = when (error) {
        is FirebaseAuthInvalidUserException -> "No existe ninguna cuenta con ese correo electrónico."
        is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos."
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta registrada con ese correo."
        is FirebaseAuthWeakPasswordException -> "La contraseña no cumple los requisitos mínimos de seguridad."
        is FirebaseNetworkException -> "Sin conexión con el servidor. Revisa tu red e inténtalo de nuevo."
        is IllegalArgumentException, is IllegalStateException -> error.message ?: "Solicitud inválida."
        else -> "No se pudo completar la operación de autenticación. Inténtalo de nuevo."
    }
}
