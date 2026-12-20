package com.financeai.app.core.common

import com.financeai.app.core.model.CurrencyCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode(val label: String) {
    DARK("Oscuro (Predeterminado)"),
    LIGHT("Claro"),
    SYSTEM("Sistema"),
}

data class AppPreferences(
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageCode: String = "es",
)

interface AppPreferencesRepository {
    val preferences: StateFlow<AppPreferences>
    fun updateCurrency(currency: CurrencyCode)
    fun updateThemeMode(themeMode: ThemeMode)
}

/**
 * Implementación reactiva local para la Fase 1.
 * En la Fase 2 se conectará con DataStore local y las preferencias del usuario en Firestore.
 */
@Singleton
class InMemoryAppPreferencesRepository @Inject constructor() : AppPreferencesRepository {
    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    override fun updateCurrency(currency: CurrencyCode) {
        _preferences.update { it.copy(currency = currency) }
    }

    override fun updateThemeMode(themeMode: ThemeMode) {
        _preferences.update { it.copy(themeMode = themeMode) }
    }
}
