package com.financeai.app.core.common

/**
 * Estado estándar de carga, éxito, vacío y error para pantallas de FINANCE AI.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Empty(val message: String) : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}
