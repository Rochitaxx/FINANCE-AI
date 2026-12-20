package com.financeai.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.financeai.app.core.common.AppPreferences
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.ThemeMode
import com.financeai.app.core.model.CurrencyCode
import dagger.hilt.android.qualifiers.ApplicationContext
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

private val Context.financePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "finance_ai_preferences",
)

@Singleton
class DataStorePreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AppPreferencesRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    init {
        scope.launch {
            context.financePrefsDataStore.data.collectLatest { prefs ->
                val currency = CurrencyCode.fromCode(prefs[KEY_CURRENCY])
                val theme = prefs[KEY_THEME_MODE]?.let { stored ->
                    ThemeMode.entries.firstOrNull { it.name == stored }
                } ?: ThemeMode.DARK
                val lang = prefs[KEY_LANGUAGE] ?: "es"
                _preferences.value = AppPreferences(
                    currency = currency,
                    themeMode = theme,
                    languageCode = lang,
                )
            }
        }
    }

    override fun updateCurrency(currency: CurrencyCode) {
        _preferences.value = _preferences.value.copy(currency = currency)
        scope.launch {
            context.financePrefsDataStore.edit { it[KEY_CURRENCY] = currency.code }
        }
    }

    override fun updateThemeMode(themeMode: ThemeMode) {
        _preferences.value = _preferences.value.copy(themeMode = themeMode)
        scope.launch {
            context.financePrefsDataStore.edit { it[KEY_THEME_MODE] = themeMode.name }
        }
    }

    private companion object {
        val KEY_CURRENCY = stringPreferencesKey("preferred_currency")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_LANGUAGE = stringPreferencesKey("language_code")
    }
}
