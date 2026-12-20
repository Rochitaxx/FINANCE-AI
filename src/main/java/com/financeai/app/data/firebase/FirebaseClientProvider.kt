package com.financeai.app.data.firebase

import android.content.Context
import com.financeai.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.functions.FirebaseFunctions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface FirebaseClients {
    val isConfigured: Boolean
    fun authOrNull(): FirebaseAuth?
    fun firestoreOrNull(): FirebaseFirestore?
    fun functionsOrNull(): FirebaseFunctions?
}

/**
 * Provee instancias de Firebase de forma segura cuando `google-services.json` está configurado.
 * En builds `debug` con `BuildConfig.USE_FIREBASE_EMULATORS = true` apunta a Firebase Emulator Suite local
 * (`10.0.2.2`), manteniendo `release` siempre conectado a producción HTTPS.
 */
@Singleton
class FirebaseClientProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : FirebaseClients {

    @Volatile
    private var cachedAuth: FirebaseAuth? = null

    @Volatile
    private var cachedFirestore: FirebaseFirestore? = null

    @Volatile
    private var cachedFunctions: FirebaseFunctions? = null

    override val isConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override fun authOrNull(): FirebaseAuth? {
        if (!isConfigured) return null
        cachedAuth?.let { return it }
        return synchronized(this) {
            cachedAuth?.let { return@synchronized it }
            FirebaseAuth.getInstance().also { instance ->
                if (BuildConfig.USE_FIREBASE_EMULATORS) {
                    runCatching { instance.useEmulator(EMULATOR_HOST, AUTH_EMULATOR_PORT) }
                }
                cachedAuth = instance
            }
        }
    }

    override fun firestoreOrNull(): FirebaseFirestore? {
        if (!isConfigured) return null
        cachedFirestore?.let { return it }
        return synchronized(this) {
            cachedFirestore?.let { return@synchronized it }
            FirebaseFirestore.getInstance().also { instance ->
                // Orden crítico: aplicar firestoreSettings ANTES de useEmulator()
                runCatching {
                    instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        .build()
                }
                if (BuildConfig.USE_FIREBASE_EMULATORS) {
                    runCatching { instance.useEmulator(EMULATOR_HOST, FIRESTORE_EMULATOR_PORT) }
                }
                cachedFirestore = instance
            }
        }
    }

    override fun functionsOrNull(): FirebaseFunctions? {
        if (!isConfigured) return null
        cachedFunctions?.let { return it }
        return synchronized(this) {
            cachedFunctions?.let { return@synchronized it }
            FirebaseFunctions.getInstance(FUNCTIONS_REGION).also { instance ->
                if (BuildConfig.USE_FIREBASE_EMULATORS) {
                    runCatching { instance.useEmulator(EMULATOR_HOST, FUNCTIONS_EMULATOR_PORT) }
                }
                cachedFunctions = instance
            }
        }
    }

    private companion object {
        const val EMULATOR_HOST = "10.0.2.2"
        const val AUTH_EMULATOR_PORT = 9099
        const val FIRESTORE_EMULATOR_PORT = 8080
        const val FUNCTIONS_EMULATOR_PORT = 5001
        const val FUNCTIONS_REGION = "europe-west1"
    }
}
